package com.kintmin.data.karaoke_pitch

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
import kotlinx.serialization.json.Json
import okio.BufferedSink
import okio.FileSystem
import okio.HashingSink
import okio.Path
import okio.Path.Companion.toPath
import okio.buffer
import okio.use

internal class KaraokePitchRepositoryImpl(
    private val client: HttpClient,
    private val estimator: PitchEstimator,
    private val fileSystem: FileSystem = FileSystem.SYSTEM,
) : KaraokePitchRepository {

    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun getSavedNotes(audioMediaId: Int, audioFileFullPath: String): List<PitchNote>? =
        withContext(Dispatchers.IO) {
            val file = resultFile(audioMediaId)
            if (!fileSystem.exists(file)) return@withContext null
            val saved = runCatching { json.decodeFromString<SavedPitchNotes>(fileSystem.read(file) { readUtf8() }) }
                .getOrNull() ?: return@withContext null
            if (saved.version != RESULT_VERSION || saved.sourceFileName != audioFileFullPath.toPath().name) return@withContext null
            saved.notes.map { PitchNote(startMs = it[0], endMs = it[1], midi = it[2].toInt()) }
        }

    override suspend fun saveNotes(audioMediaId: Int, audioFileFullPath: String, notes: List<PitchNote>) =
        withContext(Dispatchers.IO) {
            val saved = SavedPitchNotes(
                version = RESULT_VERSION,
                sourceFileName = audioFileFullPath.toPath().name,
                notes = notes.map { listOf(it.startMs, it.endMs, it.midi.toLong()) },
            )
            val file = resultFile(audioMediaId)
            fileSystem.createDirectories(estimator.resultDir)
            val temp = file.parent!! / "${file.name}.tmp"
            fileSystem.write(temp) { writeUtf8(json.encodeToString(SavedPitchNotes.serializer(), saved)) }
            fileSystem.atomicMove(temp, file)
        }

    override suspend fun pendingDownloadBytes(): Long = withContext(Dispatchers.IO) {
        assets().filterNot(::isInstalled).sumOf { it.sizeBytes }
    }

    override suspend fun estimatePitch(
        audioFileFullPath: String,
        onProgress: (KaraokePitchProgress) -> Unit,
    ): PitchTrack = withContext(Dispatchers.IO) {
        val engine = estimator.engineAsset()
        val pending = listOfNotNull(engine, ReleaseAsset.MODEL).filterNot(::isInstalled)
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

    private fun resultFile(audioMediaId: Int): Path = estimator.resultDir / "$audioMediaId.json"

    private companion object {
        const val RESULT_VERSION = 1
        const val BUFFER_SIZE = 64 * 1024
    }
}
