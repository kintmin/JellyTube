package com.kintmin.data.repository_impl

import com.kintmin.data.device.isPlayableAudioExtension
import com.kintmin.data.file_share.DeviceAudioTransferName
import com.kintmin.data.file_share.client.MigrationDataSource
import com.kintmin.data.file_share.toExport
import com.kintmin.data.local_db.dao_facade.AudioMediaFacade
import com.kintmin.data.local_file.FileManager
import com.kintmin.data.local_file.systemFileSystem
import com.kintmin.domain.common.suspendRunCatching
import com.kintmin.domain.device_transfer.model.MigrationApplyResult
import com.kintmin.domain.device_transfer.model.MigrationAudioFile
import com.kintmin.domain.device_transfer.model.MigrationAudioMedia
import com.kintmin.domain.device_transfer.model.MigrationDeviceAudioMatch
import com.kintmin.domain.device_transfer.model.MigrationEndpoint
import com.kintmin.domain.device_transfer.model.MigrationExport
import com.kintmin.domain.device_transfer.model.MigrationFile
import com.kintmin.domain.device_transfer.model.MigrationFileEntry
import com.kintmin.domain.device_transfer.model.MigrationFileKind
import com.kintmin.domain.device_transfer.model.MigrationFileUnavailableException
import com.kintmin.domain.device_transfer.model.MigrationMelodyProject
import com.kintmin.domain.device_transfer.model.MigrationPairRejectedException
import com.kintmin.domain.device_transfer.model.MigrationPlan
import com.kintmin.domain.device_transfer.model.MigrationScope
import com.kintmin.domain.device_transfer.model.MigrationSessionExpiredException
import com.kintmin.domain.device_transfer.model.MigrationSnapshot
import com.kintmin.domain.device_transfer.model.MigrationSourceBusyException
import com.kintmin.domain.device_transfer.model.MigrationSourceClosedException
import com.kintmin.domain.device_transfer.model.MigrationStagingArea
import com.kintmin.domain.device_transfer.model.MigrationSummary
import com.kintmin.domain.device_transfer.model.MigrationVersionMismatchException
import com.kintmin.domain.device_transfer.repository.DataMigrationRepository
import com.kintmin.domain.device_transfer.rule.MigrationFiles
import com.kintmin.domain.device_transfer.rule.MigrationScopes
import com.kintmin.domain.melody_studio.model.MelodyMaterial
import com.kintmin.fileshare.FileShareConstants
import io.ktor.client.plugins.ClientRequestException
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.IOException
import okio.Path
import okio.Path.Companion.toPath
import okio.buffer

