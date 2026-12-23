package com.kintmin.data.device

import platform.Foundation.NSLocale
import platform.Foundation.preferredLanguages

// `NSLocale.currentLocale` 의 언어는 앱이 지원한다고 선언한 언어로 바뀌어 나온다.
internal actual fun systemLanguageTag(): String = NSLocale.preferredLanguages.firstOrNull() as? String ?: "en"
