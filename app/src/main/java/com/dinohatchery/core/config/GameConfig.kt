package com.dinohatchery.core.config

import com.dinohatchery.domain.model.ChanceReward
import com.dinohatchery.domain.model.CollectionCondition
import com.dinohatchery.domain.model.CollectionRewardDef
import com.dinohatchery.domain.model.Currency
import com.dinohatchery.domain.model.CurrencyAmount
import com.dinohatchery.domain.model.Diet
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.ItemType
import com.dinohatchery.domain.model.MissionType
import com.dinohatchery.domain.model.Period
import com.dinohatchery.domain.model.Reward
import com.dinohatchery.domain.model.RunMilestone

/**
 * 게임 밸런스 수치의 단일 출처 (명세 5절·6절, 코딩 규칙: 매직 넘버 금지).
 *
 * - Android 의존성 없는 순수 Kotlin 이라 도메인 로직·단위 테스트에서 그대로 쓴다.
 * - 각 블록 위의 [FN-xxx] 는 명세 기능 ID 다.
 * - "결정:" 으로 시작하는 주석은 명세에 없어서 정한 기본값이며 docs/DECISIONS.md 에도 기록돼 있다.
 */
object GameConfig {

    /** [FN-MAIN-001] 매크로 방지용 탭 속도 제한 (슬라이딩 윈도우). 운석 부수기에도 동일 적용. 결정: 명세의 1초 20회 대신 20회(D-284). */
    object TapLimit {
        const val MAX_TAPS_PER_WINDOW = 20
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
        const val AUTO_HAMMER_DURATION_SECONDS = 60
        const val AUTO_HAMMER_DURATION_MILLIS = AUTO_HAMMER_DURATION_SECONDS * 1_000L

        /** 자동 망치가 1초마다 차감하는 탭 수 (사용자 탭 제한과 별개로 합산). */
        const val AUTO_HAMMER_TAPS_PER_SECOND = 5

        /** 자동 망치 하나가 깎을 수 있는 최대 탭 (60초 × 5 = 300). */
        const val AUTO_HAMMER_MAX_TAPS = AUTO_HAMMER_DURATION_SECONDS * AUTO_HAMMER_TAPS_PER_SECOND

        /**
         * 결정: 화면이 켜져 있을 때 자동 망치가 한 번 치는 박자(200ms = 1초에 5번).
         * 차감 수는 시작 시각부터 흐른 시간으로 계산하므로(AutoHammerEngine) 이 간격은 연출용이다.
         */
        const val AUTO_HAMMER_TICK_MILLIS = 1_000L / AUTO_HAMMER_TAPS_PER_SECOND

        /** 아이템을 한 번 쓸 때 줄어드는 수량. */
        const val ITEMS_PER_USE = 1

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
        val HATCH_HAMMER_BONUS: Reward.Item = Reward.Item(ItemType.HATCH_HAMMER, 1)

        /** 아동 배려: 시작 후 이 시간 동안은 장애물 간격을 넉넉하게. */
        const val EASY_PHASE_MILLIS = 20_000L

        /** 충돌 몇 번이면 게임 오버인지. */
        const val MAX_COLLISIONS = 1

        /**
         * 결정(D-022): 물리·속도·장애물 수치. 단위는 미터(m)·초(s), 땅 높이 = 0, 위쪽이 +.
         * 점프 최고 높이 = 점프 속도² / (2 × 중력) ≈ 1.6m, 체공 시간 = 2 × 점프 속도 / 중력 ≈ 0.7초.
         */
        object Physics {
            /** 고정 타임스텝. 화면 주사율(60/90/120Hz)과 상관없이 물리 결과가 같다. */
            const val STEP_SECONDS = 1.0 / 120

            /** 한 프레임이 이보다 길면(앱 멈춤 등) 잘라서 계산한다 → 장애물을 순간이동으로 지나치지 않는다. */
            const val MAX_FRAME_SECONDS = 0.1

            const val GRAVITY = 26.0
            const val JUMP_VELOCITY = 9.1

            /** 공중에서 아래로 쓸면 이 속도로 빠르게 내려와 착지하자마자 슬라이딩한다. */
            const val FAST_FALL_VELOCITY = 12.0

            /** 착지 직전에 누른 점프를 이 시간 동안 기억했다가 착지하자마자 뛴다(아이가 조금 일찍 눌러도 됨). */
            const val JUMP_BUFFER_SECONDS = 0.12
        }

        /** 달리기 속도(m/s): 시작 속도에서 1초마다 조금씩 빨라지다가 최고 속도에서 멈춘다. */
        object Speed {
            const val START = 6.0
            const val GAIN_PER_SECOND = 0.08
            const val MAX = 12.0
        }

        /**
         * 장애물·코인 배치. 간격은 "앞 장애물이 공룡에 닿는 시각 → 다음 장애물이 닿는 시각" 의 차이(초)다.
         * 체공 시간(0.7초)보다 넉넉해야 착지 후 다음 장애물을 준비할 수 있다.
         */
        object Spawn {
            /** 첫 장애물이 공룡에 닿는 시각. */
            const val FIRST_OBSTACLE_SECONDS = 3.0

            /** 초반([EASY_PHASE_MILLIS]) 간격: 넉넉하게. */
            const val EASY_GAP_MIN_SECONDS = 2.4
            const val EASY_GAP_MAX_SECONDS = 3.4

            const val NORMAL_GAP_MIN_SECONDS = 1.3
            const val NORMAL_GAP_MAX_SECONDS = 2.2

            /** 장애물 종류별 나올 비중. */
            const val METEOR_WEIGHT = 35
            const val TREE_WEIGHT = 35
            const val PTEROSAUR_WEIGHT = 30

