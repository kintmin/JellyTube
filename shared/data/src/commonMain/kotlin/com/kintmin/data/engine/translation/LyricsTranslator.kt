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

    /**
     * [userLanguage] 로 번역한다. [sourceLanguage] 를 알면 모든 줄을 그 언어로 넘긴다 — 영어가 섞인 줄은
     * 줄마다 감지하면 엉뚱한 언어로 판정된다.
     */
    suspend fun translate(text: String, sourceLanguage: String?): Result<String> = suspendRunCatching {
        val lines = text.split("\n")
        val targets = lines.withIndex().filter { it.value.isNotBlank() }
        if (targets.isEmpty()) return@suspendRunCatching text

        val userLanguage = userLanguage()
        val languages = if (sourceLanguage != null) {
            List(targets.size) { sourceLanguage }
        } else {
            engine.detectLanguages(targets.map { it.value }).map { it?.let(::normalizeLanguage) }
        }
        check(languages.size == targets.size) {
            "언어 감지 결과 줄 수가 다릅니다: 요청 ${targets.size}, 결과 ${languages.size}"
        }

        val groups = targets.zip(languages)
            .mapNotNull { (line, language) ->
                when {
                    language == null -> null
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
