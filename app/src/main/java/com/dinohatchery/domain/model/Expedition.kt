package com.dinohatchery.domain.model

/** 탐험대 파견 기록 (명세 6절 ExpeditionEntity 의 도메인 모델). */
data class Expedition(
    val expeditionId: Long,
    val destinationId: String,
    /** 파견한 공룡의 종 id 목록 (1~3마리). */
    val dinoIds: List<String>,
    val startAt: Long,
    val durationHours: Int,
    val claimed: Boolean,
)
