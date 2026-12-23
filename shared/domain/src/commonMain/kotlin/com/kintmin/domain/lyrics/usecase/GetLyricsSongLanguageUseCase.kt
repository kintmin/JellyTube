package com.kintmin.domain.lyrics.usecase

import com.kintmin.domain.lyrics.model.LyricsLine
import com.kintmin.domain.lyrics.repository.LyricsTranslationRepository
import com.kintmin.domain.lyrics.rule.hasHangul
import com.kintmin.domain.lyrics.rule.hasKana

/**
 * 곡의 언어 하나. 모르면 null 이다.
 * 영어가 섞인 한국어·일본어 곡이 많아, 글자로 알 수 있으면 언어 감지보다 먼저 본다.
 */
class GetLyricsSongLanguageUseCase(
    private val lyricsTranslationRepository: LyricsTranslationRepository,
) {

    suspend operator fun invoke(lines: List<LyricsLine>): String? {
        val text = lines.joinToString("\n") { it.text }
        return when {
            text.isBlank() -> null
            text.hasHangul() -> KOREAN
            text.hasKana() -> JAPANESE
            else -> lyricsTranslationRepository.detectLanguage(text).getOrNull()
        }
    }
}

private const val KOREAN = "ko"
private const val JAPANESE = "ja"
