package com.dinohatchery.domain.usecase

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.core.time.Clock
import com.dinohatchery.data.repository.EggRepository
import com.dinohatchery.data.repository.ItemRepository
import com.dinohatchery.data.repository.WalletRepository
import com.dinohatchery.domain.model.Currency
import com.dinohatchery.domain.model.CurrencyAmount
import com.dinohatchery.domain.model.EggSource
import com.dinohatchery.domain.model.Reward
import javax.inject.Inject
import kotlin.random.Random

/**
 * 보상 한 단위를 지급한다. 중복 환급·컬렉션·광고·탐험·미니게임 보상이 모두 이 한 곳을 지난다.
 * 다른 쓰기와 원자적으로 묶이도록 반드시 호출하는 쪽의 TransactionRunner 안에서 부른다.
 *
 * @param eggSource 알 보상일 때 기록할 획득 경로.
 */
class GrantRewardUseCase @Inject constructor(
    private val walletRepository: WalletRepository,
    private val eggRepository: EggRepository,
    private val itemRepository: ItemRepository,
    private val clock: Clock,
    private val random: Random,
) {
    suspend operator fun invoke(reward: Reward, eggSource: EggSource) {
        when (reward) {
            is Reward.Gold -> walletRepository.earn(CurrencyAmount(Currency.GOLD, reward.amount))
            is Reward.Diamond -> walletRepository.earn(CurrencyAmount(Currency.DIAMOND, reward.amount))
            is Reward.Item -> itemRepository.add(reward.type, reward.count)
            is Reward.Egg -> repeat(reward.count) {
                eggRepository.add(
                    grade = reward.grade,
                    // 결정: 보상으로 받은 알의 색 변형은 균등 랜덤.
                    colorVariant = random.nextInt(GameConfig.Egg.COLOR_VARIANT_COUNT),
                    source = eggSource,
                    acquiredAt = clock.nowMillis(),
                )
            }
        }
    }
}
