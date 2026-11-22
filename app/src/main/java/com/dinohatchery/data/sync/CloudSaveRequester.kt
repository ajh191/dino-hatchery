package com.dinohatchery.data.sync

/**
 * "지금 바로 클라우드에 올려 주세요" (디바운스 없이). 로그인 상태가 아니면 아무것도 하지 않는다.
 * FN-SHOP-004: 유료 다이아를 받은 직후 부른다(명세: 로그인 사용자는 구매 직후 클라우드 저장). 구현은 [SyncManager].
 */
interface CloudSaveRequester {
    fun requestSave()
}
