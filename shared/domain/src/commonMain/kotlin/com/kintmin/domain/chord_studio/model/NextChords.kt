package com.kintmin.domain.chord_studio.model

/** 이어질 화음을 고른 느낌과 시대, 장르에 맞는 [matching] 과 다른 데로 넘어가는 [others] 로 나눈 것. */
data class NextChords(val matching: List<LinkedChord>, val others: List<LinkedChord>)
