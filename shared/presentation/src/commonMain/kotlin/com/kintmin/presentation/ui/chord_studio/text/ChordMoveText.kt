package com.kintmin.presentation.ui.chord_studio.text

import com.kintmin.musictheory.ChordMove
import com.kintmin.presentation.extension.ChordText

/** 앞 화음에서 넘어갈 때 어떻게 들리고 왜 그런지. 시작음을 옮겨도 맞도록 음 이름은 적지 않는다. */
internal val ChordMove.text: ChordText
    get() = when (this) {
        ChordMove.MINOR_PLAGAL_RETURN -> ChordText(
            name = "옛 영화처럼 끝맺는",
            term = "단버금딸림에서 처음으로",
            reason = "단버금딸림화음의 3도가 반음 내려와 처음 화음의 5도에 닿습니다. 영화 음악을 살핀 연구가 그리움을 부르는 끝맺음으로 꼽았습니다.",
        )
        ChordMove.AUTHENTIC_CADENCE -> ChordText(
            name = "집에 돌아온 듯한",
            term = "바른마침",
            reason = "트라이톤을 이루던 두 음이 반음씩 움직여 풀립니다. 서양 음악의 대표적인 끝맺음입니다.",
        )
        ChordMove.MINOR_AUTHENTIC_CADENCE -> ChordText(
            name = "어두운 집에 돌아온",
            term = "단조의 바른마침",
            reason = "바른마침과 같은 힘으로 돌아오는데, 닿는 곳이 단3화음이라 어둡습니다.",
        )
        ChordMove.TRITONE_SUBSTITUTION -> ChordText(
            name = "매끄럽게 미끄러지는",
            term = "트라이톤 대리",
            reason = "5도 아래로 풀리는 대신 반음 아래로 미끄러집니다. 반 옥타브 떨어진 속7화음과 트라이톤이 같아서 가능한 길입니다.",
        )
        ChordMove.BACKDOOR_CADENCE -> ChordText(
            name = "뒷문으로 들어서는",
            term = "백도어 진행",
            reason = "온음 위의 장7화음으로 풀립니다. 7도와 5도가 반음씩 내려와 부드럽게 앉습니다. 늘 쓰는 딸림7화음이 앞문이라면 이쪽은 뒷문이라고 해서 붙은 이름입니다.",
        )
        ChordMove.LEADING_TONE_TO_MAJOR -> ChordText(
            name = "숨이 트이는",
            term = "이끎음의 해결",
            reason = "감화음의 근음이 반음 올라가 새 화음의 근음이 됩니다. 조여 있던 트라이톤도 함께 풀립니다.",
        )
        ChordMove.LEADING_TONE_TO_MINOR -> ChordText(
            name = "쓸쓸히 잦아드는",
            term = "이끎음의 해결",
            reason = "감화음의 근음이 반음 올라가 풀리는데, 닿는 곳이 단3화음이라 잦아드는 듯합니다.",
        )
        ChordMove.PASSING_DIMINISHED_RESOLUTION -> ChordText(
            name = "참았던 숨을 내쉬는",
            term = "경과 감7화음의 해결",
            reason = "음 둘은 그대로 남고 근음과 나머지 한 음이 반음씩 내려가 단7화음이 됩니다. 반음 위로 풀 때보다 힘을 뺀 채 가라앉습니다.",
        )
        ChordMove.AUGMENTED_RESOLUTION -> ChordText(
            name = "길을 찾은 듯한",
            term = "증3화음의 해결",
            reason = "반음 올라가 있던 5도가 반음 더 올라가 새 화음의 3도에 닿습니다.",
        )
        ChordMove.AUGMENTED_SIXTH_RESOLUTION -> ChordText(
            name = "양쪽으로 벌어지며 풀리는",
            term = "증6화음의 해결",
            reason = "증6도로 벌어진 두 음이 서로 반대쪽으로 반음씩 더 벌어져 옥타브가 됩니다.",
        )
        ChordMove.TRISTAN_PROGRESSION -> ChordText(
            name = "풀리지 않은 채 머무는",
            term = "트리스탄의 진행",
            reason = "반음 내려오며 풀릴 듯하지만 닿은 곳도 속7화음이라 긴장이 남습니다. 바그너의 '트리스탄과 이졸데' 첫머리입니다.",
        )
        ChordMove.SUSPENSION_RESOLUTION -> ChordText(
            name = "미뤄 둔 대답을 하는",
            term = "계류음의 해결",
            reason = "붙잡아 둔 4도가 반음 내려와 3도에 앉습니다.",
        )
        ChordMove.DOMINANT_SUSPENSION_RESOLUTION -> ChordText(
            name = "한 발 더 다가서는",
            term = "계류음의 해결",
            reason = "붙잡아 둔 4도가 3도로 내려오면서 트라이톤이 생깁니다. 풀리는 듯하다가 다음 화음을 더 세게 부릅니다.",
        )
        ChordMove.SUSPENDED_CADENCE -> ChordText(
            name = "문이 열리는",
            term = "바른마침",
            reason = "근음은 바른마침처럼 5도를 내려오지만 트라이톤이 없어 부드럽게 닿습니다.",
        )
        ChordMove.SUSPENDED_NINTH_CADENCE -> ChordText(
            name = "뭍에 닿는",
            term = "바른마침",
            reason = "9sus4 화음에서 장9화음으로 풀립니다. 두 화음 모두 트라이톤이 없어 끝까지 부드럽습니다.",
        )
        ChordMove.RETURN -> ChordText(
            name = "처음으로 돌아오는",
            term = "처음 화음으로 돌아가기",
            reason = "처음 들은 화음이 다시 울려 한 바퀴를 마친 느낌이 납니다.",
        )
        ChordMove.DOMINANT -> ChordText(
            name = "시원하게 뻗는",
            term = "딸림화음",
            reason = "5도 위의 장3화음입니다. 앞 화음의 5도가 새 화음의 근음이 되어 자연스럽게 이어집니다.",
        )
        ChordMove.DOMINANT_SEVENTH -> ChordText(
            name = "돌아가고 싶어지는",
            term = "딸림7화음",
            reason = "5도 위의 장3화음에 7도를 얹었습니다. 트라이톤이 생겨 앞 화음으로 되돌아가고 싶게 만듭니다.",
        )
        ChordMove.SUBDOMINANT -> ChordText(
            name = "마음이 놓이는",
            term = "버금딸림화음",
            reason = "5도 아래의 장3화음입니다. 앞 화음의 근음이 새 화음의 5도로 남아 받쳐 줍니다.",
        )
        ChordMove.SUPERTONIC -> ChordText(
            name = "나긋하게 옮겨 가는",
            term = "2도의 단3화음",
            reason = "온음 위의 단3화음입니다. 버금딸림화음과 음 둘을 나눠 가져, 그 자리에 대신 놓고 딸림화음으로 넘어가곤 합니다.",
        )
        ChordMove.SUPERTONIC_NINTH -> ChordText(
            name = "밤거리로 접어드는",
            term = "2도의 단9화음",
            reason = "온음 위의 단9화음입니다. 재즈에서 딸림화음으로 넘어가기 전에 자주 놓는 자리입니다.",
        )
        ChordMove.RELATIVE_MINOR -> ChordText(
            name = "살짝 그늘지는",
            term = "나란한조의 화음",
            reason = "앞 화음의 근음과 3도를 그대로 가진 단3화음입니다. 밝던 화음에 살짝 그늘만 집니다.",
        )
        ChordMove.MEDIANT -> ChordText(
            name = "무언가를 잃은 듯한",
            term = "3도 위의 단3화음",
            reason = "중심이던 근음이 빠지고 그 위의 두 음이 남습니다. 영화 음악을 살핀 연구가 상실의 장면에서 자주 찾은 진행입니다.",
        )
        ChordMove.SUBDOMINANT_TO_MEDIANT -> ChordText(
            name = "한 계단 내려서는",
            term = "4도에서 3도로",
            reason = "근음이 반음 내려간 단화음입니다. 장조의 4도 화음에서 3도 화음으로 가는 걸음으로, 2도와 1도까지 한 계단씩 내려오는 흐름이 여기서 시작됩니다.",
        )
        ChordMove.BORROWED_SUBDOMINANT -> ChordText(
            name = "달콤하고 쌉싸름한",
            term = "단조에서 빌려 온 화음",
            reason = "5도 아래의 단3화음입니다. 장조라면 장3화음이 올 자리에 단조의 화음을 빌려 와, 밝은 데에 그늘이 집니다.",
        )
        ChordMove.PARALLEL_MINOR -> ChordText(
            name = "한순간에 어두워지는",
            term = "가운데 음만 반음 내리기",
            reason = "같은 근음 위에서 3도를 반음 내린 단3화음입니다. 자리는 그대로인데 빛만 꺼집니다.",
        )
        ChordMove.LYDIAN_SUPERTONIC -> ChordText(
            name = "하늘로 떠오르는",
            term = "리디아 선법의 2도 화음",
            reason = "온음 위의 장3화음입니다. 장음계보다 반음 높은 4도가 들어 있어 떠오르는 것처럼 들립니다.",
        )
        ChordMove.MIXOLYDIAN_DOMINANT -> ChordText(
            name = "차갑게 식는",
            term = "믹솔리디아 선법의 5도 화음",
            reason = "5도 위의 단3화음입니다. 되돌아가게 하는 이끎음이 반음 낮아져 덤덤하게 들립니다.",
        )
        ChordMove.FLAT_SEVENTH -> ChordText(
            name = "당당하게 밀고 나가는",
            term = "반음 내린 7도의 화음",
            reason = "온음 아래의 장3화음입니다. 장음계에는 없지만, 록 곡을 센 연구에서 네 번째로 많이 나온 자리입니다.",
        )
        ChordMove.FLAT_MEDIANT -> ChordText(
            name = "거침없이 치솟는",
            term = "반음 내린 3도의 화음",
            reason = "단3도 위의 장3화음입니다. 앞 화음의 5도가 새 화음의 3도로 남습니다. 단조에서 빌려 온 자리라 밝은데도 거칠고, 록이 즐겨 씁니다.",
        )
        ChordMove.MAJOR_SUBMEDIANT -> ChordText(
            name = "활짝 피어나는",
            term = "단3도 아래의 장3화음",
            reason = "앞 화음의 3도는 남고 근음이 반음 올라가 환해집니다. 5도 아래의 단화음으로 이어 가면 그 화음의 딸림화음이 됩니다.",
        )
        ChordMove.BLUES_SUBDOMINANT -> ChordText(
            name = "끈적하게 눌러앉는",
            term = "블루스의 4도 화음",
            reason = "5도 아래의 속7화음입니다. 블루스는 버금딸림 자리까지 속7화음으로 쳐서 긴장을 풀지 않고 눌러앉습니다.",
        )
        ChordMove.CHROMATIC_SUBMEDIANT -> ChordText(
            name = "동화처럼 색이 바뀌는",
            term = "반음계적 중음",
            reason = "장3도 아래의 장3화음입니다. 앞 화음의 근음은 남고 3도와 5도가 반음씩 움직여, 밝은 채로 색만 바뀝니다.",
        )
        ChordMove.CHROMATIC_MEDIANT -> ChordText(
            name = "다른 세계가 비치는",
            term = "반음계적 중음",
            reason = "장3도 위의 장3화음입니다. 앞 화음의 3도는 남고 근음과 5도가 반음씩 움직여, 같은 밝음인데 다른 곳이 비칩니다.",
        )
        ChordMove.HEXATONIC_POLE_OF_MAJOR -> ChordText(
            name = "기괴하게 뒤집히는",
            term = "헥사토닉 폴",
            reason = "장3도 아래의 단3화음입니다. 3화음끼리 견주면 세 음이 모두 반음씩 움직여 남는 음이 없습니다. 가까이 움직였는데 먼 곳에 닿아 기괴합니다.",
        )
        ChordMove.TRITONE_SHIFT -> ChordText(
            name = "우주처럼 먼",
            term = "트라이톤 이동",
            reason = "반 옥타브 떨어진 장3화음입니다. 영화 음악을 살핀 연구가 우주가 나오는 장면에서 자주 찾은 진행입니다.",
        )
        ChordMove.LEADING_HALF_DIMINISHED -> ChordText(
            name = "어스름이 깔리는",
            term = "나란한 단조의 2도 화음",
            reason = "반음 아래의 반감7화음입니다. 나란한 단조의 2도 화음이라, 여기서 2-5를 거치면 단조로 넘어갑니다. 찰리 파커의 'Blues for Alice'가 이렇게 시작합니다.",
        )
        ChordMove.TRITONE_HALF_DIMINISHED -> ChordText(
            name = "낙엽이 지는",
            term = "반 옥타브 건너 반감7화음",
            reason = "5도씩 내려가던 흐름이 장조에서 나란한 단조로 넘어가는 자리입니다. '고엽'(Autumn Leaves)의 첫머리가 이렇게 움직입니다.",
        )
        ChordMove.TURNAROUND_DIMINISHED -> ChordText(
            name = "슬쩍 옆으로 비켜서는",
            term = "경과 감7화음",
            reason = "단3도 위의 감7화음입니다. 여기서 반음 내려가 단7화음에 닿으면 2-5-1로 이어집니다. 재즈가 곡의 끝에서 처음으로 돌아갈 때 쓰는 길입니다.",
        )
        ChordMove.RELATIVE_MAJOR -> ChordText(
            name = "빛이 드는",
            term = "나란한조의 화음",
            reason = "단3도 위의 장3화음입니다. 앞 화음의 3도와 5도를 그대로 가져와 빛만 듭니다.",
        )
        ChordMove.PICARDY_THIRD -> ChordText(
            name = "구름이 걷히는",
            term = "피카르디 3도",
            reason = "같은 근음 위에서 3도를 반음 올린 장3화음입니다. 바로크 시대의 단조 곡은 이렇게 밝게 끝나곤 했습니다.",
        )
        ChordMove.SUBMEDIANT_OF_MINOR -> ChordText(
            name = "문득 따뜻해지는",
            term = "6도의 장3화음",
            reason = "장3도 아래의 장3화음입니다. 앞 화음의 근음과 3도를 그대로 가져와 어둡던 소리가 따뜻해집니다.",
        )
        ChordMove.SUBMEDIANT_SEVENTH_OF_MINOR -> ChordText(
            name = "옛일이 떠오르는",
            term = "아래로 3도 하나 더 쌓기",
            reason = "앞 화음 아래에 3도를 하나 더 쌓은 장7화음입니다. 듣던 3화음이 그대로 들어 있어 지난 일을 돌아보는 듯합니다.",
        )
        ChordMove.SUBDOMINANT_OF_MINOR -> ChordText(
            name = "더 깊이 가라앉는",
            term = "버금딸림화음",
            reason = "5도 아래의 단3화음입니다. 앞 화음의 근음이 5도로 남고 어두운 빛깔이 이어집니다.",
        )
        ChordMove.MINOR_DOMINANT -> ChordText(
            name = "차갑게 식는",
            term = "자연단음계의 5도 화음",
            reason = "5도 위의 단3화음입니다. 되돌아가게 하는 이끎음이 없어 덤덤하게 멀어집니다.",
        )
        ChordMove.SUBTONIC -> ChordText(
            name = "앞으로 나아가는",
            term = "자연단음계의 7도 화음",
            reason = "온음 아래의 장3화음입니다. 반음으로 끌어당기는 음이 없어 걸어 나가듯 힘이 붙습니다.",
        )
        ChordMove.SUPERTONIC_OF_MINOR -> ChordText(
            name = "골목을 돌아서는",
            term = "단조의 2도 화음",
            reason = "온음 위의 반감7화음입니다. 단조의 재즈가 딸림화음으로 넘어가기 전에 놓는 자리입니다.",
        )
        ChordMove.DORIAN_SUBDOMINANT -> ChordText(
            name = "다른 세계로 들어서는",
            term = "도리아 선법의 4도 화음",
            reason = "5도 아래의 장3화음입니다. 단조라면 어두웠을 자리가 밝아집니다. 영화 음악을 살핀 연구가 경이로운 장면에서 찾은 진행입니다.",
        )
        ChordMove.DORIAN_NINTH -> ChordText(
            name = "어깨를 흔드는",
            term = "도리아의 4도, 또는 2-5",
            reason = "5도 아래의 속9화음입니다. 소울은 이 두 화음을 풀지 않고 오가며 곡을 끌고 갑니다. 재즈는 한 번 더 5도 아래의 장화음으로 내려가 2-5-1로 풉니다.",
        )
        ChordMove.NEAPOLITAN -> ChordText(
            name = "무겁게 내려앉는",
            term = "나폴리 화음",
            reason = "반음 위의 장3화음입니다. 밝은 화음인데 단조의 으뜸음을 바로 위에서 눌러 더 무겁게 들립니다.",
        )
        ChordMove.TARNHELM -> ChordText(
            name = "마법처럼 불길한",
            term = "타른헬름 진행",
            reason = "장3도 아래의 단3화음입니다. 바그너의 '라인의 황금'에서 모습을 바꾸는 투구 타른헬름이 이 진행으로 나옵니다.",
        )
        ChordMove.HEXATONIC_POLE_OF_MINOR -> ChordText(
            name = "현실이 뒤집히는",
            term = "헥사토닉 폴",
            reason = "장3도 위의 장3화음입니다. 3화음끼리 견주면 세 음이 모두 반음씩 움직여 남는 음이 없습니다. 어디가 중심인지 알 수 없게 됩니다.",
        )
        ChordMove.MEDIANT_TO_SUPERTONIC -> ChordText(
            name = "차분히 걸어 내려오는",
            term = "3도에서 2도로",
            reason = "앞 화음을 통째로 온음 내린 단화음입니다. 장조의 3도 화음에서 2도 화음으로 가는 걸음이라, 딸림화음으로 넘어가기 좋은 자리에 닿습니다.",
        )
        ChordMove.SUPERTONIC_TO_MINOR_SUBDOMINANT -> ChordText(
            name = "그늘이 짙어지는",
            term = "2도에서 단버금딸림으로",
            reason = "단3도 위의 단화음입니다. 앞 화음의 3도가 새 화음의 근음이 됩니다. 장조의 2도 화음 뒤에 놓으면 단조에서 빌려 온 버금딸림화음이라 그늘이 짙어집니다.",
        )
        ChordMove.MINOR_PLAGAL_CADENCE -> ChordText(
            name = "한숨처럼 내려앉는",
            term = "단버금딸림에서 으뜸으로",
            reason = "5도 위의 장3화음입니다. 앞 화음의 3도가 반음 내려와 새 화음의 5도에 닿는데, 이 걸음을 '한숨'이라 부른 연구가 있습니다. 단조의 으뜸화음에서 가면 딸림화음이 됩니다.",
        )
        ChordMove.MINOR_SUBDOMINANT_TO_DOMINANT -> ChordText(
            name = "마음을 다잡는",
            term = "단조의 4도에서 5도로",
            reason = "온음 위의 장3화음입니다. 단조의 버금딸림화음에서 딸림화음으로 가는 걸음이라, 으뜸화음으로 돌아갈 준비가 됩니다.",
        )
        ChordMove.HALF_DIMINISHED_BELOW -> ChordText(
            name = "발밑이 깊어지는",
            term = "단3도 아래의 반감7화음",
            reason = "듣던 단3화음은 그대로 두고 그 아래에 근음을 하나 더 놓았습니다. 단조의 4도 화음에서 2도 화음으로 갈 때도 이렇게 움직입니다.",
        )
        ChordMove.PASSING_DIMINISHED_DOWN -> ChordText(
            name = "숨죽이고 내려서는",
            term = "경과 감7화음",
            reason = "반음 아래의 감7화음입니다. 장조의 3도 화음과 2도 화음 사이에 끼워 베이스를 반음씩 잇습니다. 재즈와 보사노바에 자주 나옵니다.",
        )
        ChordMove.DECEPTIVE_CADENCE -> ChordText(
            name = "기대를 살짝 비켜 가는",
            term = "거짓마침",
            reason = "풀릴 것 같던 장3화음 대신, 그 화음과 음 둘을 나눠 가진 단3화음에 닿습니다.",
        )
        ChordMove.MINOR_DECEPTIVE_CADENCE -> ChordText(
            name = "엉뚱한 곳에 닿는",
            term = "단조의 거짓마침",
            reason = "단3화음으로 풀릴 것 같은데 근음이 반음만 올라간 장3화음에 닿습니다.",
        )
        ChordMove.DOMINANT_CYCLE -> ChordText(
            name = "멈추지 않고 굴러가는",
            term = "5도씩 도는 속7화음",
            reason = "풀리는 대신 5도 아래의 다른 속7화음으로 넘어갑니다. 트라이톤의 두 음이 나란히 반음씩 내려가 긴장이 이어집니다.",
        )
        ChordMove.BLUES_FIVE_TO_FOUR -> ChordText(
            name = "털썩 내려앉는",
            term = "블루스의 5도에서 4도로",
            reason = "온음 아래의 속7화음입니다. 클래식 화성은 피하던 걸음인데, 블루스는 아홉째와 열째 마디에서 이렇게 움직입니다.",
        )
        ChordMove.TWO_FIVE -> ChordText(
            name = "집이 가까워지는",
            term = "2-5 진행, 투파이브",
            reason = "5도 아래의 속7화음입니다. 앞 화음의 근음과 3도가 새 화음의 5도와 7도로 남아 매끄럽습니다. 한 번 더 5도 아래의 장화음으로 내려가면 재즈에서 가장 흔한 2-5-1이 됩니다.",
        )
        ChordMove.MINOR_TWO_FIVE -> ChordText(
            name = "한 겹 더 조여 오는",
            term = "단조의 2-5 진행",
            reason = "4도 위의 속7화음입니다. 트라이톤이 든 화음 뒤에 또 트라이톤이 와서 한 번 더 조입니다.",
        )
        ChordMove.HALF_DIMINISHED_DESCENT -> ChordText(
            name = "층계를 내려오는",
            term = "반음 아래의 단7화음",
            reason = "음 하나만 그대로 두고 나머지 셋이 반음씩 내려옵니다. 콜 포터의 'Night and Day'에 이 걸음부터 2-5-1까지 반음씩 내려오는 대목이 있습니다.",
        )
        ChordMove.DOMINANT_TO_MEDIANT -> ChordText(
            name = "애틋하게 돌아서는",
            term = "딸림7화음에서 3도로",
            reason = "풀릴 것 같던 화음이 7도만 반음 내려 단7화음으로 돌아섭니다. 일본 대중음악이 '왕도 진행'이라 부르며 즐겨 쓰는 흐름의 한가운데입니다.",
        )
        ChordMove.DOMINANT_TO_SUBDOMINANT -> ChordText(
            name = "툭 내려놓는",
            term = "5도에서 4도로",
            reason = "온음 아래의 장3화음입니다. 클래식 화성은 피하던 걸음인데, 블루스와 록은 5도, 4도, 1도 순서로 내려와 곡을 맺습니다.",
        )
        ChordMove.DOMINANT_TO_SUPERTONIC -> ChordText(
            name = "힘을 빼고 다시 시작하는",
            term = "새 2-5의 2도",
            reason = "근음은 그대로 두고 3도만 반음 내린 단7화음입니다. 조이던 트라이톤이 풀리고, 그 자리가 새 2-5의 2도가 됩니다. 재즈는 이렇게 2-5를 잇달아 잇습니다.",
        )
        ChordMove.BACK_TO_SUPERTONIC -> ChordText(
            name = "한 바퀴 더 도는",
            term = "2-5의 2도로 되돌아가기",
            reason = "5도 위의 단7화음입니다. 앞의 속7화음과 2-5로 짝을 이루는 화음이라, 풀지 않고 되돌아가 2-5를 한 번 더 시작합니다.",
        )
        ChordMove.BIRD_CHANGES -> ChordText(
            name = "모퉁이를 홱 도는",
            term = "버드 체인지",
            reason = "반 옥타브 떨어진 단7화음입니다. 2-5를 반음씩 낮춰 가며 이을 때 앞의 2-5와 다음 2-5 사이의 이음매입니다. 찰리 파커의 블루스로 알려져 그의 별명 '버드'가 붙었습니다.",
        )
        ChordMove.PASSING_DIMINISHED_UP -> ChordText(
            name = "조심스레 다리를 놓는",
            term = "경과 감7화음",
            reason = "반음 위의 감7화음입니다. 근음이 이끎음이 되어 한 번 더 반음 올라가고 싶어 하므로, 온음 떨어진 두 화음 사이에 다리를 놓습니다.",
        )
        ChordMove.HOME_DOMINANT -> ChordText(
            name = "돌아갈 채비를 하는",
            term = "처음 화음의 딸림7화음",
            reason = "처음 화음의 5도 위에 있는 속7화음입니다. 여기서 처음 화음으로 가면 바른마침이 됩니다.",
        )
        ChordMove.AUGMENTED_TO_MINOR -> ChordText(
            name = "그림자에 닿는",
            term = "한 음만 반음 올리기",
            reason = "증3화음의 5도를 반음 올리면 단3화음이 됩니다. 나머지 두 음은 그대로입니다.",
        )
        ChordMove.SUBDOMINANT_TO_DOMINANT -> ChordText(
            name = "성큼 올라서는",
            term = "온음 위의 딸림7화음",
            reason = "버금딸림화음에서 딸림7화음으로 가는 걸음입니다. 으뜸화음에서 가면 딸림화음으로 이어지는 딸림7화음이 됩니다.",
        )
        ChordMove.DOMINANT_OF_SUBDOMINANT -> ChordText(
            name = "발걸음을 떼는",
            term = "4도 화음의 딸림7화음",
            reason = "근음은 그대로 두고 속7화음으로 바꿉니다. 트라이톤이 생겨, 머물던 화음이 5도 아래로 떠나고 싶어집니다.",
        )
        ChordMove.DOMINANT_OF_SUPERTONIC -> ChordText(
            name = "톡톡 튀며 재촉하는",
            term = "2도 화음의 딸림7화음",
            reason = "단3도 아래의 속7화음입니다. 여기서부터 5도씩 내려가면 처음으로 돌아옵니다. 래그타임에서 재즈까지 곡의 끝과 처음을 잇는 데 즐겨 썼습니다.",
        )
        ChordMove.DOMINANT_OF_SUBMEDIANT -> ChordText(
            name = "애타게 부르는",
            term = "6도 화음의 딸림7화음",
            reason = "장3도 위의 속7화음입니다. 나란한 단조의 딸림7화음이라, 밝던 흐름이 단화음 쪽으로 세게 끌려갑니다.",
        )
        ChordMove.FLAT_SUBMEDIANT_TO_DOMINANT -> ChordText(
            name = "어둠 쪽으로 꺾이는",
            term = "반음 아래의 딸림7화음",
            reason = "단조의 6도 화음에서 딸림7화음으로 가는 걸음입니다. 장조의 4도 화음 뒤에 놓으면 나란한 단조로 방향이 꺾입니다. 그로버 워싱턴 주니어의 'Just the Two of Us'가 이렇게 시작합니다.",
        )
        ChordMove.COLTRANE_CHANGES -> ChordText(
            name = "순식간에 자리를 옮기는",
            term = "콜트레인 체인지",
            reason = "단3도 위의 속7화음입니다. 여기서 5도 아래의 장화음으로 풀면 조의 중심이 장3도 내려갑니다. 존 콜트레인의 'Giant Steps'는 이 걸음을 되풀이해 세 조를 오갑니다.",
        )
        ChordMove.MINOR_BLUES_SUBMEDIANT -> ChordText(
            name = "무겁게 조여드는",
            term = "마이너 블루스의 6도 화음",
            reason = "장3도 아래의 속7화음입니다. 마이너 블루스는 이 화음에서 반음 내려가 딸림7화음에 닿습니다. 존 콜트레인의 'Mr. P.C.'가 이렇게 움직입니다.",
        )
        ChordMove.TRITONE_TWO_FIVE -> ChordText(
            name = "미끄러지듯 다가가는",
            term = "트라이톤 대리",
            reason = "2-5의 딸림7화음 자리에 반 옥타브 떨어진 속7화음을 대신 놓았습니다. 트라이톤이 같아 하는 일도 같은데, 베이스가 반음씩 내려가 다음 화음에 닿습니다.",
        )
        ChordMove.LINE_CLICHE -> ChordText(
            name = "한 음만 스르르 내려오는",
            term = "라인 클리셰",
            reason = "화음은 제자리에 두고 속에 든 한 음만 한 걸음 내립니다. 화음 하나가 길게 이어질 때 그 안에서 가락이 움직이는 것처럼 들립니다.",
        )
        ChordMove.TONIC_SUSPENSION -> ChordText(
            name = "살짝 들어 올리는",
            term = "계류음",
            reason = "근음과 5도는 그대로 두고 3도만 4도로 한 걸음 올립니다. 붙잡아 둔 4도가 3도로 내려오면 풀립니다.",
        )
        ChordMove.SUSPENDED_DOMINANT -> ChordText(
            name = "대답을 미뤄 두는",
            term = "계류된 딸림화음",
            reason = "앞 화음의 근음이 4도로 남아 딸림화음의 3도 자리를 차지합니다. 그 4도가 반음 내려오면 딸림화음이 됩니다.",
        )
        ChordMove.SUBDOMINANT_TO_SUSPENDED_DOMINANT -> ChordText(
            name = "둥실 떠서 다가서는",
            term = "계류된 딸림7화음",
            reason = "온음 위에서 3도 대신 4도를 붙잡아 둔 화음입니다. 앞 화음의 근음과 5도를 품은 채, 트라이톤 없이 부드럽게 으뜸화음을 기다립니다.",
        )
        ChordMove.SUSPENDED_TWO_FIVE -> ChordText(
            name = "느긋하게 기다리는",
            term = "계류된 2-5",
            reason = "5도 아래에서 3도 대신 4도를 붙잡아 둔 화음입니다. 앞 화음의 근음과 3도가 그대로 남아 있어, 2-5인데도 재촉하지 않습니다.",
        )
        ChordMove.NEAREST_MAJOR -> ChordText(
            name = "가까운 빛으로 풀리는",
            term = "성부 진행",
            reason = "정해진 갈 곳이 없는 화음이라, 음들이 가장 적게 움직여 닿는 장3화음을 골랐습니다.",
        )
        ChordMove.NEAREST_MINOR -> ChordText(
            name = "가까운 그늘로 풀리는",
            term = "성부 진행",
            reason = "정해진 갈 곳이 없는 화음이라, 음들이 가장 적게 움직여 닿는 단3화음을 골랐습니다.",
        )
        ChordMove.PLANING_UP -> ChordText(
            name = "통째로 미끄러지는",
            term = "평행 이동",
            reason = "모양을 그대로 둔 채 온음 올립니다. 드뷔시는 이렇게 화음을 풀지 않고 색처럼 옮겼습니다.",
        )
        ChordMove.PLANING_DOWN -> ChordText(
            name = "통째로 반음 내려앉는",
            term = "평행 이동",
            reason = "모양을 그대로 둔 채 반음 내립니다. 모든 음이 나란히 내려앉아 발밑이 꺼지는 듯합니다.",
        )
        ChordMove.PLANING_UP_SEMITONE -> ChordText(
            name = "한 단 달아오르는",
            term = "평행 이동",
            reason = "모양을 그대로 둔 채 반음 올립니다. 팝은 끝 무렵에 곡을 통째로 이렇게 올려 분위기를 끌어올리곤 합니다. 마일스 데이비스의 'So What'도 가운데에서 반음 올라갑니다.",
        )
        ChordMove.TWELVE_TONE -> ChordText(
            name = "아직 안 쓴 음으로 건너가는",
            term = "12음 기법의 생각",
            reason = "지금까지 나온 음을 하나도 되풀이하지 않는 3화음입니다. 열두 음을 모두 쓰기 전에는 되돌아가지 않는 12음 기법을 본떴습니다.",
        )
    }
