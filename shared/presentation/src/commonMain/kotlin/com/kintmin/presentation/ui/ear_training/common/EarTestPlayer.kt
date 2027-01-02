package com.kintmin.presentation.ui.ear_training.common

import com.kintmin.domain.ear_training.model.CueSound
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
                val positionMs = melodyPlayer.currentPositionMs ?: 0
                // 드럼과 피아노는 들리지 않게 된 여운까지 재생이 이어져, 다 들은 뒤에도 재생 중으로 남는다.
                if (positionMs >= sound.score.endMs + TAIL_MS) break
                onSoundingChange(
                    Sounding(
                        part = part,
                        isLeadIn = positionMs < sound.leadInMs,
                        countdown = sound.countdownAt(positionMs),
                        countedBeat = sound.countedBeatAt(positionMs),
                        step = sound.stepAt(positionMs),
                        cell = sound.cellAt(positionMs),
                    ),
                )
                delay(POSITION_POLLING_INTERVAL)
            }
            onSoundingChange(null)
        }
    }

    /** 다 들려줄 때까지 기다린다. */
    suspend fun playToEnd(part: EarTestPart, sound: EarTestSound) {
        play(part, sound)
        soundingFollower?.join()
    }

    fun play(score: MelodyScore) = play(CueSound(score))

    fun play(cue: CueSound) {
        stop()
        if (playbackController.isPlaying) playbackController.pause()
        melodyPlayer.play(cue.score, startAtMs = 0) { cue.pcm }
    }

    fun stop() {
        soundingFollower?.cancel()
        melodyPlayer.pause()
        onSoundingChange(null)
    }

    fun release() = melodyPlayer.release()

    private companion object {
        /** 더 길면 화면에 세는 박이 들리는 박보다 눈에 띄게 늦는다. */
        val POSITION_POLLING_INTERVAL = 40.milliseconds
        const val TAIL_MS = 300
    }
}
