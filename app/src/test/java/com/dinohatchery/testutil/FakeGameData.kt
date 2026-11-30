package com.dinohatchery.testutil

import com.dinohatchery.core.config.GameConfig
import com.dinohatchery.core.haptic.HapticManager
import com.dinohatchery.core.haptic.HapticType
import com.dinohatchery.core.sound.SoundKey
import com.dinohatchery.core.sound.SoundManager
import com.dinohatchery.core.sound.SoundScene
import com.dinohatchery.data.asset.DinosaurCatalogParser
import com.dinohatchery.data.repository.AffectionRepository
import com.dinohatchery.data.repository.CollectionRewardRepository
import com.dinohatchery.data.repository.DailyMissionRepository
import com.dinohatchery.data.repository.MilestoneRepository
import com.dinohatchery.data.repository.QuizRepository
import com.dinohatchery.data.repository.DinosaurCatalogRepository
import com.dinohatchery.data.repository.EggRepository
import com.dinohatchery.data.repository.ExpeditionRepository
import com.dinohatchery.data.repository.IncubatorRepository
import com.dinohatchery.data.repository.ItemRepository
import com.dinohatchery.data.repository.MiniGameRecordRepository
import com.dinohatchery.data.repository.OwnedDinosaurRepository
import com.dinohatchery.data.repository.ProfileRepository
import com.dinohatchery.data.repository.TransactionRunner
import com.dinohatchery.data.repository.WalletRepository
import com.dinohatchery.domain.model.AddDinosaurResult
import com.dinohatchery.domain.model.Affection
import com.dinohatchery.domain.model.Currency
import com.dinohatchery.domain.model.CurrencyAmount
import com.dinohatchery.domain.model.DailyMission
import com.dinohatchery.domain.model.DinosaurSpecies
import com.dinohatchery.domain.model.Egg
import com.dinohatchery.domain.model.EggGrade
import com.dinohatchery.domain.model.EggSource
import com.dinohatchery.domain.model.Expedition
import com.dinohatchery.domain.model.Incubator
import com.dinohatchery.domain.model.ItemType
import com.dinohatchery.domain.model.MiniGameType
import com.dinohatchery.domain.model.OwnedDinosaur
import com.dinohatchery.domain.model.Wallet
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import kotlin.random.Random

/**
 * Room 대신 쓰는 메모리 게임 데이터. 저장소 구현은 Room 구현과 같은 규칙(음수 불가, 인벤토리 = 부화대 알 제외)을 따른다.
 * [transactionRunner] 는 SQLite 처럼 한 번에 하나만 돌리고, 예외가 나면 모든 상태를 되돌린다.
 */
class FakeGameData(val clock: FakeClock = FakeClock()) {

    val walletState = MutableStateFlow(Wallet(gold = 0, diamond = 0))
    val eggsState = MutableStateFlow<List<Egg>>(emptyList())
    val incubatorState = MutableStateFlow<Incubator?>(null)
    val ownedState = MutableStateFlow<List<OwnedDinosaur>>(emptyList())
    val itemsState = MutableStateFlow(ItemType.entries.associateWith { 0 })

    /** 미니게임 최고 기록. 기록이 없는 게임은 키가 없다(= 0). */
    val recordsState = MutableStateFlow<Map<MiniGameType, Long>>(emptyMap())

    /** true 면 최고 기록 저장이 예외를 던진다(정산 롤백 검증용). */
    var failRecordSubmit = false

    /** true 면 알 추가가 예외를 던진다(구매 롤백 검증용: 재화만 빠지고 알이 없는 일이 없어야 한다). */
    var failEggAdd = false

    /** true 면 재화 지급이 예외를 던진다(보상 롤백 검증용: 지급 없이 수령 표시만 남는 일이 없어야 한다). */
    var failEarn = false

    /** 컬렉션 보상 수령 기록: 보상 id → 받은 시각. 키가 없으면 아직 받지 않은 것. */
    val collectionClaimsState = MutableStateFlow<Map<String, Long>>(emptyMap())

