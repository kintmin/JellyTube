package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordPerformance
import com.kintmin.domain.chord_studio.model.ChordPlacement
import com.kintmin.domain.chord_studio.model.ChordRole
import com.kintmin.domain.chord_studio.model.ChordSection
import com.kintmin.domain.chord_studio.model.PlacedChords
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore
import kotlin.math.abs

/** 팝 멜로디(POP909)를 16음씩 자르면 95% 가 이만큼은 온음 안에서 움직이고, 흔한 화음을 한 음씩 펼친 것은 거의 모두 0.3 아래다. */
private const val MELODY_STEP_SHARE = 0.4

/**
 * [positionMs] 가 든 마디의 처음. 연 레이어나 앞 화음이 있는 레이어가 소리가 나고 그 마디에 비어 있으면 거기 이어 붙이고, 화음의
 * 베이스와 함께 얹은 가락은 저마다 베이스를 치던 레이어와 가장 높은 데서 멜로디를 부르던 레이어 가운데 그런 것에 이어 붙인다.
 */
fun chordPlacementAt(score: MelodyScore, positionMs: Long, openedLayerIndex: Int?): ChordPlacement {
    val bar = score.ticksPerBar
    // 마디 선의 시각은 밀리초 아래를 버린 값이라, 그만큼 더하지 않으면 앞 마디로 읽힌다.
    val startTick = score.tickAt(positionMs + 1) / bar * bar
    val layers = score.pitchedLayers
    val chordsByLayer = score.chordsBefore(startTick)
    val chordLayerIndex = openedLayerIndex.takeIf { it in chordsByLayer } ?: chordsByLayer.maxByOrNull { it.value.size }?.key
    val section = score.sectionsSoundingBefore(startTick).lastOrNull { it.layerIndexOf(ChordRole.CHORDS) == chordLayerIndex }
    val openLayers = layers.filterValues { it.isEmptyIn(startTick until startTick + bar) }
    val basses = layers.filterValues { it.instrument == MelodyInstrument.BASS }.keys
    // 앞서 얹은 가락은 많이 뛰어다녀도 가락이다.
    val sungLayerIndex = section?.layerIndexOf(ChordRole.TUNE)
    val melodies = openLayers.filter { (index, layer) ->
        index == sungLayerIndex || (index !in basses && index !in chordsByLayer && layer.isMelody)
    }
    val layerIndex = listOfNotNull(openedLayerIndex.takeUnless { it in melodies }, chordLayerIndex, openedLayerIndex)
        .firstOrNull { it in openLayers && (it !in basses || it == chordLayerIndex) }
    return ChordPlacement(
        score = score,
        layerIndex = layerIndex,
        bassLayerIndex = (listOfNotNull(openedLayerIndex, section?.layerIndexOf(ChordRole.BASS)) + basses)
            .firstOrNull { it in basses && it in openLayers && it != layerIndex },
        tuneLayerIndex = sungLayerIndex?.takeIf { it in openLayers }
            ?: melodies.maxByOrNull { (_, layer) -> layer.notes.map { it.midi }.average() }?.key,
        startTick = startTick,
        preceding = chordsByLayer[chordLayerIndex].orEmpty(),
        // 꺼 둔 가락까지 이어 부르면 사용자가 뺀 것이 돌아온다.
        precedingSong = section?.song?.let { song ->
            song.copy(tune = song.movedTune?.takeIf { sungLayerIndex in layers }?.withOpeningOf(score, startTick))
        },
    )
}

/** 붙인 [section] 을 다시 고칠 자리. 그 음표를 들어내 두어, 거기 다시 놓으면 그 화음만 달라진다. */
fun MelodyScore.reopening(section: ChordSection): ChordPlacement {
    val taken = section.parts.associate { it.layerIndex to noteIndicesOf(section, it).toSet() }
    val rest = copy(
        layers = layers.mapIndexed { index, layer ->
            if (layer !is MelodyNoteLayer || index !in taken) layer
            else layer.copy(notes = layer.notes.filterIndexed { at, _ -> at !in taken.getValue(index) })
        },
        chordSections = chordSections - section,
    )
    val layerIndex = section.layerIndexOf(ChordRole.CHORDS)
    // 이제까지 치지 않던 베이스나 가락이 들어갈 레이어는 새로 붙일 때처럼 찾는다.
    val found = chordPlacementAt(rest, msOf(section.startTick), openedLayerIndex = null)
    val placement = ChordPlacement(
        score = rest,
        layerIndex = layerIndex,
        bassLayerIndex = section.layerIndexOf(ChordRole.BASS) ?: found.bassLayerIndex,
        tuneLayerIndex = section.layerIndexOf(ChordRole.TUNE) ?: found.tuneLayerIndex.takeUnless { it == layerIndex },
        startTick = section.startTick,
        preceding = section.song.progression.preceding,
        section = section,
    )
    return placement.copy(edits = editsOf(section, placement))
}

/**
 * 화음이 울릴 마디가 모두 비어 있으면 이어 붙일 레이어에, 아니면 새 레이어에 붙인다. 다시 연 화음은 부분마다 있던 자리에 놓고,
 * 덜어 낸 부분은 넣지 않는다.
 */
