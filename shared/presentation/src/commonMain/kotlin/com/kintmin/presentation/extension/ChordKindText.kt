package com.kintmin.presentation.extension

import com.kintmin.domain.chord_studio.model.ChordEra
import com.kintmin.domain.chord_studio.model.ChordGenre
import com.kintmin.domain.chord_studio.model.ChordStyle
import com.kintmin.musictheory.ChordKind

internal data class ChordText(val name: String, val term: String, val reason: String)

/** 같은 소리도 시대와 장르마다 다른 이름으로 부른다. */
internal fun ChordKind.termIn(style: ChordStyle?): String = when {
    this == ChordKind.WHOLE_TONE && (style == ChordEra.CLASSICAL || style == ChordEra.ROMANTIC) -> "프랑스 6화음"
    this == ChordKind.WHOLE_TONE && style == ChordGenre.JAZZ -> "속7화음에 ♭5"
    this == ChordKind.MYSTIC && style == ChordGenre.JAZZ -> "속13화음에 ♯11"
    else -> text.term
}

internal val ChordKind.text: ChordText
    get() = when (this) {
        ChordKind.MAJOR -> ChordText(
            name = "환하고 편안한",
            term = "장3화음",
            reason = "장3도와 완전5도가 잘 어울려 부딪히는 느낌이 거의 없습니다. 연구에서 가장 긍정적이고 긴장이 가장 낮은 화음으로 꼽혔습니다.",
        )
        ChordKind.MINOR -> ChordText(
            name = "슬프고 그리운",
            term = "단3화음",
            reason = "장3화음에서 가운데 음 하나만 반음 내렸습니다. 연구에서 슬픔과 그리움이 모두 가장 높았습니다.",
        )
        ChordKind.DIMINISHED -> ChordText(
            name = "발밑이 꺼지는",
            term = "감3화음",
            reason = "단3도만 두 번 쌓아 맨 아래와 맨 위가 트라이톤이 됩니다. 어딘가로 옮겨 가야 할 것처럼 들립니다.",
        )
        ChordKind.AUGMENTED -> ChordText(
            name = "갈 곳을 잃은",
            term = "증3화음",
            reason = "장3도만 두 번 쌓아 어느 음이 중심인지 알기 어렵습니다. 연구에서 긴장이 가장 높고 행복감이 가장 낮았습니다.",
        )
        ChordKind.ADD_9 -> ChordText(
            name = "맑게 설레는",
            term = "애드나인",
            reason = "장3화음에 9도인 레만 더했습니다. 7도가 없어 맑게 들립니다.",
        )
        ChordKind.MINOR_ADD_9 -> ChordText(
            name = "눈물이 맺히는",
            term = "마이너 애드나인",
            reason = "단3화음에 9도인 레를 더했습니다. 반음 사이인 레와 미♭이 살짝 부딪히면서 시큰하게 들립니다.",
        )
        ChordKind.ADD_11 -> ChordText(
            name = "맑은데 어딘가 걸리는",
            term = "애드일레븐",
            reason = "장3화음에 파를 한 옥타브 올려 더했습니다. 미와 반음으로 이웃한 음이라 맑은 소리에 살짝 걸립니다.",
        )
        ChordKind.MAJOR_6 -> ChordText(
            name = "흑백 영화 같은",
            term = "6화음",
            reason = "장3화음에 라를 더했습니다. 라에서 시작하는 단7화음과 음이 같아 밝은데도 아련합니다.",
        )
        ChordKind.MINOR_6 -> ChordText(
            name = "쓸쓸히 돌아서는",
            term = "단6화음",
            reason = "단3화음에 라를 더했습니다. 미♭과 라가 트라이톤이라 슬픔에 서늘함이 섞입니다.",
        )
        ChordKind.SIX_NINE -> ChordText(
            name = "산들바람 같은",
            term = "식스나인",
            reason = "5음 음계 클러스터와 음이 같은데 넓게 벌려 쳐서 훨씬 편안합니다. 재즈에서 곡을 맺을 때 자주 씁니다.",
        )
        ChordKind.MAJOR_7 -> ChordText(
            name = "포근하게 그리운",
            term = "장7화음",
            reason = "시가 도와 반음 사이라 달콤하게 살짝 부딪힙니다. 연구에서 그리움이 단3화음만큼 높았습니다.",
        )
        ChordKind.MINOR_7 -> ChordText(
            name = "부드럽게 감싸는",
            term = "단7화음",
            reason = "단3화음에 시♭을 얹어 슬픔이 부드러워집니다. 연구에서 다정함이 가장 높았고, 사람들이 특히 좋아한 화음입니다.",
        )
        ChordKind.DOMINANT_7 -> ChordText(
            name = "다음이 궁금해지는",
            term = "속7화음",
            reason = "미와 시♭이 트라이톤이라 다음 화음으로 넘어가고 싶게 만듭니다. 연구에서 긴장이 세 번째로 높았습니다.",
        )
        ChordKind.MINOR_MAJOR_7 -> ChordText(
            name = "비밀을 숨긴",
            term = "단장7화음",
            reason = "단3화음에 장7도를 얹었습니다. 영화 '싸이코'의 첫 화음이라 '히치콕 화음'이라고도 부릅니다.",
        )
        ChordKind.HALF_DIMINISHED_7 -> ChordText(
            name = "애타게 머무는",
            term = "반감7화음",
            reason = "바그너의 '트리스탄' 화음과 음 구성이 같습니다.",
        )
        ChordKind.DIMINISHED_7 -> ChordText(
            name = "조마조마한",
            term = "감7화음",
            reason = "트라이톤 두 개가 맞물려 있습니다.",
        )
        ChordKind.MAJOR_9 -> ChordText(
            name = "넓고 반짝이는",
            term = "장9화음",
            reason = "장7화음에 레를 더해 더 넓어졌습니다. 연구에서 사람들이 가장 좋아한 화음입니다.",
        )
        ChordKind.MINOR_9 -> ChordText(
            name = "늦은 밤 같은",
            term = "단9화음",
            reason = "단7화음에 레를 더했습니다. 연구에서 두 번째로 사랑받은 화음입니다.",
        )
        ChordKind.DOMINANT_9 -> ChordText(
            name = "느긋하게 달아오르는",
            term = "속9화음",
            reason = "속7화음에 레를 더했습니다. 트라이톤의 긴장이 넓게 퍼져 덜 재촉합니다.",
        )
        ChordKind.MINOR_MAJOR_9 -> ChordText(
            name = "첩보 영화 같은",
            term = "단장9화음",
            reason = "단장7화음에 레를 더했습니다. 레와 미♭, 시와 도가 모두 반음으로 부딪칩니다.",
        )
        ChordKind.DOMINANT_7_FLAT_9 -> ChordText(
            name = "발톱을 세운",
            term = "속7화음에 ♭9",
            reason = "속7화음에 레♭을 얹었습니다. 맨 아래의 도와 반음으로 부딪쳐 다음 화음을 강하게 부릅니다. 5도는 빼고 치는 일이 많습니다.",
        )
        ChordKind.DOMINANT_7_SHARP_9 -> ChordText(
            name = "거칠고 뜨거운",
            term = "속7화음에 ♯9",
            reason = "장3도와 단3도가 한 화음에 같이 있습니다. 지미 헨드릭스로 유명합니다.",
        )
        ChordKind.MINOR_11 -> ChordText(
            name = "깊이 잠기는",
            term = "단11화음",
            reason = "3도를 다섯 번 쌓은 여섯 음입니다. 3도가 미♭이라 맨 위의 파와 부딪히지 않습니다.",
        )
        ChordKind.MAJOR_7_SHARP_11 -> ChordText(
            name = "하늘이 열리는",
            term = "장7화음에 ♯11",
            reason = "리디아 선법의 네 번째 음을 더했습니다.",
        )
        ChordKind.DOMINANT_9_SHARP_11 -> ChordText(
            name = "반쯤 허공에 뜬",
            term = "속9화음에 ♯11",
            reason = "속9화음에 리디아 선법의 높은 4도를 얹었습니다. 트라이톤이 하나 더 생겨 어디로 갈지 흐려집니다.",
        )
        ChordKind.DOMINANT_13 -> ChordText(
            name = "어깨가 들썩이는",
            term = "속13화음",
            reason = "3도로 쌓을 수 있는 끝인 13도까지 올라간 화음입니다. 5도와 11도는 빼고 치는 일이 많습니다.",
        )
        ChordKind.DOMINANT_7_FLAT_13 -> ChordText(
            name = "벼랑 끝에서 애원하는",
            term = "속7화음에 ♭13",
            reason = "속7화음에 라♭을 얹었습니다. 다음에 올 단3화음 Fm의 가운데 음을 미리 울려 더 애타게 들립니다.",
        )

        ChordKind.SUS_4 -> ChordText(
            name = "대답을 미루는",
            term = "서스포",
            reason = "3도 자리에 4도를 넣어 밝은지 어두운지 정하지 않습니다. 솔을 맨 아래로 옮기면 솔, 도, 파로 4도씩 쌓입니다.",
        )
        ChordKind.SUS_2 -> ChordText(
            name = "새벽 공기 같은",
            term = "서스투",
            reason = "3도 자리에 2도를 넣었습니다. 5도로 쌓은 도, 솔, 레를 한곳에 모은 것과 같습니다.",
        )
        ChordKind.DOMINANT_7_SUS_4 -> ChordText(
            name = "문 앞에서 머뭇거리는",
            term = "세븐 서스포",
            reason = "속7화음의 3도를 4도로 바꿨습니다. 트라이톤이 사라져 재촉하지 않고 머무릅니다.",
        )
        ChordKind.DOMINANT_9_SUS_4 -> ChordText(
            name = "바다 위에 떠 있는",
            term = "나인 서스포",
            reason = "도 위에 Gm7을 얹은 소리입니다. 트라이톤이 없어 어느 쪽으로도 기울지 않습니다.",
        )
        ChordKind.QUARTAL -> ChordText(
            name = "담담하고 트인",
            term = "4도 화음, 쿼탈",
            reason = "완전4도만 쌓았습니다.",
        )
        ChordKind.SO_WHAT -> ChordText(
            name = "차분한 도시의",
            term = "쏘 왓 보이싱",
            reason = "4도 셋 위에 3도 하나를 얹었습니다. 마일스 데이비스의 'So What'에서 온 배치입니다.",
        )
        ChordKind.QUINTAL -> ChordText(
            name = "넓은 들판 같은",
            term = "5도 화음, 퀸탈",
            reason = "음 사이가 넓어 공간이 크게 느껴집니다.",
        )
        ChordKind.POWER -> ChordText(
            name = "단단하고 힘찬",
            term = "파워 코드",
            reason = "근음과 5도만 남겼습니다.",
        )
        ChordKind.TRITONE_POWER -> ChordText(
            name = "땅 밑에서 울리는",
            term = "트라이톤 파워 코드",
            reason = "파워 코드의 5도를 반음 내렸습니다. 남는 것은 트라이톤과 옥타브뿐입니다.",
        )

        ChordKind.WHOLE_TONE_CLUSTER -> ChordText(
            name = "살짝 번진",
            term = "온음 클러스터",
            reason = "흰건반 세 개를 나란히 누른 소리입니다.",
        )
        ChordKind.PENTATONIC_CLUSTER -> ChordText(
            name = "맑게 울리는",
            term = "5음 음계 클러스터",
            reason = "반음이 없어서 뭉쳐도 맑습니다. 검은건반만 누른 소리와 구성이 같습니다.",
        )
        ChordKind.DIATONIC_CLUSTER -> ChordText(
            name = "빛이 번지는 합창 같은",
            term = "온음계 클러스터",
            reason = "장음계의 처음 다섯 음을 한꺼번에 울립니다. 장3화음이 그대로 들어 있어 뭉쳐도 따뜻합니다.",
        )
        ChordKind.SPREAD_CLUSTER -> ChordText(
            name = "멀리서 스미는",
            term = "벌린 클러스터",
            reason = "이웃한 세 음을 옥타브로 벌렸습니다. 붙여 칠 때보다 훨씬 덜 거칩니다.",
        )
        ChordKind.SEMITONE_CLUSTER -> ChordText(
            name = "소름이 돋는",
            term = "반음 클러스터",
            reason = "이웃한 반음 다섯 개를 한꺼번에 칩니다.",
        )
        ChordKind.EIGHT_NOTE_CLUSTER -> ChordText(
            name = "벽처럼 덮쳐 오는",
            term = "여덟 음 클러스터",
            reason = "도부터 솔까지 전부 칩니다. 악기 하나로 낼 수 있는 가장 두꺼운 소리입니다.",
        )
        ChordKind.CHAOS -> ChordText(
            name = "세상이 생기기 전의",
            term = "카오스 화음",
            reason = "단조의 음계 하나를 통째로 누른 소리입니다. 일곱 음이 뒤엉켜 어떤 화음으로도 들리지 않습니다.",
        )

        ChordKind.POLYCHORD -> ChordText(
            name = "겹쳐서 빛나는",
            term = "폴리코드",
            reason = "C장3화음 위에 D장3화음을 얹었습니다.",
        )
        ChordKind.PETRUSHKA -> ChordText(
            name = "두 세계가 부딪치는",
            term = "페트루시카 화음",
            reason = "트라이톤만큼 떨어진 장3화음 둘을 겹쳤습니다. 재료는 둘 다 가장 밝은 화음입니다.",
        )
        ChordKind.ELEKTRA -> ChordText(
            name = "복수를 벼르는",
            term = "엘렉트라 화음",
            reason = "C장3화음과 A장3화음을 겹쳤습니다. 둘이 미를 나눠 갖지만 도와 도♯이 부딪칩니다.",
        )
        ChordKind.AUGURS -> ChordText(
            name = "땅을 쿵쿵 구르는",
            term = "봄의 제전 화음",
            reason = "C장3화음 위에 B7을 얹었습니다. 반음 어긋난 두 화음이 한꺼번에 울립니다.",
        )
        ChordKind.BRIDGE -> ChordText(
            name = "슬픔이 얼룩지는",
            term = "브리지 화음",
            reason = "C단3화음 위에 D장3화음을 얹었습니다. 폴리코드에서 아래를 단3화음으로 바꾼 소리입니다.",
        )
        ChordKind.WHOLE_TONE -> ChordText(
            name = "꿈속을 걷는",
            term = "온음음계 화음",
            reason = "트라이톤 두 개로만 이루어져 중심이 느껴지지 않습니다.",
        )
        ChordKind.WHOLE_TONE_ALL -> ChordText(
            name = "물안개에 잠긴",
            term = "온음음계 여섯 음",
            reason = "온음씩 건너뛴 여섯 음을 모두 울립니다. 음 사이가 모두 같아 중심이 사라집니다.",
        )
        ChordKind.TRISTAN -> ChordText(
            name = "닿지 못해 애타는",
            term = "트리스탄 화음",
            reason = "반감7화음과 음이 같은데, 아래가 트라이톤으로 벌어져 있어 더 불안하게 들립니다.",
        )
        ChordKind.MYSTIC -> ChordText(
            name = "신비로운",
            term = "신비 화음",
            reason = "스크랴빈이 여러 크기의 4도를 쌓아 만들었습니다.",
        )
        ChordKind.FARBEN -> ChordText(
            name = "빛깔만 흔들리는",
            term = "파르벤 화음",
            reason = "E장3화음과 A단3화음이 섞여 있어 밝은지 어두운지 정해지지 않습니다.",
        )
        ChordKind.VIENNESE_TRICHORD -> ChordText(
            name = "날카롭게 어긋난",
            term = "비엔나 3음",
            reason = "트라이톤 위에 4도를 얹었습니다. 쇤베르크와 제자들이 즐겨 썼습니다.",
        )
        ChordKind.DREAM -> ChordText(
            name = "고압선이 우는 듯한",
            term = "드림 코드",
            reason = "완전4도 위에 반음 둘이 나란히 붙어 있습니다.",
        )
        ChordKind.OVERTONE -> ChordText(
            name = "소리 하나를 들여다본",
            term = "배음 화음",
            reason = "도 하나를 울릴 때 함께 나는 소리를 낮은 것부터 쌓았습니다. 실제 배음의 시♭은 건반보다 조금 낮습니다.",
        )
    }
