package com.dinohatchery.domain.model

/** 사용자의 재화 보유량 (명세 6절 WalletEntity 의 도메인 모델). */
data class Wallet(
    val gold: Long = 0,
    val diamond: Long = 0,
)
