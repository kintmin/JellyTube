package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordFeeling
import com.kintmin.domain.chord_studio.model.ChordPlacement
import com.kintmin.domain.chord_studio.model.ChordRole
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.OpeningBar
import com.kintmin.domain.chord_studio.model.SungTune
import com.kintmin.domain.chord_studio.model.Tune
import com.kintmin.domain.chord_studio.model.TuneContour
import com.kintmin.domain.chord_studio.model.TuneForm
import com.kintmin.domain.chord_studio.model.TuneRhythm
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE
import kotlin.math.abs

/**
 * [sample] 위에 얹을 가락을 서로 다르게 들리는 것만 [count] 개까지. [feeling] 에 어울리는 리듬과 굴곡을 번갈아 짝짓고, null 이면
 * 가리지 않는다. [count] 를 늘리면 앞의 것은 그대로 두고 뒤에 잇는다.
 */
fun recommendTunes(sample: ChordSample.Varied, placement: ChordPlacement?, feeling: ChordFeeling?, count: Int): List<Tune> {
    val played = sample.playedUnderTune(placement)
    return tuneShapesFor(feeling).asSequence()
        .mapIndexed { index, shape ->
            played.draw(shape.copy(tonicPitchClass = sample.tonicPitchClass), placement?.lastTuneKey, seed = index)
        }
        .distinctBy { played.sing(it).notes }
        .take(count)
        .toList()
}

/** 뼈대를 그리기 전의 가락들. */
internal fun tuneShapesFor(feeling: ChordFeeling?): List<Tune> {
    val rhythms = feeling?.tuneRhythms ?: TuneRhythm.entries
    val contours = feeling?.tuneContours ?: TuneContour.entries
    return List(rhythms.size * contours.size * TuneForm.entries.size) { index ->
        Tune(
            skeleton = emptyList(),
            tonicPitchClass = 0,
            rhythm = rhythms[index % rhythms.size],
            contour = contours[(index + index / rhythms.size) % contours.size],
            form = TuneForm.entries[index / 2 % TuneForm.entries.size],
            isFlipped = index % 2 == 1,
        )
    }
}

/** 굴곡을 바꾼 [tune] 의 뼈대를 새로 그린다. */
fun redrawTune(sample: ChordSample.Varied, placement: ChordPlacement?, tune: Tune): Tune =
    drawTune(sample, placement, tune, after = placement?.lastTuneKey)

/**
 * [after] 로 끝난 가락 뒤에 부를 [tune] 의 뼈대를 새로 그린다. null 이면 굴곡이 바라는 높이에서 시작한다. [seed] 가 다르면 생김새가
 * 같아도 다른 뼈대를 그린다.
 */
internal fun drawTune(sample: ChordSample.Varied, placement: ChordPlacement?, tune: Tune, after: Int?, seed: Int = 0): Tune =
    sample.playedUnderTune(placement).draw(tune.copy(tonicPitchClass = sample.tonicPitchClass), after, seed)

/**
 * 앞서 부르던 [tune] 과 같은 생김새로 [sample] 을 이어 부르는 가락. 첫 음만 앞 가락의 끝에 맞춰 두고, 곡의 처음으로 돌아가는
 * 것이면 그때의 첫 음으로 둔다. 뒤는 화음을 잇는 대로 정한다.
 */
internal fun continueTune(sample: ChordSample.Varied, placement: ChordPlacement, tune: Tune): Tune {
    val bar = sample.playedUnderTune(placement).tuneBars.first()
    val returned = tune.opening.firstOrNull()?.takeIf { bar.isReturn && it.tones == bar.chord.tones }
    val first = returned?.key ?: bar.openingKeyOf(tune.contour, after = placement.lastTuneKey)
    return tune.copy(skeleton = listOf(first), tonicPitchClass = sample.tonicPitchClass)
}

/** [tick] 앞까지 이어 붙인 곡에서 처음 부른 가락을 담아, 뒤를 잇다가 거기로 돌아갈 수 있게 한 가락. */
internal fun Tune.withOpeningOf(score: MelodyScore, tick: Int): Tune {
    val (tune, section) = score.sectionsLeadingTo(tick).firstNotNullOf { it.song.movedTune?.to(it) }
    val placement = ChordPlacement(score, layerIndex = null, startTick = section.startTick, section = section)
    val played = section.song.playedUnderTune(placement)
    val bars = played.tuneBars
    val keys = played.progression.skeletonOf(bars, tune)
    val opening = tune.placesIn(bars).mapIndexed { index, place -> OpeningBar(place, keys[index], bars[index].chord.tones) }
    return copy(formBars = tune.formBars, opening = opening.take(MAX_OPENING_BARS))
}

