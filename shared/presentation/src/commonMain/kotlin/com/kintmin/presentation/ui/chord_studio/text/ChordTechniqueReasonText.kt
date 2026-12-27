package com.kintmin.presentation.ui.chord_studio.text

import com.kintmin.domain.chord_studio.model.ChordBassLine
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
import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordStyle
import com.kintmin.domain.chord_studio.model.ChordSubstitution
import com.kintmin.domain.chord_studio.model.ChordTechnique
import com.kintmin.domain.chord_studio.model.ChordVoicing
import com.kintmin.domain.chord_studio.model.ScaleChange
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.Scale

/** 변주하는 방법을 그 시대나 장르에 넣은 이유. */
internal val ChordTechnique.styleReasons: Map<ChordStyle, String>
    get() = when (this) {
        is ChordVoicing -> styleReasons
        is ChordBassLine -> styleReasons
        is ChordPattern -> styleReasons
        is ScaleChange -> scale.styleReasons
        is ChordSubstitution -> styleReasons
    }

private val ChordVoicing.styleReasons: Map<ChordStyle, String>
    get() = when (this) {
        ChordVoicing.CLOSE -> emptyMap()
        ChordVoicing.OPEN -> mapOf(
            JAZZ to "재즈 피아노와 기타가 모아 친 화음에서 음 하나를 한 옥타브 내려(드롭 2) 벌립니다.",
        )
        ChordVoicing.SHELL -> mapOf(
            JAZZ to "1940년대 비밥 피아니스트의 왼손이 근음에 3도나 7도만 더해 짚었습니다.",
        )
        ChordVoicing.WIDE -> mapOf(
            ROMANTIC to "쇼팽의 연습곡 작품 10의 11번이 양손을 크게 벌려야 닿는 화음으로 이어집니다.",
            JAZZ to "스트라이드 피아노의 왼손이 1도, 5도, 10도를 짚습니다.",
            BALLAD to "느린 노래의 피아노 왼손이 이렇게 넓게 벌립니다.",
        )
        ChordVoicing.THICK -> mapOf(
            CLASSICAL to "베토벤의 영웅 교향곡(1804)이 온 악기로 겹친 장3화음 두 번으로 시작합니다.",
            ROMANTIC to "차이콥스키의 피아노 협주곡 1번(1875)에서 피아노가 건반 전체에 겹쳐 칩니다.",
            SCREEN to "관현악이 같은 음을 겹쳐 큰 장면을 떠받칩니다.",
        )
        ChordVoicing.FOURTHS -> mapOf(
            JAZZ to "매코이 타이너가 1960년대에 4도와 5도로 벌린 왼손으로 자리 잡게 했습니다.",
        )
        ChordVoicing.CLUSTER -> mapOf(
            JAZZ to "빌 에번스가 1950년대 후반에 3도로 쌓는 대신 이웃한 음을 붙여 울렸습니다.",
        )
    }

private val ChordBassLine.styleReasons: Map<ChordStyle, String>
    get() = when (this) {
        ChordBassLine.ROOT_AND_FIFTH -> mapOf(
            JAZZ to "래그타임과 스트라이드 피아노의 왼손이 근음과 5도를 번갈아 짚습니다.",
            POP to "컨트리와 포크 기타의 엄지가 이렇게 번갈아 튕깁니다.",
        )
        ChordBassLine.TENTHS -> mapOf(
            ROMANTIC to "쇼팽의 녹턴에서 왼손이 낮은 음부터 10도 위까지 펼쳐 오릅니다.",
            BALLAD to "느린 노래의 피아노 왼손이 즐겨 펼치는 모양입니다.",
        )
        ChordBassLine.WALKING -> mapOf(
            JAZZ to "스윙 시대부터 베이스가 4분음표로 걸으며 화음을 이었습니다.",
            BLUES to "부기우기 피아노의 왼손이 쉬지 않고 걷습니다.",
        )
    }

