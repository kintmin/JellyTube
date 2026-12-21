package com.kintmin.domain.edition.rule

/**
 * 출시 버전마다 열리는 기능. 스토어 버전이 무엇을 덜어내는지는 여기 한 곳이 정하고, Android·iOS 에 따로 두지
 * 않는다. 이유는 `docs/experiments/store-edition.md` 다.
 *
 * 상수라서 꺼진 쪽의 분기와 그것만 쓰던 구현은 Android 에서 R8 이 지운다.
 */
object EditionFeatures {

    const val IS_STORE: Boolean = IS_STORE_EDITION

    /** 사용자에게 보이는 앱 이름. 홈 화면 이름과 같은 값을 빌드가 넣는다. */
    const val APP_NAME: String = EDITION_APP_NAME

    const val YOUTUBE: Boolean = !IS_STORE_EDITION

    const val LYRICS_AUTO_ATTACH: Boolean = !IS_STORE_EDITION

    /** 꺼져 있어도 번호는 사용자가 직접 넣는다. */
    const val KARAOKE_NUMBER_SEARCH: Boolean = !IS_STORE_EDITION

    /** 꺼져 있으면 새 버전을 앱을 내려받은 스토어에 묻는다. */
    const val APP_UPDATE_FROM_GITHUB: Boolean = !IS_STORE_EDITION

    const val STEP_COUNT: Boolean = !IS_STORE_EDITION
}