            /**
             * 결정(D-231 밸런스): 초반([EASY_PHASE_MILLIS]) 장애물 뒤에는 늘 코인 줄을 길게 놓는다 → 금방 끝난 판도 코인을 꽤 모은다.
             * 오래 버티는 능력(보호막·부활·땅굴)과 그렇지 않은 공룡의 골드 차이를 줄이고, 아이가 짧게 놀아도 선물이 넉넉하다.
             */
            const val EASY_COIN_ROW_CHANCE_PERCENT = 100
            const val EASY_COIN_ROW_MIN = 5
            const val EASY_COIN_ROW_MAX = 6

            /** 장애물 뒤 땅 위에 코인 줄을 놓을 확률(%)과 개수(초반이 지난 뒤). */
            const val COIN_ROW_CHANCE_PERCENT = 50
            const val COIN_ROW_MIN = 3
            const val COIN_ROW_MAX = 5

            /** 쓰러진 나무 위에 점프하면 먹는 코인 아치를 놓을 확률(%). */
            const val COIN_ARC_CHANCE_PERCENT = 60
        }

        /**
         * 크기·위치(m). 장애물은 그림 크기이고 충돌은 [HITBOX_INSET_PERCENT] 만큼 작은 히트박스로 판정한다.
         * 공룡은 도트 스프라이트 프레임의 불투명 픽셀 영역이 그림 크기다(RunnerCharacter, 명세 11-2).
         */
        object Size {
            /**
             * 화면 가로에 보이는 땅의 최소 길이. 결정(D-209): 공룡 도트를 정수 배율로만 그리려고 화면 배율을
             * [SPRITE_PIXELS_PER_METER] 의 정수 배로 맞춘다 → 폭 540·1080·1350px 은 딱 10m, 그 사이 폭은 10m 보다 조금 더 보인다.
             */
            const val VIEW_WIDTH = 10.0

            /** 장애물은 화면 오른쪽 밖 이만큼에서 나타나고, 왼쪽 밖 이만큼 지나가면 지운다. */
            const val OFFSCREEN_MARGIN = 1.0

            /** 화면 왼쪽 끝에서 공룡 스프라이트 칸(64×64) 왼쪽 끝까지. */
            const val PLAYER_X = 1.5

            /**
             * 결정(D-208 → D-219): 공룡 도트 27픽셀 = 1m (64픽셀 칸 ≈ 2.4m). 모든 공룡이 같은 배율이라 큰 공룡은 크게, 작은 공룡은 작게 보인다.
             * 화면 10m = 도트 270픽셀 → 폭 1080px 화면은 도트 1픽셀을 4×4 화면 픽셀로 그린다(예전 36픽셀 = 1m 일 때 3×3).
             */
            const val SPRITE_PIXELS_PER_METER = 27

            /** 스프라이트 바닥줄(y=59 픽셀 줄)의 아래 경계 = 발이 땅에 닿는 선(픽셀). */
            const val SPRITE_FOOT_LINE = 60

            /** 굴러오는 운석: 땅 위, 땅보다 이만큼(m/s) 더 빨리 다가온다. 점프로 피한다. */
            const val METEOR_DIAMETER = 0.8
            const val METEOR_ROLL_SPEED = 1.5

            /**
             * 쓰러진 나무: 땅 위에 가만히 있다. 점프로 피한다.
             * 결정(D-219): 공룡을 키우면서 1.4 × 0.7m → 1.0 × 0.6m 로 줄였다 → 가장 긴 공룡도 점프 타이밍 여유 0.2초 이상.
             */
            const val TREE_WIDTH = 1.0
            const val TREE_HEIGHT = 0.6

            /**
             * 날아오는 익룡: 슬라이딩으로만 피한다. 결정(D-210): 나는 높이는 공룡마다 다르다 — 숙인 히트박스 위와
             * 서 있는 히트박스 위의 한가운데에 익룡 히트박스 아래가 온다(RunnerCharacter.pterosaurAltitude).
             * → 30종 모두 "서 있으면 부딪히고 숙이면 지나간다" 가 같은 여유로 성립한다.
             */
            const val PTEROSAUR_WIDTH = 1.1
            const val PTEROSAUR_HEIGHT = 0.55
            const val PTEROSAUR_FLY_SPEED = 1.0

            /**
             * 결정(D-220): 익룡은 공룡이 뛰면 따라 오르내린다(위의 높이 + 공룡 발 높이를 향해 이 속도(m/s)까지).
             * 점프 속도([Physics.JUMP_VELOCITY])보다 빨라서 보통 점프로는 절대 넘을 수 없다 → 30종 모두 점프하면 부딪힌다.
             * 공중에서 아래로 쓸면(빠른 낙하 → 슬라이딩) 이보다 빨리 내려와 익룡이 늦게 따라오지만, 그건 슬라이딩으로 피한 것이다.
             */
            const val PTEROSAUR_FOLLOW_SPEED = 12.0

            const val COIN_DIAMETER = 0.45
            const val COIN_SPACING = 0.9
            const val COIN_ROW_Y = 0.45
            const val COIN_ARC_LOW_Y = 1.35
            const val COIN_ARC_HIGH_Y = 1.85

            /** 코인 줄은 장애물 뒤 이만큼 떨어져서 시작한다(착지할 자리). */
            const val COIN_ROW_OFFSET = 1.8

            /** 코인 줄 끝과 다음 장애물 사이에 남길 거리 → 코인을 먹으려다 부딪히지 않는다. */
            const val COIN_ROW_CLEARANCE = 2.0

            /** 결정: 코인은 반대로 그림보다 넓게 먹는다(공룡 그림 둘레로 이만큼 더). */
            const val COIN_PICKUP_MARGIN = 0.15

            /** 결정(D-221): 특별 아이템(나뭇잎·알, BONUS_ITEM 능력)은 땅 코인 줄 높이 근처에 놓여 달리기만 해도 먹는다. */
            const val BONUS_ITEM_SIZE = 0.6
            const val BONUS_ITEM_Y = 0.55

