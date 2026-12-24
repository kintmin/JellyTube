package com.kintmin.presentation.extension

import com.kintmin.domain.melody_studio.model.MelodyNote

/** "4박", "0.5박". */
fun beatLabelOf(tick: Int): String = "${(tick.toDouble() / MelodyNote.TICKS_PER_BEAT).toString().removeSuffix(".0")}박"
