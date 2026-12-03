package com.kintmin.data.transliteration

import com.kintmin.data.resources.Res
import okio.Buffer
import okio.GzipSource
import okio.buffer

/** `scripts/build-ipadic-dictionary.py` 가 만든 파일. 앱 번들에는 압축된 채로 싣는다. */
internal suspend fun loadIpadicDictionary(): ByteArray =
    GzipSource(Buffer().write(Res.readBytes("files/ipadic.bin.gz"))).buffer().use { it.readByteArray() }
