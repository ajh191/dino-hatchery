package com.dinohatchery.core.config

import com.dinohatchery.domain.model.ChanceReward
import com.dinohatchery.domain.model.CollectionCondition
import com.dinohatchery.domain.model.CollectionRewardDef
import com.dinohatchery.domain.model.Currency
import com.dinohatchery.domain.model.CurrencyAmount
import com.dinohatchery.domain.model.Diet
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.ItemType
import com.dinohatchery.domain.model.Period
import com.dinohatchery.domain.model.Reward

/**
 * 게임 밸런스 수치의 단일 출처 (명세 5절·6절, 코딩 규칙: 매직 넘버 금지).
 *
 * - Android 의존성 없는 순수 Kotlin 이라 도메인 로직·단위 테스트에서 그대로 쓴다.
 * - 각 블록 위의 [FN-xxx] 는 명세 기능 ID 다.
 * - "결정:" 으로 시작하는 주석은 명세에 없어서 정한 기본값이며 docs/DECISIONS.md 에도 기록돼 있다.
 */
object GameConfig {

    /** [FN-MAIN-001] 매크로 방지용 탭 속도 제한 (슬라이딩 윈도우). 운석 부수기에도 동일 적용. */
    object TapLimit {
        const val MAX_TAPS_PER_WINDOW = 10
        const val WINDOW_MILLIS = 1_000L
    }

    /** [FN-MAIN-002] 등급별 필요 탭 수와 균열 단계. */
    object Egg {
        const val REQUIRED_TAPS_COMMON = 100
        const val REQUIRED_TAPS_RARE = 500
        const val REQUIRED_TAPS_LEGENDARY = 10_000

        /** 진행률이 이 값(%) 이상이면 균열 1단계. */
        const val CRACK_STAGE_1_PERCENT = 33

        /** 진행률이 이 값(%) 이상이면 균열 2단계. */
        const val CRACK_STAGE_2_PERCENT = 66

        /** 진행률 100% = 부화. */
        const val HATCH_PERCENT = 100

        /** 알 터치 1회에 줄어드는 탭 수. */
        const val TAPS_PER_TOUCH = 1

        /**
         * 결정: 등급마다 알 색·무늬 변형을 3가지 둔다(EggEntity.colorVariant = 0 until 3).
         * 화면의 EggPalettes 는 등급마다 이 수 이상의 색 조합을 가져야 한다.
         */
        const val COLOR_VARIANT_COUNT = 3

        fun requiredTaps(grade: EggGrade): Int = when (grade) {
            EggGrade.COMMON -> REQUIRED_TAPS_COMMON
            EggGrade.RARE -> REQUIRED_TAPS_RARE
            EggGrade.LEGENDARY -> REQUIRED_TAPS_LEGENDARY
        }
    }

    /** [FN-MAIN-003] 중복 공룡 획득 시 환급 보상. */
    object DuplicateRefund {
        val COMMON: Reward = Reward.Gold(50)
        val RARE: Reward = Reward.Gold(300)
        val LEGENDARY: Reward = Reward.Diamond(20)

        fun forGrade(grade: EggGrade): Reward = when (grade) {
            EggGrade.COMMON -> COMMON
            EggGrade.RARE -> RARE
            EggGrade.LEGENDARY -> LEGENDARY
        }
    }

    /** [FN-MAIN-004] 부화 가속 아이템. */
    object Accelerator {
        /** 자동 망치 지속시간. */
        const val AUTO_HAMMER_DURATION_MILLIS = 60_000L

        /** 자동 망치가 1초마다 차감하는 탭 수 (사용자 탭 제한과 별개로 합산). */
        const val AUTO_HAMMER_TAPS_PER_SECOND = 5

        /** 부화 물약: 남은 탭의 몇 %를 즉시 차감하는지. */
        const val POTION_REMAINING_PERCENT = 30

        /** 부화 물약 최소 차감량. */
        const val POTION_MIN_TAPS = 1

        /** 부화 망치(미니게임 보상): 즉시 차감 탭 수. */
        const val HATCH_HAMMER_TAPS = 200
    }

    /** [FN-DOCK-004] 도감 컬렉션 보상 (데이터로 정의). id 는 strings.xml 의 collection_{id} 와 1:1. */
    object Collections {
        const val HERBIVORE_FRIENDS_COUNT = 5
        const val CARNIVORE_HUNTERS_COUNT = 5

