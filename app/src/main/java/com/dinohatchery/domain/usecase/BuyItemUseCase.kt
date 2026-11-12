package com.dinohatchery.domain.usecase

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.data.repository.ItemRepository
import com.dinohatchery.data.repository.TransactionRunner
import com.dinohatchery.data.repository.WalletRepository
import com.dinohatchery.domain.model.BuyItemResult
import com.dinohatchery.domain.model.ItemType
import javax.inject.Inject

/**
 * 가속 아이템 구매 (4.1.2). 한 트랜잭션에서 재화 조건부 차감 → 아이템 지급.
 * 알 구매(BuyEggUseCase)와 같은 규칙: 가격은 [GameConfig.ItemPrice] 에서 읽고, 지급이 실패하면 차감도 되돌린다.
 *
 * @throws IllegalArgumentException 팔지 않는 아이템(부화 망치)일 때. 화면 버그다.
 */
class BuyItemUseCase @Inject constructor(
    private val transactionRunner: TransactionRunner,
    private val walletRepository: WalletRepository,
    private val itemRepository: ItemRepository,
) {
    suspend operator fun invoke(type: ItemType): BuyItemResult {
        val price = requireNotNull(GameConfig.ItemPrice.forType(type)) { "$type 은 상점에서 팔지 않아요" }
        return transactionRunner {
            if (!walletRepository.spend(price)) {
                val shortfall = walletRepository.get()?.shortfallFor(price) ?: price.amount
                return@transactionRunner BuyItemResult.NotEnough(price = price, shortfall = shortfall)
            }
            itemRepository.add(type, GameConfig.ItemPrice.PURCHASE_COUNT)
            BuyItemResult.Purchased(type = type, price = price)
        }
    }
}