class DataMigrationRepositoryImpl constructor(
    private val audioMediaFacade: AudioMediaFacade,
    private val fileManager: FileManager,
    private val migrationDataSource: MigrationDataSource,
) : DataMigrationRepository {

    private val fileSystem = systemFileSystem

    override suspend fun exportData(scope: MigrationScope): Result<MigrationExport> = withContext(Dispatchers.IO) {
        suspendRunCatching {
            val copiedByUri = mutableMapOf<String, MelodyMaterial>()
            val snapshot = MigrationScopes.narrow(audioMediaFacade.fetchMigrationSnapshot(), scope)
                .let {
                    it.copy(
                        audioMedias = it.audioMedias.map { audio -> audio.withDeviceAudioExt() },
                        melodyProjects = it.melodyProjects.map { project -> project.withDeviceAudioCopied(copiedByUri) },
                    )
                }
            val files = MigrationFiles.referencedBy(
                audioMedias = snapshot.audioMedias,
                playlists = snapshot.playlists,
                thumbnailEdits = snapshot.audioMediaThumbnailEdits + snapshot.playlistThumbnailEdits,
                melodyMaterials = snapshot.melodyProjects.flatMap { it.score.materials },
            )
                .mapNotNull { file ->
                    val path = resolveFilePath(file).getOrNull() ?: return@mapNotNull null
                    val size = if (DeviceAudioTransferName.uriOf(file.name) != null) {
                        fileManager.getFileSizeBytes(path).getOrNull()
                    } else {
                        fileSystem.metadataOrNull(path.toPath())?.size
                    } ?: return@mapNotNull null
                    MigrationFileEntry(file, size)
                }
            MigrationExport(snapshot, files, downloadSettings = null, isDeviceMove = scope is MigrationScope.Everything)
        }
    }

    // 받는 쪽에서는 보낸 기기 파일이 앱 파일이 된다. 확장자를 읽지 못하면 보낼 파일이 없어 받는 쪽이 그 곡을 뺀다.
    private suspend fun MigrationAudioMedia.withDeviceAudioExt(): MigrationAudioMedia {
        val device = audioFile as? MigrationAudioFile.Device ?: return this
        val ext = fileManager.getAudioFileExt(device.uri).getOrNull() ?: return this
        return copy(audioFile = MigrationAudioFile.App(DeviceAudioTransferName.withExt(DeviceAudioTransferName.build(device.sha256, device.uri), ext)))
    }

    /**
     * 기기 원본의 주소는 다른 기기에서 다른 파일을 가리킨다. 파일을 실어 보내고 받는 쪽은 복사한 음원으로 갖는다.
     * 읽지 못한 것은 그대로 보내 받는 쪽이 빠진 것을 알린다. 파일을 끝까지 읽으므로 [copiedByUri] 로 한 번만 읽는다.
     */
    private suspend fun MigrationMelodyProject.withDeviceAudioCopied(copiedByUri: MutableMap<String, MelodyMaterial>) = copy(
        score = score.mapMaterials { material ->
            if (material !is MelodyMaterial.DeviceAudio || material.uri.isEmpty()) return@mapMaterials material
            copiedByUri.getOrPut(material.uri) {
                val sha256 = computeDeviceAudioSha256(material.uri).getOrNull() ?: return@getOrPut material
                val ext = fileManager.getAudioFileExt(material.uri).getOrNull() ?: return@getOrPut material
                MelodyMaterial.CopiedAudio(
                    DeviceAudioTransferName.withExt(DeviceAudioTransferName.build(sha256, material.uri), ext),
                    material.title,
                )
            }
        },
    )

    override suspend fun resolveFilePath(file: MigrationFile): Result<String> {
        val appPath = appFilePath(file)
        val uri = DeviceAudioTransferName.uriOf(file.name)
            .takeIf { file.kind == MigrationFileKind.AUDIO || file.kind == MigrationFileKind.MELODY_MATERIAL }
            ?: return appPath
        // 받은 기기 곡은 보낸 쪽이 지은 이름 그대로 앱에 있다. 그 이름의 URI 는 보낸 기기의 것이라, 이 기기의 곡이
        // 가리키는 원본일 때만 연다. 받은 곡의 앱 파일이 없을 때 이 기기의 엉뚱한 곡을 보내지 않는다.
        if (appPath.getOrNull()?.let { fileSystem.exists(it.toPath()) } == true) return appPath
        return suspendRunCatching {
            val isUsed = if (file.kind == MigrationFileKind.AUDIO) {
                audioMediaFacade.existsDeviceAudio(uri)
            } else {
                audioMediaFacade.existsMelodyDeviceAudio(uri)
            }
            check(isUsed) { "보낼 파일이 없습니다: ${file.name}" }
            uri
        }
    }

    /** 받은 이름이 DB 에 남아 다시 나갈 수 있어, 폴더를 벗어나는 이름은 보내는 쪽에서도 막는다. */
    private fun appFilePath(file: MigrationFile): Result<String> {
        if (!MigrationFiles.isSafeName(file.name)) return Result.failure(Exception("쓸 수 없는 파일 이름입니다."))
        return when (file.kind) {
            MigrationFileKind.AUDIO -> fileManager.getAudioFileFullPath(file.name)
            MigrationFileKind.IMAGE -> fileManager.getImageFileFullPath(file.name)
            MigrationFileKind.LYRIC -> fileManager.getLyricFileFullPath(file.name)
            MigrationFileKind.MELODY_MATERIAL -> fileManager.getMelodyMaterialFullPath(file.name)
        }
    }

    override suspend fun fetchSnapshot(): Result<MigrationSnapshot> = withContext(Dispatchers.IO) {
        suspendRunCatching { audioMediaFacade.fetchMigrationSnapshot() }
    }

    /** 확장자가 내용과 맞다는 전제다. */
    override fun isPlayableAudioFile(fileName: String): Boolean =
        isPlayableAudioExtension(fileName.substringAfterLast('.', missingDelimiterValue = ""))

    override suspend fun pair(endpoint: MigrationEndpoint, code: String): Result<String> =
        migrationDataSource.pair(endpoint.host, endpoint.port, code).recoverCatching { throw it.asPairFailure() }

    override suspend fun fetchRemoteExport(endpoint: MigrationEndpoint, token: String): Result<MigrationExport> =
        suspendRunCatching {
            val manifest = migrationDataSource.fetchManifest(endpoint.host, endpoint.port, token)
                .getOrElse { throw it.asSessionExpiredOrSelf() }
            if (manifest.formatVersion != FileShareConstants.MIGRATION_FORMAT_VERSION) {
                throw MigrationVersionMismatchException()
            }
            manifest.toExport()
        }

    override suspend fun stageFile(
        area: MigrationStagingArea,
        endpoint: MigrationEndpoint,
        token: String,
        entry: MigrationFileEntry,
        onReceived: (Long) -> Unit,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        suspendRunCatching {
            val staged = stagedPath(area, entry.file)
            if (fileSystem.metadataOrNull(staged)?.size == entry.size) return@suspendRunCatching

            // 받다 끊긴 파일이 받아 둔 파일로 보이지 않도록 다 받은 뒤에 이름을 바꾼다.
            val part = "$staged.part".toPath()
            fileSystem.createDirectories(staged.parent!!)
            var received = 0L
            val sink = fileSystem.sink(part).buffer()
            try {
                migrationDataSource.downloadFile(
                    host = endpoint.host,
                    port = endpoint.port,
                    token = token,
                    kind = entry.file.kind.name,
                    name = entry.file.name,
                ) { bytes, count ->
                    sink.write(bytes, 0, count)
                    received += count
                    onReceived(received)
                }.getOrElse { error ->
                    if (error is ClientRequestException && error.response.status == HttpStatusCode.Gone) {
                        throw MigrationFileUnavailableException(entry.file.name, error)
                    }
                    throw error.asSessionExpiredOrSelf()
                }
            } finally {
                sink.close()
            }
            if (received != entry.size) {
                fileSystem.delete(part, mustExist = false)
                throw MigrationFileUnavailableException("${entry.file.name} (받은 크기 $received / ${entry.size})")
            }
            fileSystem.atomicMove(part, staged)
        }
    }

    override suspend fun applyPlan(area: MigrationStagingArea, plan: MigrationPlan): Result<MigrationApplyResult> = withContext(Dispatchers.IO) {
        suspendRunCatching {
            val moved = mutableListOf<Path>()
            try {
                plan.requiredFiles.forEach { file ->
                    val destination = appFilePath(file).getOrThrow().toPath()
                    // 이름이 UUID 라 이미 있으면 같은 파일이다. 남의 파일이므로 되돌릴 때 지우지 않는다.
                    if (fileSystem.exists(destination)) return@forEach
                    fileSystem.moveFile(stagedPath(area, file), destination)
                    moved += destination
                }
                MigrationApplyResult(audioMediaFacade.applyMigrationPlan(plan))
            } catch (e: Throwable) {
                moved.forEach { fileSystem.delete(it, mustExist = false) }
                throw e
            }
        }
    }

    /** [fileFullPath] 를 옮기므로 호출자는 그 경로를 다시 읽지 않는다. */
    override suspend fun stageLocalFile(area: MigrationStagingArea, fileFullPath: String, file: MigrationFile): Result<Unit> = withContext(Dispatchers.IO) {
        suspendRunCatching {
            val staged = stagedPath(area, file)
            fileSystem.createDirectories(staged.parent!!)
            fileSystem.moveFile(fileFullPath.toPath(), staged)
        }
    }

    /**
     * 그 URI 를 이미 이 기기의 다른 곡이 가리키면 잇지 않는다 — URI 는 곡마다 하나여야 한다.
     * 읽을 수 없는 것은 실패가 아니라 찾지 못한 것이다. 권한이 없거나 파일이 없다.
     */
    override suspend fun matchDeviceAudio(
        area: MigrationStagingArea,
        deviceAudio: MigrationAudioFile.Device,
    ): Result<MigrationDeviceAudioMatch?> = withContext(Dispatchers.IO) {
        suspendRunCatching {
            if (audioMediaFacade.existsDeviceAudio(deviceAudio.uri)) return@suspendRunCatching null
            if (!fileManager.canReadDeviceAudio(deviceAudio.uri)) return@suspendRunCatching null
            if (fileManager.computeSha256(deviceAudio.uri).getOrThrow() != deviceAudio.sha256) return@suspendRunCatching null
            // 그림을 꺼내지 못해도 음원은 잇는다.
            val imageFile = fileManager.extractDeviceAudioImage(deviceAudio.uri).getOrNull()
                ?.let { MigrationFile(MigrationFileKind.IMAGE, it) }
                ?: return@suspendRunCatching MigrationDeviceAudioMatch(imageFileName = null)
            // 그림은 반영할 때 다른 파일과 함께 옮겨지도록 임시 공간에 둔다. 앱 자리에 두면 복원이 멈췄을 때 고아가 된다.
            var imagePath: Path? = null
            try {
                imagePath = fileManager.getImageFileFullPath(imageFile.name).getOrThrow().toPath()
                val staged = stagedPath(area, imageFile)
                fileSystem.createDirectories(staged.parent!!)
                fileSystem.moveFile(imagePath, staged)
            } catch (e: Throwable) {
                imagePath?.let { fileSystem.delete(it, mustExist = false) }
                throw e
            }
            MigrationDeviceAudioMatch(imageFileName = imageFile.name)
        }
    }

    override suspend fun computeDeviceAudioSha256(uri: String): Result<String> = fileManager.computeSha256(uri)

    override suspend fun stageText(area: MigrationStagingArea, file: MigrationFile, text: String): Result<Unit> = withContext(Dispatchers.IO) {
        suspendRunCatching {
            val staged = stagedPath(area, file)
            val part = "$staged.part".toPath()
            fileSystem.createDirectories(staged.parent!!)
            fileSystem.write(part) { writeUtf8(text) }
            fileSystem.atomicMove(part, staged)
        }
    }

    override suspend fun fetchStagedFiles(area: MigrationStagingArea): Result<Set<MigrationFile>> = withContext(Dispatchers.IO) {
        suspendRunCatching {
            val root = stagingRoot(area)
            MigrationFileKind.entries.flatMap { kind ->
                val dir = root / kind.name
                if (!fileSystem.exists(dir)) return@flatMap emptyList()
                fileSystem.list(dir)
                    .filter { it.name.endsWith(".part").not() }
                    .map { MigrationFile(kind, it.name) }
            }.toSet()
        }
    }

    override suspend fun clearStaging(area: MigrationStagingArea): Result<Unit> = withContext(Dispatchers.IO) {
        suspendRunCatching { fileSystem.deleteRecursively(stagingRoot(area), mustExist = false) }
    }

    /**
     * 나이를 읽어 가서 지우기를 따로 부르게 하지 않는다 — 그 사이에 새로 받아 둔 파일을 지우게 된다.
     * 영역이 아닌 옛 자리는 아무도 읽지 않으므로 [area] 와 무관하게 함께 비운다.
     */
    override suspend fun clearStaleStaging(area: MigrationStagingArea, idleSinceMillis: Long): Result<Unit> = withContext(Dispatchers.IO) {
        suspendRunCatching {
            val base = fileManager.getMigrationStagingDirPath().getOrThrow().toPath()
            val areaNames = MigrationStagingArea.entries.map { it.name }
            // 루트에는 영역 폴더만 둔다. 나누기 전 자리에 남은 것은 아무도 읽지 않으므로 나이를 보지 않는다.
            fileSystem.listOrNull(base).orEmpty()
                .filter { it.name !in areaNames }
                .forEach { fileSystem.deleteRecursively(it, mustExist = false) }
            if (isIdle(area, idleSinceMillis)) {
                fileSystem.deleteRecursively(stagingRoot(area), mustExist = false)
            }
        }
    }

    /** 수정 시간을 읽을 수 없는 파일은 손댄 것으로 센다 — 모르는 것을 지우는 쪽으로 기울면 이어 받을 곡을 날린다. */
    private fun isIdle(area: MigrationStagingArea, idleSinceMillis: Long): Boolean {
        val root = stagingRoot(area)
        return MigrationFileKind.entries.none { kind ->
            fileSystem.listOrNull(root / kind.name).orEmpty().any {
                (fileSystem.metadataOrNull(it)?.lastModifiedAtMillis ?: Long.MAX_VALUE) >= idleSinceMillis
            }
        }
    }

    override suspend fun notifyFinished(
        endpoint: MigrationEndpoint,
        token: String,
        summary: MigrationSummary,
    ): Result<Unit> = migrationDataSource.finish(
        host = endpoint.host,
        port = endpoint.port,
        token = token,
        newAudioMediaCount = summary.newAudioMediaCount,
        failedCount = summary.failures.size,
        newMelodyProjectCount = summary.newMelodyProjectCount,
    )

    override suspend fun notifyDeclined(endpoint: MigrationEndpoint, token: String): Result<Unit> =
        migrationDataSource.decline(host = endpoint.host, port = endpoint.port, token = token)

    /** 401 은 토큰이 바뀐 것, 404 는 세션이 닫힌 것이다. */
    private fun Throwable.asSessionExpiredOrSelf(): Throwable {
        val status = (this as? ClientRequestException)?.response?.status
        return if (status == HttpStatusCode.Unauthorized || status == HttpStatusCode.NotFound) {
            MigrationSessionExpiredException(this)
        } else {
            this
        }
    }

    private fun stagingRoot(area: MigrationStagingArea): Path =
        fileManager.getMigrationStagingDirPath().getOrThrow().toPath() / area.name

    private fun stagedPath(area: MigrationStagingArea, file: MigrationFile): Path =
        stagingRoot(area) / file.kind.name / file.name
}

internal fun Throwable.asPairFailure(): Throwable = when ((this as? ClientRequestException)?.response?.status) {
    HttpStatusCode.Unauthorized -> MigrationPairRejectedException()
    HttpStatusCode.NotFound -> MigrationSourceClosedException()
    HttpStatusCode.Conflict -> MigrationSourceBusyException()
    else -> this
}

internal fun FileSystem.moveFile(source: Path, destination: Path) {
    try {
        atomicMove(source, destination)
    } catch (e: IOException) {
        // 목적지에 직접 복사하면 끊긴 반쪽 파일이 이미 있는 같은 파일로 보여 행이 그것을 가리킨다.
        // 예외로 끝나지 않는 중단도 있으니, 목적지가 생기는 것은 바꿔 끼우는 한 걸음이어야 한다.
        val part = "$destination.part".toPath()
        runCatching {
            copy(source, part)
            atomicMove(part, destination)
        }.onFailure {
            delete(part, mustExist = false)
            throw it
        }
        delete(source)
    }
}