private val ChordPattern.styleReasons: Map<ChordStyle, String>
    get() = when (this) {
        ChordPattern.UP_AND_DOWN -> mapOf(
            IMPRESSIONIST to "드뷔시의 아라베스크 1번(1891)이 셋잇단음으로 펼치며 시작합니다.",
            POP to "기타와 피아노 반주에서 가장 흔한 모양입니다.",
            BALLAD to "느린 노래의 피아노 반주가 즐겨 씁니다.",
        )
        ChordPattern.ALBERTI_BASS -> mapOf(
            CLASSICAL to "모차르트의 피아노 소나타 K. 545(1788)가 이 왼손으로 시작합니다.",
        )
        ChordPattern.PRELUDE -> mapOf(
            BAROQUE to "바흐의 평균율 1권 C장조 프렐류드(1722)가 거의 끝까지 한 모양으로 펼칩니다.",
        )
        ChordPattern.NOCTURNE -> mapOf(
            ROMANTIC to "필드가 시작하고 쇼팽이 이어받은 녹턴의 왼손입니다.",
            BALLAD to "느린 발라드의 피아노 왼손이 이렇게 움직입니다.",
        )
        ChordPattern.PULSE -> mapOf(
            POP to "건반이 같은 화음을 두드려 박을 이끕니다.",
            ROCK to "8분음표로 몰아치는 기타와 건반의 기본입니다.",
        )
        ChordPattern.PEDAL_POINT -> mapOf(
            BAROQUE to "바흐의 토카타 F장조(BWV 540)가 낮은 파를 붙잡은 채 시작합니다.",
            IMPRESSIONIST to "드뷔시의 돛(1909)은 낮은 시♭을 거의 끝까지 되풀이합니다.",
            ROCK to "기타가 낮은 줄을 울려 둔 채 화음을 바꿉니다.",
        )
        ChordPattern.CANON -> mapOf(
            BAROQUE to "파헬벨의 캐논에서 세 바이올린이 두 마디 간격으로 뒤따릅니다.",
        )
        ChordPattern.CONTRARY_MOTION -> mapOf(
            BAROQUE to "푹스의 대위법 교본(1725)이 두 성부를 움직일 때 권한 길입니다.",
        )
        ChordPattern.PASSING_TONES -> mapOf(
            BAROQUE to "푹스의 대위법 교본(1725)이 여린 박에 두라고 가르친 음입니다.",
        )
        ChordPattern.TRILL -> mapOf(
            BAROQUE to "바흐가 아들에게 적어 준 꾸밈음표(1720)의 맨 앞에 나옵니다.",
            CLASSICAL to "협주곡의 카덴차가 긴 떨기로 끝을 알립니다.",
        )
        ChordPattern.OMITTED_THIRD -> mapOf(
            ROCK to "3도를 뺀 파워 코드가 록 기타의 기본 소리입니다.",
        )
        ChordPattern.ADDITIVE_PROCESS -> mapOf(
            MODERN to "글래스의 Two Pages(1968)가 음을 더하고 빼며 나아갑니다.",
        )
        ChordPattern.SUBTRACTIVE_PROCESS -> mapOf(
            MODERN to "제프스키의 파뉘르주의 양(1960년대 말)은 다 쌓은 가락을 앞에서부터 하나씩 뺍니다.",
        )
        ChordPattern.RETROGRADE -> mapOf(
            MODERN to "쇤베르크의 12음 기법이 줄을 거꾸로도 읽습니다.",
        )
        ChordPattern.MELODIC_INVERSION -> mapOf(
            BAROQUE to "바흐의 푸가의 기법(1751)이 주제를 뒤집어 푸가를 짓습니다.",
            MODERN to "쇤베르크의 12음 기법이 줄을 뒤집어서도 읽습니다.",
        )
        ChordPattern.AUGMENTATION -> mapOf(
            BAROQUE to "바흐의 푸가의 기법(1751) 7번이 늘린 주제를 겹칩니다.",
        )
        ChordPattern.DIMINUTION -> mapOf(
            BAROQUE to "바흐의 푸가의 기법(1751) 6번이 줄인 주제를 겹칩니다.",
        )
        ChordPattern.FRAGMENTATION -> mapOf(
            CLASSICAL to "베토벤의 교향곡 5번(1808)이 첫 동기를 두 음, 한 음까지 쪼갭니다.",
        )
        ChordPattern.SEQUENCE -> mapOf(
            BAROQUE to "비발디의 협주곡이 같은 모양을 옮겨 가며 나아갑니다.",
            CLASSICAL to "소나타의 발전부가 긴장을 쌓을 때 흔히 씁니다.",
        )
        ChordPattern.CHACONNE -> mapOf(
            BAROQUE to "바흐의 바이올린 샤콘이 네 마디 틀을 250마디 넘게 되풀이하며 변주합니다.",
        )
        ChordPattern.CALL_AND_RESPONSE -> mapOf(
            BLUES to "블루스는 노래 한 줄이 끝날 때마다 기타나 하모니카가 받아 대답합니다.",
            JAZZ to "빅밴드의 금관과 목관이 서로 묻고 답합니다.",
            SOUL to "가스펠에서 선창하면 모두가 받던 것을 이어받았습니다.",
        )
        ChordPattern.OFF_BEAT -> mapOf(
            JAZZ to "래그타임의 왼손이 박에는 베이스를, 박과 박 사이에는 화음을 짚습니다.",
            SOUL to "리듬 기타가 박 사이를 짧게 끊어 칩니다.",
        )
        ChordPattern.ANTICIPATION -> mapOf(
            POP to "팝의 반주가 가장 흔히 쓰는 당김음입니다.",
            ROCK to "밴드가 다음 화음을 한꺼번에 당겨 밀고 나갑니다.",
            SOUL to "가스펠과 소울의 건반이 다음 마디를 미리 부릅니다.",
        )
        ChordPattern.SWING -> mapOf(
            JAZZ to "1935년 무렵 시작된 스윙 시대에 재즈의 걸음으로 자리 잡았습니다.",
            BLUES to "블루스의 셔플이 앞은 길게, 뒤는 짧게 칩니다.",
            SOUL to "모타운이 셔플 리듬을 즐겨 썼습니다.",
        )
        ChordPattern.CHARLESTON -> mapOf(
            JAZZ to "제임스 P. 존슨의 Charleston(1923)에서 온 리듬입니다. 재즈 반주는 지금도 이 이름으로 부릅니다.",
        )
        ChordPattern.TRESILLO -> mapOf(
            POP to "저스틴 비버의 Sorry(2015)가 이 리듬으로 흐릅니다.",
        )
        ChordPattern.COMPOUND_METER -> mapOf(
            BLUES to "느린 블루스가 한 박을 셋으로 굴립니다.",
            BALLAD to "옛 발라드의 피아노가 셋씩 굴러갑니다.",
            SOUL to "느린 소울 발라드가 즐겨 쓰는 걸음입니다.",
        )
        ChordPattern.HEMIOLA -> mapOf(
            BAROQUE to "춤곡 쿠랑트가 여섯 박을 둘씩, 셋씩 번갈아 묶습니다.",
            ROMANTIC to "브람스가 즐겨 쓴 리듬입니다.",
        )
        ChordPattern.THREE_AGAINST_TWO -> mapOf(
            ROMANTIC to "쇼팽의 세 개의 새로운 연습곡(1839)에 이 리듬을 다루는 곡이 있습니다.",
            IMPRESSIONIST to "드뷔시의 아라베스크 1번(1891)이 셋잇단음을 고른 8분음표에 겹칩니다.",
        )
        ChordPattern.FOUR_AGAINST_THREE -> mapOf(
            ROMANTIC to "쇼팽의 즉흥환상곡(1834)에서 오른손이 넷을 치는 동안 왼손이 셋을 칩니다.",
            ROCK to "더 내셔널의 Fake Empire(2007)를 여는 피아노가 이 리듬입니다.",
        )
        ChordPattern.POLYMETER -> mapOf(
            MODERN to "스트라빈스키의 병사의 이야기(1918)가 가락과 저음을 다른 박자로 셉니다.",
            ROCK to "레드 제플린의 Kashmir(1975)에서 드럼이 넷으로 셀 때 리프는 셋으로 셉니다.",
        )
        ChordPattern.FIVE_FOUR -> mapOf(
            ROMANTIC to "차이콥스키의 교향곡 6번(1893) 2악장이 다섯 박의 왈츠입니다.",
            JAZZ to "데이브 브루벡 콰르텟의 Take Five(1959)가 셋과 둘로 묶은 다섯 박입니다.",
            SCREEN to "미션 임파서블의 주제곡이 다섯 박으로 달립니다.",
        )
        ChordPattern.SEVEN_EIGHT -> mapOf(
            MODERN to "프로코피예프의 피아노 소나타 7번(1942)이 일곱 박으로 몰아치며 끝납니다.",
            ROCK to "핑크 플로이드의 Money(1973)가 대부분 일곱 박으로 걷습니다.",
        )
        ChordPattern.DISPLACEMENT -> mapOf(
            MODERN to "스트라빈스키의 봄의 제전(1913)이 같은 화음에 어긋난 악센트를 찍습니다.",
        )
        ChordPattern.FRENCH_OVERTURE -> mapOf(
            BAROQUE to "륄리의 발레 서곡(1650년대)에서 시작해 막을 여는 음악이 되었습니다.",
        )
        ChordPattern.WALTZ -> mapOf(
            ROMANTIC to "쇼팽과 슈트라우스 집안이 왈츠를 유행시킨 때입니다.",
        )
        ChordPattern.MAZURKA -> mapOf(
            ROMANTIC to "쇼팽이 쉰 곡 넘게 지은 춤곡입니다.",
        )
        ChordPattern.MINUET -> mapOf(
            BAROQUE to "바로크 모음곡에 들어간 궁정 춤입니다.",
            CLASSICAL to "교향곡의 셋째 악장은 보통 미뉴에트였습니다.",
        )
        ChordPattern.POLONAISE -> mapOf(
            ROMANTIC to "쇼팽의 영웅 폴로네즈(1842)로 이름났습니다.",
        )
        ChordPattern.HABANERA -> mapOf(
            ROMANTIC to "비제의 카르멘(1875)이 부르는 하바네라의 리듬입니다.",
            IMPRESSIONIST to "드뷔시의 그라나다의 저녁(1903)이 이 리듬 위에 흐릅니다.",
        )
        ChordPattern.OSTINATO -> mapOf(
            IMPRESSIONIST to "드뷔시의 눈 위의 발자국(1909)이 짧은 모양을 거의 내내 되풀이합니다.",
            MODERN to "스트라빈스키의 봄의 제전(1913)이 짧은 모양을 겹겹이 되풀이합니다.",
            SCREEN to "죠스(1975)의 두 음이 되풀이되며 다가옵니다.",
        )
        ChordPattern.PHASE -> mapOf(
            MODERN to "라이히의 피아노 페이즈(1967)에서 두 피아노가 조금씩 어긋납니다.",
        )
        ChordPattern.TWELVE_TONE_ROW -> mapOf(
            MODERN to "쇤베르크가 1921년에서 1923년 사이에 다듬은 기법입니다.",
        )
        ChordPattern.TOTAL_SERIALISM -> mapOf(
            MODERN to "불레즈의 구조 1권(1952)이 높이와 길이, 세기, 치는 법을 모두 줄로 정합니다.",
        )
        ChordPattern.ALEATORIC -> mapOf(
            MODERN to "케이지의 변화의 음악(1951)은 동전을 던져 음을 정했습니다.",
        )
        ChordPattern.STOCHASTIC -> mapOf(
            MODERN to "크세나키스가 1950년대에 확률로 음을 정하며 붙인 이름입니다.",
        )
        ChordPattern.CELLULAR_AUTOMATON -> mapOf(
            MODERN to "일리악 모음곡(1957)은 컴퓨터가 지은 첫 악보로 여겨집니다.",
        )
        ChordPattern.AMBIENT -> mapOf(
            MODERN to "1970년대 말 이노의 공항을 위한 음악이 이 이름을 널리 알렸습니다.",
            SCREEN to "말없이 흐르는 장면에 깔립니다.",
        )
        ChordPattern.HARMONIC_SERIES -> mapOf(
            MODERN to "그리제의 파르시엘(1975)이 트롬본의 낮은 미에 든 배음을 쌓습니다.",
        )
        ChordPattern.QUARTER_TONES -> mapOf(
            MODERN to "아이브스의 사분음 소품 셋(1924)이 사분음 어긋나게 조율한 피아노 두 대로 울립니다.",
            SCREEN to "사분음을 자주 쓰는 펜데레츠키의 히로시마 애가가 영화 칠드런 오브 맨(2006)에 흐릅니다.",
        )
        ChordPattern.TINTINNABULI -> mapOf(
            MODERN to "패르트의 알리나를 위하여(1976)가 이 기법의 첫 작품들 가운데 하나입니다.",
        )
        ChordPattern.BLOCK -> emptyMap()
        ChordPattern.UPWARD -> emptyMap()
        ChordPattern.DOWNWARD -> emptyMap()
        ChordPattern.INVERSIONS -> emptyMap()
        ChordPattern.CHIP_ARPEGGIO -> emptyMap()
        ChordPattern.NEIGHBOR_TONES -> emptyMap()
    }

