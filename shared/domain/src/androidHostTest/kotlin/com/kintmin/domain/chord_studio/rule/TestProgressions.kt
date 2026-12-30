package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordPlacement
import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.ChordSetting
import com.kintmin.domain.chord_studio.model.ChordVoicing
import com.kintmin.domain.chord_studio.model.SungTune
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.musictheory.ChordKind
import kotlin.random.Random

/** 4박 곡의 한 마디. */
internal val BAR = MelodyScore().ticksPerBar

/** 고를 수 있는 박자마다 하나씩, 아직 빈 곡. */
internal val EMPTY_SONGS: List<MelodyScore> = MelodyScore.BEATS_PER_BAR_OPTIONS.map { MelodyScore(beatsPerBar = it) }

/** 곡의 처음에 새 레이어로 붙이는 자리. */
internal fun MelodyScore.atStart() = ChordPlacement(this, layerIndex = null, startTick = 0)

/** [lowest] 부터 위로 부르는 멜로디가 있는 곡. */
internal fun songAbove(lowest: Int, beatsPerBar: Int = 4) = MelodyScore(
    beatsPerBar = beatsPerBar,
    layers = listOf(MelodyNoteLayer(MelodyInstrument.LEAD, List(32) { MelodyNote(it * BEAT, BEAT, lowest + it % 4 * 2) })),
)

/** 실제로 나올 수 있는 이은 화음. 화음 하나뿐인 것과, 추천을 따라 아무렇게나 이은 것이다. */
internal val POSSIBLE_PROGRESSIONS: List<ChordProgression> = Random(seed = 1).let { random ->
    ChordKind.entries.flatMap { first ->
        val single = ChordProgression(first)
        listOf(single, (1..5).fold(single) { progression, _ -> progression + recommendNextChords(progression).random(random) })
    }
}

/** 여섯 칸은 그대로 두고 화음마다 길이를 달리해, 한 칸을 이웃과 나눠 쓰기도 하고 여러 칸에 걸치기도 하는 것. */
internal val ChordProgression.uneven: ChordProgression
    get() = copy(links = links.zip(listOf(1, 1, 3, 1, 4, 2)) { link, halves -> link.copy(halves = halves) })

/** 끝 화음을 줄여 칸의 가운데에서 그치는 것. */
internal val ChordProgression.cutShort: ChordProgression
    get() = copy(links = links.dropLast(1) + links.last().copy(halves = 1))

/** 화음마다 베이스를 돌아가며 1도, 3도, 5도, 7도에 둔 것. 모양이 곧 그 화음이면 근음 그대로다. */
internal val ChordProgression.slashed: ChordProgression
    get() = copy(
        links = links.mapIndexed { index, link ->
            val intervals = link.chord.kind.bassIntervals
            link.copy(chord = link.chord.copy(bassInterval = intervals[(index + 1) % intervals.size]))
        },
    )

internal val POSSIBLE_VOICES: List<VoicedProgression> = POSSIBLE_PROGRESSIONS.map { voicedProgressionOf(ChordSample.Linked(it)) }

/** 건반 번호로 적은 이은 화음. 맨 아래 음이 베이스고, 으뜸음은 첫 화음의 베이스다. */
internal fun voiced(vararg chords: List<Int>, beatsPerBar: Int = 4): VoicedProgression {
    val tonic = chords.first().first() % 12
    return VoicedProgression(
        chords = chords.mapIndexed { index, keys ->
            ChordVoices(VoicedKeys(keys.first(), keys.drop(1)), ChordSource(index), length = 2 * BEAT)
        },
        tonic = tonic,
        voicer = ChordVoicer(ChordVoicing.CLOSE, homeScaleOf(tonic, chords.first().toSet()).pitchClassesFrom(tonic), melodyBottom = null),
        random = Random(seed = 1),
        setting = ChordSetting(beatsPerBar = beatsPerBar, holdTick = 2 * BEAT, melodyBottom = null),
    )
}

internal val C_MAJOR = listOf(48, 60, 64, 67)
internal val F_MINOR = listOf(53, 60, 65, 68)

/** 실패했을 때 어느 화음인지 알아볼 이름. */
internal val VoicedProgression.name: String get() = chords.joinToString { it.keys.all.toString() }

internal val Phrase.notes: List<MelodyNote> get() = bass + upper
internal val List<MelodyNote>.keys: List<Int> get() = map { it.midi }
internal val List<MelodyNote>.starts: List<Int> get() = map { it.startTick }.distinct().sorted()

/** [index] 번째 [length] 틱 동안 시작하는 음들. 시작은 그 구간의 처음부터 잰다. */
internal fun List<MelodyNote>.part(index: Int, length: Int): List<MelodyNote> = this
    .filter { it.startTick in index * length until (index + 1) * length }
    .map { it.copy(startTick = it.startTick - index * length) }

/** 마디마다 음이 시작하는 때와 길이. */
internal val SungTune.rhythms: List<List<Pair<Int, Int>>>
    get() = skeleton.map { bar ->
        notes.filter { it.startTick in bar.startTick until bar.endTick }.map { it.startTick - bar.startTick to it.lengthTick }
    }
