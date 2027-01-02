package com.kintmin.domain.ear_training.model

/** 오답노트. [solvedPairCount] 는 담겼다가 지금은 빠져 있는 짝의 수다. */
data class WrongAnswerNote(val pairs: List<NotedPair>, val solvedPairCount: Int)

/** 오답노트에 남은 짝. [recentAnswers] 는 두 소리 가운데 하나를 듣고 최근에 답한 것이고, 오래된 것이 앞이다. */
data class NotedPair(val pair: ConfusedPair, val recentAnswers: List<ChoiceAnswer>, val isSolvedToday: Boolean)
