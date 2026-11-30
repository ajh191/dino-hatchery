package com.dinohatchery.data.sync

import com.dinohatchery.data.local.db.DinoDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/** 기기 진행 데이터의 "주요 변화" 알림 (FN-SYS-004 업로드 시점). */
interface LocalChangeSource {
    /** 주요 기록이 바뀔 때마다 흐른다(처음 구독할 때는 흐르지 않는다). */
    val majorChanges: Flow<Unit>
}

/**
 * Room 테이블 변화로 주요 이벤트를 안다.
 *
 * 결정(D-171): UseCase 마다 "업로드해 주세요" 를 부르지 않고, 부화대(incubator)를 뺀 진행 테이블이 바뀌면 주요 이벤트로 본다.
 * 부화 완료(공룡·알), 구매(지갑·알·아이템), 보상 수령(컬렉션·지갑), 탐험, 미니게임 정산이 모두 여기에 걸리고
 * 새 기능이 생겨도 빠뜨리지 않는다. 탭·자동 망치는 부화대 테이블만 바꾸므로 업로드하지 않는다(명세: 탭마다 업로드 금지).
 * 탭 진행은 앱을 닫을 때(ON_STOP) 함께 올라간다.
 */
class RoomLocalChangeSource @Inject constructor(
    database: DinoDatabase,
) : LocalChangeSource {
    override val majorChanges: Flow<Unit> = database.invalidationTracker
        .createFlow(*MAJOR_TABLES, emitInitialState = false)
        .map { }

    private companion object {
        /** 각 Entity 의 tableName. 부화대(incubator)·일일 미션 진행(daily_mission)은 뺀다. */
        val MAJOR_TABLES = arrayOf(
            "wallet",
            "item_inventory",
            "egg",
            "owned_dinosaur",
            "collection_reward",
            "expedition",
            "mini_game_record",
            // 13절(D-235): 퀴즈 답·보너스·기록 달성. 미션 진행(daily_mission)은 탭할 때마다 바뀔 수 있어 빼고,
            // 미션을 받으면 지갑이 바뀌므로 그때 함께 올라간다(진행만 바뀐 것은 ON_STOP 에 올라간다).
            "quiz_day",
            "daily_bonus",
            "milestone",
            // FN-SYS-006(D-309): 프로필을 바꾸면 다른 기기에서도 같은 프로필이 보이게 올린다.
            "profile",
        )
    }
}