    /** 13절: 퀴즈 푼 기록 (날짜, 문제 번호) → 맞혔는지. */
    val quizAnswersState = MutableStateFlow<Map<Pair<String, Int>, Boolean>>(emptyMap())

    /** 13절: 일일 미션(모든 날짜). */
    val missionsState = MutableStateFlow<List<DailyMission>>(emptyList())

    /** 13절: 날짜 → 보너스 받았는지. */
    val bonusState = MutableStateFlow<Map<String, Boolean>>(emptyMap())

    /** 13절: 달성한 러닝 기록 단계 id → 달성 시각. */
    val milestonesState = MutableStateFlow<Map<String, Long>>(emptyMap())

    /** 16절: 공룡 id → 호감도(기록이 있는 공룡만). */
    val affectionsState = MutableStateFlow<Map<String, Affection>>(emptyMap())

    /** 16절: 날짜 키 → 그날 쓰다듬은 횟수. */
    val petCountsState = MutableStateFlow<Map<String, Int>>(emptyMap())

    /** FN-SYS-006: 저장된 프로필 공룡 id. 고른 적이 없으면 null. */
    val profileState = MutableStateFlow<String?>(null)

    /** true 면 호감도 저장이 예외를 던진다(롤백 검증용). */
    var failAffectionSave = false

    /** 부화대 저장 횟수 (디바운스 검증용). */
    var incubatorSaveCount = 0
        private set

    private var nextEggId = 1L

    /** 명세 6절 신규 유저 초기 상태와 같게 채운다. 부화대 알 eggId = 1, 인벤토리 알 eggId = 2. */
    fun seedNewUser(): FakeGameData = apply {
        val now = clock.nowMillis()
        walletState.value = Wallet(gold = GameConfig.NewUser.GOLD, diamond = GameConfig.NewUser.DIAMOND)
        ownedState.value = listOf(OwnedDinosaur(GameConfig.NewUser.STARTER_SPECIES_ID, count = 1, firstObtainedAt = now))
        itemsState.value = ItemType.entries.associateWith { GameConfig.NewUser.ITEMS[it] ?: 0 }
        val incubatorEgg = addEggNow(EggGrade.COMMON, EggSource.START)
        addEggNow(EggGrade.COMMON, EggSource.START)
        putOnIncubator(incubatorEgg, GameConfig.Egg.REQUIRED_TAPS_COMMON)
    }

    fun addEggNow(grade: EggGrade, source: EggSource = EggSource.SHOP, colorVariant: Int = 0): Egg {
        val egg = Egg(nextEggId++, grade, colorVariant, source, clock.nowMillis())
        eggsState.value = eggsState.value + egg
        return egg
    }

    fun putOnIncubator(egg: Egg, remainingTaps: Int) {
        incubatorState.value = Incubator(
            eggId = egg.eggId,
            grade = egg.grade,
            totalTaps = GameConfig.Egg.requiredTaps(egg.grade),
            remainingTaps = remainingTaps,
            autoHammerStartAt = null,
            autoHammerEndAt = null,
            lastSettledAt = clock.nowMillis(),
        )
    }

    /** [speciesIds] 를 한 마리씩 보유한 것으로 더한다(이미 있으면 그대로). */
    fun own(vararg speciesIds: String): FakeGameData = apply {
        val now = clock.nowMillis()
        val existing = ownedState.value.map { it.speciesId }.toSet()
        ownedState.value = ownedState.value + speciesIds.filterNot { it in existing }.distinct().map { OwnedDinosaur(it, count = 1, firstObtainedAt = now) }
    }

    fun ownedCount(speciesId: String): Int = ownedState.value.firstOrNull { it.speciesId == speciesId }?.count ?: 0

    // ─── 저장소 ───