            /**
             * 결정(D-222): 능력으로 부순·쳐 낸 장애물은 앞쪽 위로 날아가며 빙글빙글 돌다 화면 위로 사라진다(부딪히지 않음).
             * 앞으로 = 지금 달리는 속도 + 이만큼(m/s) → 화면에서 오른쪽 위로 날아간다.
             */
            const val KNOCK_FORWARD_SPEED = 3.0
            const val KNOCK_UP_SPEED = 7.0
            const val KNOCK_REMOVE_HEIGHT = 8.0
        }

        /** 결정(D-222): 능력 연출(포효 고리, 흙 튀김, 물방울, 보호막 깨짐, 부서짐 별)을 보여 주는 시간(초). */
        const val EFFECT_SECONDS = 0.7

        /** [FN-GAME-001] 아동 배려: 장애물 히트박스는 그림보다 사방으로 이만큼(%) 작다 → 살짝 스쳐도 괜찮다. */
        const val HITBOX_INSET_PERCENT = 15

        /** 명세 11-2: 공룡 히트박스 = 프레임 불투명 픽셀 영역의 가운데 이만큼(%) (가로·세로 각각, 양쪽을 반씩 깎는다). */
        const val PLAYER_HITBOX_PERCENT = 80

        /**
         * 달리기 RUN_A ↔ RUN_B 간격(초): 시작 속도에서 명세 11-2 의 0.12초.
         * 결정(D-211): 빨라질수록 발도 빨라지게 √(시작 속도 / 지금 속도) 배로 줄인다(최고 속도에서 약 0.085초).
         */
        const val RUN_FRAME_SECONDS = 0.12

        /** 부딪힌 뒤 결과 팝업이 뜨기까지 잠깐 멈춰서 무엇에 부딪혔는지 보여 준다. */
        const val CRASH_PAUSE_MILLIS = 800L

        /** 일시정지에서 [계속하기] 를 누르면 3, 2, 1 을 센 뒤 다시 달린다. */
        const val RESUME_COUNTDOWN = 3
        const val RESUME_COUNTDOWN_STEP_MILLIS = 600L

        /** 첫 장애물 손가락 안내(R-6, D-322). */
        object Hint {
            /**
             * 결정(D-322): 장애물이 공룡에 닿기 이 시간 전부터 손가락을 보여 준다.
             * 점프로 넘으려면 닿기 0~0.3초 전에 눌러야 한다(ObstacleHintRulesTest 로 잰 값). 아이가 손가락을 보고 누르기까지
             * 0.5~0.8초 걸린다고 보면 그 구간에 들어간다. 더 이르면 보자마자 눌러 장애물 앞에 착지해 부딪힌다.
             */
            const val LEAD_SECONDS = 0.8
        }
    }

    /**
     * 명세 12절: 공룡별 미니게임 특수 능력의 기본 수치. 공룡별 배정은 assets/abilities.json 에 있고,
     * json 의 params 에 값이 없으면 여기 기본값을 쓴다. 코드는 공룡 이름이 아니라 능력 종류 + 수치로만 동작한다.
     */
    object Ability {

        /** 12-3 러닝 능력 (RunnerAbilityType). 시간 단위는 초. */
        object Runner {
            // ─── 패시브 ───

            /** COIN_BONUS: 코인 가치 +N%. */
            const val COIN_BONUS_PERCENT = 20

            /** HIGH_JUMP: 점프 높이 +N%. */
            const val HIGH_JUMP_PERCENT = 25

            /** DOUBLE_JUMP: 공중에서 더 뛸 수 있는 횟수(착지하면 다시 채워진다). */
            const val DOUBLE_JUMP_AIR_JUMPS = 1

            /** GLIDE: 점프 중 누르고 있으면 천천히 내려오는 최대 시간(한 번 뛸 때마다). */
            const val GLIDE_MAX_SECONDS = 1.5

            /** 결정(D-221): 활공 중 내려오는 최대 속도(m/s). 보통 낙하는 착지 직전 약 9m/s. */
            const val GLIDE_FALL_SPEED = 1.2

            /** SMALL_BODY: 충돌 범위를 추가로 N% 줄인다(가로·세로 각각, 가운데 기준). */
            const val SMALL_BODY_PERCENT = 25

            /** START_SHIELD: 시작할 때 보호막 개수(보호막 1개 = 충돌 1번 막고 사라짐). */
            const val START_SHIELD_COUNT = 1

            /** 결정(D-221 → D-231 밸런스): 보호막을 가질 수 있는 최대 개수(나뭇잎으로 늘어날 때도). 3 → 2. */
            const val MAX_SHIELDS = 2

            /** REVIVE: 게임 오버가 될 충돌을 무시하는 횟수. */
            const val REVIVE_COUNT = 1

            /** REVIVE: 되살아난 뒤 무적 시간. */
            const val REVIVE_INVINCIBLE_SECONDS = 1.0

            /** REACH: 공중 코인을 먹는 범위 N배(공룡 그림 높이의 N배까지 위로 닿는다). */
            const val REACH_MULTIPLIER = 2.0

            /** IGNORE_OBSTACLE: 부딪혀 부순 장애물 하나당 코인. */
            const val IGNORE_OBSTACLE_COINS = 2

            /** STOMP: 위에서 밟아 부순 장애물 하나당 코인. */
            const val STOMP_COINS = 5

            /** 결정(D-221): 밟은 뒤 튕겨 오르는 속도(m/s, 보통 점프 9.1 보다 낮다). */
            const val STOMP_BOUNCE_VELOCITY = 7.0

            /** 결정(D-221): "위에서 밟았다" 로 보는 여유(m). 공룡 히트박스 아래가 장애물 히트박스 위보다 이만큼 아래까지 봐준다. */
            const val STOMP_TOLERANCE = 0.3

            /** SAND_SHIELD: 이만큼 넘게 계속 슬라이딩하면 모래 보호막 1개가 생긴다. */
            const val SAND_SHIELD_SLIDE_SECONDS = 2.0

            /** SAND_SHIELD: 모래 보호막을 가질 수 있는 최대 개수. */
            const val SAND_SHIELD_MAX = 1

