package com.kintmin.domain.chord_studio.model

import com.kintmin.domain.melody_studio.model.MelodyNote

/** 화음 위에서 부른 가락. [skeleton] 은 마디마다 하나씩이다. */
data class SungTune(val notes: List<MelodyNote>, val skeleton: List<SkeletonNote>)