        val ALL: List<CollectionRewardDef> = listOf(
            CollectionRewardDef(
                id = "triassic_explorer",
                condition = CollectionCondition.AllOfPeriod(Period.TRIASSIC),
                reward = Reward.Diamond(30),
            ),
            CollectionRewardDef(
                id = "jurassic_explorer",
                condition = CollectionCondition.AllOfPeriod(Period.JURASSIC),
                reward = Reward.Diamond(50),
            ),
            CollectionRewardDef(
                id = "cretaceous_explorer",
                condition = CollectionCondition.AllOfPeriod(Period.CRETACEOUS),
                reward = Reward.Diamond(80),
            ),
            CollectionRewardDef(
                id = "herbivore_friends",
                condition = CollectionCondition.CountOfDiet(Diet.HERBIVORE, HERBIVORE_FRIENDS_COUNT),
                reward = Reward.Egg(EggGrade.RARE),
            ),
            CollectionRewardDef(
                id = "carnivore_hunters",
                condition = CollectionCondition.CountOfDiet(Diet.CARNIVORE, CARNIVORE_HUNTERS_COUNT),
                reward = Reward.Egg(EggGrade.RARE),
            ),
            CollectionRewardDef(
                id = "korean_dinosaurs",
                condition = CollectionCondition.AllKorean,
                reward = Reward.Diamond(30),
            ),
            CollectionRewardDef(
                id = "legendary_collector",
                condition = CollectionCondition.AllOfGrade(EggGrade.LEGENDARY),
                reward = Reward.Egg(EggGrade.LEGENDARY),
            ),
        )
    }

    /** [FN-GAME-001] 공룡 러닝. */
    object Runner {
        /** 이동거리 [METERS_PER_GOLD]m 마다 골드 1. */
        const val METERS_PER_GOLD = 10
        const val GOLD_PER_COIN = 5

        /** 이 거리 이상 달리면 부화 망치 보너스. */
        const val HATCH_HAMMER_BONUS_DISTANCE_METERS = 500
        val HATCH_HAMMER_BONUS: Reward = Reward.Item(ItemType.HATCH_HAMMER, 1)

        /** 아래 스와이프 슬라이딩 지속시간. */
        const val SLIDE_DURATION_MILLIS = 600L

        /** 아동 배려: 시작 후 이 시간 동안은 장애물 간격을 넉넉하게. */
        const val EASY_PHASE_MILLIS = 20_000L

        /** 충돌 몇 번이면 게임 오버인지. */
        const val MAX_COLLISIONS = 1
        // 결정: 중력·점프력·속도 증가율 등 물리 수치는 러너 엔진 구현 단계에서 플레이 테스트하며 이 블록에 추가한다.
    }

    /** [FN-GAME-002] 운석 부수기. */
    object Meteor {
        const val TIME_LIMIT_MILLIS = 15_000L
        const val DURABILITY = 120
        const val DAMAGE_PER_TAP = 1

        val SUCCESS_REWARD: Reward = Reward.Gold(200)
        val SUCCESS_BONUS: ChanceReward = ChanceReward(30, Reward.Item(ItemType.HATCH_HAMMER, 1))
        val FAILURE_REWARD: Reward = Reward.Gold(30)

        /** 마지막 이 시간 동안 타이머를 강조. */
        const val TIMER_WARNING_MILLIS = 3_000L

        /** 결정: 명세의 "남은 내구도 구간"을 알과 같은 3단계(균열 없음/1/2)로 나눈다. */
        const val CRACK_STAGE_COUNT = 3
    }

    /** [FN-GAME-003] 미니게임 플레이 캐릭터. */
    object Character {
        /** 결정: 공룡 id 는 영문 이름 소문자(dinosaurs.json, dino_{id} 리소스와 동일). */
        const val DEFAULT_SPECIES_ID = "velociraptor"
    }

    /** [FN-SHOP-001] 알 상자 가격. 리스트는 "이 중 하나로 결제" 선택지다. */
    object EggPrice {
        val COMMON: List<CurrencyAmount> = listOf(CurrencyAmount(Currency.GOLD, 500))
        val RARE: List<CurrencyAmount> = listOf(
            CurrencyAmount(Currency.GOLD, 3_000),
            CurrencyAmount(Currency.DIAMOND, 30),
        )
        val LEGENDARY: List<CurrencyAmount> = listOf(CurrencyAmount(Currency.DIAMOND, 200))

        fun forGrade(grade: EggGrade): List<CurrencyAmount> = when (grade) {
            EggGrade.COMMON -> COMMON
            EggGrade.RARE -> RARE
            EggGrade.LEGENDARY -> LEGENDARY
        }
    }

