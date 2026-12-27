package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordPlacement
import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.SongTheme
import com.kintmin.musictheory.PitchName
import kotlin.math.abs

/** 앞 마디의 화음 뒤에 이을, 아직 빈 흐름. 앞에 붙여 둔 곡의 조를 이어받는다. 앞 화음이 없으면 null 이다. */
val ChordPlacement.flowToContinue: ChordProgression?
    get() = if (preceding.isEmpty()) null else ChordProgression(emptyList(), preceding, tonality = precedingSong?.progression?.home)

/** 앞에 붙여 둔 곡의 테마와 변주로 [progression] 을 잇고, 부르던 가락도 같은 생김새로 이어 부른다. 붙여 둔 곡이 없으면 null 이다. */
fun ChordPlacement.continuedBy(progression: ChordProgression): ChordSample.Varied? {
    val (_, variation, tune, theme) = precedingSong ?: return null
    val sample = ChordSample.Varied(progression, variation, theme = theme)
    return if (tune == null || hasMelody) sample else sample.copy(tune = continueTune(sample, placement = this, tune))
}

/** 곡에 붙여 둔 [theme] 가운데 가장 가까운 것의 으뜸음. 곡의 음만 보고 다시 어림하면 선법을 가리지 못해 조가 갈린다. */
fun ChordPlacement.tonicOf(theme: SongTheme): PitchName? = score.chordSections
    .filter { it.song.theme == theme }
    .minByOrNull { abs(it.startTick - startTick) }
    ?.song?.progression?.tonic
