package com.kintmin.domain.lyrics.usecase

import org.junit.Assume.assumeTrue
import com.kintmin.domain.edition.rule.EditionFeatures
import com.kintmin.domain.audio_media.usecase.BuildSongSearchQueryUseCase
import com.kintmin.domain.audio_track.repository.AudioTrackRepository
import com.kintmin.domain.lyrics.model.LyricsSearchResult
import com.kintmin.domain.lyrics.model.LyricsVariant
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Test

class DownloadLyricsForAudioMediaUseCaseTest {

    private val searchLyrics = mockk<SearchLyricsUseCase>()
    private val applyLyrics = mockk<ApplyLyricsToAudioMediaUseCase>()
    private val createVariant = mockk<CreateLyricsVariantUseCase>()
    private var availableVariants = emptySet<LyricsVariant>()
    private val audioTrackRepository = mockk<AudioTrackRepository> {
        every { getSecretAudioMediaIdListFlow() } returns flowOf(emptyList())
    }

    private val lyricPath = "/lyrics/x.lrc"

    private val matchTrackName = MatchLyricsTrackNameUseCase(BuildSongSearchQueryUseCase())

    private val useCase = DownloadLyricsForAudioMediaUseCase(
        audioTrackRepository = audioTrackRepository,
        buildSongSearchQuery = BuildSongSearchQueryUseCase(),
        searchLyrics = searchLyrics,
        sortLyricsSearchResults = SortLyricsSearchResultsUseCase(matchTrackName),
        matchLyricsTrackName = matchTrackName,
        applyLyricsToAudioMedia = applyLyrics,
        parseLyrics = ParseLyricsUseCase(),
        getAvailableLyricsVariants = mockk { coEvery { this@mockk(any()) } answers { availableVariants } },
        createLyricsVariant = createVariant,
        appLog = mockk(relaxed = true),
    )

    private fun result(
        duration: Double?,
        plain: String?,
        synced: String?,
        trackName: String? = "곡",
    ) = LyricsSearchResult(
        id = 1,
        trackName = trackName,
        artistName = null,
        albumName = null,
        duration = duration,
        plainLyrics = plain,
        syncedLyrics = synced,
    )

    private fun stubApplyAndVariant() {
        coEvery { applyLyrics(any(), any(), any(), any(), any(), any(), any()) } returns Result.success(lyricPath)
        coEvery { createVariant(any(), any(), any(), any()) } returns Result.success(Unit)
    }

    @Test
    fun `만들 만한 변형이 없으면 가사만 적용한다`() = runTest {
        assumeTrue(EditionFeatures.LYRICS_AUTO_ATTACH)
        coEvery { searchLyrics(any()) } returns Result.success(
            listOf(result(duration = 200.0, plain = "안녕", synced = "[00:01.00] 안녕하세요"))
        )
        stubApplyAndVariant()

        val r = useCase(audioMediaId = 1, title = "곡", targetDurationSeconds = 200.0)

        assertTrue(r.isSuccess)
        coVerify(exactly = 1) { applyLyrics(any(), false, any(), any(), any(), any(), any()) }
        coVerify(exactly = 0) { createVariant(any(), any(), any(), any()) }
    }

    @Test
    fun `길이가 크게 다르면 적용하지 않는다`() = runTest {
        coEvery { searchLyrics(any()) } returns Result.success(
            listOf(result(duration = 230.0, plain = "hello", synced = null))
        )
        stubApplyAndVariant()

        val r = useCase(audioMediaId = 1, title = "곡", targetDurationSeconds = 200.0)

        assertTrue(r.isSuccess)
        coVerify(exactly = 0) { applyLyrics(any(), any(), any(), any(), any(), any(), any()) }
    }

    @Test
    fun `번역만 만들 만하면 번역만 생성한다`() = runTest {
        assumeTrue(EditionFeatures.LYRICS_AUTO_ATTACH)
        availableVariants = setOf(LyricsVariant.TRANSLATION)
        coEvery { searchLyrics(any()) } returns Result.success(
            listOf(result(duration = 200.0, plain = "hello world", synced = null))
        )
        stubApplyAndVariant()

        val r = useCase(audioMediaId = 1, title = "곡", targetDurationSeconds = 200.0)

        assertTrue(r.isSuccess)
        coVerify(exactly = 1) { createVariant(any(), lyricPath, LyricsVariant.TRANSLATION, false) }
        coVerify(exactly = 0) { createVariant(any(), any(), LyricsVariant.TRANSLITERATION, false) }
    }