/** 화음 하나가 두 마디를 가는 춤곡도 여덟 화음을 모두 담는다. */
private const val MAX_OPENING_BARS = 16

/** [bar] 번째 마디의 뼈대 음만 화음의 [steps] 번째 위 음으로 옮긴 가락. 갈 데가 없으면 null 이다. [sung] 은 옮기기 전에 부른 것이다. */
fun ChordSample.Varied.movingSkeleton(sung: SungTune, bar: Int, steps: Int): Tune? {
    val tune = movedTune ?: return null
    val (_, _, current, choices) = sung.skeleton[bar]
    val moved = choices.getOrNull(choices.indexOf(current) + steps) ?: return null
    return tune.copy(skeleton = tune.skeletonIn(sung).mapIndexed { index, key -> if (index == bar) moved else key })
}

/** 뼈대는 그대로 두고, 짜임을 [form] 으로 바꿔 지금 마디 수에 맞춘 가락. [sung] 은 바꾸기 전에 부른 것이다. */
fun ChordSample.Varied.changingForm(sung: SungTune, form: TuneForm): Tune? =
    movedTune?.let { it.copy(skeleton = it.skeletonIn(sung), form = form, formBars = sung.skeleton.size) }

/** 부른 음이 아니라 골라 둔 음을 남긴다. 바꾼 화음에 맞춰 옮겨 앉은 음이 고른 음을 덮으면 화음을 되돌려도 돌아오지 않는다. */
private fun Tune.skeletonIn(sung: SungTune): List<Int> = skeleton + sung.skeleton.drop(skeleton.size).map { it.midi }

/** 화음 위에서 부른 가락. 다시 연 화음이면 손으로 고친 음표도 담는다. 얹은 가락이 없으면 null 이다. */
fun singTune(sample: ChordSample.Varied, placement: ChordPlacement?): SungTune? {
    val played = sample.playedUnderTune(placement)
    val sung = sample.movedTune?.let(played::sing) ?: return null
    val edits = placement?.editsKeptIn(sample, played)?.get(ChordRole.TUNE).orEmpty()
    return sung.copy(notes = EditedNotesMover(played, ChordRole.TUNE).replaceIn(sung.notes, edits))
}

/** 그린 뒤에 바뀐 으뜸음만큼 옮긴 가락. 위와 아래 가운데 부를 수 있는 자리를 덜 벗어나는 쪽으로 간다. */
internal val ChordSample.Varied.movedTune: Tune?
    get() = tune?.let { tune ->
        val up = (tonicPitchClass - tune.tonicPitchClass).mod(SEMITONES_PER_OCTAVE)
        val lift = listOf(up, up - SEMITONES_PER_OCTAVE)
            .minWith(compareBy({ lift -> tune.skeleton.count { it + lift !in TUNE_BOTTOM..TUNE_TOP } }, { abs(it) }))
        tune.copy(
            skeleton = tune.skeleton.map { it + lift },
            tonicPitchClass = tonicPitchClass,
            opening = tune.opening.map { bar ->
                bar.copy(key = bar.key + lift, tones = bar.tones.map { (it + lift).mod(SEMITONES_PER_OCTAVE) }.toSet())
            },
        )
    }

private val ChordSample.Varied.tonicPitchClass: Int get() = progression.tonic.pitchClass

private fun ChordSample.Varied.playedUnderTune(placement: ChordPlacement?): PlayedChords =
    voicedProgressionOf(this, placement, isUnderTune = true).playedBy(variation)

/** 새로 그린 가락은 앞 구간의 처음을 따르지 않는다. 따르면 굴곡을 바꿔도 뼈대가 그대로다. */
private fun PlayedChords.draw(shape: Tune, after: Int?, seed: Int): Tune {
    val fitted = shape.copy(formBars = tuneBars.size, opening = emptyList())
    return fitted.copy(skeleton = progression.drawSkeleton(tuneBars, fitted, after, seed))
}
