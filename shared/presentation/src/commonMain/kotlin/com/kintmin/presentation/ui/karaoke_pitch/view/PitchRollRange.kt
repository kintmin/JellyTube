package com.kintmin.presentation.ui.karaoke_pitch.view

import com.kintmin.domain.karaoke_pitch.model.PitchNote
import kotlin.math.ceil

/** 보이는 음표의 최저·최고음 위아래로 남기는 반음 수. */
private const val PITCH_PADDING = 2

/** 음이 한두 개뿐이어도 막대가 화면을 다 덮지 않게 세로로 최소 이만큼 보여 준다. */
private const val MIN_VISIBLE_SEMITONES = 12

/** 지금 범위가 맞춘 범위보다 이 배 넘게 넓으면 행이 얇아 손가락으로 고르기 어렵다. */
private const val MAX_SPARE_RATIO = 1.5f

/** 보이는 구간 음표의 세로 범위. 보이는 음표가 없으면 곡 전체로 잡는다. */
internal fun visiblePitchRange(notes: List<PitchNote>, startMs: Float, endMs: Float): Pair<Float, Float> =
    fittedRange(visibleNotes(notes, startMs, endMs).ifEmpty { notes })

/**
 * 편집 화면의 세로 범위. 보이는 음표가 [current] 에 다 들면 그대로 둔다 — 음표를 더하고 지울 때마다
 * 범위가 다시 잡히면 고친 음표가 손가락 밑에서 밀려난다. 보이는 음표가 없을 때도 그대로 두고,
 * 음표가 범위를 벗어나거나 범위가 지나치게 넓을 때만 다시 맞춘다.
 */
internal fun stickyPitchRange(
    current: Pair<Float, Float>,
    notes: List<PitchNote>,
    startMs: Float,
    endMs: Float,
): Pair<Float, Float> {
    val visible = visibleNotes(notes, startMs, endMs)
    if (visible.isEmpty()) return current
    val fitted = fittedRange(visible)
    val rows = ceil(current.first).toInt()..current.second.toInt()
    val fits = visible.all { it.midi in rows }
    val isTooWide = current.second - current.first > (fitted.second - fitted.first) * MAX_SPARE_RATIO
    return if (fits && !isTooWide) current else fitted
}

/**
 * 한 칸이 [rowHeightPx] 가 되도록 [range] 를 가운데에서 넓힌 범위. 높이가 다른 세로와 가로에서
 * 같은 두께로 보인다. 그 두께로 [range] 가 다 들어가지 않으면 [range] 를 그대로 둔다.
 */
internal fun rangeForRowHeight(range: Pair<Float, Float>, heightPx: Float, rowHeightPx: Float): Pair<Float, Float> {
    val rows = range.second - range.first + 1
    val wantedRows = heightPx / rowHeightPx
    if (wantedRows <= rows) return range
    val center = (range.first + range.second) / 2
    val halfSpan = (wantedRows - 1) / 2
    return center - halfSpan to center + halfSpan
}

private fun visibleNotes(notes: List<PitchNote>, startMs: Float, endMs: Float): List<PitchNote> =
    notes.filter { it.endMs > startMs && it.startMs < endMs }

private fun fittedRange(notes: List<PitchNote>): Pair<Float, Float> {
    if (notes.isEmpty()) return 57f to 72f
    var low = notes.minOf { it.midi } - PITCH_PADDING
    var high = notes.maxOf { it.midi } + PITCH_PADDING
    val shortBy = MIN_VISIBLE_SEMITONES - (high - low)
    if (shortBy > 0) {
        low -= shortBy / 2
        high += shortBy - shortBy / 2
    }
    return low.toFloat() to high.toFloat()
}
