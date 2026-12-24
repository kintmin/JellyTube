package com.kintmin.presentation.component.piano

import com.kintmin.designsystem.theme.color.JellyTubePalette

/** 건반은 테마와 상관없이 희고 검다. 눌린 색은 두 건반 모두와 3:1 이 넘어야 한다. */
internal val pianoWhiteKey = JellyTubePalette.gray100
internal val pianoBlackKey = JellyTubePalette.dark100
internal val pianoPressedKey = JellyTubePalette.seaBlue20

/** 틀리게 고른 건반. 검은건반과는 가까워 그 위에 표시를 함께 얹는다. */
internal val pianoWrongKey = JellyTubePalette.bloodyRed80

internal val pianoDisabledBlackKey = JellyTubePalette.gray40
internal val pianoDisabledWhiteKey = JellyTubePalette.gray60
