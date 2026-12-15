package com.kintmin.jellytube.adapter.worker

import android.content.Context
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.kintmin.domain.lyrics.model.LyricsVariant
import com.kintmin.jellytube.worker.LyricsVariantWorker
import com.kintmin.presentation.port.background_work.StartLyricsVariantCreation
import kotlinx.coroutines.flow.first

class StartLyricsVariantCreationImpl(
    private val appContext: Context,
) : StartLyricsVariantCreation {

    override suspend operator fun invoke(
        audioMediaId: Int,
        lyricFileFullPath: String,
        variant: LyricsVariant,
    ) {
        val request = OneTimeWorkRequestBuilder<LyricsVariantWorker>()
            .setInputData(
                workDataOf(
                    LyricsVariantWorker.INPUT_DATA_AUDIO_MEDIA_ID to audioMediaId,
                    LyricsVariantWorker.INPUT_DATA_LYRIC_FILE_FULL_PATH to lyricFileFullPath,
                    LyricsVariantWorker.INPUT_DATA_VARIANT to variant.name,
                )
            )
            .addTag(TAG)
            .build()
        val workManager = WorkManager.getInstance(appContext)
        workManager.enqueue(request)
        workManager.getWorkInfoByIdFlow(request.id).first { it == null || it.state.isFinished }
    }

    companion object {
        const val TAG = "lyrics_variant"
    }
}
