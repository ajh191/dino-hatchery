package com.dinohatchery.data.billing

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.domain.model.DiamondProduct
import com.dinohatchery.domain.model.PlayPurchase
import com.dinohatchery.domain.model.PlayPurchaseState
import java.security.KeyFactory
import java.security.PublicKey
import java.security.Signature
import java.security.spec.X509EncodedKeySpec
import java.util.Base64
import javax.inject.Inject

/** 구매 검증 결과. */
sealed interface PurchaseVerification {
    /** 줘도 되는 구매. [product] 의 다이아를 준다. */
    data class Valid(val product: DiamondProduct) : PurchaseVerification

    /** 주면 안 되는 구매(모르는 상품, 서명 불일치 등). */
    data class Invalid(val reason: String) : PurchaseVerification

    /** 지금은 확인할 수 없다(서버 검증이 응답하지 않음 등). 기록하지 않고 다음 복구 때 다시 확인한다. */
    data object RetryLater : PurchaseVerification
}

/**
 * [FN-SHOP-004] 구매 검증. 지급하기 전에 반드시 거친다.
 *
 * 결정(D-238): 지금은 앱 안에서 검증한다([LocalPurchaseVerifier]). 출시 전에 서버 검증
 * (예: Firebase Cloud Functions 가 Google Play Developer API 의 purchases.products.get 으로 purchaseToken 확인)으로 바꿀 때는
 * 이 인터페이스의 구현만 바꿔 끼우면 된다(DataModule). 지급·소비 순서는 그대로다.
 */
interface PurchaseVerifier {
    suspend fun verify(purchase: PlayPurchase): PurchaseVerification
}

/**
 * Play Console 의 "라이선스 키"(Base64 RSA 공개 키). 비어 있으면 서명 검사를 건너뛴다(로컬 개발·가짜 결제).
 * 결정: value class 는 Dagger 주입이 안 돼서 data class 로 둔다.
 */
data class PlayLicenseKey(val base64: String)

/**
 * 앱 안 검증: 결제 완료 상태 · 우리 상품 하나 · 수량 1 · purchaseToken 있음 · (라이선스 키가 있으면) Google Play 서명.
 * 결정: 상품 수량 여러 개 사기(multi-quantity)는 Play Console 에서 켜지 않는다 → 수량이 1 이 아니면 주지 않는다
 * (소비하지 않은 구매는 Play 가 3일 뒤 자동 환불한다).
 */
class LocalPurchaseVerifier @Inject constructor(
    private val licenseKey: PlayLicenseKey,
) : PurchaseVerifier {

    override suspend fun verify(purchase: PlayPurchase): PurchaseVerification {
        if (purchase.state != PlayPurchaseState.PURCHASED) return PurchaseVerification.Invalid("결제 완료 상태가 아니에요")
        if (purchase.purchaseToken.isBlank()) return PurchaseVerification.Invalid("purchaseToken 이 없어요")
        val productId = purchase.productIds.singleOrNull() ?: return PurchaseVerification.Invalid("상품이 하나가 아니에요")
        val product = GameConfig.PaidDiamond.product(productId) ?: return PurchaseVerification.Invalid("모르는 상품: $productId")
        if (purchase.quantity != 1) return PurchaseVerification.Invalid("수량이 1 이 아니에요: ${purchase.quantity}")
        if (licenseKey.base64.isNotBlank() &&
            !PlaySignature.verify(licenseKey.base64, purchase.originalJson, purchase.signature)
        ) {
            return PurchaseVerification.Invalid("서명이 맞지 않아요")
        }
        return PurchaseVerification.Valid(product)
    }
}

/** Google Play 구매 서명 확인(SHA1withRSA, Play Console 라이선스 키). 순수 JVM 이라 단위 테스트한다. */
object PlaySignature {
    private const val KEY_ALGORITHM = "RSA"
    private const val SIGNATURE_ALGORITHM = "SHA1withRSA"

    fun verify(base64PublicKey: String, signedData: String, signatureBase64: String): Boolean {
        if (signedData.isEmpty() || signatureBase64.isEmpty()) return false
        return try {
            val key: PublicKey = KeyFactory.getInstance(KEY_ALGORITHM)
                .generatePublic(X509EncodedKeySpec(Base64.getDecoder().decode(base64PublicKey.trim())))
            Signature.getInstance(SIGNATURE_ALGORITHM).run {
                initVerify(key)
                update(signedData.toByteArray(Charsets.UTF_8))
                verify(Base64.getDecoder().decode(signatureBase64))
            }
        } catch (e: IllegalArgumentException) {
            false
        } catch (e: java.security.GeneralSecurityException) {
            false
        }
    }
}
