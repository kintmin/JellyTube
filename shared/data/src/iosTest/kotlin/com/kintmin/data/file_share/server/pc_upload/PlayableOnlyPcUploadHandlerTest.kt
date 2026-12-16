package com.kintmin.data.file_share.server.pc_upload

import com.kintmin.domain.audio_media.model.ImportedAudioMediaResult
import com.kintmin.domain.audio_media.model.UploadedAudioFile
import com.kintmin.domain.pc_file_share.port.PcUploadHandler
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PlayableOnlyPcUploadHandlerTest {

    private val handler = PlayableOnlyPcUploadHandler(
        object : PcUploadHandler {
            override fun validateFileName(rawFileName: String?) = Result.success(rawFileName.orEmpty())
            override suspend fun importUploadedAudios(uploads: List<UploadedAudioFile>) =
                uploads.map { Result.failure<ImportedAudioMediaResult>(NotImplementedError()) }
            override suspend fun applyArtist(audioMediaIds: List<Int>, artist: String) = Result.success(Unit)
            override suspend fun applyThumbnail(audioMediaIds: List<Int>, imageData: ByteArray) = Result.success(Unit)
        },
    )

    @Test
    fun `재생할 수 있는 형식은 그대로 받는다`() {
        assertEquals("곡.M4A", handler.validateFileName("곡.M4A").getOrThrow())
    }

    @Test
    fun `재생할 수 없는 형식은 거절한다`() {
        listOf("곡.ogg", "곡.opus", "곡.wma").forEach {
            assertTrue(handler.validateFileName(it).isFailure, it)
        }
    }
}
