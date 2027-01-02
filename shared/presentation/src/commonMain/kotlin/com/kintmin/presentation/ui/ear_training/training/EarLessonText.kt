package com.kintmin.presentation.ui.ear_training.training

import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.EarLessonTrack

/** [task] 는 무엇을 듣고 어떻게 답하는지, [source] 는 배우는 차례를 어디서 본떴는지다. */
internal data class EarLessonText(val title: String, val task: String, val source: String) {

    /** 목록에 적는 출처. 어느 나라의 무엇인지는 과에 들어가면 보인다. */
    val shortSource: String get() = source.replace(RCM, "RCM").replace(ABRSM, "ABRSM").replace(AP, "AP")
}

private const val RCM = "캐나다 급수 시험 RCM"
private const val ABRSM = "영국 급수 시험 ABRSM"
private const val AP = "미국 AP 음악 이론"
private const val POPULAR_MUSIC = "대중음악에서 흔한 것"

private const val INTERVAL_UP_AND_DOWN = "낮은 음, 높은 음, 낮은 음을 차례로 듣고 음정을 고릅니다."
private const val INTERVAL_THEN_TOGETHER = "차례로 울린 뒤 함께 울리는 두 음을 듣고 음정을 고릅니다."
private const val CHORD_AT_ONCE = "한꺼번에 울리는 음을 듣고 화음의 종류를 고릅니다."
private const val PHRASE_ENDING = "화음이 이어지는 구절을 듣고 어떻게 끝났는지 고릅니다."
private const val PRIMARY_CHORDS = "I은 도, IV는 파, V는 솔에서 쌓은 화음입니다."
private const val THREE_CHORDS_IN_ORDER = "화음 세 개를 듣고 어떻게 이어졌는지 고릅니다. $PRIMARY_CHORDS"
private const val FOUR_CHORDS_IN_ORDER = "화음 네 개를 듣고 차례대로 채웁니다."
private const val COUNTING = "몇 마디를 듣고 몇 박마다 센박이 오는지 고릅니다."
private const val BAR_OF_MELODY = "멜로디를 듣고 음이 시작한 칸과 높이를 함께 찍습니다."

