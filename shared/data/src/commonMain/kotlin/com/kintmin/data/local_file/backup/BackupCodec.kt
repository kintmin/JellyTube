package com.kintmin.data.local_file.backup

import com.kintmin.data.file_share.DeviceAudioTransferName
import com.kintmin.data.file_share.toDomain
import com.kintmin.data.file_share.toDto
import com.kintmin.domain.backup.model.BackupContent
import com.kintmin.domain.backup.model.BackupFileInvalidException
import com.kintmin.domain.backup.model.BackupVersionUnsupportedException
import com.kintmin.domain.device_transfer.model.MigrationDownloadSettings
import com.kintmin.fileshare.MigrationDownloadSettingsDto
import kotlinx.serialization.json.Json
import okio.Buffer
import okio.Sink
import okio.Source
import okio.buffer
import okio.gzip
import okio.use

internal object BackupCodec {

    const val FORMAT_VERSION = 2

    private val json = Json { ignoreUnknownKeys = true }

    fun encode(content: BackupContent): ByteArray {
        val dto = BackupDto(
            backupVersion = FORMAT_VERSION,
            createdAtMillis = content.createdAtMillis,
            snapshot = content.snapshot.toDto(),
            downloadSettings = content.downloadSettings?.let { MigrationDownloadSettingsDto(it.shouldInsertAtTop, it.playlistId) },
            lyrics = content.lyrics,
            installId = content.installId,
        )
        val compressed = Buffer()
        (compressed as Sink).gzip().buffer().use { it.writeUtf8(json.encodeToString(BackupDto.serializer(), dto)) }
        return compressed.readByteArray()
    }

    /** 옛 버전은 읽는다. 더 새 버전은 모르는 뜻이 담겼을 수 있어 읽지 않는다. */
    fun decode(bytes: ByteArray): BackupContent {
        val text = try {
            (Buffer().write(bytes) as Source).gzip().buffer().use { it.readUtf8() }
        } catch (e: Exception) {
            throw BackupFileInvalidException(e)
        }
        // 새 버전은 나머지 모양이 바뀌었을 수 있어 버전부터 본다. 다 읽고 나서 보면 손상으로 보인다.
        val version = runCatching { json.decodeFromString(BackupVersionDto.serializer(), text).backupVersion }
            .getOrElse { throw BackupFileInvalidException(it) }
        if (version > FORMAT_VERSION) throw BackupVersionUnsupportedException()
        val dto = try {
            json.decodeFromString(BackupDto.serializer(), text)
        } catch (e: Exception) {
            throw BackupFileInvalidException(e)
        }
        return BackupContent(
            // 기기 원본은 형식에 따로 적지 않고 음원 이름에 담겨 있다. 옛 백업도 같은 이름이다.
            snapshot = dto.snapshot.toDomain().let { snapshot ->
                snapshot.copy(audioMedias = snapshot.audioMedias.map { it.copy(deviceAudio = DeviceAudioTransferName.deviceAudioOf(it.audioFileName)) })
            },
            downloadSettings = dto.downloadSettings?.let { MigrationDownloadSettings(it.shouldInsertAtTop, it.playlistId) },
            lyrics = dto.lyrics,
            createdAtMillis = dto.createdAtMillis,
            installId = dto.installId,
        )
    }
}
