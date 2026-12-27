package com.kintmin.presentation.ui.chord_studio.text

import com.kintmin.domain.chord_studio.model.ThemeFlow
import com.kintmin.presentation.extension.ChordText

/** 흐름이 어떤 길로 가고 어디서 온 것인지. 시작음을 옮겨도 맞도록 음 이름은 적지 않는다. */
internal val ThemeFlow.text: ChordText
    get() = when (this) {
        ThemeFlow.WET_GLASS -> ChordText(
            name = "젖은 유리창",
            term = "6-4-1-5 진행",
            reason = "팝 발라드에서 흔한 네 화음을 지나, 딸림7화음을 거쳐 내려앉습니다. 번호는 나란한장조로 셉니다.",
        )
        ThemeFlow.STEPPING_DOWN -> ChordText(
            name = "한 계단씩 아래로",
            term = "안달루시아 종지",
            reason = "베이스가 으뜸음에서 딸림음까지 한 걸음씩 내려갑니다. 플라멩코에서 온 이름입니다.",
        )
        ThemeFlow.CIRCLING_LEAVES -> ChordText(
            name = "돌고 도는 낙엽",
            term = "5도 순환",
            reason = "근음이 5도씩 내려가며 한 바퀴를 돕니다. 재즈 곡 '고엽'이 이 길로 갑니다.",
        )
        ThemeFlow.FIRST_FOOTPRINT -> ChordText(
            name = "발자국 하나",
            term = "1-3-4-5 진행",
            reason = "한 걸음씩 올라갔다가, 버금딸림화음에서 곧장 돌아와 부드럽게 맺습니다.",
        )
        ThemeFlow.WHITE_BREATH -> ChordText(
            name = "숨이 하얗게",
            term = "1도와 4도의 장7화음",
            reason = "장7화음 둘이 번갈아 나와 한자리에 떠 있습니다. 사티의 '짐노페디' 1번도 장7화음 둘을 오가며 시작합니다.",
        )
        ThemeFlow.LIKE_A_CANON -> ChordText(
            name = "캐논처럼",
            term = "파헬벨의 캐논 진행",
            reason = "'캐논'의 베이스가 처음부터 끝까지 되풀이하는 여덟 화음입니다.",
        )
        ThemeFlow.SINGING_TOGETHER -> ChordText(
            name = "다 함께 부르는",
            term = "1-5-6-4 진행",
            reason = "팝의 후렴에서 흔히 듣는 네 화음으로 시작합니다.",
        )
        ThemeFlow.BEFORE_FIREWORKS -> ChordText(
            name = "불꽃놀이 직전",
            term = "4-5-3-6 진행",
            reason = "으뜸화음을 미뤄 설렘을 끕니다. 일본 대중음악이 즐겨 써 '왕도 진행'이라 부릅니다.",
        )
        ThemeFlow.DRUM_PARADE -> ChordText(
            name = "북 치는 행렬",
            term = "믹솔리디아 선법",
            reason = "반음 내린 7도의 화음을 지나 돌아옵니다. 록에서 자주 씁니다.",
        )
        ThemeFlow.FADED_SUMMER -> ChordText(
            name = "빛바랜 여름",
            term = "단조에서 빌려 온 화음",
            reason = "밝은 4도 화음이 곧바로 어두워지며 색이 바랩니다.",
        )
        ThemeFlow.NO_WAY_BACK -> ChordText(
            name = "돌아갈 수 없는",
            term = "부속화음",
            reason = "다음 화음을 끌어당기는 속7화음을 사이에 놓고, 딸림화음에서 풀지 않은 채 멈춥니다.",
        )
        ThemeFlow.OLD_MUSIC_BOX -> ChordText(
            name = "낡은 오르골",
            term = "나란한조의 2-5-1",
            reason = "2-5-1로 나란한 단조에 들렀다가, 다시 2-5-1로 돌아옵니다.",
        )
        ThemeFlow.LAST_STAND -> ChordText(
            name = "물러설 곳 없는",
            term = "단조의 6-7-1 진행",
            reason = "6도와 7도를 딛고 제자리로 솟습니다. 록과 게임 음악에서 자주 듣습니다.",
        )
        ThemeFlow.CHARGING -> ChordText(
            name = "달려 나가는",
            term = "1-3-7-4 진행",
            reason = "단조라면 어두울 4도 자리를 도리아 선법의 장3화음으로 바꿔 힘이 붙습니다.",
        )
        ThemeFlow.BLACK_GATE -> ChordText(
            name = "검은 성문",
            term = "나폴리 화음",
            reason = "으뜸음 바로 위의 장3화음이 눌러 옵니다.",
        )
        ThemeFlow.BETWEEN_SIGNALS -> ChordText(
            name = "신호등 사이로",
            term = "도리아 선법",
            reason = "1도 단9화음과 4도 속9화음을 오갑니다. 재즈와 R&B에서 자주 듣는 두 화음입니다.",
        )
        ThemeFlow.RADIO_FOR_TWO -> ChordText(
            name = "둘만의 라디오",
            term = "4-3-6-1 진행",
            reason = "둘째 화음이 다음을 세게 끌어당깁니다. 'Just the Two of Us'(1980)가 이 길로 갑니다. " +
                "번호는 나란한장조로 셉니다.",
        )
        ThemeFlow.ACROSS_THE_RIVER -> ChordText(
            name = "한강을 건너며",
            term = "트라이톤 대리",
            reason = "나란한장조의 2-5-1로 한 번 건너고, 두 번째는 5도 대신 반음 위의 화음에서 미끄러져 내려앉습니다.",
        )
        ThemeFlow.LIGHT_BELOW -> ChordText(
            name = "수면 아래의 빛",
            term = "리디아 선법",
            reason = "1도와 온음 위의 장3화음을 오가며 붕 뜹니다. 영화 음악이 신비한 장면에 즐겨 씁니다.",
        )
        ThemeFlow.SHIFTING_ROOM -> ChordText(
            name = "색이 바뀌는 방",
            term = "태드 대머론 턴어라운드",
            reason = "재즈 곡 '레이디 버드'의 끝머리에서 온 길입니다. 장7화음의 모양을 그대로 들고 먼 조로 옮겨 다닙니다.",
        )
        ThemeFlow.SPREADING_PAINT -> ChordText(
            name = "번지는 물감",
            term = "톤 클러스터",
            reason = "이웃한 음을 뭉친 화음으로 시작해 차츰 맑은 화음으로 걷힙니다.",
        )
        ThemeFlow.SOUND_BEHIND -> ChordText(
            name = "뒤에서 난 소리",
            term = "타른헬름 진행",
            reason = "단3화음이 장3도 아래의 단3화음으로 스며듭니다. 바그너의 '라인의 황금'에서 온 이름이고, 영화가 섬뜩한 장면에 씁니다.",
        )
        ThemeFlow.IN_THE_MIRROR -> ChordText(
            name = "거울 속의 나",
            term = "트라이톤 떨어진 단3화음",
            reason = "함께 든 음이 하나도 없는 두 단3화음이 마주 봅니다.",
        )
        ThemeFlow.STOPPED_CLOCK -> ChordText(
            name = "멈춘 괘종시계",
            term = "단장7화음, 증3화음",
            reason = "단3화음에 장7도를 얹어 풀리지 않게 둡니다. 영화 '사이코'의 첫 화음이 단장7화음입니다.",
        )
    }