    /**
     * 4.1.2 가속 아이템 가격.
     * 결정: 명세에 가격이 없어 골드 전용으로 정함 (자동 망치 = 최대 300탭, 물약 = 남은 탭 30%).
     */
    object ItemPrice {
        val AUTO_HAMMER: CurrencyAmount = CurrencyAmount(Currency.GOLD, 800)
        val POTION: CurrencyAmount = CurrencyAmount(Currency.GOLD, 1_200)

        /** 부화 망치는 미니게임·광고 보상 전용이라 판매하지 않는다(null). */
        fun forType(type: ItemType): CurrencyAmount? = when (type) {
            ItemType.AUTO_HAMMER -> AUTO_HAMMER
            ItemType.POTION -> POTION
            ItemType.HATCH_HAMMER -> null
        }
    }

    /** [FN-SHOP-002] 리워드 광고. */
    object Ad {
        const val DAILY_LIMIT = 5

        /** 사용자가 고르는 보상 선택지. */
        val REWARD_CHOICES: List<Reward> = listOf(
            Reward.Egg(EggGrade.COMMON, 1),
            Reward.Diamond(10),
            Reward.Item(ItemType.HATCH_HAMMER, 1),
        )

        /** FakeAdProvider 의 가짜 로딩 시간. */
        const val FAKE_AD_LOADING_MILLIS = 2_000L
        // 일일 횟수는 기기 로컬 시간 자정에 초기화 (Clock 의 zone 기준 dateKey "yyyy-MM-dd").
    }

    /** [FN-SHOP-003] 방치형 탐험대 파견. */
    object Expedition {
        /** 탐험지 id. strings.xml 의 expedition_{id} 와 1:1. */
        val DESTINATION_IDS: List<String> = listOf("volcano", "ancient_forest", "coastal_cliff")

        const val MIN_DINOS = 1
        const val MAX_DINOS = 3

        /** 파견 공룡 1마리 추가당 보상 증가율(%). 결정: 골드에만 적용, 알 확률·개수는 그대로. */
        const val EXTRA_DINO_BONUS_PERCENT = 20

        /** 시간별 보상표. */
        data class RewardTable(
            val durationHours: Int,
            val gold: Long,
            val guaranteed: List<Reward> = emptyList(),
            val chance: List<ChanceReward> = emptyList(),
        )

        val REWARD_TABLES: List<RewardTable> = listOf(
            RewardTable(durationHours = 1, gold = 300),
            RewardTable(
                durationHours = 4,
                gold = 1_000,
                chance = listOf(ChanceReward(30, Reward.Egg(EggGrade.COMMON))),
            ),
            RewardTable(
                durationHours = 8,
                gold = 2_000,
                guaranteed = listOf(Reward.Egg(EggGrade.COMMON)),
                chance = listOf(ChanceReward(10, Reward.Egg(EggGrade.RARE))),
            ),
        )

        val DURATION_HOURS: List<Int> = REWARD_TABLES.map { it.durationHours }
    }

    /** [FN-SYS-001] 저장. 탭은 메모리에서 세고 디바운스 후 DB 반영. */
    object Save {
        const val TAP_DEBOUNCE_MILLIS = 300L
    }

    /** [FN-SYS-002] 설정 기본값. */
    object SettingsDefault {
        const val BGM_ENABLED = true
        const val SFX_ENABLED = true
        const val VIBRATION_ENABLED = true
        const val NOTIFICATION_ENABLED = true

        /** 결정: 명세에 음량 기본값이 없어 0.7(70%)로 정함. 범위 0.0~1.0. */
        const val BGM_VOLUME = 0.7f
        const val SFX_VOLUME = 0.7f
    }

    /** 명세 6절: 신규 유저 초기 상태. */
    object NewUser {
        const val GOLD = 1_000L
        const val DIAMOND = 50L
        const val STARTER_SPECIES_ID = Character.DEFAULT_SPECIES_ID

        /** 튜토리얼용으로 부화대에 올려 둔 알. */
        val INCUBATOR_EGG: EggGrade = EggGrade.COMMON
        val INVENTORY_EGGS: List<EggGrade> = listOf(EggGrade.COMMON)
        val ITEMS: Map<ItemType, Int> = mapOf(ItemType.POTION to 1)

        /** 결정: 시작 알은 무작위 없이 기본 무늬(0)로 준다 → 시드 결과가 항상 같아 테스트하기 쉽다. */
        const val EGG_COLOR_VARIANT = 0
    }
}
