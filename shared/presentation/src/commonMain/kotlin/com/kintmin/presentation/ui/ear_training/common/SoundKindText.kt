package com.kintmin.presentation.ui.ear_training.common

import com.kintmin.domain.ear_training.model.LessonQuestions
import com.kintmin.domain.ear_training.model.SoundKind
import com.kintmin.domain.ear_training.rule.questions
import com.kintmin.presentation.ui.ear_training.BASS_LINE_TEST_NAME
import com.kintmin.presentation.ui.ear_training.CADENCE_TEST_NAME
import com.kintmin.presentation.ui.ear_training.CHORD_KIND_TEST_NAME
import com.kintmin.presentation.ui.ear_training.INTERVAL_TEST_NAME
import com.kintmin.presentation.ui.ear_training.MELODY_CHORD_TEST_NAME
import com.kintmin.presentation.ui.ear_training.MELODY_DICTATION_TEST_NAME
import com.kintmin.presentation.ui.ear_training.MELODY_VARIATION_TEST_NAME
import com.kintmin.presentation.ui.ear_training.METER_TEST_NAME
import com.kintmin.presentation.ui.ear_training.PROGRESSION_TEST_NAME
import com.kintmin.presentation.ui.ear_training.label

/** 묻는 것을 부르는 이름. */
internal val LessonQuestions.kindName: String
    get() = when (this) {
        is LessonQuestions.Intervals -> INTERVAL_TEST_NAME
        is LessonQuestions.ChordKinds -> CHORD_KIND_TEST_NAME
        is LessonQuestions.Pitches -> "${tonality.label} 계이름"
        is LessonQuestions.Cadences -> CADENCE_TEST_NAME
        is LessonQuestions.ThreeChordCadences -> "세 화음 진행"
        is LessonQuestions.BassLines -> BASS_LINE_TEST_NAME
        is LessonQuestions.Progressions -> PROGRESSION_TEST_NAME
        is LessonQuestions.MelodyChords -> MELODY_CHORD_TEST_NAME
        is LessonQuestions.Meters -> METER_TEST_NAME
        is LessonQuestions.Rhythms -> test.label
        is LessonQuestions.MelodyVariations -> MELODY_VARIATION_TEST_NAME
        is LessonQuestions.MelodyDictations -> MELODY_DICTATION_TEST_NAME
    }

internal val SoundKind.label: String get() = questions.kindName
