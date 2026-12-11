package com.kintmin.domain.lyrics.usecase

import com.kintmin.domain.lyrics.repository.LyricsTranslationRepository

class IsLyricsTranslationSupportedUseCase(
    private val lyricsTranslationRepository: LyricsTranslationRepository,
) {

    operator fun invoke(): Boolean = lyricsTranslationRepository.isTranslationSupported()
}