private val Scale.styleReasons: Map<ChordStyle, String>
    get() = when (this) {
        Scale.IONIAN -> mapOf(
            CLASSICAL to "장조 곡의 전성기였습니다.",
        )
        Scale.DORIAN -> mapOf(
            JAZZ to "마일스 데이비스의 So What(1959)이 이 음계 위에서만 움직입니다.",
            SOUL to "단조의 1도와 4도를 오가는 소울의 빛깔입니다.",
            SCREEN to "옛이야기나 신비로운 장면에 씁니다.",
        )
        Scale.PHRYGIAN -> mapOf(
            ROCK to "메탈의 어두운 리프에 자주 나옵니다.",
        )
        Scale.LYDIAN -> mapOf(
            SCREEN to "하늘을 날거나 놀라운 것을 만나는 장면에 씁니다.",
        )
        Scale.MIXOLYDIAN -> mapOf(
            BLUES to "속7화음의 낮은 7도가 든 음계입니다.",
            ROCK to "반음 내린 7도의 화음을 오갈 때 나는 소리입니다.",
        )
        Scale.AEOLIAN -> mapOf(
            ROMANTIC to "단조 곡이 크게 늘어난 때입니다.",
        )
        Scale.HARMONIC_MINOR -> mapOf(
            BAROQUE to "토카타와 푸가 D단조(BWV 565)가 첫머리에서 반음 올린 일곱째 음을 짚습니다.",
        )
        Scale.MELODIC_MINOR -> mapOf(
            BAROQUE to "바흐의 부레 E단조(BWV 996)가 올라갈 때 이 음계를 씁니다.",
            JAZZ to "단조의 화음 위에서 즉흥 연주할 때 씁니다.",
        )
        Scale.PENTATONIC -> mapOf(
            IMPRESSIONIST to "드뷔시의 탑(1903)이 이 다섯 음으로 인도네시아 가믈란의 울림을 그립니다.",
            POP to "따라 부르기 쉬운 가락에 흔합니다.",
            ROCK to "기타 솔로가 가장 자주 쓰는 음계입니다.",
        )
        Scale.BLUES -> mapOf(
            BLUES to "블루스의 휘는 음을 건반에 옮긴 음계입니다.",
            ROCK to "블루스에서 이어받은 리프와 솔로에 씁니다.",
            SOUL to "블루스와 가스펠에서 이어받은 소리입니다.",
        )
        Scale.WHOLE_TONE -> mapOf(
            IMPRESSIONIST to "드뷔시의 돛(1909)은 거의 이 여섯 음만으로 흐릅니다.",
            SCREEN to "꿈이나 회상으로 들어가는 장면에 씁니다.",
        )
        Scale.OCTATONIC -> mapOf(
            MODERN to "스트라빈스키와 메시앙이 즐겨 쓴 음계입니다.",
            JAZZ to "딸림화음 위에서 즉흥 연주할 때 씁니다.",
        )
        Scale.LOCRIAN -> emptyMap()
    }

