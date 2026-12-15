package com.kintmin.domain.audio_media.rule

import com.kintmin.domain.audio_media.model.AudioContainer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AudioContainerSnifferTest {

    // 실제 파일의 앞 64바이트. yt_* 는 YouTube 140(m4a)·251(webm) 을 yt-dlp 로 받은 것이다.
    private val samples = mapOf(
        "yt_140.m4a" to (AudioContainer.MP4 to "0000001866747970646173680000000069736f366d703431000002bb6d6f6f760000006c6d76686400000000e5799a29e5799a290000ac44000cd40000010000"),
        "yt_251.webm" to (AudioContainer.WEBM to "1a45dfa39f4286810142f7810142f2810442f381084282847765626d428781044285810218538067010000000003d8e6114d9b74bf4dbb9253ab841549a96653"),
        "mp3.mp3" to (AudioContainer.MP3 to "49443304000000000022545353450000000e0000034c61766636332e312e3130300000000000000000000000fffb540000000000000000000000000000000000"),
        "aac_adts.aac" to (AudioContainer.ADTS to "fff14c80269ffcdc004c61766336332e312e3130300042551ffffffff80262db4f6190b52f69ebdfaeb5c26b8de8b8912f24dc7273a1009ba61fe159a0cec322"),
        "flac.flac" to (AudioContainer.FLAC to "664c614300000022044a044a0000780001910bb802f000023280bd083fe15cfa73bf72b84078f1125e930400002c0c0000004c61766636332e312e3130300100"),
        "wav.wav" to (AudioContainer.WAVE to "5249464646ca080057415645666d7420100000000100020080bb000000ee0200040010004c4953541a000000494e464f495346540d0000004c61766636332e31"),
        "aiff.aiff" to (AudioContainer.AIFF to "464f524d0008ca2e41494646434f4d4d000000120002000232800010400ebb8000000000000053534e440008ca0800000000000000000000000000a000a00152"),
        "opus_caf.caf" to (AudioContainer.CAF to "636166660001000064657363000000000000002040e77000000000006f7075730000000000000000000003c000000002000000006b756b69000000000000001c"),
        "opus_ogg.opus" to (AudioContainer.OGG_OPUS to "4f676753000200000000000000002ae6d05d00000000198c596201134f707573486561640102380180bb00000000004f676753000000000000000000002ae6d0"),
        "vorbis_ogg.ogg" to (AudioContainer.OGG to "4f676753000200000000000000002608b2b4000000000ed77836011e01766f72626973000000000280bb00000000000080b5010000000000b8014f6767530000"),
        "wma.wma" to (AudioContainer.ASF to "3026b2758e66cf11a6d900aa0062ce6cec01000000000000050000000102a1dcab8c47a9cf118ee400c00c205365680000000000000000000000000000000000"),
        // ID3 타임스탬프 태그 뒤에 ADTS 가 온다. ffmpeg 없이 yt-dlp 가 HLS(234)를 받은 결과다.
        "yt_234_hls.mp4" to (AudioContainer.ADTS to "4944330300000000003f50524956000000350000636f6d2e6170706c652e73747265616d696e672e7472616e73706f727453747265616d54696d657374616d70000000000000000000fff150802f5ffc21000500a01bffc0000000000000000000000000000000000000000000"),
        "alac.m4a" to (AudioContainer.MP4 to "0000001c667479704d344120000002004d34412069736f6d69736f3200000008667265650000d5d66d64617420000000020f0c01860001ffd7ff85ffd4004c0f"),
    )

    @Test
    fun `실제 파일 헤더로 컨테이너를 가른다`() {
        samples.forEach { (name, expected) ->
            assertEquals(name, expected.first, AudioContainerSniffer.detect(expected.second.hexToBytes()))
        }
    }

    @Test
    fun `ID3 없는 MP3 프레임과 ADTS 를 layer 비트로 가른다`() {
        assertEquals(AudioContainer.MP3, AudioContainerSniffer.detect("fffb9064".hexToBytes()))
        assertEquals(AudioContainer.ADTS, AudioContainerSniffer.detect("fff14c80".hexToBytes()))
        assertEquals(AudioContainer.ADTS, AudioContainerSniffer.detect("fff94c80".hexToBytes()))
    }

    @Test
    fun `모르는 내용이나 짧은 헤더는 판별하지 않는다`() {
        assertNull(AudioContainerSniffer.detect(ByteArray(0)))
        assertNull(AudioContainerSniffer.detect("00".hexToBytes()))
        assertNull(AudioContainerSniffer.detect("3c68746d6c3e".hexToBytes()))
    }

    @Test
    fun `ID3 태그가 앞부분을 넘어서면 판별을 미루고 태그 뒤 위치를 알려 준다`() {
        // 크기 0x0100(=128) 인 태그. 앨범 아트가 들어간 MP3 가 이렇다.
        val header = "494433030000000001000000".hexToBytes() + ByteArray(52)

        assertNull(AudioContainerSniffer.detect(header))
        assertEquals(10L + 128, AudioContainerSniffer.id3PayloadOffset(header))
        assertEquals(AudioContainer.MP3, AudioContainerSniffer.detectFrame("fffb9064".hexToBytes()))
        assertNull(AudioContainerSniffer.id3PayloadOffset(samples.getValue("yt_140.m4a").second.hexToBytes()))
    }

    @Test
    fun `내용과 다른 확장자만 바로잡는다`() {
        assertEquals("uuid.m4a", AudioContainerSniffer.correctedFileName("uuid.mp3", AudioContainer.MP4))
        assertEquals("uuid.m4a", AudioContainerSniffer.correctedFileName("uuid", AudioContainer.MP4))
        assertEquals("uuid.aac", AudioContainerSniffer.correctedFileName("uuid.mp4", AudioContainer.ADTS))
        assertNull(AudioContainerSniffer.correctedFileName("uuid.m4a", AudioContainer.MP4))
        assertNull(AudioContainerSniffer.correctedFileName("uuid.M4A", AudioContainer.MP4))
    }

    private fun String.hexToBytes(): ByteArray = chunked(2).map { it.toInt(16).toByte() }.toByteArray()
}