            /** SAND_SHIELD: 결정(D-281) 모래 보호막이 깨진 뒤 다시 생길 수 있기까지의 시간. */
            const val SAND_SHIELD_RECHARGE_SECONDS = 15.0

            /** SLIDE_COIN: 슬라이딩하는 동안 코인 가치 배율(다른 배율과는 더한다: +20% 와 2배 → 2.2배). */
            const val SLIDE_COIN_COIN_MULTIPLIER = 2.0

            /** SLIDE_COIN: 슬라이딩하는 동안 코인 줍는 범위 배율(줍는 상자를 가운데 기준으로 가로·세로 늘린다). */
            const val SLIDE_COIN_PICKUP_MULTIPLIER = 1.5

            /** DISTANCE_BONUS: 거리 보상 배율. */
            const val DISTANCE_BONUS_MULTIPLIER = 1.5

            /** BONUS_ITEM 나뭇잎: 보호막 +N. */
            const val BONUS_LEAF_SHIELDS = 1

            /** BONUS_ITEM 알: 골드 +N (코인이 아니라 정산 때 바로 골드). */
            const val BONUS_EGG_GOLD = 20L

            /**
             * 결정(D-221 → D-231 밸런스): 장애물이 하나 나올 때마다 특별 아이템이 함께 나올 확률(%).
             * 그 장애물 뒤 코인 줄 대신 놓인다. 20 → 10 (나뭇잎 보호막이 계속 쌓여 플라테오사우루스가 너무 오래 달렸다).
             */
            const val BONUS_ITEM_CHANCE_PERCENT = 10

            /** WARNING: 다음 장애물이 화면에 나오기 이만큼 전에 화면 오른쪽에 느낌표. */
            const val WARNING_LEAD_SECONDS = 1.0

            // ─── 액티브 (버튼, 쿨타임은 누른 순간부터 센다) ───

            /** SMASH_FRONT: 바로 앞(화면 안) 장애물 1개를 쳐서 날린다. */
            const val SMASH_FRONT_COOLDOWN_SECONDS = 8.0

            /** CHARGE: 무적 돌진. 공룡마다 json 에서 시간·쿨타임을 정한다(명세 12~20초). */
            const val CHARGE_DURATION_SECONDS = 3.0
            const val CHARGE_COOLDOWN_SECONDS = 15.0

            /** CHARGE: 돌진하며 부순 장애물 하나당 코인. */
            const val CHARGE_COINS = 3

            /** CHARGE: 돌진 중 코인 배율(기본 1 = 그대로). 다른 배율과 더해서 계산한다. */
            const val CHARGE_COIN_MULTIPLIER = 1.0

            /** MAGNET: 코인을 끌어당기는 시간·쿨타임. */
            const val MAGNET_DURATION_SECONDS = 5.0
            const val MAGNET_COOLDOWN_SECONDS = 15.0

            /** 결정(D-221): 자석이 끌어당기는 범위(공룡 중심에서 m)와 코인이 날아오는 속도(m/s). */
            const val MAGNET_RADIUS = 5.0
            const val MAGNET_PULL_SPEED = 14.0

            /** SLOW_TIME: N초 동안 게임 전체를 N% 속도의 슬로 모션으로(공룡 점프도 함께 느려진다, D-231). 시간은 실제 초. */
            const val SLOW_TIME_DURATION_SECONDS = 5.0
            const val SLOW_TIME_SPEED_PERCENT = 50
            const val SLOW_TIME_COOLDOWN_SECONDS = 20.0

            /** DIG: 땅속으로 숨어 모든 장애물 통과, 끝날 때 보물 코인. */
            const val DIG_DURATION_SECONDS = 3.0
            const val DIG_COOLDOWN_SECONDS = 15.0
            /** 결정(D-231 밸런스): 명세 기본 10 → 5. 3초 무적 + 보물이 15초마다라 코리아노사우루스가 코인을 너무 많이 모았다. */
            const val DIG_TREASURE_COINS = 5

            /** CLEAR_SCREEN: 화면 안의 장애물이 날아가고 코인으로 바뀐다(장애물 하나 = 코인 하나). */
            const val CLEAR_SCREEN_COOLDOWN_SECONDS = 25.0

            /** TIMED_SHIELD: N초 동안 보호막(부딪힌 장애물은 날아간다, 개수는 줄지 않는다). */
            const val TIMED_SHIELD_DURATION_SECONDS = 5.0
            const val TIMED_SHIELD_COOLDOWN_SECONDS = 20.0
        }

        /**
         * 결정(D-230): 밸런스 점검용 러닝 시뮬레이터(RunnerBalanceSimulator)의 자동 플레이어 설정. 게임 규칙이 아니라
         * "아이가 어떻게 노는지" 의 가정이다. 모든 공룡이 같은 시드 → 같은 장애물 순서, 같은 실수 순간으로 달린다.
         * 실수: 장애물마다 한 번 "늦을까?" 를 뽑는다. 늦을 확률은 달리기 속도에 따라 시작 속도에서 [MISTAKE_START_PERCENT]%,
         * 최고 속도에서 [MISTAKE_MAX_PERCENT]% (그 사이는 직선) — 장애물이 빨리 다가올수록 아이가 자주 늦는다.
         * 실수하면 반반으로 일찍([MISTAKE_EARLY_MAX_SECONDS] 초까지) 또는 늦게([MISTAKE_DELAY_MIN_SECONDS]~[MISTAKE_DELAY_MAX_SECONDS] 초)
         * 누른다(실제 시간). 일찍 뛰면 장애물 위로 떨어지고, 늦게 뛰면 앞에서 부딪힌다 → 높은 점프·2단 점프·밟기·작은 몸 같은
         * 능력이 살려 주기도 한다. 실수한 장애물 위로 떨어지는 중이면 한 번 더 누른다(2단 점프 공룡만 다시 뛴다).
         * 익룡은 일찍 숙이면 그냥 지나가므로 늦는 실수만 센다.
         * 슬로 모션(SLOW_TIME)이면 같은 실제 지연이 게임 안에서는 짧다(아이가 반응할 시간이 늘어난다).
         * 액티브 능력은 준비되면 바로 쓴다(아이가 버튼이 반짝이면 누른다).
         */
        object Simulation {
            const val RUNS_PER_SPECIES = 16
            const val SEED = 20_261_121
            const val MAX_SECONDS = 180.0
            const val MISTAKE_START_PERCENT = 4.0
            const val MISTAKE_MAX_PERCENT = 40.0
            const val MISTAKE_DELAY_MIN_SECONDS = 0.05
            const val MISTAKE_DELAY_MAX_SECONDS = 0.45
            const val MISTAKE_EARLY_MAX_SECONDS = 0.4