    val walletRepository = object : WalletRepository {
        override val wallet: Flow<Wallet> = walletState

        override suspend fun get(): Wallet? = walletState.value

        override suspend fun earn(amount: CurrencyAmount) {
            check(!failEarn) { "재화 지급 실패(테스트)" }
            walletState.value = walletState.value.let {
                when (amount.currency) {
                    Currency.GOLD -> it.copy(gold = it.gold + amount.amount)
                    Currency.DIAMOND -> it.copy(diamond = it.diamond + amount.amount)
                }
            }
        }

        override suspend fun spend(amount: CurrencyAmount): Boolean {
            val w = walletState.value
            val balance = if (amount.currency == Currency.GOLD) w.gold else w.diamond
            if (balance < amount.amount) return false
            walletState.value = when (amount.currency) {
                Currency.GOLD -> w.copy(gold = w.gold - amount.amount)
                Currency.DIAMOND -> w.copy(diamond = w.diamond - amount.amount)
            }
            return true
        }
    }

    val eggRepository = object : EggRepository {
        override val inventoryEggs: Flow<List<Egg>> = combine(eggsState, incubatorState) { eggs, incubator ->
            eggs.filter { it.eggId != incubator?.eggId }
        }

        override suspend fun get(eggId: Long): Egg? = eggsState.value.firstOrNull { it.eggId == eggId }

        override suspend fun add(grade: EggGrade, colorVariant: Int, source: EggSource, acquiredAt: Long): Long {
            check(!failEggAdd) { "알 저장 실패(테스트)" }
            val egg = Egg(nextEggId++, grade, colorVariant, source, acquiredAt)
            eggsState.value = eggsState.value + egg
            return egg.eggId
        }

        override suspend fun remove(eggId: Long): Boolean {
            val before = eggsState.value
            eggsState.value = before.filterNot { it.eggId == eggId }
            return before.size != eggsState.value.size
        }
    }

    val incubatorRepository = object : IncubatorRepository {
        override val incubator: Flow<Incubator> = incubatorState.filterNotNull()
        override suspend fun get(): Incubator? = incubatorState.value
        override suspend fun save(incubator: Incubator) {
            require(incubator.remainingTaps in 0..incubator.totalTaps)
            incubatorSaveCount++
            incubatorState.value = incubator
        }
    }

    val ownedDinosaurRepository = object : OwnedDinosaurRepository {
        override val ownedDinosaurs: Flow<List<OwnedDinosaur>> = ownedState

        override suspend fun getAll(): List<OwnedDinosaur> = ownedState.value

        override suspend fun addOne(speciesId: String, now: Long): AddDinosaurResult {
            val existing = ownedState.value.firstOrNull { it.speciesId == speciesId }
            val updated = existing?.copy(count = existing.count + 1) ?: OwnedDinosaur(speciesId, 1, now)
            ownedState.value = ownedState.value.filterNot { it.speciesId == speciesId } + updated
            return AddDinosaurResult(speciesId, isNew = existing == null, count = updated.count)
        }
    }

    val itemRepository = object : ItemRepository {
        override val items: Flow<Map<ItemType, Int>> = itemsState
        override suspend fun add(type: ItemType, count: Int) {
            itemsState.value = itemsState.value + (type to (itemsState.value.getValue(type) + count))
        }

        override suspend fun consume(type: ItemType, count: Int): Boolean {
            val current = itemsState.value.getValue(type)
            if (current < count) return false
            itemsState.value = itemsState.value + (type to current - count)
            return true
        }
    }

    val miniGameRecordRepository = object : MiniGameRecordRepository {
        override fun bestScore(gameType: MiniGameType): Flow<Long> = recordsState.map { it[gameType] ?: 0L }
        override suspend fun getBestScore(gameType: MiniGameType): Long = recordsState.value[gameType] ?: 0L

        override suspend fun submit(gameType: MiniGameType, score: Long): Boolean {
            check(!failRecordSubmit) { "기록 저장 실패(테스트)" }
            // Room(MiniGameRecordDao.submit)과 같은 규칙: 작을수록 좋은 게임은 0 = 기록 없음.
            if (gameType.lowerScoreIsBetter && score <= 0) return false
            val best = recordsState.value[gameType] ?: 0L
            val better = if (gameType.lowerScoreIsBetter) best <= 0 || score < best else score > best
            if (!better) return false
            recordsState.value = recordsState.value + (gameType to score)
            return true
        }
    }

    /** 탐험 기록(보상 받은 것 포함). [expeditionRepository] 는 Room 처럼 안 받은 것만 "진행 중" 으로 내보낸다. */
    val expeditionsState = MutableStateFlow<List<Expedition>>(emptyList())