private val ChordSubstitution.styleReasons: Map<ChordStyle, String>
    get() = when (this) {
        ChordSubstitution.SECONDARY_DOMINANT -> mapOf(
            CLASSICAL to "베토벤의 교향곡 1번(1800)이 F로 향하는 C7로 시작합니다.",
            JAZZ to "다음 화음마다 딸림화음을 끼워 길을 늘립니다.",
        )
        ChordSubstitution.TRITONE_SUBSTITUTE -> mapOf(
            JAZZ to "1940년대 비밥이 즐겨 쓴 바꿔치기입니다.",
        )
        ChordSubstitution.REHARMONIZATION -> mapOf(
            JAZZ to "익숙한 노래를 새 화음으로 다시 칩니다.",
        )
        ChordSubstitution.EXTENSION -> mapOf(
            IMPRESSIONIST to "9화음을 긴장으로 풀지 않고 빛깔로 썼습니다.",
            JAZZ to "7화음 위로 9도와 13도를 얹는 것이 기본입니다.",
            SOUL to "R&B와 네오 소울이 9화음까지 부드럽게 쌓습니다.",
        )
        ChordSubstitution.CHROMATIC_SLIDE -> mapOf(
            ROMANTIC to "쇼팽의 E단조 전주곡(1839)에서 왼손 화음이 반음씩 내려앉습니다.",
        )
        ChordSubstitution.PLANING -> mapOf(
            IMPRESSIONIST to "드뷔시의 가라앉은 사원(1910)이 화음을 모양 그대로 옮깁니다.",
        )
        ChordSubstitution.ATONAL -> mapOf(
            MODERN to "쇤베르크와 베베른의 무조 음악이 즐겨 쓴 세 음입니다.",
        )
        ChordSubstitution.QUARTAL -> ChordKind.QUARTAL.styleReasons
        ChordSubstitution.QUINTAL -> ChordKind.QUINTAL.styleReasons
        ChordSubstitution.CLUSTER -> ChordKind.SEMITONE_CLUSTER.styleReasons
        ChordSubstitution.POLYTONAL -> ChordKind.PETRUSHKA.styleReasons
    }
