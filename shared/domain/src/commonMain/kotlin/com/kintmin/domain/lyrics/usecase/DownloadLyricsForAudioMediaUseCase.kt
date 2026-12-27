package com.kintmin.domain.lyrics.usecase

import com.kintmin.domain.audio_media.usecase.BuildSongSearchQueryUseCase
import com.kintmin.domain.audio_track.repository.AudioTrackRepository
import com.kintmin.domain.common.suspendRunCatching
import com.kintmin.domain.edition.rule.EditionFeatures
import com.kintmin.domain.lyrics.model.LyricsVariant
import com.kintmin.domain.secret_mode.rule.secretAudioMediaJudge
import com.kintmin.log.AppLog
import com.kintmin.log.model.DebugLog
import kotlin.math.abs

/**
 * 음원 다운로드 후 가사를 자동으로 확보한다. 실패는 화면에 띄우지 않고 로그로만 남긴다.
 *
 * 흐름:
 * 1. 제목으로 검색어를 만들어 가사를 검색한다.
 * 2. 정렬 순으로, 길이 오차 1초 이내이고 곡명이 제목에 들어 있는 첫 건을 고른다. 없으면 조용히 종료한다.
 * 3. 고른 가사를 음원에 적용한다.
 * 4. 적용된 가사에 만들 만한 번역·음차 파일을 바로 생성한다.
 *
 * **비밀 곡은 1번에 들어가지도 않는다.** 받는 경로가 플랫폼마다 따로 있어 여기서 한 번만 막는다.
 */
class DownloadLyricsForAudioMediaUseCase(
    private val audioTrackRepository: AudioTrackRepository,
    private val buildSongSearchQuery: BuildSongSearchQueryUseCase,
    private val searchLyrics: SearchLyricsUseCase,
    private val sortLyricsSearchResults: SortLyricsSearchResultsUseCase,
    private val matchLyricsTrackName: MatchLyricsTrackNameUseCase,
    private val applyLyricsToAudioMedia: ApplyLyricsToAudioMediaUseCase,
    private val parseLyrics: ParseLyricsUseCase,
    private val getAvailableLyricsVariants: GetAvailableLyricsVariantsUseCase,
    private val createLyricsVariant: CreateLyricsVariantUseCase,
    private val appLog: AppLog,
) {
    suspend operator fun invoke(
        audioMediaId: Int,
        title: String,
        targetDurationSeconds: Double?,
    ): Result<Unit> = suspendRunCatching {
        if (!EditionFeatures.LYRICS_AUTO_ATTACH) return@suspendRunCatching
        // 검색어가 곡 제목이라, 묻는 것 자체가 숨긴 것을 기기 밖으로 내보내는 일이 된다.
        if (audioTrackRepository.secretAudioMediaJudge(appLog)(audioMediaId)) {
            return@suspendRunCatching log("비밀 곡이라 가사를 찾지 않음: id=$audioMediaId")
        }
        val query = buildSongSearchQuery(title)
        val results = searchLyrics(query).getOrNull().orEmpty()

        if (targetDurationSeconds == null) return@suspendRunCatching
        // 길이만으로는 아티스트명으로 걸린 비슷한 길이의 다른 곡을 거르지 못한다.
        val picked = sortLyricsSearchResults(results, title, targetDurationSeconds)
            .firstOrNull {
                !(it.plainLyrics.isNullOrBlank() && it.syncedLyrics.isNullOrBlank()) &&
                    it.duration != null && abs(it.duration - targetDurationSeconds) <= 1.0 &&
                    matchLyricsTrackName(title, it.trackName)
            } ?: return@suspendRunCatching log("맞는 가사 없음: id=$audioMediaId (검색 ${results.size}건)")

        val lyricFileFullPath = applyLyricsToAudioMedia(
            audioMediaId = audioMediaId,
            isUserEdit = false,
            plainLyrics = picked.plainLyrics,
            syncedLyrics = picked.syncedLyrics,
        ).getOrThrow()

        val sourceLyrics = picked.syncedLyrics ?: picked.plainLyrics.orEmpty()
        val variants = getAvailableLyricsVariants(parseLyrics(sourceLyrics))

        if (LyricsVariant.TRANSLATION in variants) {
            createLyricsVariant(audioMediaId, lyricFileFullPath, LyricsVariant.TRANSLATION, isUserEdit = false)
                .onFailure { log("번역 만들기 실패: id=$audioMediaId ${it.message ?: it::class.simpleName}") }
        }
        if (LyricsVariant.TRANSLITERATION in variants) {
            createLyricsVariant(audioMediaId, lyricFileFullPath, LyricsVariant.TRANSLITERATION, isUserEdit = false)
                .onFailure { log("음차 만들기 실패: id=$audioMediaId ${it.message ?: it::class.simpleName}") }
        }
    }.onFailure {
        log("가사 자동 적용 실패: id=$audioMediaId ${it.message ?: it::class.simpleName}")
    }

    private fun log(message: String) = appLog.sendDebugLog(DebugLog(LOG_TAG, message))
}

private const val LOG_TAG = "DownloadLyricsForAudioMedia"
