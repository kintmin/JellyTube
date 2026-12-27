package com.kintmin.presentation.ui.ear_training.ear_statistics.view

private const val FAINTEST = .15f

/** 더 짙으면 칸에 적은 수의 대비가 4.5:1 아래로 떨어진다. */
private const val DEEPEST = .55f

/** 그 줄에서 차지하는 몫 [share] 가 클수록 짙다. */
internal fun cellAlphaOf(share: Float): Float = FAINTEST + (DEEPEST - FAINTEST) * share
