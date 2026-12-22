package com.kintmin.data.engine.translation

import com.kintmin.data.bridge.IosLyricsTranslatorBridge
import platform.NaturalLanguage.NLLanguageRecognizer
import platform.NaturalLanguage.NLLanguageUndetermined

internal class IosLyricsTranslationEngine(
    private val bridge: IosLyricsTranslatorBridge,
) : LyricsTranslationEngine {

    override val isSupported: Boolean = true

    override suspend fun supportsTarget(language: String): Boolean =
        bridge.supportedTranslationLanguages().any { normalizeLanguage(it) == language }

    override suspend fun detectLanguages(texts: List<String>): List<String?> =
        texts.map { text ->
            NLLanguageRecognizer.dominantLanguageForString(text)?.takeUnless { it == NLLanguageUndetermined }
        }

    override suspend fun translate(lines: List<String>, source: String, target: String): List<String> =
        bridge.translateLyrics(lines, source, target)
}