            /** 공룡 사이 평균 골드 차이 목표: 가장 높은 공룡 ÷ 가장 낮은 공룡 ≤ 이 값. */
            const val MAX_GOLD_RATIO = 2.0
        }

        /** 12-4 운석 부수기 보너스 (MeteorBonusType). [LEGENDARY_] 는 전설 5종의 강화 수치. */
        object Meteor {
            /**
             * WEAK_SPOT 약점 찌르기: 플레이 시간 0초부터 [WEAK_SPOT_INTERVAL_MILLIS] 마다 약점이 나타나
             * [WEAK_SPOT_STAY_MILLIS] 동안 머문다. 누르면 피해 [WEAK_SPOT_DAMAGE](보통 탭 대신), 한 번 누르면 사라진다.
             * 위치·크기는 운석 칸(정사각형) 한 변에 대한 비율. 결정(D-285): 반지름 0.11 → 지름 0.22 —
             * 운석 칸은 화면 폭의 90% 라 가장 좁은 폰(320dp)에서도 지름 63dp(명세 56dp 이상).
             * 가운데는 운석 가운데에서 [WEAK_SPOT_MAX_CENTER_DISTANCE] 안(운석 반지름 0.38 − 약점 반지름 − 여유)이라 늘 돌 위에 있다.
             * 아이 손가락을 배려해 그린 원보다 [WEAK_SPOT_HIT_SLOP_PERCENT]% 넓게 맞은 것으로 친다.
             */
            const val WEAK_SPOT_INTERVAL_MILLIS = 3_000L
            const val WEAK_SPOT_STAY_MILLIS = 1_200L
            const val WEAK_SPOT_DAMAGE = 5
            const val LEGENDARY_WEAK_SPOT_DAMAGE = 8
            const val WEAK_SPOT_RADIUS = 0.11f
            const val WEAK_SPOT_MAX_CENTER_DISTANCE = 0.24f
            const val WEAK_SPOT_HIT_SLOP_PERCENT = 125
            const val WEAK_SPOT_SEED = 20_261_128L

            /**
             * COMBO 연속 박치기: 직전 탭과 [COMBO_WINDOW_MILLIS] 안에 이어 누르면 콤보 +1, 아니면 1부터.
             * [COMBO_STAGE_1_TAPS] 번째 탭부터 피해 [COMBO_STAGE_1_PERCENT]%, [COMBO_STAGE_2_TAPS] 번째부터 [COMBO_STAGE_2_PERCENT]%.
             * 콤보 숫자는 [COMBO_DISPLAY_MIN] 부터 화면에 보인다.
             */
            const val COMBO_WINDOW_MILLIS = 400L
            const val COMBO_STAGE_1_TAPS = 10
            const val COMBO_STAGE_2_TAPS = 20
            const val COMBO_STAGE_1_PERCENT = 150
            const val COMBO_STAGE_2_PERCENT = 200
            const val LEGENDARY_COMBO_STAGE_2_PERCENT = 250
            const val COMBO_DISPLAY_MIN = 2

            /** FINISHER 마무리 한 방: 남은 단단함이 [FINISHER_THRESHOLD_PERCENT]% 이하면 탭 피해 배율(%). */
            const val FINISHER_THRESHOLD_PERCENT = 30
            const val FINISHER_DAMAGE_PERCENT = 200
            const val LEGENDARY_FINISHER_DAMAGE_PERCENT = 300

            /** BITE: 탭 1번 피해 배율(%). 소수점은 누적했다가 정수가 될 때 적용. */
            const val BITE_DAMAGE_PERCENT = 150
            const val LEGENDARY_BITE_DAMAGE_PERCENT = 200

            /** TIME: 제한 시간 추가. */
            const val TIME_EXTRA_MILLIS = 3_000L
            const val LEGENDARY_TIME_EXTRA_MILLIS = 5_000L

            /** REWARD: 성공 보상 골드 추가(%). 실패 보상은 그대로. */
            const val REWARD_GOLD_BONUS_PERCENT = 50
            const val LEGENDARY_REWARD_GOLD_BONUS_PERCENT = 100

            /** HELPER: 이 간격마다 자동으로 1번 두드려 준다(20회/초 제한과 별개). */
            const val HELPER_TAP_INTERVAL_MILLIS = 1_000L

            /** 결정(D-221): 명세에 전설 HELPER 수치가 없어(지금 전설 중 HELPER 는 없다) 두 배 빠르게 정해 둔다. */
            const val LEGENDARY_HELPER_TAP_INTERVAL_MILLIS = 500L
        }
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

        /**
         * 결정(D-020): 명세의 "남은 내구도 구간"을 알과 같은 3단계(균열 없음/1/2)로 나눈다.
         * 부순 양이 33% 이상이면 균열 1, 66% 이상이면 균열 2 (120 기준 40번째·80번째 탭).
         */
        const val CRACK_STAGE_COUNT = 3
        const val CRACK_STAGE_1_PERCENT = Egg.CRACK_STAGE_1_PERCENT
        const val CRACK_STAGE_2_PERCENT = Egg.CRACK_STAGE_2_PERCENT

        /**
         * 결정: 한 번에 계산하는 시간 상한. 화면이 잠깐 멈췄다(버벅임) 돌아와도 그 시간만큼 타이머가 한꺼번에 줄지 않는다
         * (러너 D-081 과 같은 이유: 아이가 못 누른 시간은 세지 않는다).
         */
        const val MAX_STEP_MILLIS = 100L

