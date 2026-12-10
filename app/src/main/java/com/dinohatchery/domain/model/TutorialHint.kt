package com.dinohatchery.domain.model

/**
 * 글자 대신 손가락 아이콘으로 보여 주는 처음 안내 (docs/RELEASE_CHECKLIST.md R-6, D-322).
 * 아이가 한 번 해내면 다시 보이지 않는다. [storageKey] 는 저장된 이름이라 바꾸지 않는다(D-029 와 같은 규칙).
 */
enum class TutorialHint(val storageKey: String) {
    /** 부화장: 알 위에서 손가락이 톡톡. 알을 처음 두드리면 끝. */
    EGG_TAP("egg_tap"),

    /** 공룡 러닝: 첫 장애물이 다가오면 피하는 버튼([점프]/[슬라이딩]) 위에서 손가락이 톡톡. 장애물을 처음 넘기면 끝. */
    RUNNER_OBSTACLE("runner_obstacle"),
}
