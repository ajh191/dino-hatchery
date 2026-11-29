package com.dinohatchery.core.sound

/** 소리의 종류. 재생 규칙(음량 설정·BGM 줄이기)이 종류마다 다르다. */
enum class SoundKind {
    /** 효과음 (효과음 음량). */
    SFX,

    /** 짧은 음악 1~4초 (효과음 음량, 재생 중 BGM 을 잠깐 작게). */
    JINGLE,

    /** 공룡 울음소리 roar_{speciesId} (효과음 음량). */
    ROAR,

    /** 목소리 그룹 voice_* — roar 를 불러오지 못했을 때 공룡별 피치로 대신 재생. */
    VOICE,

    /** 배경 음악 (BGM 음량, 반복). */
    BGM,
}

/**
 * 효과음을 미리 불러오는 묶음 (명세 14-6 "장면별로 미리 불러오고(부화장 / 러닝 / 운석 / 공통) 쓰지 않는 묶음은 해제").
 * [ON_DEMAND] 는 처음 재생할 때 불러온다(울음소리처럼 드물게 쓰는 소리).
 */
enum class SoundBundle { COMMON, HATCHERY, RUNNER, METEOR, ON_DEMAND, NONE }

/** 같은 효과음을 여러 파일(_1, _2, _3)로 만들었을 때 어느 파일을 고를지. */
enum class VariantMode {
    /** 파일 하나. */
    SINGLE,

    /** 1 → 2 → 3 → 1 … 번갈아 (알·운석 두드리기). */
    ROTATE,

    /** 부르는 쪽이 번호를 정한다(코인 연속 줍기: 1번째·2번째·3번째 이후). */
    CALLER,
}

/**
 * 명세 14절의 모든 소리 키. 화면·기능 코드는 이 키로만 재생한다(파일 이름 문자열 하드코딩 금지).
 * [resourceNames] = res/raw 파일 이름(확장자 제외). tools/soundgen 의 build.py 가 이 enum 을 읽어 레시피 키와 하나라도 다르면 실패한다.
 *
 * @param baseName 파일 이름. 변형이 있으면 뒤에 _1.._[variants] 가 붙는다.
 * @param pitchJitter true 면 재생 속도(피치)를 ±[GameConfig.Sound.PITCH_JITTER] 안에서 랜덤으로 (명세 14-1).
 */
