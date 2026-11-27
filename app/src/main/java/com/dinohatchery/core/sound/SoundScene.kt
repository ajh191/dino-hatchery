package com.dinohatchery.core.sound

/**
 * 화면 묶음별 소리 장면: 어떤 BGM 을 틀고 어떤 효과음 묶음을 미리 불러 둘지 (명세 14-2, 14-6).
 * 공통 묶음([SoundBundle.COMMON])은 늘 불러 둔다.
 *
 * 결정(D-255): 부화장 묶음은 부화장 탭뿐 아니라 메인 곡을 쓰는 화면 전체(도감·상점·로비·설정…)와 퀴즈에서도 들고 있는다.
 * 탭을 오갈 때마다 풀고 다시 읽지 않게 하려는 것이고, 러닝·운석에 들어갈 때만 풀어 그 게임 묶음을 읽는다.
 *
 * @param bgm 이 장면의 배경 음악. null 이면 배경 음악 없음(틀던 곡은 살짝 줄이며 멈춘다).
 */
enum class SoundScene(val bgm: SoundKey?, val bundles: Set<SoundBundle>) {
    /**
     * 0.0 시작 화면(로그인 화면). 결정(D-283): 사용자 요청으로 배경 음악 없음.
     * 효과음은 다음에 들어갈 부화장과 같은 묶음을 미리 읽어 둔다(들어갈 때 다시 읽지 않게).
     */
    START(null, setOf(SoundBundle.HATCHERY)),

    /** 부화장·도감·상점·탐험·로비·미션·설정. */
    MAIN(SoundKey.BGM_MAIN, setOf(SoundBundle.HATCHERY)),

    /** 오늘의 퀴즈. */
    QUIZ(SoundKey.BGM_QUIZ, setOf(SoundBundle.HATCHERY)),

    /** 공룡 러닝 플레이. */
    RUNNER(SoundKey.BGM_RUNNER, setOf(SoundBundle.RUNNER)),

    /** 운석 부수기 플레이. */
    METEOR(SoundKey.BGM_METEOR, setOf(SoundBundle.METEOR)),
    ;

    /** 미니게임을 하는 중인 장면 — 미션 완료 소리를 아주 작게 낸다(14-4). */
    val isPlayingGame: Boolean get() = this == RUNNER || this == METEOR

    /** 이 장면에서 미리 불러 둘 효과음 키(공통 포함). */
    val preloadKeys: List<SoundKey>
        get() = SoundKey.entries.filter { it.bundle == SoundBundle.COMMON || it.bundle in bundles }
}
