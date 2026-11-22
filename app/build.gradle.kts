plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

android {
    namespace = "com.dinohatchery"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.dinohatchery"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // FN-SHOP-004: Play Console 의 라이선스 키(Base64 RSA 공개 키)로 구매 서명을 확인한다(docs/BILLING_SETUP.md).
        // 결정(D-238): 키는 저장소에 넣지 않고 local.properties 의 play.licenseKey 에서 읽는다. 없으면 빈 값 = 서명 검사 생략.
        val licenseKey = rootProject.file("local.properties").takeIf { it.exists() }
            ?.readLines()
            ?.firstOrNull { it.startsWith("play.licenseKey=") }
            ?.substringAfter("=")
            ?.trim()
            .orEmpty()
        buildConfigField("String", "PLAY_LICENSE_KEY", "\"$licenseKey\"")
    }

    buildTypes {
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    sourceSets {
        // Room 마이그레이션 연결 테스트(MigrationTestHelper)가 app/schemas 의 스키마 JSON 을 읽는다.
        getByName("androidTest").assets.srcDir("$projectDir/schemas")
    }
}

// FN-SYS-003·004: Firebase 콘솔에서 받은 app/google-services.json 이 있을 때만 플러그인을 적용한다(docs/FIREBASE_SETUP.md).
// 결정(D-163): 파일이 없어도 빌드되고 게스트로 모든 기능을 할 수 있다. 그때 [Google로 로그인] 은 "지금은 로그인할 수 없어요" 안내만 한다.
if (file("google-services.json").exists()) {
    apply(plugin = libs.plugins.google.services.get().pluginId)
}

ksp {
    // Room 스키마는 마이그레이션 검증을 위해 저장소에 남긴다.
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    // 앱 전체가 화면에 보이는지(배경 음악 멈춤, 앱을 보고 있을 땐 부화 알림 생략).
    implementation(libs.androidx.lifecycle.process)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    implementation(libs.androidx.navigation.compose)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)
    implementation(libs.androidx.hilt.work)
    ksp(libs.androidx.hilt.compiler)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.work.runtime.ktx)

    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)

    // FN-SYS-003·004: Sign in with Google(Credential Manager) → Firebase Auth, 클라우드 저장(Firestore).
    // 분석(Analytics)·광고 SDK 는 넣지 않는다(명세 9절).
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    implementation(libs.kotlinx.coroutines.play.services)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services.auth)
    implementation(libs.googleid)

    // FN-SHOP-004 유료 다이아: Google Play 결제만 쓴다(명세 9절).
    implementation(libs.android.billing.ktx)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)

    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.room.testing)
}
