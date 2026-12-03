import com.kintmin.buildSrc.AppConfiguration
import io.sentry.kotlin.multiplatform.gradle.AppleDependencyProvider

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.atomicfu)
    alias(libs.plugins.sentry.kmp)
    // 형태소 사전 파일을 두 플랫폼에 싣는다.
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.compose)
}

// iosTest 실행 파일이 Sentry 프레임워크를 링크하게 한다. 프레임워크는 Xcode 빌드가 만들어 두므로 먼저 한 번 빌드해야 한다.
sentryKmp {
    autoInstall.apple.provider = AppleDependencyProvider.NONE
    linker.xcodeprojPath = rootProject.file("ios/app/JellyTubeIos.xcodeproj").absolutePath
}

kotlin {
    android {
        namespace = "com.kintmin.data"
        compileSdk = AppConfiguration.COMPILE_SDK
        minSdk = AppConfiguration.MIN_SDK

        // Compose 리소스가 APK 에 실리려면 켜야 한다.
        androidResources { enable = true }

        // AGP KMP 플러그인에서 테스트는 opt-in 이다.
        withHostTestBuilder { }.configure { }
        withDeviceTestBuilder {
            sourceSetTreeName = "test"
        }.configure {
            instrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        }

        optimization {
            consumerKeepRules.apply {
                publish = true
                file("consumer-rules.pro")
            }
        }

        packaging {
            resources {
                excludes += setOf(
                    "META-INF/LICENSE*",
                    "META-INF/NOTICE*"
                )
            }
        }
    }
    // 이 모듈은 klib 만 내놓는다. 프레임워크는 하나여야 해서 조립 모듈이 선언한다.
    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonMain.dependencies {
            api(project(":shared:domain"))
            implementation(project(":shared:file-share"))
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.datetime)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.androidx.datastore.preferences.core)
            implementation(libs.room.runtime)
            implementation(libs.androidx.sqlite.bundled)
            implementation(libs.ktor.client.core)
            implementation(libs.ktor.client.content.negotiation)
            implementation(libs.ktor.serialization.kotlinx.json)
            // 파일 공유 받는 서버(PC 수신·데이터 보내기).
            implementation(libs.ktor.server.core)
            implementation(libs.ktor.server.cio)
            implementation(libs.ktor.server.content.negotiation)
            implementation(libs.koin.core)
            implementation(libs.okio)
            implementation(libs.sentry.kmp)
            implementation(compose.components.resources)
            // 리소스 플러그인이 강제하는 Compose 컴파일러가 요구한다.
            implementation(libs.compose.runtime)
        }

        androidMain.dependencies {
            implementation(libs.ktor.client.android)
            implementation(libs.ktor.client.cio)
            implementation(libs.androidx.datastore.preferences)
            implementation(libs.koin.android)
            implementation(libs.mlkit.translate)
            implementation(libs.mlkit.language.id)
            implementation(libs.androidx.media3.transformer)
        }

        iosMain.dependencies {
            implementation(libs.ktor.client.darwin)
        }

        iosTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
        }

        getByName("androidHostTest") {
            dependencies {
                implementation(libs.junit)
                implementation(libs.kotlinx.coroutines.test)
                implementation(libs.ktor.client.mock)
                implementation(libs.mockk)
                implementation(libs.ktor.server.test.host)
                implementation("com.github.axet:TarsosDSP:2.4-1@jar")
            }
        }

        getByName("androidDeviceTest") {
            dependencies {
                implementation(libs.androidx.test.core)
                implementation(libs.androidx.test.runner)
                implementation(libs.androidx.test.junit)
                implementation(libs.kotlinx.coroutines.test)
            }
        }
    }
}

compose.resources {
    packageOfResClass = "com.kintmin.data.resources"
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    add("kspAndroid", libs.room.compiler)
    add("kspIosArm64", libs.room.compiler)
    add("kspIosSimulatorArm64", libs.room.compiler)
}
