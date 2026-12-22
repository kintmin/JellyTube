package com.kintmin.buildSrc

object AppConfiguration {
    const val APPLICATION_ID = "com.kintmin.jellytube"
    const val RELEASE_APP_NAME = "JellyTube"
    const val DEBUG_APP_NAME = "JellyTube(개발)"
    // 기기에 깔린 release 앱을 덮어쓰거나 테스트가 끝난 뒤 지우지 않게 측정용 빌드는 다른 앱으로 깐다.
    const val PERF_APPLICATION_ID_SUFFIX = ".perf"
    const val PERF_APP_NAME = "JellyTube(성능측정)"
    // CMP 1.12.2 가 끌어오는 androidx compose 1.12.1 이 compileSdk 37 이상을 요구한다.
    // compileSdk 는 컴파일 전용이라 런타임 동작(targetSdk)과 무관하다.
    const val COMPILE_SDK = 37
    const val TARGET_SDK = 36
    const val MIN_SDK = 26
    // 감상모드 이펙트의 Rust 라이브러리를 cargo-ndk 로 빌드할 때 쓰는 NDK. CI 가 이 줄을 읽어 설치한다.
    const val NDK_VERSION = "30.0.16248370"
    const val VERSION_CODE = 41
    const val VERSION_NAME = "2.2.1"
    // MSI 는 숫자 세 마디만 받고 앞 두 마디는 255 이하다. 올리지 않으면 업그레이드 설치가 안 된다.
    const val DESKTOP_VERSION_NAME = "1.0.3"
    // iOS dSYM 은 Gradle 밖에서 올리므로 CI 가 이 두 줄을 읽는다.
    const val SENTRY_ORG = "kintmin-personal"
    const val SENTRY_PROJECT = "jellytube"
}

/**
 * 매크로벤치마크가 부하 상태를 만드는 입구의 계약. 앱 모듈이 구현하고 benchmark 모듈이 부르는데
 * 두 모듈은 서로를 의존하지 않아, 양쪽이 각자 BuildConfig 로 받아 간다.
 */
object BenchmarkSeedContract {
    const val ACTIVITY = "${AppConfiguration.APPLICATION_ID}.benchmark_seed.BenchmarkSeedActivity"
    const val EXTRA_TRACK_COUNT = "trackCount"
    /** 시드가 끝났음을 UI Automator 에 알리는 화면 텍스트의 접두어. 뒤에 딥링크 주소가 붙는다. */
    const val STATUS_DONE = "SEED_DONE"
    /** 시드한 곡의 제목 접두어. 부르는 쪽은 이것으로 목록이 실제로 채워졌는지 본다. */
    const val TRACK_TITLE_PREFIX = "벤치마크 곡"
}

// xml 사용되는 것 확인
object ManifestPlaceholdersKey {
    const val APP_LABEL = "appLabel"
    const val APP_ICON = "appIcon"
    const val APP_ROUND_ICON = "appRoundIcon"
    const val DEEP_LINK_SCHEME = "deepLinkScheme"
    const val DEEP_LINK_HOST = "deepLinkHost"
}

// gradle에 있는 gradle.properties 나 루트에 있는 local.properties 참고
object PropertyName {
    const val STORE_FILE = "JELLY_TUBE_KEYSTORE_FILE"
    const val STORE_PASSWORD = "JELLY_TUBE_KEYSTORE_PASSWORD"
    const val KEY_ALIAS = "JELLY_TUBE_KEY_ALIAS"
    const val KEY_PASSWORD = "JELLY_TUBE_KEY_PASSWORD"
    const val SENTRY_AUTH_TOKEN = "JELLY_TUBE_SENTRY_AUTH_TOKEN"
}

object SigningConfigName {
    const val RELEASE = "release"
}