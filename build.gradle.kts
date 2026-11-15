// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
    // AGP 9 built-in Kotlin: app 모듈에 적용하지 않고 KGP 버전 고정용으로만 선언한다.
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.hilt) apply false
    // app/google-services.json 이 있을 때만 app 모듈에 적용한다(app/build.gradle.kts).
    alias(libs.plugins.google.services) apply false
}
