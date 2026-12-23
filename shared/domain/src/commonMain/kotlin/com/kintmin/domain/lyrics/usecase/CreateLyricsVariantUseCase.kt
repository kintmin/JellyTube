package com.kintmin.domain.lyrics.usecase

import com.kintmin.domain.audio_media.repository.AudioMediaRepository
import com.kintmin.domain.common.suspendRunCatching
import com.kintmin.domain.lyrics.model.LyricsVariant
import com.kintmin.domain.lyrics.repository.LyricsTranslationRepository
import com.kintmin.log.AppLog
import com.kintmin.log.model.ErrorLog

/**
 * 원본 가사로부터 번역/음차 변형 파일을 생성해 저장한다.
 * 원본을 파싱해 텍스트만 엔진에 넘기고, 결과를 원본 타임스탬프와 정렬해 다시 직렬화한다.
 * 원본이 싱크(LRC)면 타임스탬프를 유지해 LRC 로, 비싱크면 일반 텍스트로 저장한다.
 */
class CreateLyricsVariantUseCase(
    private val audioMediaRepository: AudioMediaRepository,
    private val lyricsTranslationRepository: LyricsTranslationRepository,
    private val getLyricsSongLanguage: GetLyricsSongLanguageUseCase,
    private val parseLyricsUseCase: ParseLyricsUseCase,
    private val serializeLyricsUseCase: SerializeLyricsUseCase,
    private val appLog: AppLog,
) {
    suspend operator fun invoke(
        audioMediaId: Int,
        lyricFileFullPath: String,
        variant: LyricsVariant,
        /** 받을 때 자동으로 만든 것은 false — 받은 곡이 모두 '고친 가사' 에 뜨지 않게 한다. */
        isUserEdit: Boolean,
    ): Result<Unit> = suspendRunCatching {
        val rawLyrics = audioMediaRepository.getLyrics(lyricFileFullPath).getOrThrow()
        val parsedLines = parseLyricsUseCase(rawLyrics)
        if (parsedLines.all { it.text.isBlank() }) error("변환할 가사가 없습니다.")

        val sourceText = parsedLines.joinToString("\n") { it.text }
        val convertedText = when (variant) {
            LyricsVariant.TRANSLATION ->
                lyricsTranslationRepository.translate(sourceText, getLyricsSongLanguage(parsedLines)).getOrThrow()

            LyricsVariant.TRANSLITERATION ->
                lyricsTranslationRepository.transliterate(sourceText).getOrThrow()
        }

        // 엔진 결과를 원본 줄 순서에 맞춰 정렬한다. (줄 수가 어긋나면 비운다)
        val convertedLines = convertedText.split("\n")
        // 원문과 같은 줄은 화면에 같은 글이 두 번 나오지 않게 비운다.
        val variantLines = parsedLines.mapIndexed { index, line ->
            line.copy(text = convertedLines.getOrNull(index)?.takeIf { it.trim() != line.text }.orEmpty())
        }
        // 빈 결과가 이미 만들어 둔 것을 덮지 않게 한다.
        if (variantLines.all { it.text.isBlank() }) error("원문에서 바뀐 줄이 없습니다.")

        val synced = parsedLines.any { it.timeMs != null }
        val outputText = if (synced) {
            serializeLyricsUseCase(variantLines)
        } else {
            variantLines.joinToString("\n") { it.text }
        }

        audioMediaRepository.saveVariantLyrics(lyricFileFullPath, variant, outputText).getOrThrow()
        if (isUserEdit) {
            audioMediaRepository.markLyricsEdited(audioMediaId).onFailure {
                appLog.sendErrorLog(ErrorLog("CreateLyricsVariant", "고친 시각 기록 실패: id=$audioMediaId", it))
            }
        }
    }
}
