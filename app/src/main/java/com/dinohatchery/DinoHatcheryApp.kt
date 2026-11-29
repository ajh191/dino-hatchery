package com.dinohatchery

import android.app.Application
import android.util.Log
import androidx.hilt.work.HiltWorkerFactory
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.work.Configuration
import com.dinohatchery.core.coroutine.ApplicationScope
import com.dinohatchery.core.notification.ExpeditionNotifier
import com.dinohatchery.core.notification.HatchReadyNotifier
import com.dinohatchery.core.sound.SoundEffectsListener
import com.dinohatchery.data.auth.AuthRepository
import com.dinohatchery.data.local.seed.InitialDataSeeder
import com.dinohatchery.data.sync.SyncManager
import com.dinohatchery.domain.affection.AffectionTracker
import com.dinohatchery.domain.mission.MissionEventCollector
import com.dinohatchery.domain.usecase.RescheduleExpeditionNotificationsUseCase
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 결정: WorkManager 는 기본 자동 초기화를 끄고(AndroidManifest) 여기서 Hilt 작업 팩토리로 초기화한다
 * → 알림 작업(HatchReadyWorker)이 UseCase 를 주입받을 수 있다.
 */
@HiltAndroidApp
class DinoHatcheryApp : Application(), Configuration.Provider {

    @Inject
    lateinit var initialDataSeeder: InitialDataSeeder

    @Inject
    @ApplicationScope
    lateinit var applicationScope: CoroutineScope

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var hatchReadyNotifier: HatchReadyNotifier

    @Inject
    lateinit var expeditionNotifier: ExpeditionNotifier

    @Inject
    lateinit var rescheduleExpeditionNotifications: RescheduleExpeditionNotificationsUseCase

    @Inject
    lateinit var syncManager: SyncManager

    @Inject
    lateinit var missionEventCollector: MissionEventCollector

    @Inject
    lateinit var soundEffectsListener: SoundEffectsListener

    @Inject
    lateinit var affectionTracker: AffectionTracker

    /** 계정 상태. 연결 테스트(androidTest)가 시작 화면을 건너뛰려고 게스트로 정할 때도 쓴다. */
    @Inject
    lateinit var authRepository: AuthRepository

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).build()

    override fun onCreate() {
        super.onCreate()
        // FN-ECON-002: 게임 이벤트(부화·러닝·운석·퀴즈·탐험·도감·능력)로 일일 미션 진행을 센다. 화면보다 먼저 듣기 시작한다.
        missionEventCollector.start(applicationScope)
        // 명세 16-2 함께 놀기: 러닝·운석·탐험이 끝나면 함께 한 공룡의 호감도를 올린다(게임 코드는 이벤트만 보낸다).
        affectionTracker.start(applicationScope)
        // 명세 14절: 게임 이벤트 → 효과음·징글·울음소리. 기능 코드는 이벤트만 보내고 소리는 이 한 곳에서 정한다(D-258).
        // 결정(D-258): 메인 스레드에서 듣는다 → 메인에서 보낸 이벤트(탭 등)는 스레드를 오가지 않고 바로 소리가 난다.
        soundEffectsListener.start(CoroutineScope(applicationScope.coroutineContext + Dispatchers.Main.immediate))
        // 기기 설정의 알림 목록에 "알 부화 알림"·"탐험 알림" 이 보이도록 채널을 미리 만든다.
        runCatching { hatchReadyNotifier.ensureChannel() }
        runCatching { expeditionNotifier.ensureChannel() }
        // 최초 실행이면 신규 유저 초기 상태를 넣는다. 이미 들어가 있으면 아무것도 하지 않는다.
        // 화면은 Room Flow 를 구독하므로 시드가 커밋되는 순간 자동으로 채워진다.
        applicationScope.launch {
            try {
                initialDataSeeder.seedIfNeeded()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // 결정: 시드 실패(저장 공간 부족 등)로 앱을 죽이지 않는다. 트랜잭션이 롤백됐으니 다음 실행 때 다시 시도한다.
                Log.e(TAG, "초기 데이터 시드 실패", e)
            }
            // FN-SHOP-003: 진행 중인 탐험의 완료 알림을 다시 맞춘다(백업·기록 복원으로 예약이 없는 탐험도 알림이 오게, D-153).
            try {
                rescheduleExpeditionNotifications()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "탐험 알림 다시 예약 실패", e)
            }
        }
        // FN-SYS-004: 주요 이벤트 5초 디바운스 업로드 + 앱이 화면에서 사라질 때(ON_STOP) 업로드. 로그인 상태에서만 올린다.
        syncManager.start()
        ProcessLifecycleOwner.get().lifecycle.addObserver(
            object : DefaultLifecycleObserver {
                override fun onStop(owner: LifecycleOwner) = syncManager.onAppStopped()
            },
        )
    }

    private companion object {
        const val TAG = "DinoHatcheryApp"
    }
}
