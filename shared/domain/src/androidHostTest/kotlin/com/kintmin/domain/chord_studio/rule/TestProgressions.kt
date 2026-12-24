package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.musictheory.ChordKind
import kotlin.random.Random

/** 4박 곡의 한 마디. */
internal val BAR = MelodyScore().ticksPerBar

/** 고를 수 있는 박자마다 하나씩, 아직 빈 곡. */
internal val EMPTY_SONGS: List<MelodyScore> = MelodyScore.BEATS_PER_BAR_OPTIONS.map { MelodyScore(beatsPerBar = it) }

/** 실제로 나올 수 있는 이은 화음. 화음 하나뿐인 것과, 추천을 따라 아무렇게나 이은 것이다. */
internal val POSSIBLE_PROGRESSIONS: List<ChordProgression> = Random(seed = 1).let { random ->
    ChordKind.entries.flatMap { first ->
        val single = ChordProgression(first)
        listOf(single, (1..5).fold(single) { progression, _ -> progression + recommendNextChords(progression).random(random) })
    }
}

internal val POSSIBLE_VOICES: List<VoicedProgression> = POSSIBLE_PROGRESSIONS.map { voicedProgressionOf(voiceChords(it.chords)) }

/** 건반 번호로 적은 이은 화음. 으뜸음은 첫 화음의 저음이다. */
internal fun voiced(vararg chords: List<Int>) = VoicedProgression(
    chords = chords.mapIndexed { index, keys -> ChordVoices(keys, source = index, length = 2 * BEAT) },
    tonic = chords.first().first() % 12,
    random = Random(seed = 1),
    beatsPerBar = 4,
    holdTick = 2 * BEAT,
)

internal val C_MAJOR = listOf(48, 60, 64, 67)
internal val F_MINOR = listOf(53, 60, 65, 68)

internal val List<MelodyNote>.keys: List<Int> get() = map { it.midi }
internal val List<MelodyNote>.starts: List<Int> get() = map { it.startTick }.distinct().sorted()

/** [index] 번째 [length] 틱 동안 시작하는 음들. 시작은 그 구간의 처음부터 잰다. */
internal fun Phrase.part(index: Int, length: Int): List<MelodyNote> = notes
    .filter { it.startTick in index * length until (index + 1) * length }
    .map { it.copy(startTick = it.startTick - index * length) }
