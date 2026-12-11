package com.kintmin.data.repository_impl

import com.kintmin.data.local_db.model.AudioMediaEntity
import com.kintmin.data.local_file.FileManager
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Test

class AudioMediaRepositoryDeleteTest {

    private val fileManager = mockk<FileManager> {
        every { getAudioFileFullPath(any()) } answers { Result.success("/audio/${firstArg<String>()}") }
        coEvery { deleteFileAtFullPath(any()) } returns Result.success(Unit)
    }

    private fun repository(entity: AudioMediaEntity) = AudioMediaRepositoryImpl(
        audioMediaFacade = mockk(relaxed = true),
        audioMediaDao = mockk { coEvery { getDataById(1) } returns entity },
        httpDataSource = mockk(),
        fileManager = fileManager,
        youtubeAudioDownloader = mockk(),
        youtubePlaylistDataSource = mockk(),
    )

    @Test
    fun `기기 음원을 그 자리에서 읽던 곡을 지우면 원본은 남기고 편집본만 지운다`() = runTest {
        val entity = entity(audioFileNameWithExt = null, externalAudioUri = "content://media/external/audio/media/7")

        repository(entity).deleteAudioMedia(1).getOrThrow()

        coVerify(exactly = 1) { fileManager.deleteFileAtFullPath(any()) }
        coVerify { fileManager.deleteFileAtFullPath("/audio/edited.m4a") }
    }

    @Test
    fun `앱의 곡을 지우면 원본과 편집본을 함께 지운다`() = runTest {
        repository(entity(audioFileNameWithExt = "origin.m4a", externalAudioUri = null)).deleteAudioMedia(1).getOrThrow()

        coVerify { fileManager.deleteFileAtFullPath("/audio/origin.m4a") }
        coVerify { fileManager.deleteFileAtFullPath("/audio/edited.m4a") }
    }

    private fun entity(audioFileNameWithExt: String?, externalAudioUri: String?) = AudioMediaEntity(
        id = 1,
        source = "quickShare://sha256/abc",
        name = "곡",
        artist = "",
        description = "",
        audioFileNameWithExt = audioFileNameWithExt,
        editedAudioFileNameWithExt = "edited.m4a",
        externalAudioUri = externalAudioUri,
        externalAudioFileName = externalAudioUri?.let { "곡.mp3" },
    )
}