fun ChordPlacement.place(chords: ChordPerformance): PlacedChords {
    val song = inMeterFor(chords)
    val bar = song.ticksPerBar
    // 곡의 박자가 바뀌어도 붙이는 마디의 번호는 그대로다.
    fun inSong(tick: Int) = tick / score.ticksPerBar * bar + tick % score.ticksPerBar
    val from = inSong(startTick)
    val played = chords.score.layers.filterIsInstance<MelodyNoteLayer>()
    val lastTick = played.flatMap { it.notes }.maxOfOrNull { it.endTick } ?: 0
    val endTick = (from + lastTick + bar - 1) / bar * bar
    val layers = song.layers.toMutableList()
    val performed = chords.score.chordSections
    val roles = performed.flatMap { it.parts }.associate { it.layerIndex to it.role }
    val placed = played.mapIndexed { at, layer ->
        val role = roles.getValue(at)
        val old = section?.parts?.find { it.role == role }
        val index = when {
            old != null -> old.layerIndex
            // 멜로디를 부르던 레이어를 열어 두었으면 그 자리는 가락에 내준다.
            role == ChordRole.CHORDS -> layerIndex.takeUnless { ChordRole.TUNE in roles.values && it == tuneLayerIndex }
            role == ChordRole.BASS -> bassLayerIndex
            else -> tuneLayerIndex
        }
        val start = inSong(old?.startTick ?: startTick)
        // 울리던 데는 제 자리이므로 늘어난 데만 비어 있으면 된다.
        val needed = if (old == null) from until endTick else start + section.lengthTick until start + performed.last().endTick
        val existing = index?.let { layers[it] as MelodyNoteLayer }
        val added = layer.notes.map { it.copy(startTick = it.startTick + start) }
        when {
            old != null && existing == null -> PlacedLayer(index = null, start, IntRange.EMPTY)
            index != null && existing != null && existing.isEmptyIn(needed) -> {
                // 빈 레이어의 크기는 멜로디 한 줄에 맞춘 것이라, 화음을 그대로 넣으면 멜로디를 덮는다.
                val volume = if (old == null && existing.notes.isEmpty()) layer.volume else existing.volume
                val own = if (old == null) added else added.filter { it.startTick < score.nextStartAfter(old) }
                layers[index] = existing.copy(notes = existing.notes + own, volume = volume)
                PlacedLayer(index, start, existing.notes.size until existing.notes.size + own.size)
            }
            else -> {
                layers += (existing.takeIf { old != null } ?: layer).copy(notes = added)
                PlacedLayer(layers.lastIndex, start, added.indices)
            }
        }
    }
    val sections = performed.map { one ->
        val parts = one.parts.map { part ->
            val layer = placed[checkNotNull(part.layerIndex)]
            part.copy(layerIndex = layer.index, startTick = layer.startTick + part.startTick)
        }
        one.copy(parts = parts)
    }
    // 손으로 음표를 지운 화음만 남기면 아무것도 울리지 않는다.
    val isHeard = placed.any { !it.noteIndices.isEmpty() }
    return PlacedChords(
        performance = ChordPerformance(
            score = song.copy(layers = layers, chordSections = if (isHeard) song.chordSections + sections else song.chordSections),
            cues = chords.cues.map { it.copy(startTick = it.startTick + from) },
        ),
        layerIndex = placed.first().index,
        noteIndices = placed.first().noteIndices,
        endTick = endTick,
    )
}

/** 붙인 화음의 레이어 하나가 악보에 놓인 자리. [startTick] 은 화음이 시작하는 때다. */
private class PlacedLayer(val index: Int?, val startTick: Int, val noteIndices: IntRange)

/** [pattern] 으로 치면 화음이 곡의 마디에 맞춰 바뀌는가. */
fun ChordPlacement.fits(pattern: ChordPattern): Boolean {
    val chords = tryOut(pattern)
    val bar = inMeterFor(chords).ticksPerBar
    return chords.cues.zipWithNext { cue, next -> next.startTick - cue.startTick }.all { it % bar == 0 || bar % it == 0 }
}

/** 다른 소리가 없는 곡은 붙이는 화음의 박자를 따른다. 다시 연 화음의 치는 방식이 그대로면 그 뒤에 고른 박자를 지킨다. */
private fun ChordPlacement.inMeterFor(chords: ChordPerformance): MelodyScore {
    val hasSamePattern = section?.song?.variation?.pattern == chords.score.chordSections.first().song.variation.pattern
    return if (hasSamePattern || score.layers.any { it.hasSound }) score else score.copy(beatsPerBar = chords.score.beatsPerBar)
}

/** 한 음씩 부르고 걸어 다니는 레이어. 화음을 한 음씩 펼쳐 치는 레이어는 건너뛰어 다닌다. */
private val MelodyNoteLayer.isMelody: Boolean
    get() {
        val moves = notes.sortedBy { it.startTick }.zipWithNext()
        return notes.isNotEmpty() && moves.all { (note, next) -> note.endTick <= next.startTick } &&
            moves.count { (note, next) -> abs(next.midi - note.midi) <= 2 } >= moves.size * MELODY_STEP_SHARE
    }

private fun MelodyNoteLayer.isEmptyIn(ticks: IntRange): Boolean =
    ticks.isEmpty() || notes.none { it.startTick <= ticks.last && it.endTick > ticks.first }
