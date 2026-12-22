package com.kintmin.data.engine.translation

import com.kintmin.domain.common.suspendRunCatching
import kotlin.coroutines.cancellation.CancellationException

internal class LyricsTranslator(
    private val engine: LyricsTranslationEngine,
    private val systemLanguageTag: () -> String,
) {

    val isSupported: Boolean get() = engine.isSupported

    /** 시스템 언어로 번역하지 못하면 영어다. */
    suspend fun userLanguage(): String =
        normalizeLanguage(systemLanguageTag()).takeIf { engine.supportsTarget(it) } ?: ENGLISH

    suspend fun detectLanguage(text: String): Result<String?> = suspendRunCatching {
        engine.detectLanguages(listOf(text)).single()?.let(::normalizeLanguage)
    }

    /** [userLanguage] 로 번역한다. */
    suspend fun translate(text: String): Result<String> = suspendRunCatching {
        val lines = text.split("\n")
        val targets = lines.withIndex().filter { it.value.isNotBlank() }
        if (targets.isEmpty()) return@suspendRunCatching text

        val userLanguage = userLanguage()
        val languages = engine.detectLanguages(targets.map { it.value }).map { it?.let(::normalizeLanguage) }
        check(languages.size == targets.size) {
            "언어 감지 결과 줄 수가 다릅니다: 요청 ${targets.size}, 결과 ${languages.size}"
        }

        // 가나 없이 한자만 있는 줄은 일본어 곡이어도 중국어로 감지된다.
        val isJapaneseSong = JAPANESE in languages
        val groups = targets.zip(languages)
            .mapNotNull { (line, language) ->
                when {
                    language == null -> null
                    isJapaneseSong && language in CHINESE -> (line to JAPANESE).takeIf { userLanguage != JAPANESE }
                    language.substringBefore('-') == userLanguage.substringBefore('-') -> null
                    else -> line to language
                }
            }
            .groupBy(keySelector = { it.second }, valueTransform = { it.first })

        val result = lines.toMutableList()
        val failures = groups.mapNotNull { (language, group) ->
            try {
                val translated = engine.translate(group.map { it.value }, language, userLanguage)
                check(translated.size == group.size) {
                    "번역 결과 줄 수가 다릅니다: 요청 ${group.size}, 결과 ${translated.size}"
                }
                group.zip(translated).forEach { (line, translation) -> result[line.index] = translation }
                null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                e
            }
        }
        if (groups.isNotEmpty() && failures.size == groups.size) throw failures.first()
        result.joinToString("\n")
    }
}

private const val ENGLISH = "en"
private const val JAPANESE = "ja"

/** 병음(`zh-Latn`)은 한자 줄이 아니다. */
private val CHINESE = setOf("zh-Hans", "zh-Hant")
