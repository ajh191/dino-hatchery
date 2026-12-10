import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

// 결정(D-320, docs/RELEASE_CHECKLIST.md R-1): v1 은 게스트 전용. gradle.properties 의 dinohatchery.cloudSave 가 false 면
// Google 로그인·클라우드 저장(FN-SYS-003·004)을 빌드에서 뺀다 → Firebase 가 기기에 아무것도 만들지 않고 아무것도 보내지 않는다.
// Firebase·Credential Manager 를 직접 쓰는 코드는 src/cloud/java 에만 있고, 게스트 빌드는 같은 이름의 빈 구현(src/guest/java)을 쓴다.
val cloudSave = providers.gradleProperty("dinohatchery.cloudSave").map(String::toBoolean).getOrElse(false)

// 결정(D-323): release 서명 = Play 업로드 키. 키 파일과 비밀번호는 저장소에 넣지 않고, 저장소 맨 위의
// keystore.properties(gitignore, 모양은 keystore.properties.example)에서 읽는다. 파일이 없으면 release 는 서명 없이 만들어진다
// → 키가 없는 컴퓨터에서도 빌드·테스트는 되고, Play 에 올릴 파일(bundleRelease)만 키가 있는 컴퓨터에서 만든다.
val uploadKeyProperties = rootProject.file("keystore.properties").takeIf { it.exists() }?.let { file ->
    Properties().apply { file.inputStream().use(::load) }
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
        // 결정(D-323): Play 에 올릴 때마다(비공개 테스트 포함) versionCode 를 1 올린다. 한 번 올린 번호는 다시 쓸 수 없다.
        // versionName 은 사람이 보는 이름(설정 5.3): 기능 업데이트 1.1, 고치기만 한 업데이트 1.0.1. 같은 이름으로 다시 올려도 된다.
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // 화면이 로그인·계정 관리를 보여 줄지(D-320).
        buildConfigField("boolean", "CLOUD_SAVE", cloudSave.toString())
    }

    signingConfigs {
        if (uploadKeyProperties != null) {
            create("upload") {
                storeFile = rootProject.file(uploadKeyProperties.getProperty("storeFile"))
                storePassword = uploadKeyProperties.getProperty("storePassword")
                keyAlias = uploadKeyProperties.getProperty("keyAlias")
                keyPassword = uploadKeyProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            // D-323: keystore.properties 가 있을 때만 업로드 키로 서명한다.
            signingConfigs.findByName("upload")?.let { signingConfig = it }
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
        // 5.3 앱 정보의 버전 표시(BuildConfig.VERSION_NAME).
        buildConfig = true
    }
    sourceSets {
        // Room 마이그레이션 연결 테스트(MigrationTestHelper)가 app/schemas 의 스키마 JSON 을 읽는다.
        getByName("androidTest").assets.srcDir("$projectDir/schemas")
        // D-320: 클라우드 저장 구현(Firebase) 또는 게스트 빌드의 빈 구현 중 하나만 컴파일한다.
        // AGP 내장 Kotlin 은 java.srcDir 로 더한 폴더의 .kt 를 컴파일하지 않아서 kotlin 쪽에 더한다.
        getByName("main").kotlin.srcDir(if (cloudSave) "src/cloud/java" else "src/guest/java")
    }
}

// FN-SYS-003·004: Firebase 콘솔에서 받은 app/google-services.json 이 있을 때만 플러그인을 적용한다(docs/FIREBASE_SETUP.md).
// 결정(D-163): 파일이 없어도 빌드되고 게스트로 모든 기능을 할 수 있다. 그때 [Google로 로그인] 은 "지금은 로그인할 수 없어요" 안내만 한다.
// D-320: 게스트 빌드(cloudSave=false)에서는 파일이 있어도 적용하지 않는다.
if (cloudSave && file("google-services.json").exists()) {
    apply(plugin = libs.plugins.google.services.get().pluginId)
}

// 결정(D-324): Play 에 올릴 AAB 에 "(출시 전에 … 넣어요)" 자리 글자가 남지 않게, 방침 주소가 https:// 가 아니면 bundleRelease 를 멈춘다.
// 설정 5.3 이 이 주소를 글자로 보여 준다(D-240). 기기 테스트용 assembleRelease 는 막지 않는다.
val checkPrivacyPolicyUrl = tasks.register("checkPrivacyPolicyUrl") {
    val strings = file("src/main/res/values/strings.xml")
    inputs.file(strings)
    doLast {
        val url = Regex("""<string name="app_info_privacy_value">([^<]*)</string>""")
            .find(strings.readText())?.groupValues?.get(1)
        check(url != null && url.startsWith("https://")) {
            "strings.xml 의 app_info_privacy_value 에 개인정보처리방침 주소(https://...)를 넣어야 Play 용 AAB 를 만들 수 있어요. 지금 값: $url"
        }
    }
}
tasks.matching { it.name == "bundleRelease" }.configureEach { dependsOn(checkPrivacyPolicyUrl) }

ksp {
    // Room 스키마는 마이그레이션 검증을 위해 저장소에 남긴다.
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    // 앱을 켤 때 아이콘 얼굴 + 하늘색 배경 (명세 15-3, D-274).
    implementation(libs.androidx.core.splashscreen)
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
    // D-320: 게스트 빌드(cloudSave=false)에는 넣지 않는다 → 데이터 보안 양식 "수집 없음".
    if (cloudSave) {
        implementation(platform(libs.firebase.bom))
        implementation(libs.firebase.auth)
        implementation(libs.firebase.firestore)
        implementation(libs.kotlinx.coroutines.play.services)
        implementation(libs.androidx.credentials)
        implementation(libs.androidx.credentials.play.services.auth)
        implementation(libs.googleid)
    }

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)

    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.room.testing)
}