        /** 결정: 부쉈거나 시간이 끝난 뒤 결과 팝업까지 연출을 보여 주는 시간(러너 CRASH_PAUSE_MILLIS 와 같은 역할). */
        const val FINISH_PAUSE_MILLIS = 900L
    }

    /** [FN-GAME-003] 미니게임 플레이 캐릭터. */
    object Character {
        /** 결정: 공룡 id 는 영문 이름 소문자(dinosaurs.json, dino_{id} 리소스와 동일). */
        const val DEFAULT_SPECIES_ID = "velociraptor"
    }

    /** [FN-SYS-006] 프로필 공룡. */
    object Profile {
        /** 처음 프로필이자, 저장된 공룡을 보유하지 않게 됐을 때 돌아가는 공룡(기본 캐릭터와 같다). */
        const val DEFAULT_SPECIES_ID = Character.DEFAULT_SPECIES_ID
    }

    /** Google 로그인 사용자의 닉네임 (D-315). */
    object Nickname {
        const val MIN_LENGTH = 2

        /** 보통 폭의 화면(411dp) 상단 바에서 한글이 줄어들지 않고 다 보이는 길이. */
        const val MAX_LENGTH = 8

        /** 전화번호를 쓰지 않게 숫자는 이만큼만. */
        const val MAX_DIGITS = 4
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

        /** 16-2 간식 3종(나뭇잎·고기·열매) 가격. 각 100골드. */
        val SNACK: CurrencyAmount = CurrencyAmount(Currency.GOLD, 100)

        /** 한 번 살 때 받는 수량. */
        const val PURCHASE_COUNT = 1

        /** 상점에서 파는 가속 아이템 (4.1.2). 선언 순서 = 상점 표시 순서. 간식은 [SNACKS_FOR_SALE] 로 따로 보여 준다. */
        val FOR_SALE: List<ItemType> = ItemType.BOOSTS.filter { forType(it) != null }

        /** 상점에서 파는 간식 (16-5). */
        val SNACKS_FOR_SALE: List<ItemType> = ItemType.SNACKS.filter { forType(it) != null }

        /** 부화 망치는 미니게임 보상 전용이라 판매하지 않는다(null). */
        fun forType(type: ItemType): CurrencyAmount? = when (type) {
            ItemType.AUTO_HAMMER -> AUTO_HAMMER
            ItemType.POTION -> POTION
            ItemType.HATCH_HAMMER -> null
            ItemType.SNACK_LEAF, ItemType.SNACK_MEAT, ItemType.SNACK_FRUIT -> SNACK
        }
    }

    /**
     * 명세 16절 공룡 호감도. 보유한 공룡마다 하트 1~5단계. 호감도는 절대 떨어지지 않는다.
     */
    object Affection {
        /** 처음 부화했을 때 하트 단계. */
        const val START_LEVEL = 1
        const val MAX_LEVEL = 5

        /**
         * 단계 기준(누적 점수). 번호 = 하트 단계 − 1 → 하트 1 = 0점, 하트 2 = 10점, 하트 3 = 25점, 하트 4 = 45점, 하트 5 = 70점.
         * 하트 5 이후에는 점수가 더 쌓이지 않는다([MAX_POINTS]).
         */
        val LEVEL_POINTS: List<Int> = listOf(0, 10, 25, 45, 70)
        val MAX_POINTS: Int = LEVEL_POINTS.last()

        /** 단계가 하나 오를 때마다 주는 다이아(하트 2·3·4·5 모두 같음). 공룡 1마리당 최대 20, 30종이면 600. */
        const val DIAMONDS_PER_LEVEL = 5L

        /** 상식 공개 단계(16-4). 번호 = facts 의 번호 → 상식 1 은 하트 1, 상식 2 는 하트 3, 상식 3 은 하트 5 에 열린다. */
        val FACT_UNLOCK_LEVELS: List<Int> = listOf(1, 3, 5)

        /** 쓰다듬기 1번 = +1. 모든 공룡을 합쳐 하루(기기 로컬 자정 기준) 3번까지. */
        const val PET_POINTS = 1
        const val PETS_PER_DAY = 3

        /** 식성에 맞는 간식 +3. 잡식 공룡은 열매 +3, 나뭇잎·고기도 +2 로 먹는다. 간식은 1개씩 쓰고 횟수 제한은 없다. */
        const val SNACK_FAVORITE_POINTS = 3
        const val SNACK_OMNIVORE_OTHER_POINTS = 2
        const val SNACKS_PER_FEED = 1

        /** 함께 놀기: 러닝 1판 +1, 운석 1판 +1, 탐험에서 돌아와 [보상 받기] 하면 함께 간 공룡마다 +2. */
        const val RUN_POINTS = 1

        /** 결정(D-302, 사용자 요청): 러닝은 이만큼(실제로 달린 거리, m) 이상 달린 판에만 호감도가 오른다. */
        const val RUN_MIN_DISTANCE_METERS = 50
        const val METEOR_POINTS = 1
        const val EXPEDITION_POINTS = 2

        /** 결정(D-295): 단계 상승 축하 팝업은 쓰다듬기·먹기 연출(하트가 떠오름)이 끝난 뒤에 띄운다. */
        const val CELEBRATION_DELAY_MILLIS = 900L
    }

    /** [FN-SHOP-003] 방치형 탐험대 파견. */
    object Expedition {
        /** 탐험지 id. strings.xml 의 expedition_{id} 와 1:1. */
        val DESTINATION_IDS: List<String> = listOf("volcano", "ancient_forest", "coastal_cliff")

        const val MIN_DINOS = 1
        const val MAX_DINOS = 3

        /**
         * 결정(D-151): 탐험을 보내도 탐험 중이 아닌 공룡이 이만큼은 집에 남아야 한다
         * → 미니게임에서 함께 뛸 친구가 늘 있다(D-144 의 "모두 탐험 중" 경우가 생기지 않는다).
         */
        const val MIN_DINOS_AT_HOME = 1

