package com.kintmin.data.repository_impl

import com.kintmin.data.engine.pitch.PitchEstimator
import com.kintmin.data.engine.pitch.ReleaseAsset
import com.kintmin.data.local_db.converter.PitchNotesJson
import com.kintmin.data.local_db.dao.KaraokePitchDao
import com.kintmin.data.local_db.model.KaraokePitchEntity
import com.kintmin.data.local_file.systemFileSystem
import com.kintmin.domain.karaoke_pitch.model.KaraokePitchException
import com.kintmin.domain.karaoke_pitch.model.KaraokePitchProgress
import com.kintmin.domain.karaoke_pitch.model.PitchNote
import com.kintmin.domain.karaoke_pitch.model.PitchTrack
import com.kintmin.domain.karaoke_pitch.repository.KaraokePitchRepository
import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeoutConfig
import io.ktor.client.plugins.timeout
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.isSuccess
import io.ktor.utils.io.readAvailable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import kotlinx.io.IOException
import okio.BufferedSink
import okio.FileSystem
import okio.HashingSink
import okio.Path
import okio.buffer
import okio.use

internal class KaraokePitchRepositoryImpl(
    private val client: HttpClient,
    private val estimator: PitchEstimator,
    private val karaokePitchDao: KaraokePitchDao,
    private val fileSystem: FileSystem = systemFileSystem,
) : KaraokePitchRepository {

    override suspend fun getSavedNotes(audioMediaId: Int): List<PitchNote>? = withContext(Dispatchers.IO) {
        karaokePitchDao.getByAudioMediaId(audioMediaId)?.let { PitchNotesJson.decode(it.notesJson) }
    }

    override suspend fun saveNotes(audioMediaId: Int, notes: List<PitchNote>) = withContext(Dispatchers.IO) {
        karaokePitchDao.upsert(KaraokePitchEntity(audioMediaId = audioMediaId, notesJson = PitchNotesJson.encode(notes)))
    }

    override suspend fun pendingDownloadBytes(): Long = withContext(Dispatchers.IO) {
        assets().filterNot(::isInstalled).sumOf { it.sizeBytes }
    }

    /** [onProgress] 는 다른 스레드에서 불릴 수 있다. */
    override suspend fun estimatePitch(
        audioFileFullPath: String,
        onProgress: (KaraokePitchProgress) -> Unit,
    ): PitchTrack = withContext(Dispatchers.IO) {
        val engine = estimator.engineAsset()
        val current = listOfNotNull(engine, ReleaseAsset.MODEL)
        // 버전이 바뀌면 이름이 바뀐다. 옛 파일은 사용자가 지울 길이 없어 받기 전에 치운다.
        fileSystem.deleteChildrenExcept(estimator.assetDir, current.map { it.name }.toSet())
        val pending = current.filterNot(::isInstalled)
        val totalBytes = pending.sumOf { it.sizeBytes }.coerceAtLeast(1)
        var doneBytes = 0L
        for (asset in pending) {
            download(asset) { received -> onProgress(KaraokePitchProgress.Downloading((doneBytes + received).toFloat() / totalBytes)) }
            doneBytes += asset.sizeBytes
        }
        estimator.estimate(audioFileFullPath, engine?.let(::installed), installed(ReleaseAsset.MODEL), onProgress)
    }

    private fun assets(): List<ReleaseAsset> = listOfNotNull(estimator.engineAsset(), ReleaseAsset.MODEL)

    private fun installed(asset: ReleaseAsset): Path = estimator.assetDir / asset.name

    /** 받을 때 해시를 대조하고 다 받은 뒤에만 제자리로 옮기므로, 제자리의 파일은 크기만 본다. */
    private fun isInstalled(asset: ReleaseAsset): Boolean =
        fileSystem.metadataOrNull(installed(asset))?.size == asset.sizeBytes

    private suspend fun download(asset: ReleaseAsset, onReceived: (Long) -> Unit) {
        fileSystem.createDirectories(estimator.assetDir)
        val target = installed(asset)
        val temp = estimator.assetDir / "${asset.name}.tmp"
        try {
            val hashing = HashingSink.sha256(fileSystem.sink(temp))
            try {
                hashing.buffer().use { sink -> receive(asset, sink, onReceived) }
            } catch (e: IOException) {
                throw KaraokePitchException.DownloadFailed(asset.name, e)
            }
            if (hashing.hash.hex() != asset.sha256) throw KaraokePitchException.IntegrityMismatch(asset.name)
            fileSystem.atomicMove(temp, target)
        } finally {
            fileSystem.delete(temp)
        }
    }

    private suspend fun receive(asset: ReleaseAsset, sink: BufferedSink, onReceived: (Long) -> Unit) {
        client.prepareGet(asset.url) {
            timeout { requestTimeoutMillis = HttpTimeoutConfig.INFINITE_TIMEOUT_MS }
        }.execute { response ->
            if (!response.status.isSuccess()) {
                throw KaraokePitchException.DownloadFailed(asset.name, IOException("HTTP ${response.status.value}"))
            }
            val channel = response.bodyAsChannel()
            val buffer = ByteArray(BUFFER_SIZE)
            var received = 0L
            while (true) {
                val count = channel.readAvailable(buffer)
                if (count == -1) break
                sink.write(buffer, 0, count)
                received += count
                onReceived(received)
            }
        }
    }

    private companion object {
        const val BUFFER_SIZE = 64 * 1024
    }
}

internal fun FileSystem.deleteChildrenExcept(dir: Path, keep: Set<String>) {
    listOrNull(dir)?.filter { it.name !in keep }?.forEach { delete(it) }
}
