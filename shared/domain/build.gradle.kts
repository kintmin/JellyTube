import com.kintmin.buildSrc.AppConfiguration
import com.kintmin.buildSrc.AppEdition
import com.kintmin.buildSrc.GenerateEditionSourceTask
import com.kintmin.buildSrc.releaseAppName

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.atomicfu)
}

val appEdition = AppEdition.parse(providers.gradleProperty(AppEdition.PROPERTY).orNull)
val generateEditionSource = tasks.register<GenerateEditionSourceTask>("generateEditionSource") {
    storeEdition.set(appEdition == AppEdition.STORE)
    appName.set(appEdition.releaseAppName())
    outputDir.set(layout.buildDirectory.dir("generated/edition/commonMain/kotlin"))
}

kotlin {
    android {
        namespace = "com.kintmin.domain"
        compileSdk = AppConfiguration.COMPILE_SDK
        minSdk = AppConfiguration.MIN_SDK

        // AGP KMP 플러그인에서 호스트(단위) 테스트는 opt-in 이다.
        withHostTestBuilder { }.configure { }
    }
    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonMain {
            kotlin.srcDir(generateEditionSource)
        }
        commonMain.dependencies {
            api(project(":shared:log"))
            api(project(":shared:music-theory"))
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.datetime)
            implementation(libs.koin.core)
        }
        getByName("androidHostTest") {
            dependencies {
                implementation(libs.junit)
                implementation(libs.mockk)
                implementation(libs.kotlinx.coroutines.test)
            }
        }
    }
}