    /** [dinoIds] 를 탐험에 보낸다(보상 받기 전 = 탐험 중). */
    fun sendOnExpedition(vararg dinoIds: String): Expedition {
        val expedition = Expedition(
            expeditionId = (expeditionsState.value.maxOfOrNull { it.expeditionId } ?: 0L) + 1,
            destinationId = GameConfig.Expedition.DESTINATION_IDS.first(),
            dinoIds = dinoIds.toList(),
            startAt = clock.nowMillis(),
            durationHours = GameConfig.Expedition.DURATION_HOURS.first(),
            claimed = false,
        )
        expeditionsState.value = expeditionsState.value + expedition
        return expedition
    }

    val expeditionRepository = object : ExpeditionRepository {
        override val activeExpeditions: Flow<List<Expedition>> = expeditionsState.map { all -> all.filterNot { it.claimed } }

        override suspend fun getActive(): List<Expedition> = expeditionsState.value.filterNot { it.claimed }

        override suspend fun get(expeditionId: Long): Expedition? =
            expeditionsState.value.firstOrNull { it.expeditionId == expeditionId }

        override suspend fun start(destinationId: String, dinoIds: List<String>, startAt: Long, durationHours: Int): Long {
            val id = (expeditionsState.value.maxOfOrNull { it.expeditionId } ?: 0L) + 1
            expeditionsState.value = expeditionsState.value +
                Expedition(id, destinationId, dinoIds, startAt, durationHours, claimed = false)
            return id
        }

        override suspend fun markClaimed(expeditionId: Long): Boolean {
            val target = expeditionsState.value.firstOrNull { it.expeditionId == expeditionId && !it.claimed } ?: return false
            expeditionsState.value = expeditionsState.value.map { if (it == target) it.copy(claimed = true) else it }
            return true
        }

        /** Room(ExpeditionDao.deleteActive)과 같은 규칙: 아직 안 받은 탐험만 지운다. */
        override suspend fun cancel(expeditionId: Long): Boolean {
            val target = expeditionsState.value.firstOrNull { it.expeditionId == expeditionId && !it.claimed } ?: return false
            expeditionsState.value = expeditionsState.value - target
            return true
        }
    }

    /** Room(CollectionRewardDao.claim)과 같은 규칙: 처음 받을 때만 true. */
    val collectionRewardRepository = object : CollectionRewardRepository {
        override val claimedRewardIds: Flow<Set<String>> = collectionClaimsState.map { it.keys }

        override suspend fun claim(rewardId: String, now: Long): Boolean {
            if (rewardId in collectionClaimsState.value) return false
            collectionClaimsState.value = collectionClaimsState.value + (rewardId to now)
            return true
        }
    }

    /** Room(QuizDayDao.insertIgnore)과 같은 규칙: 같은 문제는 한 번만 기록. */
    val quizRepository = object : QuizRepository {
        override fun answers(dateKey: String): Flow<Map<Int, Boolean>> =
            quizAnswersState.map { all -> all.filterKeys { it.first == dateKey }.mapKeys { it.key.second } }

        override suspend fun recordAnswer(dateKey: String, questionIndex: Int, correct: Boolean): Boolean {
            val key = dateKey to questionIndex
            if (key in quizAnswersState.value) return false
            quizAnswersState.value = quizAnswersState.value + (key to correct)
            return true
        }

        override suspend fun deleteOtherDays(dateKey: String) {
            quizAnswersState.value = quizAnswersState.value.filterKeys { it.first == dateKey }
        }
    }