    @Test
    fun `번역과 음차를 만들 만하면 모두 생성한다`() = runTest {
        assumeTrue(EditionFeatures.LYRICS_AUTO_ATTACH)
        availableVariants = setOf(LyricsVariant.TRANSLATION, LyricsVariant.TRANSLITERATION)
        coEvery { searchLyrics(any()) } returns Result.success(
            listOf(result(duration = 200.0, plain = null, synced = "[00:01.00] こんにちは"))
        )
        stubApplyAndVariant()

        val r = useCase(audioMediaId = 1, title = "곡", targetDurationSeconds = 200.0)

        assertTrue(r.isSuccess)
        coVerify(exactly = 1) { createVariant(any(), lyricPath, LyricsVariant.TRANSLATION, false) }
        coVerify(exactly = 1) { createVariant(any(), lyricPath, LyricsVariant.TRANSLITERATION, false) }
    }

    @Test
    fun `길이가 초 단위 안에서만 다르면 적용한다`() = runTest {
        assumeTrue(EditionFeatures.LYRICS_AUTO_ATTACH)
        coEvery { searchLyrics(any()) } returns Result.success(
            listOf(result(duration = 341.048844, plain = "안녕", synced = null))
        )
        stubApplyAndVariant()

        val r = useCase(audioMediaId = 1, title = "곡", targetDurationSeconds = 341.0)

        assertTrue(r.isSuccess)
        coVerify(exactly = 1) { applyLyrics(any(), any(), any(), any(), any(), any(), any()) }
    }

    @Test
    fun `곡명이 제목에 없으면 길이가 같아도 적용하지 않는다`() = runTest {
        coEvery { searchLyrics(any()) } returns Result.success(
            listOf(result(duration = 200.0, plain = "hello", synced = null, trackName = "Daydreaming"))
        )
        stubApplyAndVariant()

        val r = useCase(audioMediaId = 1, title = "Leo", targetDurationSeconds = 200.0)

        assertTrue(r.isSuccess)
        coVerify(exactly = 0) { applyLyrics(any(), any(), any(), any(), any(), any(), any()) }
    }

    @Test
    fun `최상위가 곡명이 다르면 조건을 만족하는 다음 결과를 적용한다`() = runTest {
        assumeTrue(EditionFeatures.LYRICS_AUTO_ATTACH)
        coEvery { searchLyrics(any()) } returns Result.success(
            listOf(
                result(duration = 200.0, plain = "wrong", synced = null, trackName = "Daydreaming"),
                result(duration = 200.8, plain = "right", synced = null, trackName = "Leo"),
            )
        )
        stubApplyAndVariant()

        val r = useCase(audioMediaId = 1, title = "Leo", targetDurationSeconds = 200.0)

        assertTrue(r.isSuccess)
        coVerify(exactly = 1) { applyLyrics(any(), any(), "right", any(), any(), any(), any()) }
    }

    @Test
    fun `가사 본문이 없는 결과는 건너뛰고 다음 결과를 적용한다`() = runTest {
        assumeTrue(EditionFeatures.LYRICS_AUTO_ATTACH)
        coEvery { searchLyrics(any()) } returns Result.success(
            listOf(
                result(duration = 200.0, plain = null, synced = null, trackName = "Leo"),
                result(duration = 200.5, plain = "right", synced = null, trackName = "Leo"),
            )
        )
        stubApplyAndVariant()

        val r = useCase(audioMediaId = 1, title = "Leo", targetDurationSeconds = 200.0)

        assertTrue(r.isSuccess)
        coVerify(exactly = 1) { applyLyrics(any(), any(), "right", any(), any(), any(), any()) }
    }

    @Test
    fun `음원 길이를 모르면 적용하지 않는다`() = runTest {
        coEvery { searchLyrics(any()) } returns Result.success(
            listOf(result(duration = 200.0, plain = "안녕", synced = null))
        )
        stubApplyAndVariant()

        val r = useCase(audioMediaId = 1, title = "곡", targetDurationSeconds = null)

        assertTrue(r.isSuccess)
        coVerify(exactly = 0) { applyLyrics(any(), any(), any(), any(), any(), any(), any()) }
    }

    @Test
    fun `비밀 곡이면 검색하지 않는다`() = runTest {
        every { audioTrackRepository.getSecretAudioMediaIdListFlow() } returns flowOf(listOf(1))

        val r = useCase(audioMediaId = 1, title = "곡", targetDurationSeconds = 200.0)

        assertTrue(r.isSuccess)
        coVerify(exactly = 0) { searchLyrics(any()) }
    }

    @Test
    fun `비밀 곡 목록을 읽지 못하면 검색하지 않는다`() = runTest {
        every { audioTrackRepository.getSecretAudioMediaIdListFlow() } returns flow { throw IllegalStateException() }

        val r = useCase(audioMediaId = 1, title = "곡", targetDurationSeconds = 200.0)

        assertTrue(r.isSuccess)
        coVerify(exactly = 0) { searchLyrics(any()) }
    }
}
