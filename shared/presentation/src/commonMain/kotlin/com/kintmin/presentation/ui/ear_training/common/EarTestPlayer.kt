package com.kintmin.presentation.ui.ear_training.common

import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.EarTestSound
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.presentation.port.playback.MelodyPlayer
import com.kintmin.presentation.port.playback.PlaybackController
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Sounding
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

/** 문제를 들려주면서 지금 무엇이 울리는지 [onSoundingChange] 로 알린다. */
class EarTestPlayer(
    private val scope: CoroutineScope,
    private val melodyPlayer: MelodyPlayer,
    private val playbackController: PlaybackController,
    private val onSoundingChange: (Sounding?) -> Unit,
) {
    private var soundingFollower: Job? = null

    fun play(part: EarTestPart, sound: EarTestSound) {
        play(sound.score)
        soundingFollower = scope.launch {
            while (melodyPlayer.isPlaying) {
                val isLeadIn = (melodyPlayer.currentPositionMs ?: 0) < sound.leadInMs
                onSoundingChange(Sounding(part, isLeadIn))
                delay(POSITION_POLLING_INTERVAL)
            }
            onSoundingChange(null)
        }
    }

    fun play(score: MelodyScore) {
        stop()
        if (playbackController.isPlaying) playbackController.pause()
        melodyPlayer.play(score, startAtMs = 0) { null }
    }

    fun stop() {
        soundingFollower?.cancel()
        melodyPlayer.pause()
        onSoundingChange(null)
    }

    fun release() = melodyPlayer.release()

    private companion object {
        val POSITION_POLLING_INTERVAL = 100.milliseconds
    }
}