enum class SoundKey(
    val baseName: String,
    val kind: SoundKind,
    val bundle: SoundBundle,
    val variants: Int = 1,
    val variantMode: VariantMode = if (variants > 1) VariantMode.ROTATE else VariantMode.SINGLE,
    val pitchJitter: Boolean = false,
) {
    // ─── 공통 UI ───
    UI_TAP("ui_tap", SoundKind.SFX, SoundBundle.COMMON),
    UI_BACK("ui_back", SoundKind.SFX, SoundBundle.COMMON),
    UI_TAB("ui_tab", SoundKind.SFX, SoundBundle.COMMON),
    UI_POPUP("ui_popup", SoundKind.SFX, SoundBundle.COMMON),
    UI_TOGGLE("ui_toggle", SoundKind.SFX, SoundBundle.COMMON),
    UI_SOFT_ERROR("ui_soft_error", SoundKind.SFX, SoundBundle.COMMON),

    // ─── 재화·보상 ───
    COIN_GET("coin_get", SoundKind.SFX, SoundBundle.COMMON, pitchJitter = true),
    DIAMOND_GET("diamond_get", SoundKind.SFX, SoundBundle.COMMON),
    REWARD_CLAIM("reward_claim", SoundKind.SFX, SoundBundle.COMMON),
    PURCHASE_OK("purchase_ok", SoundKind.SFX, SoundBundle.COMMON),

    // ─── 부화장 ───
    EGG_TAP("egg_tap", SoundKind.SFX, SoundBundle.HATCHERY, variants = 3, pitchJitter = true),
    EGG_CRACK_1("egg_crack_1", SoundKind.SFX, SoundBundle.HATCHERY),
    EGG_CRACK_2("egg_crack_2", SoundKind.SFX, SoundBundle.HATCHERY),
    EGG_HATCH("egg_hatch", SoundKind.SFX, SoundBundle.HATCHERY),
    EGG_PLACE("egg_place", SoundKind.SFX, SoundBundle.HATCHERY),
    ITEM_AUTO_HAMMER("item_auto_hammer", SoundKind.SFX, SoundBundle.HATCHERY, pitchJitter = true),
    ITEM_POTION("item_potion", SoundKind.SFX, SoundBundle.HATCHERY),
    ITEM_HATCH_HAMMER("item_hatch_hammer", SoundKind.SFX, SoundBundle.HATCHERY),

    // ─── 도감 ───
    DEX_CARD_OPEN("dex_card_open", SoundKind.SFX, SoundBundle.COMMON),

    // ─── 공룡 러닝 ───
    RUN_JUMP("run_jump", SoundKind.SFX, SoundBundle.RUNNER),
    RUN_DOUBLE_JUMP("run_double_jump", SoundKind.SFX, SoundBundle.RUNNER),
    RUN_LAND("run_land", SoundKind.SFX, SoundBundle.RUNNER),
    RUN_SLIDE("run_slide", SoundKind.SFX, SoundBundle.RUNNER),
    RUN_COIN("run_coin", SoundKind.SFX, SoundBundle.RUNNER, variants = 3, variantMode = VariantMode.CALLER),
    RUN_ITEM("run_item", SoundKind.SFX, SoundBundle.RUNNER),
    RUN_HIT("run_hit", SoundKind.SFX, SoundBundle.RUNNER),
    RUN_BREAK("run_break", SoundKind.SFX, SoundBundle.RUNNER),

    // ─── 운석 부수기 ───
    METEOR_HIT("meteor_hit", SoundKind.SFX, SoundBundle.METEOR, variants = 3, pitchJitter = true),
    METEOR_CRACK("meteor_crack", SoundKind.SFX, SoundBundle.METEOR),
    METEOR_BREAK("meteor_break", SoundKind.SFX, SoundBundle.METEOR),
    TIMER_TICK("timer_tick", SoundKind.SFX, SoundBundle.METEOR),
    HELPER_TAP("helper_tap", SoundKind.SFX, SoundBundle.METEOR, pitchJitter = true),
    METEOR_WEAK_HIT("meteor_weak_hit", SoundKind.SFX, SoundBundle.METEOR),
    METEOR_COMBO("meteor_combo", SoundKind.SFX, SoundBundle.METEOR),
    METEOR_FINISHER("meteor_finisher", SoundKind.SFX, SoundBundle.METEOR),

    // ─── 특수 능력 (12절) ───
    ABILITY_READY("ability_ready", SoundKind.SFX, SoundBundle.RUNNER),
    ABILITY_USE("ability_use", SoundKind.SFX, SoundBundle.RUNNER),
    SHIELD_ON("shield_on", SoundKind.SFX, SoundBundle.RUNNER),
    SHIELD_BREAK("shield_break", SoundKind.SFX, SoundBundle.RUNNER),
    REVIVE("revive", SoundKind.SFX, SoundBundle.RUNNER),
    ABILITY_CHARGE("ability_charge", SoundKind.SFX, SoundBundle.RUNNER),
    ABILITY_ROAR("ability_roar", SoundKind.SFX, SoundBundle.RUNNER),
    ABILITY_DIG("ability_dig", SoundKind.SFX, SoundBundle.RUNNER),
    ABILITY_GLIDE("ability_glide", SoundKind.SFX, SoundBundle.RUNNER),
    ABILITY_MAGNET("ability_magnet", SoundKind.SFX, SoundBundle.RUNNER),
    ABILITY_SLOW("ability_slow", SoundKind.SFX, SoundBundle.RUNNER),
    ABILITY_SMASH("ability_smash", SoundKind.SFX, SoundBundle.RUNNER),
    ABILITY_STOMP("ability_stomp", SoundKind.SFX, SoundBundle.RUNNER),

    // ─── 퀴즈·미션·탐험 ───
    QUIZ_CORRECT("quiz_correct", SoundKind.SFX, SoundBundle.COMMON),
    QUIZ_WRONG("quiz_wrong", SoundKind.SFX, SoundBundle.COMMON),
    MISSION_DONE("mission_done", SoundKind.SFX, SoundBundle.COMMON),
    EXPEDITION_GO("expedition_go", SoundKind.SFX, SoundBundle.COMMON),
    EXPEDITION_BACK("expedition_back", SoundKind.SFX, SoundBundle.COMMON),

    // ─── 호감도 (16절) ───
    PET_STROKE("pet_stroke", SoundKind.SFX, SoundBundle.COMMON),
    SNACK_EAT("snack_eat", SoundKind.SFX, SoundBundle.COMMON),
    SNACK_NO("snack_no", SoundKind.SFX, SoundBundle.COMMON),

    // ─── 짧은 음악(징글) ───
    JINGLE_HATCH_COMMON("jingle_hatch_common", SoundKind.JINGLE, SoundBundle.HATCHERY),
    JINGLE_HATCH_RARE("jingle_hatch_rare", SoundKind.JINGLE, SoundBundle.HATCHERY),
    JINGLE_HATCH_LEGENDARY("jingle_hatch_legendary", SoundKind.JINGLE, SoundBundle.HATCHERY),
    JINGLE_NEW_DINO("jingle_new_dino", SoundKind.JINGLE, SoundBundle.HATCHERY),
    JINGLE_RESULT_GOOD("jingle_result_good", SoundKind.JINGLE, SoundBundle.ON_DEMAND),
    JINGLE_RESULT_TRY("jingle_result_try", SoundKind.JINGLE, SoundBundle.METEOR),
    JINGLE_MILESTONE("jingle_milestone", SoundKind.JINGLE, SoundBundle.RUNNER),
    JINGLE_COLLECTION("jingle_collection", SoundKind.JINGLE, SoundBundle.ON_DEMAND),
    JINGLE_ALL_MISSIONS("jingle_all_missions", SoundKind.JINGLE, SoundBundle.ON_DEMAND),
    JINGLE_AFFECTION_UP("jingle_affection_up", SoundKind.JINGLE, SoundBundle.ON_DEMAND),

    // ─── 목소리 그룹 (roar 를 못 불러올 때 대신) ───
    VOICE_CHIRP("voice_chirp", SoundKind.VOICE, SoundBundle.ON_DEMAND),
    VOICE_RAPTOR("voice_raptor", SoundKind.VOICE, SoundBundle.ON_DEMAND),
    VOICE_BIG("voice_big", SoundKind.VOICE, SoundBundle.ON_DEMAND),
    VOICE_HUM("voice_hum", SoundKind.VOICE, SoundBundle.ON_DEMAND),
    VOICE_GRUNT("voice_grunt", SoundKind.VOICE, SoundBundle.ON_DEMAND),
    VOICE_HONK("voice_honk", SoundKind.VOICE, SoundBundle.ON_DEMAND),

    // ─── 공룡 울음소리 30종 (명세 7절 순서) ───
    ROAR_EORAPTOR("roar_eoraptor", SoundKind.ROAR, SoundBundle.ON_DEMAND),
    ROAR_COELOPHYSIS("roar_coelophysis", SoundKind.ROAR, SoundBundle.ON_DEMAND),
    ROAR_PLATEOSAURUS("roar_plateosaurus", SoundKind.ROAR, SoundBundle.ON_DEMAND),
    ROAR_HERRERASAURUS("roar_herrerasaurus", SoundKind.ROAR, SoundBundle.ON_DEMAND),
    ROAR_STEGOSAURUS("roar_stegosaurus", SoundKind.ROAR, SoundBundle.ON_DEMAND),
    ROAR_ARCHAEOPTERYX("roar_archaeopteryx", SoundKind.ROAR, SoundBundle.ON_DEMAND),
    ROAR_COMPSOGNATHUS("roar_compsognathus", SoundKind.ROAR, SoundBundle.ON_DEMAND),
    ROAR_KENTROSAURUS("roar_kentrosaurus", SoundKind.ROAR, SoundBundle.ON_DEMAND),
    ROAR_DILOPHOSAURUS("roar_dilophosaurus", SoundKind.ROAR, SoundBundle.ON_DEMAND),
    ROAR_ALLOSAURUS("roar_allosaurus", SoundKind.ROAR, SoundBundle.ON_DEMAND),
    ROAR_DIPLODOCUS("roar_diplodocus", SoundKind.ROAR, SoundBundle.ON_DEMAND),
    ROAR_MAMENCHISAURUS("roar_mamenchisaurus", SoundKind.ROAR, SoundBundle.ON_DEMAND),
    ROAR_BRACHIOSAURUS("roar_brachiosaurus", SoundKind.ROAR, SoundBundle.ON_DEMAND),
    ROAR_VELOCIRAPTOR("roar_velociraptor", SoundKind.ROAR, SoundBundle.ON_DEMAND),
    ROAR_IGUANODON("roar_iguanodon", SoundKind.ROAR, SoundBundle.ON_DEMAND),
    ROAR_PROTOCERATOPS("roar_protoceratops", SoundKind.ROAR, SoundBundle.ON_DEMAND),
    ROAR_OVIRAPTOR("roar_oviraptor", SoundKind.ROAR, SoundBundle.ON_DEMAND),
    ROAR_GALLIMIMUS("roar_gallimimus", SoundKind.ROAR, SoundBundle.ON_DEMAND),
    ROAR_PACHYCEPHALOSAURUS("roar_pachycephalosaurus", SoundKind.ROAR, SoundBundle.ON_DEMAND),
    ROAR_KOREANOSAURUS("roar_koreanosaurus", SoundKind.ROAR, SoundBundle.ON_DEMAND),
    ROAR_TRICERATOPS("roar_triceratops", SoundKind.ROAR, SoundBundle.ON_DEMAND),
    ROAR_ANKYLOSAURUS("roar_ankylosaurus", SoundKind.ROAR, SoundBundle.ON_DEMAND),
    ROAR_PARASAUROLOPHUS("roar_parasaurolophus", SoundKind.ROAR, SoundBundle.ON_DEMAND),
    ROAR_THERIZINOSAURUS("roar_therizinosaurus", SoundKind.ROAR, SoundBundle.ON_DEMAND),
    ROAR_DEINONYCHUS("roar_deinonychus", SoundKind.ROAR, SoundBundle.ON_DEMAND),
    ROAR_KOREACERATOPS("roar_koreaceratops", SoundKind.ROAR, SoundBundle.ON_DEMAND),
    ROAR_TYRANNOSAURUS("roar_tyrannosaurus", SoundKind.ROAR, SoundBundle.ON_DEMAND),
    ROAR_SPINOSAURUS("roar_spinosaurus", SoundKind.ROAR, SoundBundle.ON_DEMAND),
    ROAR_GIGANOTOSAURUS("roar_giganotosaurus", SoundKind.ROAR, SoundBundle.ON_DEMAND),
    ROAR_ARGENTINOSAURUS("roar_argentinosaurus", SoundKind.ROAR, SoundBundle.ON_DEMAND),

    // ─── 배경 음악 ───
    BGM_MAIN("bgm_main", SoundKind.BGM, SoundBundle.NONE),
    BGM_RUNNER("bgm_runner", SoundKind.BGM, SoundBundle.NONE),
    BGM_METEOR("bgm_meteor", SoundKind.BGM, SoundBundle.NONE),
    BGM_QUIZ("bgm_quiz", SoundKind.BGM, SoundBundle.NONE),
    ;

    /** res/raw 파일 이름들(확장자 제외). 변형이 없으면 [baseName] 하나. */
    val resourceNames: List<String> =
        if (variants == 1) listOf(baseName) else (1..variants).map { "${baseName}_$it" }

    /** 효과음 음량 설정을 따르는 소리(BGM 만 아니면 모두). 효과음 OFF 면 울음소리·징글도 나지 않는다(14-6). */
    val followsSfxSetting: Boolean get() = kind != SoundKind.BGM

    companion object {
        private const val ROAR_PREFIX = "roar_"
        private val byBaseName: Map<String, SoundKey> = entries.associateBy { it.baseName }

        /** roar_{speciesId}. 목록에 없는 공룡(나중에 늘어난 50종 등)은 null → 목소리 그룹으로 대신 재생. */
        fun roarFor(speciesId: String): SoundKey? = byBaseName[ROAR_PREFIX + speciesId]?.takeIf { it.kind == SoundKind.ROAR }

        /** voice_{group} (예: "chirp"). */
        fun voiceFor(group: String): SoundKey? = byBaseName["voice_$group"]?.takeIf { it.kind == SoundKind.VOICE }

        /** 모든 res/raw 파일 이름. 파일 일치 검사(단위 테스트)에 쓴다. */
        val allResourceNames: Set<String> get() = entries.flatMapTo(mutableSetOf()) { it.resourceNames }
    }
}
