package com.kintmin.data.device

import java.util.Locale

// `Locale.language` 는 `iw`·`in` 같은 옛 코드를 줄 수 있다.
internal actual fun systemLanguageTag(): String = Locale.getDefault().toLanguageTag()
