package com.dinohatchery.domain.usecase

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.core.time.Clock
import com.dinohatchery.data.repository.EggRepository
import com.dinohatchery.data.repository.TransactionRunner
import com.dinohatchery.data.repository.WalletRepository
import com.dinohatchery.domain.model.BuyEggResult
import com.dinohatchery.domain.model.Currency
import com.dinohatchery.domain.model.Egg
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.EggSource
import javax.inject.Inject
import kotlin.random.Random

/**
 * 알 상자 구매 (FN-SHOP-001). 한 트랜잭션에서 재화 차감 → 알 지급.
 *
 * - 차감은 "잔액 >= 가격" 조건부 UPDATE 한 문장이라(D-030) 동시에 여러 번 눌려도 재화가 음수가 될 수 없다.
 * - 알 지급이 실패하면(예외) 차감도 함께 되돌린다 → 재화만 빠지고 알이 없는 일이 없다.
 * - 가격은 화면이 아니라 [GameConfig.EggPrice] 에서 직접 읽는다(화면이 보낸 값을 믿지 않는다).
 *
 * @throws IllegalArgumentException 그 알을 [currency] 로 살 수 없을 때(예: 전설 알을 골드로). 화면 버그다.
 */
class BuyEggUseCase @Inject constructor(
    private val transactionRunner: TransactionRunner,
    private val walletRepository: WalletRepository,
    private val eggRepository: EggRepository,
    private val clock: Clock,
    private val random: Random,
) {
    suspend operator fun invoke(grade: EggGrade, currency: Currency): BuyEggResult {
        val price = requireNotNull(GameConfig.EggPrice.forGrade(grade).firstOrNull { it.currency == currency }) {
            "$grade 알은 $currency 로 살 수 없어요"
        }
        return transactionRunner {
            if (!walletRepository.spend(price)) {
                val shortfall = walletRepository.get()?.shortfallFor(price) ?: price.amount
                return@transactionRunner BuyEggResult.NotEnough(price = price, shortfall = shortfall)
            }
            val now = clock.nowMillis()
            // 결정: 상점 알의 색 변형도 보상 알처럼 균등 랜덤(D-055).
            val colorVariant = random.nextInt(GameConfig.Egg.COLOR_VARIANT_COUNT)
            val eggId = eggRepository.add(grade, colorVariant, EggSource.SHOP, now)
            BuyEggResult.Purchased(
                egg = Egg(eggId = eggId, grade = grade, colorVariant = colorVariant, source = EggSource.SHOP, acquiredAt = now),
                price = price,
            )
        }
    }
}
