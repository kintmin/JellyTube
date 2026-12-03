package com.kintmin.presentation.ui.thumbnail_edit.palette

/** 채널 칸에 들어갈 수 있는 글자만 남긴다 — 숫자 세 자리까지. */
internal fun filterChannelText(raw: String): String = raw.filter { it in '0'..'9' }.take(3)

/** 비어 있으면 null — 확정하지 않고 이전 값을 지킨다. 255 를 넘으면 255 로 자른다. */
internal fun parseChannel(text: String): Int? = text.toIntOrNull()?.coerceIn(0, 255)

/** HEX 칸에 들어갈 수 있는 글자만 남긴다. `#` 을 붙여 넣어도 걸러지고, 여섯 자리까지다. */
internal fun filterHexText(raw: String): String =
    raw.filter { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }.uppercase().take(HEX_LENGTH)

/** 여섯 자리가 다 찼을 때만 색이 된다. 알파는 늘 불투명이다. */
internal fun parseHex(text: String): Int? {
    if (text.length != HEX_LENGTH) return null
    return text.toIntOrNull(radix = 16)?.let { it or OPAQUE_ALPHA }
}

internal fun hexOf(argb: Int): String =
    (argb and 0xFFFFFF).toString(radix = 16).uppercase().padStart(HEX_LENGTH, '0')

private const val HEX_LENGTH = 6
