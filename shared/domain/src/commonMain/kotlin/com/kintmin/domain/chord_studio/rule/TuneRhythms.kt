package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.Tune
import com.kintmin.domain.chord_studio.model.TuneForm
import com.kintmin.domain.chord_studio.model.TuneRhythm

/** 리듬의 짜임에서 마디가 맡는 일. */
internal enum class TunePart { IDEA, IDEA_ANSWER, CONTRAST, CONTRAST_ANSWER, HALF_CLOSE, CLOSE }

internal fun Tune.partsFor(bars: List<TuneBar>): List<TunePart> = perBar(bars, form::partsOf).dropLast(1) + TunePart.CLOSE

/**
 * 마디마다 [fittedTo] 로 맞춘 것. 첫 악절만 그릴 때의 길이에 맞추고, 뒤의 악절은 여덟 마디로 짠다. 이을 때마다 길이에 다시 맞추면
 * 앞서 듣던 마디까지 달라진다.
 */
internal fun <T : Any> Tune.perBar(bars: List<TuneBar>, fittedTo: (Int) -> List<T>): List<T> {
    val first = if (formBars == 0) emptyList() else fittedTo(firstPhraseBars)
    val phrase = fittedTo(BARS_IN_FORM)
    return barsFromOpening(bars).map { first.getOrNull(it) ?: phrase[placeOf(it)] }
}

/** 마디마다 제 악절의 몇째 마디인가. */
internal fun Tune.placesIn(bars: List<TuneBar>): List<Int> = barsFromOpening(bars).map { placeOf(it) }

private fun Tune.placeOf(bar: Int): Int = if (bar < firstPhraseBars) bar else (bar - firstPhraseBars) % BARS_IN_FORM

/** 마디마다 곡의 처음에서 몇째 마디인가. 곡의 처음으로 돌아가면 다시 세고, 앞 구간에서 이어 부르면 첫 악절이 끝난 데서부터 센다. */
private fun Tune.barsFromOpening(bars: List<TuneBar>): List<Int> {
    val start = if (opening.isEmpty()) 0 else firstPhraseBars
    return bars.scan(start - 1) { before, bar -> if (bar.isReturn) 0 else before + 1 }.drop(1)
}

private val Tune.firstPhraseBars: Int get() = minOf(formBars, BARS_IN_FORM)

private const val BARS_IN_FORM = 8

/** 이보다 짧은 가락은 어느 짜임으로 불러도 같다. */
const val MIN_BARS_IN_FORM = 4

private fun TuneForm.partsOf(barCount: Int): List<TunePart> {
    val phrase = listOf(TunePart.IDEA, TunePart.IDEA_ANSWER, TunePart.CONTRAST)
    if (barCount < MIN_BARS_IN_FORM) return phrase.take(barCount - 1) + TunePart.CLOSE
    return when (this) {
        TuneForm.PERIOD -> {
            val question = (barCount + 1) / 2
            phrase.take(question - 1) + TunePart.HALF_CLOSE + phrase.take(barCount - question - 1) + TunePart.CLOSE
        }
        TuneForm.SENTENCE -> {
            val idea = phrase.take(barCount / 4)
            val drive = List(barCount - 2 * idea.size - 1) { if (it < 2) TunePart.CONTRAST else TunePart.CONTRAST_ANSWER }
            idea + idea + drive + TunePart.CLOSE
        }
        TuneForm.AABA -> {
            val (first, second, bridge, last) = List(4) { (it + 1) * barCount / 4 - it * barCount / 4 }
            phrase.take(first) +
                phrase.take(second - 1) + TunePart.HALF_CLOSE +
                listOf(TunePart.CONTRAST, TunePart.CONTRAST_ANSWER).take(bridge) +
                phrase.take(last - 1) + TunePart.CLOSE
        }
    }
}

/**
 * [bar] 가 [part] 를 맡을 때의 리듬. 글자 하나가 16분음표 한 칸이다. `0` 은 뼈대 음, `u` 와 `d` 는 그 위아래 이웃, `H` 와 `L` 은
 * 위아래로 뛰어 닿는 화음음, `r` 은 방금 음을 한 번 더, `A` 는 위에서 기대었다 내려오는 음, `>` 는 다음 뼈대로 다가가는 음,
 * `-` 는 끌기, `.` 은 쉼이다. [isFlipped] 면 생각이 되는 마디의 위아래를 바꾼다.
 */
internal fun TuneRhythm.figureIn(bar: TuneBar, part: TunePart, isFlipped: Boolean): String {
    val figures = when (bar.figureBeats) {
        3 -> figuresInThree
        4 -> figuresInFour
        else -> figuresInFive
    }
    val figure = figures[part.ordinal].take(bar.stepCount)
    return if (isFlipped && part < TunePart.CONTRAST) figure.map { FLIPPED[it] ?: it }.joinToString("") else figure
}

internal val TuneRhythm.isStaccato: Boolean get() = this == TuneRhythm.BOUNCE || this == TuneRhythm.SNEAK

