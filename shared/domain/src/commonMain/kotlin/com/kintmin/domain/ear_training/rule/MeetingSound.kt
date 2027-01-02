package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.CueSound
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore

private const val BPM = 60
private const val KICK = 36

/** 바다까지 바뀌면 한 음 낮은 조에서 더 크게 연다. */
private const val TONIC = 36
private const val NEW_SEA_TONIC = 34

/** 딸림음에서 박마다 밟고 오르는 음. */
private val RISING = listOf(12, 16, 19, 22, 24, 28, 31, 34)

/** 새로운 생물을 만나는 소리. 딸림화음에서 숨을 고르며 빨라지다가 으뜸화음으로 풀리고, 바다가 바뀌면 버금딸림화음을 거쳐 한 번 더 열린다. */
fun MeetingTimeline.sound(): CueSound {
    val tonic = if (seaAt == null) TONIC else NEW_SEA_TONIC
    val five = tonic + 7
    val wait = beats.flatMapIndexed { index, at ->
        // 촘촘해진 박에서 길게 누르면 뭉친다.
        val seconds = if (index < 4) .5f else .14f
        listOfNotNull(
            noteAt(at, seconds, midi = five, velocity = 58 + index * 5),
            noteAt(at, seconds, midi = five + RISING[index], velocity = 48 + index * 6),
            noteAt(at, seconds, midi = five + RISING[index] - 7, velocity = 44 + index * 6).takeIf { index > 2 },
        )
    }
    val burst = chordAt(burstAt, seconds = 3.2f, tonic, listOf(-12, 0, 7, 12, 16, 19, 24, 28), velocity = 112)
    val sparkle = listOf(31, 36, 40, 43, 48, 52).mapIndexed { index, step ->
        noteAt(burstAt + .12f + index * .085f, seconds = 1.6f, midi = tonic + step, velocity = 96 - index * 7)
    }
    val opening = if (seaAt == null) {
        emptyList()
    } else {
        chordAt(seaAt, seconds = 1.2f, tonic + 5, listOf(-12, 0, 7, 12, 16, 19, 24), velocity = 100) +
            chordAt(nameAt, seconds = 3.4f, tonic, listOf(-12, 0, 7, 16, 24, 28, 31, 36), velocity = 118)
    }
    val kicks = beats.mapIndexed { index, at -> noteAt(at, seconds = .2f, midi = KICK, velocity = 60 + index * 6) } +
        listOfNotNull(burstAt, nameAt.takeIf { seaAt != null })
            .map { noteAt(it, seconds = .3f, midi = KICK, velocity = MelodyNote.MAX_VELOCITY) }
    return CueSound(
        MelodyScore(
            bpm = BPM,
            layers = listOf(
                MelodyNoteLayer(MelodyInstrument.PIANO, wait + burst + sparkle + opening),
                MelodyNoteLayer(MelodyInstrument.ACOUSTIC_DRUMS, kicks, volume = .8f),
            ),
        ),
    )
}

private fun chordAt(at: Float, seconds: Float, root: Int, steps: List<Int>, velocity: Int): List<MelodyNote> =
    steps.map { noteAt(at, seconds, midi = root + it, velocity = velocity) }