    /** Room(DailyMissionDao)과 같은 규칙: 진행은 늘기만, 수령은 다 했고 안 받았을 때만. */
    val dailyMissionRepository = object : DailyMissionRepository {
        override fun missions(dateKey: String): Flow<List<DailyMission>> =
            missionsState.map { all -> all.filter { it.dateKey == dateKey }.sortedBy { it.slot } }

        override fun bonusClaimed(dateKey: String): Flow<Boolean> = bonusState.map { it[dateKey] == true }

        override suspend fun getMissions(dateKey: String): List<DailyMission> =
            missionsState.value.filter { it.dateKey == dateKey }.sortedBy { it.slot }

        override suspend fun insertMissions(missions: List<DailyMission>) {
            val existing = missionsState.value.map { it.dateKey to it.slot }.toSet()
            missionsState.value = missionsState.value + missions.filterNot { (it.dateKey to it.slot) in existing }
        }

        override suspend fun raiseProgress(dateKey: String, slot: Int, progress: Int) {
            missionsState.value = missionsState.value.map {
                if (it.dateKey == dateKey && it.slot == slot && !it.claimed && it.progress < progress) it.copy(progress = progress) else it
            }
        }

        override suspend fun claimMission(dateKey: String, slot: Int): Boolean {
            val target = missionsState.value.firstOrNull { it.dateKey == dateKey && it.slot == slot }
            if (target == null || target.claimed || !target.isComplete) return false
            missionsState.value = missionsState.value.map { if (it == target) it.copy(claimed = true) else it }
            return true
        }

        override suspend fun claimBonus(dateKey: String): Boolean {
            if (bonusState.value[dateKey] == true) return false
            bonusState.value = bonusState.value + (dateKey to true)
            return true
        }

        override suspend fun deleteOtherDays(dateKey: String) {
            missionsState.value = missionsState.value.filter { it.dateKey == dateKey }
            bonusState.value = bonusState.value.filterKeys { it == dateKey }
        }
    }

    /** Room(MilestoneDao.insertIgnore)과 같은 규칙: 단계마다 한 번만. */
    val milestoneRepository = object : MilestoneRepository {
        override val achievedIds: Flow<Set<String>> = milestonesState.map { it.keys }

        override suspend fun getAchievedIds(): Set<String> = milestonesState.value.keys

        override suspend fun achieve(milestoneId: String, now: Long): Boolean {
            if (milestoneId in milestonesState.value) return false
            milestonesState.value = milestonesState.value + (milestoneId to now)
            return true
        }
    }

    /** Room(RoomAffectionRepository)과 같은 규칙: ensureStarted 는 기록이 있으면 그대로, 쓰다듬기 횟수는 그날 것만 남긴다. */
    val affectionRepository = object : AffectionRepository {
        override val affections: Flow<Map<String, Affection>> = affectionsState

        override suspend fun get(speciesId: String): Affection? = affectionsState.value[speciesId]

        override suspend fun save(affection: Affection) {
            check(!failAffectionSave) { "호감도 저장 실패(테스트)" }
            affectionsState.value = affectionsState.value + (affection.speciesId to affection)
        }

        override suspend fun ensureStarted(speciesId: String) {
            if (speciesId !in affectionsState.value) affectionsState.value += speciesId to Affection.initial(speciesId)
        }

        override fun petCount(dateKey: String): Flow<Int> = petCountsState.map { it[dateKey] ?: 0 }

        override suspend fun getPetCount(dateKey: String): Int = petCountsState.value[dateKey] ?: 0

        override suspend fun setPetCount(dateKey: String, count: Int) {
            petCountsState.value = mapOf(dateKey to count)
        }
    }

    val profileRepository = object : ProfileRepository {
        override val profileSpeciesId: Flow<String?> = profileState

        override suspend fun save(speciesId: String) {
            profileState.value = speciesId
        }
    }

    val transactionRunner = object : TransactionRunner {
        private val lock = Mutex()

        override suspend fun <R> invoke(block: suspend () -> R): R = lock.withLock {
            val snapshot = Snapshot(
                walletState.value,
                eggsState.value,
                incubatorState.value,
                ownedState.value,
                itemsState.value,
                recordsState.value,
                expeditionsState.value,
                collectionClaimsState.value,
                quizAnswersState.value,
                missionsState.value,
                bonusState.value,
                milestonesState.value,
                affectionsState.value,
                petCountsState.value,
                profileState.value,
            )
            try {
                block()
            } catch (e: Throwable) {
                walletState.value = snapshot.wallet
                eggsState.value = snapshot.eggs
                incubatorState.value = snapshot.incubator
                ownedState.value = snapshot.owned
                itemsState.value = snapshot.items
                recordsState.value = snapshot.records
                expeditionsState.value = snapshot.expeditions
                collectionClaimsState.value = snapshot.collectionClaims
                quizAnswersState.value = snapshot.quizAnswers
                missionsState.value = snapshot.missions
                bonusState.value = snapshot.bonus
                milestonesState.value = snapshot.milestones
                affectionsState.value = snapshot.affections
                petCountsState.value = snapshot.petCounts
                profileState.value = snapshot.profile
                throw e
            }
        }
    }

