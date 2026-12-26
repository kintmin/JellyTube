package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.EarTestSound
import com.kintmin.domain.ear_training.model.EarTestStep
import com.kintmin.domain.ear_training.model.Polyrhythm
import com.kintmin.domain.ear_training.model.PolyrhythmQuestion
import com.kintmin.domain.ear_training.model.PolyrhythmQuestion.MeetingCue
import com.kintmin.domain.ear_training.model.TimedStep
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE

/** 둘, 셋, 넷, 다섯으로 모두 나누어떨어진다. */
private const val CYCLE_TICK = 2 * MelodyNote.TICKS_PER_BEAT

/** 문제에서 되풀이하는 바퀴의 수. */
const val POLYRHYTHM_CYCLES = 4
private const val SOLUTION_CYCLES = 2

/** 다음 소리까지 이으면 언제 시작했는지 흐려진다. */
private const val NOTE_TICK = MelodyNote.TICKS_PER_BEAT / 4

private const val STRONG = 127
private const val NORMAL = 85

/** 위와 아래가 갈라 들리게 두 옥타브 가까이 벌린다. 으뜸음에서 센 반음 수다. */
private const val UPPER = SEMITONES_PER_OCTAVE + 4
private const val UPPER_FIRST = SEMITONES_PER_OCTAVE + 7
private const val LOWER = -SEMITONES_PER_OCTAVE

/** 이어 들려주는 한 토막. 울리지 않는 쪽은 뺀다. */
private class Section(val polyrhythm: Polyrhythm, val hasUpper: Boolean = true, val hasLower: Boolean = true)

/** 풀이는 위만, 아래만, 함께의 차례로 들려주고, [chosen] 이 틀렸으면 고른 답과 정답을 덧붙인다. */
fun PolyrhythmQuestion.soundOf(part: EarTestPart, chosen: Polyrhythm?): EarTestSound = when (part) {
    EarTestPart.WHOLE, EarTestPart.QUESTION -> EarTestSound(
        score = scoreOf(listOf(Section(answer)), POLYRHYTHM_CYCLES, meetingCue),
        leadInMs = 0,
        steps = List(POLYRHYTHM_CYCLES) { TimedStep(it * CYCLE_TICK, EarTestStep.Cycle(it)) },
    )

    EarTestPart.SOLUTION -> {
        val sections = listOf(Section(answer, hasLower = false), Section(answer, hasUpper = false), Section(answer)) +
            if (chosen != null && chosen != answer) listOf(Section(chosen), Section(answer)) else emptyList()
        EarTestSound(
            score = scoreOf(sections, SOLUTION_CYCLES, MeetingCue.HIGHER_AND_STRONGER),
            leadInMs = 0,
            steps = sections.flatMapIndexed { index, section -> section.stepsAt(index) },
        )
    }
}

/** 채점한 뒤 보기 하나가 내는 소리. */
fun PolyrhythmQuestion.soundOfPolyrhythm(polyrhythm: Polyrhythm): MelodyScore =
    scoreOf(listOf(Section(polyrhythm)), SOLUTION_CYCLES, MeetingCue.HIGHER_AND_STRONGER)

/** 토막 사이는 한 바퀴를 비운다. 바로 이으면 어디서 바뀌었는지 들리지 않는다. */
private fun startOf(section: Int, cycles: Int): Int = section * (cycles + 1) * CYCLE_TICK

private fun Section.stepsAt(index: Int): List<TimedStep> {
    val start = startOf(index, SOLUTION_CYCLES)
    val pulses = (0 until SOLUTION_CYCLES).flatMap { cycle ->
        polyrhythm.onsets.mapNotNull { onset ->
            val upper = onset.upperOrder.takeIf { hasUpper }
            val lower = onset.lowerOrder.takeIf { hasLower }
            if (upper == null && lower == null) return@mapNotNull null
            TimedStep(
                startTick = start + cycle * CYCLE_TICK + onset.position * CYCLE_TICK / (polyrhythm.upper * polyrhythm.lower),
                step = EarTestStep.Pulse(section = index, upperOrder = upper, lowerOrder = lower),
            )
        }
    }
    return pulses + TimedStep(start + SOLUTION_CYCLES * CYCLE_TICK, step = null)
}

private fun PolyrhythmQuestion.scoreOf(sections: List<Section>, cycles: Int, cue: MeetingCue): MelodyScore {
    val upper = mutableListOf<MelodyNote>()
    val lower = mutableListOf<MelodyNote>()
    sections.forEachIndexed { index, section ->
        repeat(cycles) { cycle ->
            val start = startOf(index, cycles) + cycle * CYCLE_TICK
            fun notesOf(count: Int, midiOf: (order: Int) -> Int) = List(count) { order ->
                val isStrong = order == 0 && cue != MeetingCue.NONE
                MelodyNote(start + order * CYCLE_TICK / count, NOTE_TICK, midiOf(order), if (isStrong) STRONG else NORMAL)
            }
            if (section.hasUpper) {
                upper += notesOf(section.polyrhythm.upper) { order ->
                    tonicMidi + if (order == 0 && cue == MeetingCue.HIGHER_AND_STRONGER) UPPER_FIRST else UPPER
                }
            }
            if (section.hasLower) lower += notesOf(section.polyrhythm.lower) { tonicMidi + LOWER }
        }
    }
    return MelodyScore(
        bpm = bpm,
        layers = listOf(
            MelodyNoteLayer(MelodyInstrument.SOFT_LEAD, upper, volume = 0.42f),
            MelodyNoteLayer(MelodyInstrument.BASS, lower),
        ),
    )
}
