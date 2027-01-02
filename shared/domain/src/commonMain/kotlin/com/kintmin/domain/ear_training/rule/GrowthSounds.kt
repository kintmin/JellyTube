package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.CueSound
import com.kintmin.domain.ear_training.model.Sea
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore
import kotlin.math.roundToInt

/** 한 박이 1초라 음표의 자리를 초로 적는다. */
private const val BPM = 60
private const val KICK = 36
private const val BASS_ROOT = 36

/** 소리를 내라고 한 뒤 들리기까지 걸리는 시간(초)의 어림. 그림에 맞출 소리는 이만큼 앞당긴다. */
internal const val SOUND_LEAD_SECONDS = .1f

/** 누른 답에서 나온 방울이 생물에게 닿는 때(초). */
const val HIT_BUBBLE_SECONDS = .26f
private const val HIT_PEAK = .3
private const val GULP_PEAK = .21

/** 지난 표지는 맺는 화음이 가라앉기 시작할 때 알린다. */
private const val WAYPOINT_AFTER_GLOW = .55f

/**
 * 바다마다의 음역. 깊을수록 낮고 두껍다. [ladder] 는 방울이 들어갈 때마다 밟고 오르는 음, [ending] 은 다 들어가고 맺는 화음,
 * [waypointRoot] 는 표지를 지날 때 짚는 으뜸음이다.
 */
private class Register(val ladder: List<Int>, val ending: List<Int>, val waypointRoot: Int)

private val Sea.register: Register
    get() = when (this) {
        Sea.SHALLOW -> Register(listOf(67, 69, 72, 74, 76, 79, 81, 84, 86, 88, 91, 93), listOf(72, 76, 79, 84, 88), waypointRoot = 84)
        Sea.COAST -> Register(listOf(60, 62, 64, 67, 69, 72, 74, 76, 79, 81, 84, 86), listOf(60, 64, 67, 72, 76, 79), waypointRoot = 72)
        Sea.OPEN -> Register(listOf(52, 55, 57, 60, 62, 64, 67, 69, 72, 74, 76, 79), listOf(48, 55, 60, 64, 67, 72, 76), waypointRoot = 60)
        Sea.DEEP -> Register(listOf(43, 45, 48, 50, 52, 55, 57, 60, 62, 64, 67, 69), listOf(36, 43, 48, 55, 60, 64, 67, 72), waypointRoot = 48)
    }

/** 아케이드에서 맞힌 순간, 방울 하나를 삼키는 소리. */
fun hitSoundIn(sea: Sea): CueSound = BubblePcm(listOf(HIT_BUBBLE_SECONDS - SOUND_LEAD_SECONDS), sea, HIT_PEAK).let { bubble ->
    CueSound(score = MelodyScore(layers = listOf(bubble.toLayer())), pcm = bubble)
}

/** 자라는 소리. 방울마다 한 음씩 밟고 오르고, 다 들어가면 화음으로 맺고, 표지를 지났으면 짧게 알린다. */
fun GrowthTimeline.sound(): CueSound {
    val sea = growth.creature.sea
    val register = sea.register
    val depth = sea.ordinal
    val gulps = gulps.map { it - SOUND_LEAD_SECONDS }
    val glowAt = glowAt - SOUND_LEAD_SECONDS
    val climbing = gulps.flatMapIndexed { index, at ->
        // 방울이 적어도 첫 음에서 끝 음까지 오른다.
        val step = if (gulps.size == 1) 0 else (index * register.ladder.lastIndex / gulps.lastIndex.toFloat()).roundToInt()
        val note = noteAt(at, seconds = .2f, midi = register.ladder[step], velocity = 74 + step * 3)
        listOfNotNull(note, note.copy(midi = note.midi - 12, velocity = note.velocity - 12).takeIf { sea >= Sea.OPEN })
    }
    val ending = register.ending.map { noteAt(glowAt, seconds = 1.9f, midi = it, velocity = 100 + depth * 5) }
    val waypointAt = glowAt + WAYPOINT_AFTER_GLOW
    val waypoint = if (passedWaypoint == null) emptyList() else waypointNotes(waypointAt, register.waypointRoot)
    val kicks = listOfNotNull(
        noteAt(glowAt, seconds = .2f, midi = KICK, velocity = 70 + depth * 15).takeIf { sea != Sea.SHALLOW },
        noteAt(waypointAt + .39f, seconds = .2f, midi = KICK, velocity = 64 + depth * 16).takeIf { passedWaypoint != null },
    )
    val bass = listOf(noteAt(glowAt, seconds = 1.6f, midi = BASS_ROOT, velocity = 90 + depth * 5)).filter { sea >= Sea.OPEN }
    val bubbles = BubblePcm(gulps, sea, GULP_PEAK)
    return CueSound(
        score = MelodyScore(
            bpm = BPM,
            layers = listOf(
                MelodyNoteLayer(MelodyInstrument.PIANO, climbing, volume = .42f),
                MelodyNoteLayer(MelodyInstrument.PIANO, ending + waypoint),
                MelodyNoteLayer(MelodyInstrument.BASS_GUITAR, bass, volume = .8f),
                MelodyNoteLayer(MelodyInstrument.ACOUSTIC_DRUMS, kicks, volume = .8f),
                bubbles.toLayer(),
            ).filter { it.hasSound },
        ),
        pcm = bubbles,
    )
}

/** 딸림음을 세 번 두드리고 으뜸화음으로 맺는다. */
private fun waypointNotes(at: Float, root: Int): List<MelodyNote> {
    val knocks = listOf(0f, .13f, .26f).flatMap { after ->
        listOf(root - 5, root - 17).map { noteAt(at + after, seconds = .1f, midi = it, velocity = 92) }
    }
    return knocks + listOf(root - 12, root, root + 4, root + 7).map { noteAt(at + .39f, seconds = 1.5f, midi = it, velocity = 110) }
}

internal fun noteAt(at: Float, seconds: Float, midi: Int, velocity: Int) = MelodyNote(
    startTick = (at * MelodyNote.TICKS_PER_BEAT).roundToInt(),
    lengthTick = (seconds * MelodyNote.TICKS_PER_BEAT).roundToInt(),
    midi = midi,
    velocity = velocity.coerceIn(1, MelodyNote.MAX_VELOCITY),
)