    private data class Snapshot(
        val wallet: Wallet,
        val eggs: List<Egg>,
        val incubator: Incubator?,
        val owned: List<OwnedDinosaur>,
        val items: Map<ItemType, Int>,
        val records: Map<MiniGameType, Long>,
        val expeditions: List<Expedition>,
        val collectionClaims: Map<String, Long>,
        val quizAnswers: Map<Pair<String, Int>, Boolean>,
        val missions: List<DailyMission>,
        val bonus: Map<String, Boolean>,
        val milestones: Map<String, Long>,
        val affections: Map<String, Affection>,
        val petCounts: Map<String, Int>,
        val profile: String?,
    )
}

/** 실제 assets/dinosaurs.json 으로 만든 카탈로그 저장소. */
class FakeCatalogRepository(private val species: List<DinosaurSpecies> = TestCatalog.all) : DinosaurCatalogRepository {
    override suspend fun getAll(): List<DinosaurSpecies> = species
    override suspend fun get(id: String): DinosaurSpecies? = species.firstOrNull { it.id == id }
    override suspend fun getByGrade(grade: EggGrade): List<DinosaurSpecies> = species.filter { it.grade == grade }
}

object TestCatalog {
    val all: List<DinosaurSpecies> by lazy {
        val path = "src/main/assets/dinosaurs.json"
        val file = listOf(File(path), File("app", path)).first { it.exists() }
        DinosaurCatalogParser.parse(file.readText())
    }

    fun pool(grade: EggGrade): List<DinosaurSpecies> = all.filter { it.grade == grade }
}

/** nextInt(until) 이 항상 [index] % until 을 돌려주는 Random. 공룡 결정을 정해 두고 검증할 때 쓴다. */
class FixedRandom(private val index: Int) : Random() {
    override fun nextBits(bitCount: Int): Int = 0
    override fun nextInt(until: Int): Int = index % until
}

/** 재생 요청을 기록만 하는 가짜. [played] = 키 순서, [plays] = 음량·변형·속도까지. 울음소리는 [roars]. */
class FakeSoundManager : SoundManager {
    data class Play(val key: SoundKey, val volume: Float, val variant: Int?, val rate: Float?)

    val plays = mutableListOf<Play>()
    val played: List<SoundKey> get() = plays.map { it.key }
    val roars = mutableListOf<String>()
    val previewed = mutableListOf<Pair<SoundKey, Float>>()
    val scenes = mutableListOf<SoundScene>()

    /** 길이를 아는 소리(징글 등). 없으면 null(모름). */
    val durations = mutableMapOf<SoundKey, Long>()

    /** 지금 장면(테스트가 직접 바꿀 수도 있다). */
    var currentScene: SoundScene = SoundScene.MAIN
    override val scene: SoundScene get() = currentScene

    override fun play(key: SoundKey, volume: Float, variant: Int?, rate: Float?) {
        plays += Play(key, volume, variant, rate)
    }

    override fun playRoar(speciesId: String) {
        roars += speciesId
    }

    val prepared = mutableListOf<SoundKey>()

    override fun prepare(key: SoundKey) {
        prepared += key
    }

    override fun preview(key: SoundKey, volume: Float) {
        previewed += key to volume
    }

    override fun setScene(scene: SoundScene) {
        currentScene = scene
        scenes += scene
    }

    override suspend fun durationMillis(key: SoundKey): Long? = durations[key]
}

class FakeHapticManager : HapticManager {
    val performed = mutableListOf<HapticType>()
    override fun perform(type: HapticType) {
        performed += type
    }
}
