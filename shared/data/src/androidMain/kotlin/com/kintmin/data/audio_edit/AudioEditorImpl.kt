package com.kintmin.data.audio_edit

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import com.kintmin.domain.audio_edit.model.AudioEditPart
import com.kintmin.domain.audio_edit.model.AudioWaveform
import com.kintmin.domain.common.suspendRunCatching
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicIntegerArray
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

internal class AudioEditorImpl constructor(
    private val appContext: Context,
) : AudioEditor {

    private companion object {

        /** 디코더 입출력 대기 시간. 0이면 바쁜 대기가 되고 너무 길면 끝까지 블록된다. */
        const val CODEC_TIMEOUT_US = 10_000L

        /** 길이를 못 읽는 음원의 파형을 뽑을 때 쓰는 상한. */
        const val FALLBACK_DURATION_US = 10 * 60 * 1_000_000L

        /** 읽는 중간 결과를 내보내는 최소 간격. 너무 잦으면 매번 배열 복사와 다시 그리기가 일어난다. */
        const val PROGRESS_EMIT_INTERVAL_MS = 300L

        /** 입력이 끝난 뒤 출력을 기다리는 최대 횟수. [CODEC_TIMEOUT_US]씩이라 약 1초다. */
        const val MAX_EMPTY_POLL_COUNT_AFTER_INPUT_DONE = 100

        /**
         * 파형을 나눠 뜨는 조각 수. 동시에 뜨는 수보다 잘게 쪼갠다 — 코어 성능이 제각각이라
         * 똑같이 나누면 느린 코어가 맡은 조각이 끝까지 꼬리를 끈다.
         */
        const val WAVEFORM_CHUNK_COUNT = 32

        /** 동시에 뜨는 수. AAC 디코더가 소프트웨어라 코어 수만큼 갈라진다. */
        val WAVEFORM_WORKER_COUNT = Runtime.getRuntime().availableProcessors()
    }

    override suspend fun measureDurationMs(audioFileFullPath: String): Result<Long> =
        withContext(Dispatchers.IO) { suspendRunCatching { readDurationMs(audioFileFullPath) } }

    /**
     * 음원을 조각으로 나눠 동시에 디코딩하고, 앞에서부터 이어진 만큼을 주기적으로 내보낸다.
     *
     * 조각이 끝나는 순서는 뒤섞이지만 [AudioWaveform.loadedBucketCount] 는 **앞에서부터 끊기지 않고
     * 채워진 데까지**만 가리킨다 — 화면은 왼쪽부터 차오르는 모습 그대로다.
     */
    override fun extractWaveform(
        audioFileFullPath: String,
        bucketCount: Int,
    ): Flow<AudioWaveform> = channelFlow {
        require(bucketCount > 0) { "파형 버킷 수는 1 이상이어야 합니다." }

        val source = readAudioSource(audioFileFullPath)
        val peaks = IntArray(bucketCount)
        val chunkCount = minOf(WAVEFORM_CHUNK_COUNT, bucketCount)
        val bounds = IntArray(chunkCount + 1) { (bucketCount.toLong() * it / chunkCount).toInt() }
        // 조각마다 어디까지 채웠는지. 쓰는 쪽과 보고하는 쪽이 다른 스레드다.
        val reached = AtomicIntegerArray(chunkCount)
        repeat(chunkCount) { reached.set(it, bounds[it]) }
        val nextChunk = AtomicInteger(0)

        fun connectedBucketCount(): Int {
            for (index in 0 until chunkCount) {
                val filledTo = reached.get(index)
                if (filledTo < bounds[index + 1]) return filledTo
            }
            return bucketCount
        }

        val reporter = launch {
            while (true) {
                send(AudioWaveform(peaks = peaks.toList(), loadedBucketCount = connectedBucketCount()))
                delay(PROGRESS_EMIT_INTERVAL_MS)
            }
        }

        // 먼저 끝낸 쪽이 다음 조각을 가져간다. 빠른 코어가 그만큼 더 맡는다.
        List(minOf(WAVEFORM_WORKER_COUNT, chunkCount)) {
            launch(Dispatchers.IO) {
                while (true) {
                    val index = nextChunk.getAndIncrement()
                    if (index >= chunkCount) break
                    decodeSegmentPeaks(
                        audioFileFullPath = audioFileFullPath,
                        source = source,
                        bucketCount = bucketCount,
                        firstBucket = bounds[index],
                        endBucket = bounds[index + 1],
                        peaks = peaks,
                        onReached = { reached.set(index, it) },
                    )
                    reached.set(index, bounds[index + 1])
                }
            }
        }.joinAll()

        reporter.cancelAndJoin()
        send(AudioWaveform(peaks = peaks.toList(), loadedBucketCount = bucketCount))
    }.flowOn(Dispatchers.IO)

    /** 구간을 나누려면 먼저 전체 길이를 알아야 한다. 트랙과 포맷은 구간들이 다시 쓴다. */
    private fun readAudioSource(audioFileFullPath: String): AudioSource {
        val extractor = MediaExtractor()
        try {
            extractor.setDataSource(audioFileFullPath)

            val trackIndex = (0 until extractor.trackCount).firstOrNull { index ->
                extractor.getTrackFormat(index).getString(MediaFormat.KEY_MIME)
                    ?.startsWith("audio/") == true
            } ?: throw Exception("오디오 트랙을 찾을 수 없습니다.")

            val format = extractor.getTrackFormat(trackIndex)
            return AudioSource(
                trackIndex = trackIndex,
                durationUs = format
                    .takeIf { it.containsKey(MediaFormat.KEY_DURATION) }
                    ?.getLong(MediaFormat.KEY_DURATION)
                    ?.takeIf { it > 0 }
                    ?: FALLBACK_DURATION_US,
                mimeType = format.getString(MediaFormat.KEY_MIME)
                    ?: throw Exception("오디오 포맷을 확인할 수 없습니다."),
            )
        } finally {
            runCatching { extractor.release() }
        }
    }

    private class AudioSource(val trackIndex: Int, val durationUs: Long, val mimeType: String)

    /**
     * [firstBucket] 부터 [endBucket] 앞까지를 PCM으로 디코딩해 버킷별 최대 진폭만 [peaks] 에 남긴다.
     *
     * 샘플을 전부 메모리에 들고 있지 않아 길이에 상관없이 메모리 사용이 일정하다.
     * 버킷 인덱스는 샘플의 표시 시각으로 계산해서, 가변 비트레이트여도 시간축이 어긋나지 않는다.
     * 구간들이 [peaks] 를 함께 쓰지만 담당 범위가 겹치지 않아 서로의 값을 덮지 않는다.
     * 수집이 취소되면 다음 검사에서 멈추고 finally에서 코덱을 정리한다.
     */
    private suspend fun decodeSegmentPeaks(
        audioFileFullPath: String,
        source: AudioSource,
        bucketCount: Int,
        firstBucket: Int,
        endBucket: Int,
        peaks: IntArray,
        onReached: (Int) -> Unit,
    ) {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null

        try {
            extractor.setDataSource(audioFileFullPath)
            extractor.selectTrack(source.trackIndex)

            val durationUs = source.durationUs
            // 맡은 지점보다 뒤에서 시작하면 그 사이가 빈다. 앞의 동기 프레임에서 시작해 담당 밖은 버린다.
            if (firstBucket > 0) {
                extractor.seekTo(
                    firstBucket.toLong() * durationUs / bucketCount,
                    MediaExtractor.SEEK_TO_PREVIOUS_SYNC,
                )
            }

            codec = MediaCodec.createDecoderByType(source.mimeType).apply {
                configure(extractor.getTrackFormat(source.trackIndex), null, null, 0)
                start()
            }

            // 출력 버퍼마다 새로 잡으면 버퍼 수만큼 배열이 생긴다. 한 번 잡아 다시 쓴다.
            var sampleScratch = ShortArray(0)
            val bufferInfo = MediaCodec.BufferInfo()
            var isInputDone = false
            var emptyPollCountAfterInputDone = 0
            // 디코더는 첫 출력 버퍼 전에 출력 포맷을 알려 준다. 버퍼마다 outputFormat 을 읽으면
            // 그 조회가 디코딩보다 비싸다.
            var pcmEncoding = android.media.AudioFormat.ENCODING_PCM_16BIT

            while (true) {
                currentCoroutineContext().ensureActive()

                if (!isInputDone) {
                    val inputIndex = codec.dequeueInputBuffer(CODEC_TIMEOUT_US)
                    if (inputIndex >= 0) {
                        val inputBuffer = codec.getInputBuffer(inputIndex)!!
                        val sampleSize = extractor.readSampleData(inputBuffer, 0)
                        if (sampleSize < 0) {
                            codec.queueInputBuffer(
                                inputIndex,
                                0,
                                0,
                                0,
                                MediaCodec.BUFFER_FLAG_END_OF_STREAM,
                            )
                            isInputDone = true
                        } else {
                            codec.queueInputBuffer(inputIndex, 0, sampleSize, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }

                val outputIndex = codec.dequeueOutputBuffer(bufferInfo, CODEC_TIMEOUT_US)
                if (outputIndex >= 0) {
                    emptyPollCountAfterInputDone = 0
                    var isSegmentDone = false
                    if (bufferInfo.size > 0) {
                        val bucketIndex = (bufferInfo.presentationTimeUs * bucketCount / durationUs)
                            .toInt()
                            .coerceIn(0, bucketCount - 1)

                        if (bucketIndex >= endBucket) {
                            isSegmentDone = true
                        } else if (bucketIndex >= firstBucket) {
                            val outputBuffer = codec.getOutputBuffer(outputIndex)!!
                            val shortCount = bufferInfo.size / Short.SIZE_BYTES
                            if (sampleScratch.size < shortCount) sampleScratch = ShortArray(shortCount)
                            val peak = peakOf(
                                buffer = outputBuffer,
                                offset = bufferInfo.offset,
                                size = bufferInfo.size,
                                pcmEncoding = pcmEncoding,
                                scratch = sampleScratch,
                            )
                            if (peak > peaks[bucketIndex]) peaks[bucketIndex] = peak
                            // 구간 안에서는 앞에서부터 순서대로라 지금 버킷 앞까지는 다 채워졌다
                            onReached(bucketIndex)
                        }
                    }
                    codec.releaseOutputBuffer(outputIndex, false)

                    if (isSegmentDone) break
                    if (bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) break
                } else if (outputIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    pcmEncoding = codec.outputFormat.pcmEncoding()
                } else if (outputIndex == MediaCodec.INFO_TRY_AGAIN_LATER && isInputDone) {
                    // 입력이 끝나도 디코더에 남은 출력이 늦게 나올 수 있어 끝 표시를 기다린다.
                    // 끝 표시를 주지 않는 디코더에서 멈추지 않도록 한동안 출력이 없으면 끝낸다.
                    if (++emptyPollCountAfterInputDone >= MAX_EMPTY_POLL_COUNT_AFTER_INPUT_DONE) break
                }
            }
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }

    /** 디코더 출력의 PCM 인코딩. 명시가 없으면 16비트다. */
    private fun MediaFormat.pcmEncoding(): Int =
        takeIf { it.containsKey(MediaFormat.KEY_PCM_ENCODING) }
            ?.getInteger(MediaFormat.KEY_PCM_ENCODING)
            ?: android.media.AudioFormat.ENCODING_PCM_16BIT

    override suspend fun render(
        sourceFileFullPath: String,
        parts: List<AudioEditPart>,
        outputFileFullPath: String,
    ): Result<Long> = suspendRunCatching {
        require(parts.any { it is AudioEditPart.Audio }) { "소리가 남은 조각이 없습니다." }
        require(parts.all { it.durationMs > 0 }) { "길이가 0인 조각은 편집할 수 없습니다." }

        val composition = buildComposition(sourceFileFullPath, parts)

        // Transformer는 Looper가 있는 스레드에서 만들고 시작해야 한다
        withContext(Dispatchers.Main) {
            suspendCancellableCoroutine { continuation ->
                val transformer = Transformer.Builder(appContext)
                    // 입력이 이미 AAC면 재인코딩 없이 컨테이너만 바꿔 담는다(무손실)
                    .setAudioMimeType(MimeTypes.AUDIO_AAC)
                    .addListener(object : Transformer.Listener {
                        override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                            continuation.resume(Unit)
                        }

                        override fun onError(
                            composition: Composition,
                            exportResult: ExportResult,
                            exportException: ExportException,
                        ) {
                            continuation.resumeWithException(exportException)
                        }
                    })
                    .build()

                // 취소는 아무 스레드에서나 올 수 있는데 Transformer는 만든 스레드에서만 다룰 수 있다.
                // 멈춘 뒤에 지워야 남은 쓰기가 출력 파일을 다시 만들지 않는다.
                continuation.invokeOnCancellation {
                    Handler(Looper.getMainLooper()).post {
                        runCatching { transformer.cancel() }
                        runCatching { File(outputFileFullPath).delete() }
                    }
                }
                transformer.start(composition, outputFileFullPath)
            }
        }

        readDurationMs(outputFileFullPath)
    }.onFailure {
        // 실패한 출력 파일을 남겨두면 고아 파일이 된다
        runCatching { File(outputFileFullPath).delete() }
    }

    /**
     * 같은 파일의 구간과 무음을 시간순으로 이어붙인 Composition.
     *
     * 소리 조각은 클리핑만 다른 EditedMediaItem으로, 무음은 시퀀스의 gap으로 넣으면
     * Transformer가 순서대로 연결해준다.
     */
    private fun buildComposition(
        sourceFileFullPath: String,
        parts: List<AudioEditPart>,
    ): Composition {
        val sourceUri = Uri.fromFile(File(sourceFileFullPath))

        // 시퀀스가 오디오 트랙만 낸다고 밝혀 둔다. 그래야 gap이 무음 오디오로 채워지고,
        // 맨 앞이 무음이어도 출력에 오디오 트랙이 생긴다.
        val sequenceBuilder = EditedMediaItemSequence.Builder(setOf(C.TRACK_TYPE_AUDIO))

        parts.forEach { part ->
            when (part) {
                is AudioEditPart.Audio -> {
                    val mediaItem = MediaItem.Builder()
                        .setUri(sourceUri)
                        .setClippingConfiguration(
                            MediaItem.ClippingConfiguration.Builder()
                                .setStartPositionMs(part.startMs)
                                .setEndPositionMs(part.endMs)
                                .build()
                        )
                        .build()

                    sequenceBuilder.addItem(
                        EditedMediaItem.Builder(mediaItem)
                            .setRemoveVideo(true)
                            .build()
                    )
                }

                is AudioEditPart.Silence -> sequenceBuilder.addGap(part.durationMs * 1_000)
            }
        }

        return Composition.Builder(sequenceBuilder.build()).build()
    }

    private fun readDurationMs(fileFullPath: String): Long {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(fileFullPath)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()
                ?: throw Exception("음원 길이를 확인할 수 없습니다.")
        } finally {
            runCatching { retriever.release() }
        }
    }
}
