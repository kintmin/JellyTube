import com.kintmin.buildSrc.DeepLinkConstantsSource
import com.kintmin.buildSrc.FileShareConstantsSource
import co.touchlab.skie.configuration.SuspendInterop
import io.sentry.kotlin.multiplatform.gradle.AppleDependencyProvider

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.skie)
    alias(libs.plugins.sentry.kmp)
    alias(libs.plugins.aboutlibraries)
}

/**
 * iOS 프레임워크는 **하나여야 한다** — 둘로 쪼개면 Kotlin/Native 런타임과 Koin 이 분리된다.
 * 그 프레임워크는 `data` 와 `presentation` 을 함께 봐야 하는데 두 모듈은 서로를 모른다.
 */
kotlin {
    listOf(
        iosArm64(),
        iosSimulatorArm64(),
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            // Swift 의 `import shared` 를 유지한다.
            baseName = "shared"
            // 앱 실행 파일에 함께 링크돼야 아카이브가 심볼을 지우고 dSYM 이 하나로 모인다.
            isStatic = true
            // Swift 가 직접 구현·호출하는 타입이 있는 모듈만 export 한다.
            // export 하지 않으면 코드는 프레임워크에 들어가지만 헤더에 나오지 않는다.
            export(project(":shared:domain"))
            export(project(":shared:log"))
            export(project(":shared:data"))
        }
    }

    sourceSets {
        // 전 타깃이 iOS 라 commonMain 은 비워 두고 iosMain 에만 쓴다.
        // UIKit 등 platform.* 인터롭이 필요해 commonMain 에는 코드를 둘 수 없다.
        iosMain.dependencies {
            // export 대상은 api 로 선언해야 한다.
            api(project(":shared:domain"))
            api(project(":shared:log"))
            api(project(":shared:data"))
            api(project(":shared:presentation"))
            implementation(project(":shared:file-share"))

            implementation(libs.koin.core)
            implementation(libs.kotlinx.coroutines.core)
        }

        iosTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}

// Info.plist 는 Xcode 소유라 Manifest 처럼 주입할 수 없다. 어긋나면 iOS 딥링크가 조용히 죽는다.
val expectedAppScheme = DeepLinkConstantsSource.read(rootDir, "APP_SCHEME")
val infoPlistFile = rootProject.file("ios/app/JellyTubeIos/Info.plist")

val verifyDeepLinkScheme = tasks.register("verifyDeepLinkScheme") {
    // 설정 때 꺼낸다. doLast 가 최상위 val 을 바로 읽으면 스크립트를 캡처해 configuration cache 가 버려진다.
    val plist = infoPlistFile
    val appScheme = expectedAppScheme
    inputs.file(plist)
    inputs.property("appScheme", appScheme)
    doLast {
        val registered = plist.readText()
            .substringAfter("<key>CFBundleURLSchemes</key>", "")
            .substringAfter("<array>", "")
            .substringBefore("</array>", "")
        check("<string>$appScheme</string>" in registered) {
            "Info.plist 의 CFBundleURLSchemes 에 '$appScheme' 가 없다 — " +
                "DeepLinkConstants.APP_SCHEME 과 맞춘다."
        }
    }
}

// 같은 이유로 mDNS 서비스 타입도 대조한다. plist 는 끝의 점 없이 적는다.
val expectedBonjourServices = listOf("NSD_SERVICE_TYPE", "MIGRATION_NSD_SERVICE_TYPE")
    .map { FileShareConstantsSource.read(rootDir, it).removeSuffix(".") }
    .toSet()

val verifyBonjourServices = tasks.register("verifyBonjourServices") {
    val plist = infoPlistFile
    val services = expectedBonjourServices
    inputs.file(plist)
    inputs.property("bonjourServices", services.sorted())
    doLast {
        val registered = Regex("<string>([^<]*)</string>").findAll(
            plist.readText()
                .substringAfter("<key>NSBonjourServices</key>", "")
                .substringAfter("<array>", "")
                .substringBefore("</array>", ""),
        ).map { it.groupValues[1] }.toSet()
        check(registered == services) {
            "Info.plist 의 NSBonjourServices $registered 가 FileShareConstants 의 서비스 타입 " +
                "$services 와 다르다 — 상수에 맞춘다."
        }
    }
}

tasks.named("check") { dependsOn(verifyDeepLinkScheme, verifyBonjourServices) }

// Sentry Cocoa 는 Xcode 프로젝트가 SPM 으로 든다(버전은 KMP SDK 호환표에 맞춘다).
// 기본값으로 돌리면 플러그인도 SwiftPM 으로 설치해 Sentry 가 두 벌 링크된다.
sentryKmp {
    autoInstall.apple.provider = AppleDependencyProvider.NONE
    linker.xcodeprojPath = rootProject.file("ios/app/JellyTubeIos.xcodeproj").absolutePath
}

// Kotlin object 는 Swift 에 static `shared` 로 나와 프레임워크 이름 `shared` 와 겹친다. SKIE 의 suspend
// 래퍼가 그 안에서 모듈을 `shared.` 로 부르므로 Swift 6.4 부터 컴파일이 깨진다. Swift 가 쓰지 않는 타입이다.
skie {
    features {
        group("com.kintmin.domain.audio_media.rule.ParallelDownloader") {
            SuspendInterop.Enabled(false)
        }
    }
}
