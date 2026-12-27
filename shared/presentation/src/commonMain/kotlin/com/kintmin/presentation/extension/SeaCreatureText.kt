package com.kintmin.presentation.extension

import com.kintmin.domain.ear_training.model.Sea
import com.kintmin.domain.ear_training.model.SeaCreature

internal data class SeaText(val name: String, val theme: String)

internal val Sea.text: SeaText
    get() = when (this) {
        Sea.SHALLOW -> SeaText(name = "얕은 바다", theme = "소리를 발견하다")
        Sea.COAST -> SeaText(name = "앞바다", theme = "소리를 다루다")
        Sea.OPEN -> SeaText(name = "먼바다", theme = "음악을 이해하다")
        Sea.DEEP -> SeaText(name = "깊은 바다", theme = "음악의 경계를 넘다")
    }

/** [meaning] 은 이 생물을 만날 때쯤의 음악을 한 낱말로 줄인 것이다. */
internal data class SeaCreatureText(val name: String, val meaning: String, val story: String)

internal val SeaCreature.text: SeaCreatureText
    get() = when (this) {
        SeaCreature.COPEPOD -> SeaCreatureText(
            name = "요각류",
            meaning = "발견",
            story = "바다의 미세한 진동마저 감지하는 작은 생명체. " +
                "음악을 이해하기엔 이르지만, 세상이 고요하지 않다는 사실은 알아차렸습니다.",
        )
        SeaCreature.SNAPPING_SHRIMP -> SeaCreatureText(
            name = "딱총새우",
            meaning = "잠재력",
            story = "집게 하나로 태양 표면에 버금가는 열을 만들어 내는 새우. " +
                "낼 줄 아는 음은 하나뿐이지만, 그 한 음이 모여 2차 대전의 잠수함 탐지마저 방해했습니다.",
        )
        SeaCreature.YOUNG_OCTOPUS -> SeaCreatureText(
            name = "어린 문어",
            meaning = "가능성",
            story = "시행착오를 통해 배우고 기억하는 바다의 영재. " +
                "여덟 개의 팔로 어떤 악기를 연주하게 될지 기대되는군요.",
        )
        SeaCreature.SPINY_LOBSTER -> SeaCreatureText(
            name = "닭새우",
            meaning = "연주",
            story = "더듬이를 문질러 바이올린과 유사한 마찰 원리로 소리를 내는 갑옷의 연주자. " +
                "마침내 자신만의 악기를 손에 넣었습니다.",
        )
        SeaCreature.MIDSHIPMAN -> SeaCreatureText(
            name = "미드십맨피시",
            meaning = "표현",
            story = "짝을 찾기 위해 밤새 허밍을 이어가는 물고기. " +
                "자신의 노래를 누군가에게 들려주고 싶다는 마음은 인간과 크게 다르지 않습니다.",
        )
        SeaCreature.BROWN_CROAKER -> SeaCreatureText(
            name = "민어",
            meaning = "인정",
            story = "부레를 북처럼 울리며 무리를 이루어 노래하는 물고기. " +
                "그들의 합주는 주변에서 먼저 알아차리겠죠.",
        )
        SeaCreature.SEA_LION -> SeaCreatureText(
            name = "캘리포니아바다사자",
            meaning = "숙련",
            story = "꾸준한 연습 끝에 일부 사람보다 정확한 박자 감각을 보여준 바다사자. " +
                "박치라는 말이 사람만의 특권이 될지도 모르겠습니다.",
        )
        SeaCreature.BOTTLENOSE_DOLPHIN -> SeaCreatureText(
            name = "큰돌고래",
            meaning = "개성",
            story = "저마다 고유한 휘파람을 이름처럼 사용하는 고래. " +
                "20년이 지나도 친구의 가락을 기억하는 그들에게 음악은 곧 존재의 증명입니다.",
        )
        SeaCreature.ORCA -> SeaCreatureText(
            name = "범고래",
            meaning = "문화",
            story = "무리마다 고유한 가락을 물려주는 바다의 최상위 포식자. " +
                "그들에게 음악은 취향을 넘어 세대를 잇는 문화입니다.",
        )
        SeaCreature.HUMPBACK_WHALE -> SeaCreatureText(
            name = "혹등고래",
            meaning = "영향력",
            story = "새로운 노래 하나로 남태평양 전체에 유행을 일으키는 고래. " +
                "이들에게 대양은 하나의 거대한 무대입니다.",
        )
        SeaCreature.SPERM_WHALE -> SeaCreatureText(
            name = "향유고래",
            meaning = "언어",
            story = "지구에서 가장 강력한 소리를 내는 동물 중 하나. 딸깍 소리로 이루어진 그들의 대화를 분석하기 위해 " +
                "과학자들은 루바토와 꾸밈음이라는 음악 용어까지 빌려야 했습니다.",
        )
        SeaCreature.BLUE_WHALE -> SeaCreatureText(
            name = "대왕고래",
            meaning = "초월",
            story = "46억 년 지구 역사상 가장 거대한 동물, 대왕고래. " +
                "초저주파로 소통하는 그들은 평범한 인간의 이해를 아득히 넘어선 존재입니다.",
        )
    }

/** 5mm, 7.3cm, 12.05m 처럼 크기에 맞는 단위로 적는다. 가장 작은 눈금은 언제나 1mm 다. */
internal fun lengthText(millimeters: Int): String = when {
    millimeters < 10 -> "${millimeters}mm"
    millimeters < 1_000 -> "${inUnitOf(10, millimeters)}cm"
    else -> "${inUnitOf(1_000, millimeters)}m"
}

private fun inUnitOf(unit: Int, millimeters: Int): String {
    val digits = unit.toString().length - 1
    val fraction = (millimeters % unit).toString().padStart(digits, '0').trimEnd('0')
    return if (fraction.isEmpty()) "${millimeters / unit}" else "${millimeters / unit}.$fraction"
}
