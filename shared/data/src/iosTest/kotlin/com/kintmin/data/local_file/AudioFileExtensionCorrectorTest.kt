package com.kintmin.data.local_file

import okio.FileSystem
import okio.Path
import okio.Path.Companion.toPath
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSUUID
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AudioFileExtensionCorrectorTest {

    private val fileSystem = FileSystem.SYSTEM
    private val root: Path = (NSTemporaryDirectory() + NSUUID().UUIDString).toPath()
    private lateinit var corrector: AudioFileExtensionCorrector

    // YouTube 140(m4a) 의 실제 앞부분.
    private val m4aHeader = "0000001866747970646173680000000069736f366d703431".hexToBytes()

    @BeforeTest
    fun setup() {
        fileSystem.createDirectories(root)
        corrector = AudioFileExtensionCorrector(DirectoryFileManager(root))
    }

    @AfterTest
    fun tearDown() {
        fileSystem.deleteRecursively(root)
    }

    private fun writeAudio(name: String, header: ByteArray) {
        fileSystem.createDirectories(root / "audios")
        fileSystem.write(root / "audios" / name) { write(header) }
    }

    @Test
    fun `ID3 태그가 큰 MP3 는 태그 뒤 프레임으로 가른다`() {
        // 4KB 짜리 ID3 태그(syncsafe 0x00 0x00 0x20 0x00) 뒤에 MP3 프레임.
        writeAudio("big.m4a", "4944330300000000200000".hexToBytes().copyOf(10) + ByteArray(4096) + "fffb9064".hexToBytes())

        assertEquals("big.mp3", corrector.renameToMatchContent("big.m4a"))
    }

    @Test
    fun `행 없는 파일도 내용에 맞춰 이름을 바꾼다`() {
        // yt-dlp 가 HLS(234)를 받은 결과: ID3 타임스탬프 뒤 ADTS 인데 `.mp4` 로 저장된다.
        val hls = "4944330300000000003f50524956000000350000636f6d2e6170706c652e73747265616d696e672e7472616e73706f727453747265616d54696d657374616d70000000000000000000fff15080".hexToBytes()
        writeAudio("hls.mp4", hls)
        writeAudio("ok.m4a", m4aHeader)

        assertEquals("hls.aac", corrector.renameToMatchContent("hls.mp4"))
        assertTrue(fileSystem.exists(root / "audios" / "hls.aac"))
        assertEquals(null, corrector.renameToMatchContent("ok.m4a"))
    }

    private fun String.hexToBytes(): ByteArray = chunked(2).map { it.toInt(16).toByte() }.toByteArray()
}
