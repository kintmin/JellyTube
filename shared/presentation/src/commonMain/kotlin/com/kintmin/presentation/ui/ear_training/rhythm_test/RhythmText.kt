package com.kintmin.presentation.ui.ear_training.rhythm_test

import com.kintmin.domain.ear_training.model.RhythmDrum
import com.kintmin.domain.ear_training.model.RhythmHit
import com.kintmin.domain.ear_training.model.RhythmQuestion
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.presentation.ui.melody_edit.view.melodyRollRows

/** 멜로디 만들기의 드럼 줄과 같은 이름. */
internal val RhythmDrum.label: String
    get() = melodyRollRows(MelodyInstrument.DRUMS).first { it.midi == midi }.label.orEmpty()

/** 화면 낭독기가 읽는 칸의 이름. */
internal fun RhythmQuestion.spokenNameOf(hit: RhythmHit): String =
    "${hit.drum.label}, ${hit.cell / cellsPerBeat + 1}박의 ${hit.cell % cellsPerBeat + 1}번째 칸"
