package com.kintmin.domain.lyrics.usecase

import com.kintmin.domain.lyrics.model.LyricsLine
import com.kintmin.domain.lyrics.model.LyricsVariant
import com.kintmin.domain.lyrics.repository.LyricsTranslationRepository
import com.kintmin.domain.lyrics.rule.hasHangul
import com.kintmin.domain.lyrics.rule.hasKana

/** 이 가사에 만들 만한 변형. 곡의 언어를 사용자의 언어와 비교한다. */
class GetAvailableLyricsVariantsUseCase(
    private val lyricsTranslationRepository: LyricsTranslationRepository,
    private val getLyricsSongLanguage: GetLyricsSongLanguageUseCase,
) {

    suspend operator fun invoke(lines: List<LyricsLine>): Set<LyricsVariant> {
        val text = lines.joinToString("\n") { it.text }
        if (text.isBlank()) return emptySet()
        val songLanguage = getLyricsSongLanguage(lines)
        val userLanguage = lyricsTranslationRepository.getUserLanguage()
        return when {
            // 중국어 간체와 번체는 같은 언어로 본다.
            songLanguage?.substringBefore('-') == userLanguage.substringBefore('-') -> emptySet()
            // 로마자로만 적힌 일본 곡처럼 감지로 언어를 알아낸 곡에는 읽는 법을 붙일 글자가 없다.
            text.hasHangul() || text.hasKana() -> setOf(LyricsVariant.TRANSLATION, LyricsVariant.TRANSLITERATION)
            else -> setOf(LyricsVariant.TRANSLATION)
        }
    }
}