/** 다음 음까지 끄는 긴 음이 드물다. */
internal val TuneRhythm.isBusy: Boolean
    get() = this == TuneRhythm.BOUNCE || this == TuneRhythm.RUN || this == TuneRhythm.SNEAK || this == TuneRhythm.DOTTED

private val FLIPPED = mapOf('u' to 'd', 'd' to 'u', 'H' to 'L', 'L' to 'H')

private val TuneRhythm.figuresInFour: List<String>
    get() = when (this) {
        TuneRhythm.LONG -> listOf(
            "0-----u-H---u---", "0---------......", "0---u---H-----u-", "0-----d-........", "0-------....>->-", "0-----------....",
        )
        TuneRhythm.SIGH -> listOf(
            "A---0-------L---", "A---0---........", "0-----u-H---u---", "A---0---........", "A---0---....>->-", "A---0-------....",
        )
        TuneRhythm.TALK -> listOf(
            "..0-r-r-u---0---", "0---L-0-........", "..0-r-u-H---u---", "0---d-0-........", "0---r-u-0-....>-", "0---d-0-----....",
        )
        TuneRhythm.BOUNCE -> listOf(
            "0-r-H-u-0---L-..", "0-r-u-d-0-......", "0-r-u-r-H-r-u-..", "0-H-u-d-0-......", "0-r-u-r-0-..>->-", "0-H-L-u-0---....",
        )
        TuneRhythm.PUSH -> listOf(
            "0-----r-----L---", "0---u-0---......", "..0---r---H---u-", "0-----d-0---....", "0---r-u---..>->-", "0-----L-0---....",
        )
        TuneRhythm.RUN -> listOf(
            "0-u-H-u-0-d-L-d-", "0-u-r-d-0-......", "0-r-u-r-H-r-u-r-", "0-d-L-d-0---....", "0-u-H-u-0-..>->-", "0-L-d-u-0---....",
        )
        TuneRhythm.FANFARE -> listOf(
            "0-----r-H---u---", "0-------....L---", "0---r-r-u---H---", "0-----d-0-......", "0-------r---u---", "0-----------....",
        )
        TuneRhythm.SPARSE -> listOf(
            "0-----------H---", "0-------........", "....0-------u---", "0-------....L---", "0-------........", "0-----------....",
        )
        TuneRhythm.SNEAK -> listOf(
            "0-..d-..0-r-u-..", "0-..L-..0-......", "0-u-d-0-H-..u-..", "0-d-0-d-0-......", "0-..0-..r-u-d-u-", "0-..L-..0---....",
        )
        TuneRhythm.DOTTED -> listOf(
            "0--rH--u0---L-..", "0--ru--d0-......", "0--rH--ru--rL-..", "0--d0--u0-......", "0--r0---....0--u", "0--L0-------....",
        )
    }

private val TuneRhythm.figuresInThree: List<String>
    get() = when (this) {
        TuneRhythm.LONG -> listOf("0-----u-H---", "0-----......", "0---H---u---", "0---d-......", "0-----..>->-", "0-------....")
        TuneRhythm.SIGH -> listOf("A---0---L---", "A---0---....", "0---u---H---", "A---0---....", "A---0-..>->-", "A---0---....")
        TuneRhythm.TALK -> listOf("..0-r-r-u---", "0-----L-....", "..0-r-u-H---", "0---d-0-....", "0-----....>-", "0---d-0-....")
        TuneRhythm.BOUNCE -> listOf("0-r-H-u-L---", "0-u-0---....", "0-r-u-r-H---", "0-d-0---....", "0---r-..>->-", "0-L-0---....")
        TuneRhythm.PUSH -> listOf("0-----L-----", "0---u-0-....", "..0---r-H---", "0-----d-....", "0-----..>->-", "0---L-0-....")
        TuneRhythm.RUN -> listOf("0-u-H-u-0-d-", "0-u-0---....", "0-r-u-r-H-u-", "0-d-0---....", "0-u-0-..>->-", "0-L-d-0-....")
        TuneRhythm.FANFARE -> listOf("0-----r-H---", "0---u---L---", "0---r-r-H---", "0-----d-0---", "0-------u---", "0-------....")
        TuneRhythm.SPARSE -> listOf("0-------H---", "0-------....", "....0---u---", "0-------....", "0-------....", "0-------....")
        TuneRhythm.SNEAK -> listOf("0-..d-..0-u-", "0-..L-..0-..", "0-u-d-..H-..", "0-d-0---....", "0-..0-..d-u-", "0-..L-..0---")
        TuneRhythm.DOTTED -> listOf("0--rH--uL---", "0--u0---....", "0--rH--ru---", "0--d0---....", "0--r0---0--u", "0--L0---....")
    }

/** 셋과 둘로 묶어 센다. 흘러가는 마디는 세 박 뒤에 네 박의 앞 절반을 잇고, 쉬어 가는 마디는 네 박 뒤에 한 박을 더 쉰다. */
private val TuneRhythm.figuresInFive: List<String>
    get() = figuresInThree.zip(figuresInFour).zip(TunePart.entries) { (three, four), part ->
        if (part == TunePart.IDEA || part == TunePart.CONTRAST) three + four.take(2 * STEPS_IN_BEAT) else "$four...."
    }
