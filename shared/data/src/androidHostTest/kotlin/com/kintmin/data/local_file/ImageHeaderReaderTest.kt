package com.kintmin.data.local_file

import com.kintmin.domain.audio_media.model.ImageFileFormat
import com.kintmin.domain.audio_media.model.ImageFileInfo
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import javax.imageio.ImageIO
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ImageHeaderReaderTest {

    @Test
    fun `PNG 의 가로와 세로를 읽는다`() {
        assertEquals(ImageFileInfo(1280, 720, ImageFileFormat.PNG), read(encode("png", 1280, 720)))
    }

    @Test
    fun `JPEG 의 가로와 세로를 읽는다`() {
        assertEquals(ImageFileInfo(640, 480, ImageFileFormat.JPEG), read(encode("jpg", 640, 480)))
    }

    @Test
    fun `JPEG 가 90도 돌아가 있으면 화면 기준으로 가로와 세로를 바꾼다`() {
        val rotated = withExifOrientation(encode("jpg", 640, 480), orientation = 6, littleEndian = true)
        assertEquals(ImageFileInfo(480, 640, ImageFileFormat.JPEG), read(rotated))
    }

    @Test
    fun `JPEG 가 180도면 가로와 세로가 그대로다`() {
        val rotated = withExifOrientation(encode("jpg", 640, 480), orientation = 3, littleEndian = false)
        assertEquals(ImageFileInfo(640, 480, ImageFileFormat.JPEG), read(rotated))
    }

    @Test
    fun `손실 WebP 의 가로와 세로를 읽는다`() {
        val vp8 = Buffer()
            .writeUtf8("VP8 ").writeIntLe(10)
            .write(byteArrayOf(0, 0, 0, 0x9D.toByte(), 0x01, 0x2A))
            .writeShortLe(1280).writeShortLe(720)
        assertEquals(ImageFileInfo(1280, 720, ImageFileFormat.WEBP), read(riff(vp8)))
    }

    @Test
    fun `무손실 WebP 의 가로와 세로를 읽는다`() {
        val bits = (1280 - 1) or ((720 - 1) shl 14)
        val vp8l = Buffer().writeUtf8("VP8L").writeIntLe(5).writeByte(0x2F).writeIntLe(bits)
        assertEquals(ImageFileInfo(1280, 720, ImageFileFormat.WEBP), read(riff(vp8l)))
    }

    @Test
    fun `확장 WebP 의 캔버스 크기를 읽는다`() {
        val vp8x = Buffer().writeUtf8("VP8X").writeIntLe(10).writeIntLe(0)
            .writeInt24Le(2048 - 1).writeInt24Le(1536 - 1)
        assertEquals(ImageFileInfo(2048, 1536, ImageFileFormat.WEBP), read(riff(vp8x)))
    }

    @Test
    fun `GIF 의 가로와 세로를 읽는다`() {
        val gif = Buffer().writeUtf8("GIF89a").writeShortLe(320).writeShortLe(240).readByteArray()
        assertEquals(ImageFileInfo(320, 240, ImageFileFormat.GIF), read(gif))
    }

    @Test
    fun `모르는 형식이면 null 이다`() {
        assertNull(read("not an image at all".encodeToByteArray()))
    }

    @Test
    fun `크기를 말하기 전에 끊긴 파일이면 null 이다`() {
        assertNull(read(encode("jpg", 640, 480).copyOf(20)))
        assertNull(read(encode("png", 640, 480).copyOf(18)))
    }

    private fun read(bytes: ByteArray): ImageFileInfo? = ImageHeaderReader.read(Buffer().write(bytes))

    private fun encode(format: String, width: Int, height: Int): ByteArray =
        ByteArrayOutputStream().also { out ->
            ImageIO.write(BufferedImage(width, height, BufferedImage.TYPE_INT_RGB), format, out)
        }.toByteArray()

    private fun riff(chunk: Buffer): ByteArray {
        val size = chunk.size.toInt()
        return Buffer().writeUtf8("RIFF").writeIntLe(4 + size).writeUtf8("WEBP").write(chunk.readByteString()).readByteArray()
    }

    /** SOI 바로 뒤에 회전값 하나만 든 EXIF APP1 을 끼운다. */
    private fun withExifOrientation(jpeg: ByteArray, orientation: Int, littleEndian: Boolean): ByteArray {
        val tiff = Buffer().apply {
            if (littleEndian) {
                writeUtf8("II").writeShortLe(42).writeIntLe(8)
                writeShortLe(1)
                writeShortLe(0x0112).writeShortLe(3).writeIntLe(1).writeShortLe(orientation).writeShortLe(0)
                writeIntLe(0)
            } else {
                writeUtf8("MM").writeShort(42).writeInt(8)
                writeShort(1)
                writeShort(0x0112).writeShort(3).writeInt(1).writeShort(orientation).writeShort(0)
                writeInt(0)
            }
        }
        val payload = Buffer().writeUtf8("Exif").writeByte(0).writeByte(0).write(tiff.readByteString())
        val payloadSize = payload.size.toInt()
        return Buffer()
            .write(jpeg, 0, 2)
            .writeByte(0xFF).writeByte(0xE1).writeShort(payloadSize + 2)
            .write(payload.readByteString())
            .write(jpeg, 2, jpeg.size - 2)
            .readByteArray()
    }

    private fun Buffer.writeInt24Le(value: Int): Buffer =
        writeByte(value and 0xFF).writeByte((value shr 8) and 0xFF).writeByte((value shr 16) and 0xFF)
}
