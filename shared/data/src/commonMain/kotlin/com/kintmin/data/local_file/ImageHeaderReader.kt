package com.kintmin.data.local_file

import com.kintmin.domain.audio_media.model.ImageFileFormat
import com.kintmin.domain.audio_media.model.ImageFileInfo
import okio.Buffer
import okio.BufferedSource
import okio.ByteString.Companion.encodeUtf8
import okio.ByteString.Companion.toByteString
import okio.EOFException

/** 픽셀을 디코드하지 않고 앞부분만 읽는다. 모르는 형식이거나 잘린 파일이면 null 이다. */
internal object ImageHeaderReader {

    fun read(source: BufferedSource): ImageFileInfo? = try {
        when {
            source.rangeEquals(0, PNG_SIGNATURE) -> readPng(source)
            source.rangeEquals(0, JPEG_SIGNATURE) -> readJpeg(source)
            source.rangeEquals(0, RIFF) && source.rangeEquals(8, WEBP) -> readWebp(source)
            source.rangeEquals(0, GIF87A) || source.rangeEquals(0, GIF89A) -> readGif(source)
            else -> null
        }
    } catch (_: EOFException) {
        null
    }

    private fun readPng(source: BufferedSource): ImageFileInfo? {
        // 서명 8바이트, IHDR 길이 4바이트, "IHDR" 4바이트 뒤에 가로·세로가 온다.
        source.skip(16)
        return info(source.readInt(), source.readInt(), ImageFileFormat.PNG)
    }

    private fun readGif(source: BufferedSource): ImageFileInfo? {
        source.skip(6)
        return info(source.readShortLe().toUShortInt(), source.readShortLe().toUShortInt(), ImageFileFormat.GIF)
    }

    private fun readWebp(source: BufferedSource): ImageFileInfo? {
        source.skip(12)
        val chunk = source.readUtf8(4)
        source.skip(4) // 청크 길이
        return when (chunk) {
            "VP8 " -> {
                // 프레임 태그 3바이트와 시작 코드 3바이트 뒤, 위 2비트는 배율이다.
                source.skip(6)
                info(source.readShortLe().toUShortInt() and 0x3FFF, source.readShortLe().toUShortInt() and 0x3FFF, ImageFileFormat.WEBP)
            }
            "VP8L" -> {
                source.skip(1) // 서명 0x2F
                val bits = source.readIntLe()
                info((bits and 0x3FFF) + 1, ((bits ushr 14) and 0x3FFF) + 1, ImageFileFormat.WEBP)
            }
            "VP8X" -> {
                source.skip(4) // 플래그·예약
                info(source.readInt24Le() + 1, source.readInt24Le() + 1, ImageFileFormat.WEBP)
            }
            else -> null
        }
    }

    private fun readJpeg(source: BufferedSource): ImageFileInfo? {
        source.skip(2)
        var orientation = 1
        while (true) {
            if (source.readByte() != MARKER_PREFIX) return null
            var marker = source.readByte().toInt() and 0xFF
            while (marker == 0xFF) marker = source.readByte().toInt() and 0xFF // 채움 바이트
            if (marker in STANDALONE_MARKERS) continue
            if (marker == SOS || marker == EOI) return null // 크기를 말하기 전에 그림이 시작됐다

            val length = source.readShort().toUShortInt() - 2
            if (length < 0) return null
            when {
                marker in SOF_MARKERS -> {
                    source.skip(1) // 정밀도
                    val height = source.readShort().toUShortInt()
                    val width = source.readShort().toUShortInt()
                    return if (orientation in SWAPPED_ORIENTATIONS) {
                        info(height, width, ImageFileFormat.JPEG)
                    } else {
                        info(width, height, ImageFileFormat.JPEG)
                    }
                }
                marker == APP1 -> orientation = exifOrientation(source.readByteArray(length.toLong())) ?: orientation
                else -> source.skip(length.toLong())
            }
        }
    }

    /** EXIF 의 첫 IFD 에서 회전값(0x0112)을 찾는다. EXIF 가 아닌 APP1(XMP 등)이면 null. */
    private fun exifOrientation(segment: ByteArray): Int? {
        val bytes = segment.toByteString()
        if (!bytes.startsWith(EXIF_HEADER)) return null
        val tiffBytes = bytes.substring(EXIF_HEADER.size)
        if (tiffBytes.size < 8) return null
        val littleEndian = when (tiffBytes.substring(0, 2).utf8()) {
            "II" -> true
            "MM" -> false
            else -> return null
        }

        fun u16(at: Int): Int {
            val a = tiffBytes[at].toInt() and 0xFF
            val b = tiffBytes[at + 1].toInt() and 0xFF
            return if (littleEndian) a or (b shl 8) else (a shl 8) or b
        }

        fun u32(at: Int): Int = if (littleEndian) u16(at) or (u16(at + 2) shl 16) else (u16(at) shl 16) or u16(at + 2)

        return try {
            val ifd = u32(4)
            val count = u16(ifd)
            (0 until count).firstNotNullOfOrNull { index ->
                val entry = ifd + 2 + index * 12
                if (u16(entry) == ORIENTATION_TAG) u16(entry + 8) else null
            }
        } catch (_: IndexOutOfBoundsException) {
            null
        }
    }

    private fun info(width: Int, height: Int, format: ImageFileFormat): ImageFileInfo? =
        if (width > 0 && height > 0) ImageFileInfo(width, height, format) else null

    private fun Short.toUShortInt(): Int = toInt() and 0xFFFF

    private fun BufferedSource.readInt24Le(): Int {
        val a = readByte().toInt() and 0xFF
        val b = readByte().toInt() and 0xFF
        val c = readByte().toInt() and 0xFF
        return a or (b shl 8) or (c shl 16)
    }

    private val PNG_SIGNATURE = Buffer().write(byteArrayOf(0x89.toByte(), 'P'.code.toByte(), 'N'.code.toByte(), 'G'.code.toByte(), 0x0D, 0x0A, 0x1A, 0x0A)).snapshot()
    private val JPEG_SIGNATURE = Buffer().write(byteArrayOf(0xFF.toByte(), 0xD8.toByte())).snapshot()
    private val RIFF = "RIFF".encodeUtf8()
    private val WEBP = "WEBP".encodeUtf8()
    private val GIF87A = "GIF87a".encodeUtf8()
    private val GIF89A = "GIF89a".encodeUtf8()
    private val EXIF_HEADER = Buffer().writeUtf8("Exif").writeByte(0).writeByte(0).snapshot()

    private const val MARKER_PREFIX = 0xFF.toByte()
    private const val APP1 = 0xE1
    private const val SOS = 0xDA
    private const val EOI = 0xD9
    private const val ORIENTATION_TAG = 0x0112

    // 길이 필드가 없는 표식: TEM, RST0~7.
    private val STANDALONE_MARKERS = setOf(0x01) + (0xD0..0xD7)

    // SOF0~15 중 DHT(C4)·JPG(C8)·DAC(CC)는 프레임 헤더가 아니다.
    private val SOF_MARKERS = (0xC0..0xCF).toSet() - setOf(0xC4, 0xC8, 0xCC)

    // 5~8 은 90°·270° 회전이라 화면에서 가로·세로가 바뀐다.
    private val SWAPPED_ORIENTATIONS = 5..8
}