internal val EarLesson.text: EarLessonText
    get() = when (this) {
        EarLesson.INTERVAL_THIRD -> EarLessonText("단3도와 장3도", INTERVAL_UP_AND_DOWN, "$RCM 1단계")
        EarLesson.INTERVAL_FIFTH -> EarLessonText("완전5도 더하기", INTERVAL_UP_AND_DOWN, "$RCM 2단계")
        EarLesson.CHORD_TRIAD -> EarLessonText("장3화음과 단3화음", CHORD_AT_ONCE, "$RCM 준비 단계부터 2단계")
        EarLesson.DEGREE_MAJOR ->
            EarLessonText("장조의 일곱 음", "도를 들은 뒤 이어서 울리는 한 음을 건반에서 맞힙니다.", "$AP 1단원")
        EarLesson.METER_THREE_FOUR -> EarLessonText("3박자와 4박자", COUNTING, "$ABRSM 1급부터 3급")
        EarLesson.RHYTHM_EIGHTH ->
            EarLessonText("8분음표 한 마디", "드럼 한 마디를 듣고 소리가 난 칸에 옮겨 찍습니다.", "$AP 1단원")
        EarLesson.VARIATION_ENDING_RHYTHM ->
            EarLessonText("높이와 리듬의 변화", "되풀이한 멜로디에서 달라진 것을 고릅니다.", "$ABRSM 2급")

        EarLesson.INTERVAL_FOURTH -> EarLessonText("완전4도 더하기", INTERVAL_UP_AND_DOWN, "$RCM 3단계")
        EarLesson.INTERVAL_OCTAVE -> EarLessonText("옥타브 더하기", INTERVAL_UP_AND_DOWN, "$RCM 4단계")
        EarLesson.DEGREE_MINOR ->
            EarLessonText("단조의 여덟 음", "라를 들은 뒤 이어서 울리는 한 음을 건반에서 맞힙니다.", "$AP 2단원")
        EarLesson.METER_SIX_EIGHT -> EarLessonText("6/8박자 더하기", COUNTING, "$AP 1단원, $ABRSM 7급")
        EarLesson.RHYTHM_MELODY ->
            EarLessonText("멜로디의 리듬", "멜로디 한 마디를 듣고 음이 시작한 칸을 찍습니다.", "$RCM 준비 단계의 리듬 따라 치기")
        EarLesson.DICTATION_STEP ->
            EarLessonText("옆 음으로 가는 멜로디", "리듬과 첫 음을 받고 나머지 음의 높이를 찍습니다.", "$AP 1단원")

        EarLesson.INTERVAL_SIXTH -> EarLessonText("6도 더하기", INTERVAL_THEN_TOGETHER, "$RCM 5단계")
        EarLesson.INTERVAL_SECOND -> EarLessonText("2도 더하기", INTERVAL_THEN_TOGETHER, "$RCM 6단계")
        EarLesson.CHORD_DOMINANT_SEVENTH -> EarLessonText("속7화음 더하기", CHORD_AT_ONCE, "$RCM 5단계")
        EarLesson.CHORD_DIMINISHED_SEVENTH -> EarLessonText("감7화음 더하기", CHORD_AT_ONCE, "$RCM 6단계")
        EarLesson.THREE_CHORDS -> EarLessonText("I V I와 I IV I", THREE_CHORDS_IN_ORDER, "$RCM 5단계부터 6단계")
        EarLesson.CADENCE_HALF -> EarLessonText("바른마침과 반마침", PHRASE_ENDING, "$ABRSM 6급")
        EarLesson.RHYTHM_SIXTEENTH ->
            EarLessonText("16분음표와 당김음", "드럼 한 마디를 듣고 소리가 난 칸에 옮겨 찍습니다. 한 박이 네 칸입니다.", "$AP 2단원")
        EarLesson.DICTATION_LEAP -> EarLessonText("도미솔로 뛰는 멜로디", BAR_OF_MELODY, "$AP 2단원")

        EarLesson.INTERVAL_SEVENTH -> EarLessonText("7도 더하기", INTERVAL_THEN_TOGETHER, "$RCM 7단계")
        EarLesson.INTERVAL_TRITONE -> EarLessonText("트라이톤 더하기", INTERVAL_THEN_TOGETHER, "$RCM 8단계")
        EarLesson.CHORD_DIMINISHED_AUGMENTED ->
            EarLessonText("감3화음과 증3화음", CHORD_AT_ONCE, "$RCM 7단계, $AP 3단원")
        EarLesson.CHORD_SUSPENDED -> EarLessonText("서스포 더하기", CHORD_AT_ONCE, POPULAR_MUSIC)
        EarLesson.DEGREE_CHORD ->
            EarLessonText("함께 울린 세 음", "도를 들은 뒤 함께 울리는 세 음을 건반에서 모두 맞힙니다.", POPULAR_MUSIC)
        EarLesson.THREE_CHORDS_HALF -> EarLessonText("I IV V 더하기", THREE_CHORDS_IN_ORDER, "$RCM 7단계")
        EarLesson.CADENCE_DECEPTIVE -> EarLessonText("거짓마침 더하기", PHRASE_ENDING, "$ABRSM 7급")
        EarLesson.BASS_LINE ->
            EarLessonText("베이스 라인", "화음 네 개를 듣고 가장 낮은 음을 차례대로 맞힙니다.", "${AP}의 화성 받아쓰기")
        EarLesson.PROGRESSION_PRIMARY -> EarLessonText("I, IV, V의 진행", "$FOUR_CHORDS_IN_ORDER $PRIMARY_CHORDS", "$RCM 8단계에서 vi를 뺀 것")
        EarLesson.CHORD_TONE -> EarLessonText(
            title = "화음 속의 근음, 3음, 5음",
            task = "화음이 울린 뒤 이어지는 한 음이 화음의 어떤 음인지, 화음 밖의 음인지 고릅니다.",
            source = "$RCM 3단계부터 4단계, $AP 6단원",
        )
        EarLesson.RHYTHM_MELODY_SIXTEENTH -> EarLessonText(
            title = "멜로디의 16분음표와 당김음",
            task = "멜로디 한 마디를 듣고 음이 시작한 칸을 찍습니다. 한 박이 네 칸입니다.",
            source = "$ABRSM 5급부터 8급의 리듬 따라 치기",
        )
        EarLesson.RHYTHM_DRUMS ->
            EarLessonText("킥과 스네어", "드럼 한 마디를 듣고 킥과 스네어를 함께 옮겨 찍습니다.", POPULAR_MUSIC)
        EarLesson.VARIATION_MOVED ->
            EarLessonText("옮김, 뒤집음, 늘임", "되풀이한 멜로디가 어떻게 바뀌었는지 고릅니다.", "$AP 6단원")
        EarLesson.DICTATION_MINOR -> EarLessonText("라도미로 뛰는 단조 멜로디", BAR_OF_MELODY, "${AP}의 멜로디 받아쓰기")
        EarLesson.DICTATION_TWO_BARS -> EarLessonText("두 마디 받아쓰기", BAR_OF_MELODY, "$AP 연습법의 두 마디 조각")

        EarLesson.INTERVAL_TOGETHER ->
            EarLessonText("함께만 울리는 음정", "한꺼번에 울리는 두 음을 듣고 음정을 고릅니다.", "$RCM 10단계")
        EarLesson.CHORD_MAJOR_MINOR_SEVENTH -> EarLessonText("장7화음과 단7화음", CHORD_AT_ONCE, "$RCM 10단계")
        EarLesson.CHORD_HALF_DIMINISHED -> EarLessonText("7화음 다섯 종류", CHORD_AT_ONCE, "$AP 3단원")
        EarLesson.CADENCE_MINOR -> EarLessonText("단조의 끝맺음", PHRASE_ENDING, "$ABRSM 6급부터 8급")
        EarLesson.CADENCE_PLAGAL -> EarLessonText("벗어난마침 더하기", PHRASE_ENDING, "$ABRSM 8급")
        EarLesson.BASS_LINE_MINOR ->
            EarLessonText("단조의 베이스 라인", "화음 네 개를 듣고 가장 낮은 음을 차례대로 맞힙니다.", "${AP}의 화성 받아쓰기")
        EarLesson.PROGRESSION_DIATONIC ->
            EarLessonText(
                title = "ii, iii, vi 더하기",
                task = "$FOUR_CHORDS_IN_ORDER 큰 글자는 장3화음, 작은 글자는 단3화음입니다.",
                source = "$RCM 8단계부터 9단계, $AP 5단원",
            )
        EarLesson.PROGRESSION_SEVENTH ->
            EarLessonText(
                title = "7화음과 자리바꿈",
                task = "$FOUR_CHORDS_IN_ORDER I6과 V6은 가운데 음을 맨 아래로 옮긴 화음이고, ii7과 V7은 7화음입니다.",
                source = "$AP 3단원과 5단원",
            )
        EarLesson.PROGRESSION_SECONDARY ->
            EarLessonText(
                title = "V7/V, V7/vi 더하기",
                task = "$FOUR_CHORDS_IN_ORDER V7/V는 V로, V7/vi는 vi로 끌고 가는 화음입니다.",
                source = "$AP 7단원",
            )
        EarLesson.PROGRESSION_MINOR ->
            EarLessonText(
                title = "단조의 i, iv, V, VI",
                task = "$FOUR_CHORDS_IN_ORDER i은 라, iv는 레, V는 미, VI은 파에서 쌓은 화음입니다. 큰 글자는 장3화음, 작은 글자는 단3화음입니다.",
                source = "$RCM 8단계부터 9단계",
            )
        EarLesson.PROGRESSION_MINOR_SEVENTH ->
            EarLessonText(
                title = "단조의 III, 7화음과 자리바꿈",
                task = "$FOUR_CHORDS_IN_ORDER III은 도에서 쌓은 화음, i6과 V6은 가운데 음을 맨 아래로 옮긴 화음이고, iiø7과 V7은 7화음입니다.",
                source = "$AP 3단원과 5단원",
            )
        EarLesson.MELODY_OVER_CHORD ->
            EarLessonText("멜로디에 맞는 화음", "멜로디 음 하나를 두 화음 위에서 듣고 그 음이 든 화음을 고릅니다.", "$RCM 10단계의 화음 붙이기")
        EarLesson.METER_FIVE_SEVEN -> EarLessonText("5박자와 7박자", COUNTING, "현대 음악과 대중음악")
        EarLesson.DICTATION_MINOR_TWO_BARS -> EarLessonText("단조 두 마디 받아쓰기", BAR_OF_MELODY, "${AP}의 멜로디 받아쓰기")
    }

