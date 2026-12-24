package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordFeeling
import com.kintmin.domain.chord_studio.model.ChordPlacement
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.SungTune
import com.kintmin.domain.chord_studio.model.Tune
import com.kintmin.domain.chord_studio.model.TuneContour
import com.kintmin.domain.chord_studio.model.TuneForm
import com.kintmin.domain.chord_studio.model.TuneRhythm

/** 한 번에 들려주는 가락의 수. */
private const val TUNE_COUNT = 6

/**
 * [sample] 위에 얹을 가락 여섯. [feeling] 에 어울리는 리듬과 굴곡을 번갈아 짝지어 서로 다르고, null 이면 가리지 않는다. [round] 를
 * 바꾸면 다른 여섯이 나온다.
 */
fun recommendTunes(sample: ChordSample.Varied, placement: ChordPlacement?, feeling: ChordFeeling?, round: Int): List<Tune> {
    val rhythms = feeling?.tuneRhythms ?: TuneRhythm.entries
    val contours = feeling?.tuneContours ?: TuneContour.entries
    val played = sample.playedUnderTune(placement)
    return List(TUNE_COUNT) {
        val index = round * TUNE_COUNT + it
        val shape = Tune(
            skeleton = emptyList(),
            rhythm = rhythms[index % rhythms.size],
            contour = contours[(index + index / rhythms.size) % contours.size],
            form = TuneForm.entries[index / 2 % TuneForm.entries.size],
            isFlipped = index % 2 == 1,
        )
        played.draw(shape, placement?.lastTuneKey, seed = index)
    }
}

/** 굴곡을 바꾼 [tune] 의 뼈대를 새로 그린다. */
fun redrawTune(sample: ChordSample.Varied, placement: ChordPlacement?, tune: Tune): Tune =
    sample.playedUnderTune(placement).draw(tune, placement?.lastTuneKey, seed = 0)

/** [bar] 번째 마디의 뼈대 음만 화음의 [steps] 번째 위 음으로 옮긴다. 갈 데가 없으면 null 이다. [sung] 은 옮기기 전에 부른 것이다. */
fun Tune.movingSkeleton(sung: SungTune, bar: Int, steps: Int): Tune? {
    val (_, _, current, choices) = sung.skeleton[bar]
    val moved = choices.getOrNull(choices.indexOf(current) + steps) ?: return null
    // 다른 마디는 부른 음이 아니라 골라 둔 음을 남긴다. 바꾼 화음에 맞춰 옮겨 앉은 음이 고른 음을 덮으면 화음을 되돌려도 돌아오지 않는다.
    val keys = skeleton + sung.skeleton.drop(skeleton.size).map { it.midi }
    return copy(skeleton = keys.mapIndexed { index, key -> if (index == bar) moved else key })
}

/** 화음 위에서 부른 가락. 얹은 가락이 없으면 null 이다. */
fun singTune(sample: ChordSample.Varied, placement: ChordPlacement?): SungTune? =
    sample.tune?.let(sample.playedUnderTune(placement)::sing)

private fun ChordSample.Varied.playedUnderTune(placement: ChordPlacement?): PlayedChords =
    voicedProgressionOf(this, placement, isUnderTune = true).playedBy(variation)

private fun PlayedChords.draw(shape: Tune, after: Int?, seed: Int): Tune =
    shape.copy(skeleton = progression.skeletonOf(tuneBars, shape.contour, shape.form, after = after, seed = seed))
