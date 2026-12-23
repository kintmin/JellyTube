package com.kintmin.presentation.ui.chord_studio.text

import com.kintmin.domain.chord_studio.model.ChordEra.BAROQUE
import com.kintmin.domain.chord_studio.model.ChordEra.CLASSICAL
import com.kintmin.domain.chord_studio.model.ChordEra.IMPRESSIONIST
import com.kintmin.domain.chord_studio.model.ChordEra.MODERN
import com.kintmin.domain.chord_studio.model.ChordEra.ROMANTIC
import com.kintmin.domain.chord_studio.model.ChordGenre.BALLAD
import com.kintmin.domain.chord_studio.model.ChordGenre.BLUES
import com.kintmin.domain.chord_studio.model.ChordGenre.JAZZ
import com.kintmin.domain.chord_studio.model.ChordGenre.POP
import com.kintmin.domain.chord_studio.model.ChordGenre.ROCK
import com.kintmin.domain.chord_studio.model.ChordGenre.SCREEN
import com.kintmin.domain.chord_studio.model.ChordGenre.SOUL
import com.kintmin.domain.chord_studio.model.ChordStyle
import com.kintmin.musictheory.ChordKind

/** 화음을 그 시대나 장르에 넣은 이유. */
internal val ChordKind.styleReasons: Map<ChordStyle, String>
    get() = when (this) {
        ChordKind.MAJOR -> mapOf(
            BAROQUE to "세 음을 묶어 한 화음으로 부르기 시작한 때입니다(1612년).",
            CLASSICAL to "장조 곡의 전성기였습니다.",
            POP to "빌보드 곡에 나오는 화음의 절반이 넘습니다.",
            BALLAD to "사랑 노래로 분류된 곡에 특히 많습니다.",
            ROCK to "클래식 록으로 분류된 곡에 특히 많습니다.",
        )
        ChordKind.MINOR -> mapOf(
            BAROQUE to "장3화음과 함께 한 화음으로 불리기 시작한 때입니다(1612년).",
            ROMANTIC to "단조 곡이 크게 늘어난 때입니다.",
            BLUES to "마이너 블루스의 으뜸화음입니다.",
            POP to "빌보드 곡에서 장3화음 다음으로 많습니다.",
            ROCK to "장3화음과 가리지 않고 섞어 씁니다.",
        )
        ChordKind.DIMINISHED -> mapOf(
            BAROQUE to "바흐의 코랄이 으뜸화음의 자리바꿈 사이를 이을 때 씁니다.",
        )
        ChordKind.AUGMENTED -> mapOf(
            ROMANTIC to "리스트의 파우스트 교향곡(1857)이 이 화음을 펼치며 시작합니다.",
            IMPRESSIONIST to "드뷔시가 쓴 온음음계에서 3화음을 뽑으면 모두 이 화음입니다.",
        )
        ChordKind.ADD_9 -> mapOf(
            POP to "폴리스의 Every Breath You Take(1983)가 이 화음을 펼쳐 칩니다.",
            BALLAD to "후렴을 띄울 때 더하는 음으로 꼽힙니다.",
            ROCK to "3화음을 더 진하게 대신합니다.",
        )
        ChordKind.MINOR_ADD_9 -> mapOf(
            POP to "Every Breath You Take(1983)의 둘째 화음입니다.",
            BALLAD to "단3화음에 애틋함을 더합니다.",
            SCREEN to "쓸쓸한 피아노 장면에 자주 나옵니다.",
        )
        ChordKind.ADD_11 -> mapOf(
            POP to "3화음에 4도를 얹어 색을 더합니다.",
            ROCK to "기타 개방현이 얹히며 찰랑거립니다.",
        )
        ChordKind.MAJOR_6 -> mapOf(
            IMPRESSIONIST to "드뷔시(1913)와 라벨(1920)의 곡에 나옵니다.",
            JAZZ to "1930년 무렵부터 재즈의 으뜸화음으로 자리 잡았습니다.",
            POP to "비틀스의 She Loves You(1963)가 이 화음으로 끝납니다.",
        )
        ChordKind.MINOR_6 -> mapOf(
            JAZZ to "단조 곡의 으뜸화음으로 씁니다.",
        )
        ChordKind.SIX_NINE -> mapOf(
            JAZZ to "으뜸화음 대신 곡을 끝맺는 데 씁니다.",
        )
        ChordKind.MAJOR_7 -> mapOf(
            IMPRESSIONIST to "사티의 짐노페디 1번(1888)이 이 화음으로 시작합니다.",
            JAZZ to "1920년대부터 재즈에 흔한 화음입니다.",
            POP to "소프트 록과 이지 리스닝에 흔합니다.",
            BALLAD to "3화음보다 애틋하게 들려 즐겨 씁니다.",
            SOUL to "1970년대 소울, 펑크, 디스코에 흔합니다.",
        )
        ChordKind.MINOR_7 -> mapOf(
            JAZZ to "재즈의 기본 단위인 7화음입니다.",
            POP to "장3화음, 단3화음 다음으로 많은 기본 7화음입니다.",
            BALLAD to "단3화음을 부드럽게 대신합니다.",
            SOUL to "펑크와 디스코 곡에 유난히 많습니다.",
        )
        ChordKind.DOMINANT_7 -> mapOf(
            BAROQUE to "몬테베르디가 준비 없이 바로 쓰기 시작했다고 알려진 화음입니다.",
            CLASSICAL to "이 시대 음악이 끊임없이 쓴 화음입니다.",
            JAZZ to "재즈로 분류된 곡에 특히 많습니다.",
            BLUES to "블루스 곡을 처음부터 끝까지 채우는 화음입니다.",
            ROCK to "초기 로큰롤이 블루스에서 이어받았습니다.",
        )
        ChordKind.MINOR_MAJOR_7 -> mapOf(
            ROMANTIC to "앞 시대보다 이 시대 후반에 더 자주 쓰였습니다.",
            JAZZ to "단조의 으뜸화음으로 씁니다.",
            SCREEN to "히치콕의 싸이코(1960)를 여는 화음입니다.",
        )
        ChordKind.HALF_DIMINISHED_7 -> mapOf(
            ROMANTIC to "감정이 북받치는 대목에 즐겨 썼습니다.",
            JAZZ to "단조로 들어가는 길목에서 씁니다.",
        )
        ChordKind.DIMINISHED_7 -> mapOf(
            BAROQUE to "바흐의 마태 수난곡에서 군중이 외치는 화음입니다.",
            CLASSICAL to "모차르트의 돈 조반니(1787)에서 석상이 나타날 때 울립니다.",
            ROMANTIC to "베버의 마탄의 사수(1821)에서 악마의 골짜기를 그립니다.",
            JAZZ to "떨어진 두 화음을 반음으로 잇습니다.",
            BLUES to "열두 마디 가운데 여섯째 마디에서 으뜸화음으로 돌아갈 때 씁니다.",
            SCREEN to "놀람과 공포를 알리는 단골 화음이 되었습니다.",
        )
        ChordKind.MAJOR_9 -> mapOf(
            IMPRESSIONIST to "7화음 위로 3도를 더 쌓고 풀지 않은 채 두었습니다.",
            JAZZ to "장7화음을 더 넓게 대신합니다.",
            SOUL to "R&B와 네오 소울에 흔합니다.",
        )
        ChordKind.MINOR_9 -> mapOf(
            JAZZ to "단7화음을 더 깊게 대신합니다.",
            SOUL to "R&B와 네오 소울의 기본 어휘입니다.",
        )
        ChordKind.DOMINANT_9 -> mapOf(
            ROMANTIC to "1830년대 중반부터 흔해졌고, 프랑크의 바이올린 소나타(1886)를 엽니다.",
            IMPRESSIONIST to "라벨의 파반느(1899)에서 통째로 미끄러집니다.",
            JAZZ to "속7화음을 더 풍성하게 대신합니다.",
            BLUES to "속7화음 자리에 바꿔 넣습니다.",
            SOUL to "제임스 브라운의 I Got You(1965)에 울리는 펑크의 소리입니다.",
        )
        ChordKind.MINOR_MAJOR_9 -> mapOf(
            JAZZ to "단조의 으뜸화음을 어둡게 물들입니다.",
            SCREEN to "007 주제곡(1962)의 마지막 화음입니다.",
        )
        ChordKind.DOMINANT_7_FLAT_9 -> mapOf(
            JAZZ to "비밥에서 다음 화음을 강하게 끌어당깁니다.",
            SOUL to "가스펠에서 다음 화음으로 넘어갈 때 씁니다.",
        )
        ChordKind.DOMINANT_7_SHARP_9 -> mapOf(
            JAZZ to "비밥이 블루스의 음을 담아 쓴 화음입니다.",
            BLUES to "장3도와 단3도가 함께 울리는 블루스의 소리입니다.",
            ROCK to "지미 헨드릭스의 Purple Haze(1967)로 유명합니다.",
            SOUL to "R&B와 펑크에 두루 쓰입니다.",
        )
        ChordKind.MINOR_11 -> mapOf(
            JAZZ to "마일스 데이비스의 Kind of Blue(1959)가 즐겨 쓴 소리입니다.",
            SOUL to "네오 소울과 가스펠에 자주 나옵니다.",
        )
        ChordKind.MAJOR_7_SHARP_11 -> mapOf(
            JAZZ to "리디아 선법으로 연주할 때의 으뜸화음입니다.",
            SCREEN to "E.T.처럼 경이로운 장면에 쓰는 리디아 선법의 소리입니다.",
        )
        ChordKind.DOMINANT_9_SHARP_11 -> mapOf(
            JAZZ to "속9화음에 리디아의 높은 4도를 얹습니다.",
        )
        ChordKind.DOMINANT_13 -> mapOf(
            IMPRESSIONIST to "13도까지 쌓은 화음을 풀지 않은 채 두었습니다.",
            JAZZ to "3도를 끝까지 쌓은 딸림화음입니다.",
            BLUES to "속7화음 자리에 바꿔 넣습니다.",
            SOUL to "펑크 기타가 짧게 끊어 치는 화음입니다.",
        )
        ChordKind.DOMINANT_7_FLAT_13 -> mapOf(
            JAZZ to "단조로 떨어지기 직전에 긴장을 더합니다.",
        )
        ChordKind.SUS_4 -> mapOf(
            POP to "앞 화음에서 이어받지 않고 바로 쓰는 것은 대중음악의 방식입니다.",
            BALLAD to "3도로 풀리는 순간을 늦춥니다.",
            ROCK to "3도를 비워 시원하게 울립니다.",
        )
        ChordKind.SUS_2 -> mapOf(
            POP to "3도를 비워 맑게 울리는 반주에 씁니다.",
            BALLAD to "피아노 전주에서 3도를 비워 여백을 냅니다.",
            ROCK to "기타 개방현으로 맑게 울립니다.",
        )
        ChordKind.DOMINANT_7_SUS_4 -> mapOf(
            JAZZ to "모달 재즈가 풀지 않고 이어 쓰는 화음입니다.",
            POP to "딸림화음을 부드럽게 대신합니다.",
            SOUL to "딸림화음 자리에 흔히 씁니다.",
        )
        ChordKind.DOMINANT_9_SUS_4 -> mapOf(
            JAZZ to "허비 행콕의 Maiden Voyage(1965)가 이 화음으로 흐릅니다.",
            POP to "팝 딸림화음이라고도 부릅니다. 캐롤 킹의 I Feel the Earth Move(1971)에 나옵니다.",
            BALLAD to "후렴으로 넘어가기 직전에 띄웁니다.",
            SOUL to "소울 딸림화음이라는 이름이 붙을 만큼 흔합니다.",
        )
        ChordKind.QUARTAL -> mapOf(
            IMPRESSIONIST to "사티가 별의 아들(1891)에서 4도를 쌓기 시작했습니다.",
            MODERN to "쇤베르크의 실내 교향곡 1번(1906)을 여는 소리입니다.",
            JAZZ to "매코이 타이너로 대표되는 피아노 소리입니다.",
            SCREEN to "스타워즈(1977)와 슈퍼맨(1978) 주제곡에 쓰였습니다.",
        )
        ChordKind.SO_WHAT -> mapOf(
            JAZZ to "마일스 데이비스의 So What(1959)에서 빌 에번스가 친 화음입니다.",
        )
        ChordKind.QUINTAL -> mapOf(
            IMPRESSIONIST to "드뷔시의 가라앉은 사원(1910)이 5도를 겹쳐 울립니다.",
        )
        ChordKind.POWER -> mapOf(
            BALLAD to "1980년대 파워 발라드의 후렴을 떠받칩니다.",
            ROCK to "하드 록, 펑크 록, 메탈의 기본 소리입니다.",
        )
        ChordKind.TRITONE_POWER -> mapOf(
            ROCK to "블랙 사바스의 Black Sabbath(1970)를 떠받치는 트라이톤입니다.",
        )
        ChordKind.WHOLE_TONE_CLUSTER -> mapOf(
            IMPRESSIONIST to "드뷔시는 이웃한 음을 색처럼 겹쳐 썼습니다.",
        )
        ChordKind.PENTATONIC_CLUSTER -> mapOf(
            IMPRESSIONIST to "드뷔시의 탑(1903)이 쓰는 다섯 음입니다.",
        )
        ChordKind.DIATONIC_CLUSTER -> mapOf(
            MODERN to "휘태커의 합창곡에 자주 나옵니다.",
        )
        ChordKind.SPREAD_CLUSTER -> mapOf(
            MODERN to "베베른은 반음을 한 옥타브 넘게 벌려 썼습니다.",
        )
        ChordKind.SEMITONE_CLUSTER -> mapOf(
            MODERN to "카우얼이 팔뚝으로 건반을 눌러 냈습니다(1917년).",
            SCREEN to "공포와 SF 영화의 단골 소리입니다.",
        )
        ChordKind.EIGHT_NOTE_CLUSTER -> mapOf(
            MODERN to "리게티의 아트모스페르(1961)는 훨씬 큰 반음 덩어리로 시작합니다.",
            SCREEN to "2001 스페이스 오디세이(1968)처럼 공포와 SF 영화가 즐겨 씁니다.",
        )
        ChordKind.CHAOS -> mapOf(
            BAROQUE to "르벨이 원소가 나뉘기 전의 혼돈을 그린 첫 화음입니다(1737년 무렵).",
        )
        ChordKind.POLYCHORD -> mapOf(
            MODERN to "스트라빈스키처럼 서로 다른 두 화음을 겹칩니다.",
            JAZZ to "비밥 이후의 연주자가 흔히 쓰는 방식입니다.",
            SCREEN to "허먼의 현기증(1958)처럼 누아르 영화가 불안을 그리는 방식입니다.",
        )
        ChordKind.PETRUSHKA -> mapOf(
            IMPRESSIONIST to "라벨의 물의 유희(1901)에 먼저 나옵니다.",
            MODERN to "스트라빈스키의 페트루시카(1911)에서 이름을 얻었습니다.",
        )
        ChordKind.ELEKTRA -> mapOf(
            MODERN to "슈트라우스의 오페라 엘렉트라(1909)에서 이름을 얻었습니다.",
        )
        ChordKind.AUGURS -> mapOf(
            MODERN to "스트라빈스키의 봄의 제전(1913)이 되풀이해 두드리는 화음입니다.",
        )
        ChordKind.BRIDGE -> mapOf(
            MODERN to "프랭크 브리지가 피아노 소나타(1924)에서 쓴 화음입니다.",
        )
        ChordKind.WHOLE_TONE -> mapOf(
            CLASSICAL to "딸림화음으로 넘어가기 직전에 쓴 증6화음입니다.",
            ROMANTIC to "바그너와 브루크너가 쓴 증6화음입니다.",
            IMPRESSIONIST to "드뷔시가 즐겨 쓴 온음음계에서 뽑은 네 음입니다.",
            JAZZ to "속7화음의 5도를 반음 내린 소리입니다.",
            SCREEN to "누아르 영화가 즐겨 쓴 온음음계의 화음입니다.",
        )
        ChordKind.WHOLE_TONE_ALL -> mapOf(
            IMPRESSIONIST to "드뷔시의 돛(1909)은 거의 이 여섯 음만으로 흐릅니다.",
        )
        ChordKind.TRISTAN -> mapOf(
            ROMANTIC to "바그너의 트리스탄과 이졸데(1865)를 여는 화음입니다.",
        )
        ChordKind.MYSTIC -> mapOf(
            MODERN to "스크랴빈이 프로메테우스(1910)에서 쓴 화음입니다.",
            JAZZ to "재즈에서는 13화음에 ♯11을 더한 소리로 흔히 씁니다.",
        )
        ChordKind.FARBEN -> mapOf(
            MODERN to "쇤베르크가 음은 거의 두고 악기를 바꿔 가며 울렸습니다(1909년).",
        )
        ChordKind.VIENNESE_TRICHORD -> mapOf(
            MODERN to "쇤베르크와 베베른의 무조 음악이 즐겨 쓴 세 음입니다.",
            JAZZ to "딸림화음의 7, 3, 13음만 남긴 소리입니다.",
        )
        ChordKind.DREAM -> mapOf(
            MODERN to "라 몬티 영이 아주 길게 끌어 울린 화음입니다(1958년).",
        )
        ChordKind.OVERTONE -> mapOf(
            MODERN to "그리제의 파르시엘(1975)처럼 낮은 음 하나의 배음을 쌓습니다.",
        )
    }
