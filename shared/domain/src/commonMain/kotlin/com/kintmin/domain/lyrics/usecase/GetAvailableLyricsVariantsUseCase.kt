package com.kintmin.domain.lyrics.usecase

import com.kintmin.domain.lyrics.model.LyricsLine
import com.kintmin.domain.lyrics.model.LyricsVariant
import com.kintmin.domain.lyrics.repository.LyricsTranslationRepository
import com.kintmin.domain.lyrics.rule.hasHangul
import com.kintmin.domain.lyrics.rule.hasKana

/**
 * 이 가사에 만들 만한 변형. 곡의 언어를 하나로 정해 사용자의 언어와 비교한다.
 * 영어가 섞인 한국어·일본어 곡이 많아, 글자로 알 수 있으면 언어 감지보다 먼저 본다.
 */
class GetAvailableLyricsVariantsUseCase(
    private val lyricsTranslationRepository: LyricsTranslationRepository,
) {

    suspend operator fun invoke(lines: List<LyricsLine>): Set<LyricsVariant> {
        val text = lines.joinToString("\n") { it.text }
        if (text.isBlank()) return emptySet()
        val readable = when {
            text.hasHangul() -> KOREAN
            text.hasKana() -> JAPANESE
            else -> null
        }
        val songLanguage = readable ?: lyricsTranslationRepository.detectLanguage(text).getOrNull()
        val userLanguage = lyricsTranslationRepository.getUserLanguage()
        return when {
            // 중국어 간체와 번체는 같은 언어로 본다.
            songLanguage?.substringBefore('-') == userLanguage.substringBefore('-') -> emptySet()
            readable != null -> setOf(LyricsVariant.TRANSLATION, LyricsVariant.TRANSLITERATION)
            else -> setOf(LyricsVariant.TRANSLATION)
        }
    }
}

private const val KOREAN = "ko"
private const val JAPANESE = "ja"