        /** 결정(D-151): 탐험지마다 한 번에 탐험대 하나만 보낸다 → 동시에 최대 3개(탐험지 수). */
        const val MAX_PARTIES_PER_DESTINATION = 1

        /** 탐험 시간 단위(1시간). 끝나는 시각 = 시작 시각 + 시간 × 이 값(기기 시간 기준). */
        const val HOUR_MILLIS = 3_600_000L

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
                chance = listOf(
                    ChanceReward(10, Reward.Egg(EggGrade.RARE)),
                    // 결정(D-268): 희귀 알과 따로 뽑는다 → 둘 다 받을 수도 있다.
                    ChanceReward(1, Reward.Egg(EggGrade.LEGENDARY)),
                ),
            ),
        )

        val DURATION_HOURS: List<Int> = REWARD_TABLES.map { it.durationHours }

        /** 탐험 준비 화면에서 처음 골라져 있는 시간. 결정: 가장 짧은 시간(아이가 금방 결과를 본다). */
        val DEFAULT_DURATION_HOURS: Int = DURATION_HOURS.first()

        fun rewardTable(durationHours: Int): RewardTable? = REWARD_TABLES.firstOrNull { it.durationHours == durationHours }
    }

    /**
     * 명세 13절: 하루 단위 콘텐츠(퀴즈·미션)의 날짜 기준. 하루 = 기기 로컬 시간대의 자정 ~ 다음 자정(Clock.zoneId).
     */
    object Daily {
        /**
         * 결정(D-232): 화면이 켜져 있는 동안 날짜가 바뀌었는지 이 간격(ms)마다 다시 본다. 자정까지 남은 시간이 더 짧으면 그때 본다.
         * 기기 시계를 손으로 바꿔도(하루 넘기기) 이 시간 안에 퀴즈·미션이 새로 바뀐다(자정 대기는 기기가 켜진 시간 기준이라 따로 본다).
         */
        const val DATE_CHECK_INTERVAL_MILLIS = 30_000L
    }

    /** [FN-ECON-001] 오늘의 공룡 퀴즈. */
    object Quiz {
        /** 하루 문제 수. */
        const val QUESTIONS_PER_DAY = 3

        /** 정답 1개당 다이아. 하루 최대 = [QUESTIONS_PER_DAY] × 이 값 = 6. */
        const val DIAMONDS_PER_CORRECT = 2L

        /** 보유한 공룡을 대상으로 낼 확률(%). 나머지는 미획득 공룡의 "시대 맞히기". */
        const val OWNED_SUBJECT_PERCENT = 70

        /** 보기 수 범위(명세: 2~4개). */
        const val MIN_CHOICES = 2
        const val MAX_CHOICES = 4

        /**
         * 결정(D-233): 공룡 이름 보기(실루엣·능력)와 발견 지역 보기는 3개까지 → 어린아이가 고르기 쉽다.
         * 시대·식성은 늘 3개 전부, 크기 비교는 늘 2개.
         */
        const val SPECIES_CHOICES = 3
        const val REGION_CHOICES = 3

        /** 크기 비교: 두 공룡 몸길이(범위값은 중간값) 차이가 이보다 작으면 내지 않는다. */
        const val SIZE_MIN_DIFFERENCE_METERS = 2.0
    }

    /** [FN-ECON-002] 일일 미션. 미션 종류(MissionType)마다 목표 수치. */
    object Mission {
        /** 하루 미션 수(서로 다른 종류). */
        const val MISSIONS_PER_DAY = 3

        /** 미션 1개당 다이아. */
        const val DIAMONDS_PER_MISSION = 3L

        /** 3개를 모두 받으면 주는 보너스 다이아. 하루 최대 = 3 × 3 + 5 = 14. */
        const val ALL_CLEAR_BONUS_DIAMONDS = 5L

        const val HATCH_EGG_TARGET = 1
        const val TAP_EGG_TARGET = 200
        const val RUN_DISTANCE_TARGET_METERS = 300
        const val RUN_COINS_TARGET = 20
        const val METEOR_SUCCESS_TARGET = 1
        const val QUIZ_CORRECT_TARGET = 1
        const val EXPEDITION_TARGET = 1
        const val DEX_DETAIL_TARGET = 3
        const val ABILITY_USE_TARGET = 2

        fun target(type: MissionType): Int = when (type) {
            MissionType.HATCH_EGG -> HATCH_EGG_TARGET
            MissionType.TAP_EGG -> TAP_EGG_TARGET
            MissionType.RUN_DISTANCE -> RUN_DISTANCE_TARGET_METERS
            MissionType.RUN_COINS -> RUN_COINS_TARGET
            MissionType.METEOR_SUCCESS -> METEOR_SUCCESS_TARGET
            MissionType.QUIZ_CORRECT -> QUIZ_CORRECT_TARGET
            MissionType.EXPEDITION -> EXPEDITION_TARGET
            MissionType.DEX_DETAIL -> DEX_DETAIL_TARGET
            MissionType.ABILITY_USE -> ABILITY_USE_TARGET
        }

        /** 무료로 하루에 받을 수 있는 다이아 최대(퀴즈 + 미션 + 보너스) = 20 (명세 13-1). */
        const val DAILY_FREE_DIAMOND_MAX =
            Quiz.QUESTIONS_PER_DAY * Quiz.DIAMONDS_PER_CORRECT + MISSIONS_PER_DAY * DIAMONDS_PER_MISSION + ALL_CLEAR_BONUS_DIAMONDS
    }

    /**
     * [FN-ECON-003] 러닝 기록 달성 보상. 한 번의 러닝에서 처음 넘었을 때 단계마다 한 번만 준다.
     * 단계를 더하려면 이 리스트에 넣으면 된다(id 는 저장되므로 한 번 정하면 바꾸지 않는다).
     */
    object RunMilestones {
        val ALL: List<RunMilestone> = listOf(
            RunMilestone(id = "run_500", distanceMeters = 500, diamonds = 10),
            RunMilestone(id = "run_1000", distanceMeters = 1_000, diamonds = 20),
            RunMilestone(id = "run_2000", distanceMeters = 2_000, diamonds = 30),
        )
    }

    /** [FN-SYS-001] 저장. 탭은 메모리에서 세고 디바운스 후 DB 반영. */
    object Save {
        const val TAP_DEBOUNCE_MILLIS = 300L
    }

    /** [FN-SYS-003·004] 로그인·클라우드 저장. */
    object CloudSave {
        /** 주요 이벤트(부화·구매·보상 등) 뒤 이만큼 조용하면 올린다(명세: 5초 디바운스). */
        const val UPLOAD_DEBOUNCE_MILLIS = 5_000L

        /** 결정(D-170): Firebase 로그인을 기다리는 최대 시간. 넘으면 "지금은 로그인할 수 없어요". */
        const val SIGN_IN_TIMEOUT_MILLIS = 15_000L

        /** 결정(D-170): 로그인 직후 클라우드 기록을 읽는 최대 시간. 넘으면 로그인 실패로 보고 게스트로 남는다. */
        const val LOAD_TIMEOUT_MILLIS = 15_000L

        /**
         * 결정(D-170): [지금 저장하기]·계정 연결·로그아웃 때 서버가 받았다고 확인해 주기를 기다리는 시간.
         * 넘으면 기기에 쌓아 두고(연결되면 자동 업로드) "인터넷이 연결되면 저장할게요" 로 안내한다. 로그아웃은 하지 않는다.
         */
        const val CONFIRM_WAIT_MILLIS = 10_000L
    }

    /** [FN-SYS-002] 설정 기본값. */
    object SettingsDefault {
        const val BGM_ENABLED = true
        const val SFX_ENABLED = true
        const val VIBRATION_ENABLED = true
        const val NOTIFICATION_ENABLED = true

        /** 명세 14-1: 어린이 귀를 위해 BGM 60%, 효과음 80% 로 시작한다. 범위 0.0~1.0. */
        const val BGM_VOLUME = 0.6f
        const val SFX_VOLUME = 0.8f
    }

    /** 명세 14절 사운드 재생 규칙 (SoundManager · SoundEffectsListener). */
    object Sound {
        /** 효과음 동시 재생 최대 수 (14-6). */
        const val MAX_STREAMS = 8

        /** 같은 효과음은 이 시간 안에 겹쳐 재생하지 않는다 (14-6, 알 연타·코인 연속 획득 때 소리 뭉침 방지). */
        const val DEDUPE_MILLIS = 50L

        /** 반복 효과음 재생 속도 랜덤 폭 ±5% (14-1). */
        const val PITCH_JITTER = 0.05f

        /** SoundPool 이 받는 재생 속도 범위. 목소리 그룹의 공룡별 피치도 이 안으로 자른다. */
        const val MIN_RATE = 0.5f
        const val MAX_RATE = 2.0f

        /** 화면이 바뀌어 BGM 이 바뀔 때 크로스페이드 (14-2). */
        const val CROSSFADE_MILLIS = 500L

        /** 앱으로 돌아왔을 때 BGM 을 이어 틀며 살짝 올리는 시간. 결정(D-256): 갑자기 크게 나오지 않게. */
        const val RESUME_FADE_MILLIS = 300L

        /** 징글이 나올 때 BGM 을 이 비율로 줄인다 (14-6). */
        const val JINGLE_DUCK = 0.3f

        /** BGM 을 줄이고 되돌리는 데 걸리는 시간. 결정(D-256): 뚝 끊기지 않게 짧게 미끄러지듯. */
        const val DUCK_RAMP_MILLIS = 150L

        /** 징글 길이를 알 수 없을 때(파일 정보를 못 읽음) BGM 을 줄여 두는 시간. */
        const val JINGLE_FALLBACK_MILLIS = 2_000L

        /** 다른 앱이 잠깐 소리를 낼 때(오디오 포커스 duck) BGM 비율. */
        const val FOCUS_DUCK = 0.2f

        /** 볼륨 페이드 한 걸음 간격. */
        const val FADE_STEP_MILLIS = 25L

        /** 코인 연속 줍기: 이 시간 안에 다음 코인을 주우면 "연속" (14-4 run_coin, 끊기면 처음으로). */
        const val COIN_STREAK_WINDOW_MILLIS = 900L

        /** 코인 연속 3번째부터 한 번 더 이어질 때마다 올리는 재생 속도, 최대치. */
        const val COIN_STREAK_PITCH_STEP = 0.03f
        const val COIN_STREAK_PITCH_MAX = 1.3f

        /** 자동 망치 작동 중 반복 소리: 음량 비율, 최소 간격 (14-4 "동작 중에는 작은 소리로 반복"). */
        const val AUTO_HAMMER_LOOP_VOLUME = 0.35f
        const val AUTO_HAMMER_LOOP_MILLIS = 400L

        /** 미니게임 중 미션 완료 소리 음량 비율 (14-4 "게임 중이면 아주 작게"). */
        const val MISSION_DONE_IN_GAME_VOLUME = 0.25f

        /** 착지 소리 음량 비율 (14-4 "아주 작게"). 파일 자체도 작게 만들었다(D-247). */
        const val RUN_LAND_VOLUME = 0.6f

        /** 부화: 알이 깨지는 소리 뒤 등급 징글까지 쉬는 시간. 그다음 울음소리, [NEW!] 징글이 이어진다. */
        const val HATCH_JINGLE_DELAY_MILLIS = 350L

        /** 징글·울음소리를 이어 붙일 때 사이에 두는 쉼. */
        const val SEQUENCE_GAP_MILLIS = 120L

        /** 보상 받기 소리 뒤 골드·다이아 소리까지 쉬는 시간(겹쳐서 뭉개지지 않게). */
        const val CURRENCY_AFTER_CLAIM_MILLIS = 180L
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
