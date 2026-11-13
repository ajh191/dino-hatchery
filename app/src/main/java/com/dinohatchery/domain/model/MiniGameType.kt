package com.dinohatchery.domain.model

/**
 * 미니게임 종류 (명세 6절 MiniGameRecordEntity.gameType).
 *
 * @param lowerScoreIsBetter 최고 기록이 "작을수록 좋은" 게임인지.
 *   - 공룡 러닝: 점수 = 달린 거리(m), 클수록 좋다.
 *   - 운석 부수기: 결정: 점수 = 부수는 데 걸린 시간(ms), 작을수록 좋다. 0 = 아직 부순 적 없음.
 *     시간으로 저장해서 나중에 제한 시간(GameConfig.Meteor)을 바꿔도 지난 기록의 뜻이 그대로다.
 */
enum class MiniGameType(val lowerScoreIsBetter: Boolean) {
    RUNNER(lowerScoreIsBetter = false),
    METEOR(lowerScoreIsBetter = true),
}
