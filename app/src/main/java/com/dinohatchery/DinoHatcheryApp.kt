package com.dinohatchery

import android.app.Application
import android.util.Log
import com.dinohatchery.core.coroutine.ApplicationScope
import com.dinohatchery.data.local.seed.InitialDataSeeder
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class DinoHatcheryApp : Application() {

    @Inject
    lateinit var initialDataSeeder: InitialDataSeeder

    @Inject
    @ApplicationScope
    lateinit var applicationScope: CoroutineScope

    override fun onCreate() {
        super.onCreate()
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
        }
    }

    private companion object {
        const val TAG = "DinoHatcheryApp"
    }
}