internal val EarLessonTrack.label: String
    get() = when (this) {
        EarLessonTrack.INTERVAL -> "음정"
        EarLessonTrack.CHORD -> "화음"
        EarLessonTrack.DEGREE -> "계이름"
        EarLessonTrack.HARMONY -> "화성"
        EarLessonTrack.RHYTHM -> "리듬"
        EarLessonTrack.MELODY -> "멜로디"
    }

/** 그 갈래가 기르는 귀. */
internal val EarLessonTrack.description: String
    get() = when (this) {
        EarLessonTrack.INTERVAL -> "두 음 사이의 거리를 알아듣는 귀"
        EarLessonTrack.CHORD -> "함께 울린 소리의 종류를 가리는 귀"
        EarLessonTrack.DEGREE -> "조 안에서 음이 맡은 자리를 듣는 귀"
        EarLessonTrack.HARMONY -> "화음이 이어지고 끝나는 길을 따라가는 귀"
        EarLessonTrack.RHYTHM -> "박을 세고 소리 난 자리를 짚는 귀"
        EarLessonTrack.MELODY -> "멜로디를 기억하고 옮겨 적는 귀"
    }

/** 과의 수준을 부르는 말. 본뜬 급수도 숫자로 세므로, 숫자로 부르면 그 급수로 읽힌다. */
internal fun stageNameOf(stage: Int): String = when (stage) {
    1 -> "입문"
    2 -> "초급"
    3 -> "중급"
    4 -> "고급"
    else -> "심화"
}

/** 음정의 과가 그 수준에서 본뜬 RCM 의 단계. */
internal fun rcmRangeOf(stage: Int): String = when (stage) {
    1 -> "1~2"
    2 -> "3~4"
    3 -> "5~6"
    4 -> "7~8"
    else -> "8~10"
}
