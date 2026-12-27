package com.kintmin.presentation.ui.chord_studio.text

import com.kintmin.domain.chord_studio.model.ChordEra
import com.kintmin.domain.chord_studio.model.ChordFeeling
import com.kintmin.domain.chord_studio.model.ChordGenre
import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.ChordStyle
import com.kintmin.domain.chord_studio.model.ChordTechnique
import com.kintmin.domain.chord_studio.model.ChordVariation
import com.kintmin.domain.chord_studio.model.ChordVoicing
import com.kintmin.domain.chord_studio.rule.example
import com.kintmin.domain.chord_studio.rule.progressionOf
import com.kintmin.musictheory.Chord
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.PitchLetter
import com.kintmin.musictheory.PitchName

/**
 * 맞는 화음이 없는 조합의 설명. [example] 은 화음을 잇거나 변주해서 그 느낌을 내는 예이고, [elsewhere] 는 같은 느낌의
 * 화음이 있는 다른 시대나 장르다.
 */
internal class EmptyCombination(
    val reason: String,
    val example: ChordExample? = null,
    val elsewhere: ChordStyle? = null,
)

internal class ChordExample(
    val name: String,
    val term: String,
    val progression: ChordProgression,
    val variation: ChordVariation? = null,
)

internal fun emptyCombinationOf(feeling: ChordFeeling, style: ChordStyle): EmptyCombination? =
    EMPTY_COMBINATIONS[feeling to style]

private val C = PitchName(PitchLetter.C)
private val D_FLAT = PitchName(PitchLetter.D, accidental = -1)
private val E = PitchName(PitchLetter.E)
private val F = PitchName(PitchLetter.F)
private val G = PitchName(PitchLetter.G)
private val A_FLAT = PitchName(PitchLetter.A, accidental = -1)
private val A = PitchName(PitchLetter.A)

private fun exampleOf(name: String, term: String, vararg chords: Chord) =
    ChordExample(name, term, progressionOf(chords.toList()))

/** [chords] 를 주지 않으면 [style] 의 예제를 [technique] 으로 바꿔 친다. */
private fun exampleOf(style: ChordStyle, technique: ChordTechnique, vararg chords: Chord) = ChordExample(
    name = technique.text.name,
    term = technique.text.term,
    progression = if (chords.isEmpty()) style.example.progression else progressionOf(chords.toList()),
    variation = ChordVariation(tempo = style.example.variation.tempo) + technique,
)

private val IN_BLUES = EmptyCombination(
    "블루스는 세 자리를 모두 속7화음으로 채워 화음 종류가 적습니다. 색은 화음보다 흔들리는 리듬에서 나옵니다.",
    exampleOf(ChordGenre.BLUES, ChordPattern.SWING),
)
private val IN_CHARTS = EmptyCombination(
    "빌보드 곡의 화음은 장3화음이 절반을 넘고, 단3화음과 기본 7화음이 뒤를 잇습니다. 이런 느낌의 화음은 드뭅니다.",
    elsewhere = ChordGenre.SCREEN,
)
private val IN_LOVE_SONGS = EmptyCombination(
    "사랑 노래로 분류된 곡에는 장3화음이 특히 많습니다. 이런 느낌의 화음이 들어갈 자리가 거의 없습니다.",
    elsewhere = ChordGenre.SCREEN,
)

private val EMPTY_COMBINATIONS: Map<Pair<ChordFeeling, ChordStyle>, EmptyCombination> = mapOf(
    ChordFeeling.GRAND to ChordEra.BAROQUE to EmptyCombination(
        "이 시대의 웅장함은 화음이 아니라 붙점 리듬에서 나왔습니다. 프랑스풍 서곡이 길고 짧은 음을 번갈아 치며 막을 열었습니다.",
        exampleOf(ChordEra.BAROQUE, ChordPattern.FRENCH_OVERTURE),
    ),
    ChordFeeling.DREAMY to ChordEra.BAROQUE to EmptyCombination(
        "3화음과 7화음 몇 가지로 곡을 지은 때라 흐릿한 화음이 없습니다. 바흐의 C장조 프렐류드처럼 한 모양으로 펼칠 때 비슷한 느낌이 납니다.",
        exampleOf(ChordEra.BAROQUE, ChordPattern.PRELUDE),
    ),
    ChordFeeling.COOL to ChordEra.BAROQUE to EmptyCombination(
        "서늘한 소리는 3도를 빼거나 4도로 쌓을 때 나는데, 이 시대는 3도가 든 화음을 바탕으로 삼았습니다. 두 성부가 뒤쫓는 돌림노래가 가장 가깝습니다.",
        exampleOf(ChordEra.BAROQUE, ChordPattern.CANON),
    ),
    ChordFeeling.COOL to ChordEra.CLASSICAL to EmptyCombination(
        "이 시대는 3도가 든 화음을 고르게 울리는 것을 바탕으로 삼았습니다. 거기서 3도를 빼면 서늘해집니다.",
        exampleOf(ChordEra.CLASSICAL, ChordPattern.OMITTED_THIRD),
    ),
    ChordFeeling.COOL to ChordEra.ROMANTIC to EmptyCombination(
        "4도로 쌓은 화음은 1891년 무렵에야 나옵니다. 베토벤 교향곡 9번(1824)의 첫머리처럼 3도를 빼면 이 느낌이 납니다.",
        exampleOf(ChordEra.ROMANTIC, ChordPattern.OMITTED_THIRD),
    ),
    ChordFeeling.GRAND to ChordEra.ROMANTIC to EmptyCombination(
        "새 화음이 아니라 두께로 웅장해졌습니다. 차이콥스키의 피아노 협주곡 1번(1875)은 호른이 연 뒤 피아노가 평범한 3화음을 건반 전체에 겹쳐 칩니다.",
        exampleOf(ChordEra.ROMANTIC, ChordVoicing.THICK),
    ),
    ChordFeeling.GRAND to ChordEra.CLASSICAL to EmptyCombination(
        "웅장한 화음이 따로 있지 않았습니다. 베토벤의 영웅 교향곡(1804)을 여는 두 번의 화음처럼 평범한 장3화음을 여러 옥타브에 겹쳤습니다.",
        exampleOf(ChordEra.CLASSICAL, ChordVoicing.THICK),
    ),
    ChordFeeling.NOSTALGIC to ChordEra.CLASSICAL to EmptyCombination(
        "장조 곡의 전성기여서 그늘진 화음이 유행하지 않았습니다. 돌아갈 듯하다가 비켜 가는 거짓마침이 아쉬움을 남깁니다.",
        exampleOf(
            name = "기대를 살짝 비켜 가는",
            term = "거짓마침",
            Chord(C, ChordKind.MAJOR), Chord(G, ChordKind.DOMINANT_7), Chord(A, ChordKind.MINOR),
        ),
    ),
    ChordFeeling.SAD to ChordEra.CLASSICAL to EmptyCombination(
        "장조 곡의 전성기여서 단3화음이 유행하지 않았습니다. 드물게 쓴 단조 곡에서는 나폴리 화음이 슬픔을 짙게 했습니다.",
        exampleOf(
            name = "무겁게 내려앉는",
            term = "나폴리 화음",
            Chord(C, ChordKind.MINOR), Chord(D_FLAT, ChordKind.MAJOR), Chord(G, ChordKind.DOMINANT_7), Chord(C, ChordKind.MINOR),
        ),
    ),
    ChordFeeling.BRIGHT to ChordEra.ROMANTIC to EmptyCombination(
        "새로 생기거나 유행한 밝은 화음은 없습니다. 이 시대는 장3화음끼리 멀리 건너뛰어 빛깔을 바꿨습니다.",
        exampleOf(
            name = "밝은 채로 건너뛰는",
            term = "반음계적 중음",
            Chord(C, ChordKind.MAJOR), Chord(E, ChordKind.MAJOR), Chord(A_FLAT, ChordKind.MAJOR), Chord(C, ChordKind.MAJOR),
        ),
    ),
    ChordFeeling.SAD to ChordEra.IMPRESSIONIST to EmptyCombination(
        "화음을 감정보다 색으로 쓴 때입니다. 드뷔시의 눈 위의 발자국(1909)은 짧은 모양을 거의 내내 되풀이해 쓸쓸함을 냅니다.",
        exampleOf(
            ChordEra.IMPRESSIONIST, ChordPattern.OSTINATO,
            Chord(C, ChordKind.MINOR), Chord(A_FLAT, ChordKind.MAJOR_7), Chord(F, ChordKind.MINOR), Chord(C, ChordKind.MINOR),
        ),
    ),
    ChordFeeling.SCARY to ChordEra.IMPRESSIONIST to EmptyCombination(
        "부딪치는 소리를 긴장이 아니라 색으로 썼습니다. 같은 무렵의 무서운 화음은 현대에 있습니다.",
        elsewhere = ChordEra.MODERN,
    ),
    ChordFeeling.NOSTALGIC to ChordEra.MODERN to EmptyCombination(
        "이 느낌으로 이름난 새 화음을 찾지 못했습니다. 패르트가 1976년에 찾아낸 종소리 기법은 평범한 3화음으로 그리운 소리를 냅니다.",
        exampleOf(
            ChordEra.MODERN, ChordPattern.TINTINNABULI,
            Chord(C, ChordKind.MINOR), Chord(A_FLAT, ChordKind.MAJOR), Chord(F, ChordKind.MINOR), Chord(C, ChordKind.MINOR),
        ),
    ),

    ChordFeeling.COZY to ChordGenre.SCREEN to EmptyCombination(
        "영화 음악에서 이름난 화음은 대개 긴장과 경이를 맡습니다. 포근한 장면에는 발라드와 같은 화음을 씁니다.",
        elsewhere = ChordGenre.BALLAD,
    ),
    ChordFeeling.SAD to ChordGenre.SOUL to EmptyCombination(
        "소울은 단3화음보다 부드러운 단7화음과 단9화음을 씁니다. 그 화음끼리 이으면 슬퍼집니다.",
        exampleOf(
            name = "나직이 가라앉는",
            term = "단7화음끼리 잇기",
            Chord(C, ChordKind.MINOR_7), Chord(F, ChordKind.MINOR_7), Chord(C, ChordKind.MINOR_7),
        ),
    ),
    ChordFeeling.GRAND to ChordGenre.SOUL to EmptyCombination(
        "화음 종류는 그대로 두고, 관악기가 같은 음을 겹쳐 힘을 냅니다.",
        exampleOf(ChordGenre.SOUL, ChordVoicing.THICK),
    ),
    ChordFeeling.STRANGE to ChordGenre.SOUL to EmptyCombination(
        "소울은 9화음과 11화음까지 부드럽게 쌓습니다. 더 낯선 화음은 재즈에 있습니다.",
        elsewhere = ChordGenre.JAZZ,
    ),
    ChordFeeling.DREAMY to ChordGenre.BLUES to IN_BLUES,
    ChordFeeling.COOL to ChordGenre.BLUES to IN_BLUES,
    ChordFeeling.GRAND to ChordGenre.BLUES to IN_BLUES,
    ChordFeeling.STRANGE to ChordGenre.BLUES to IN_BLUES,
    ChordFeeling.GRAND to ChordGenre.POP to EmptyCombination(
        "화음을 바꾸는 대신 같은 화음을 여러 옥타브에 겹쳐 후렴을 키웁니다.",
        exampleOf(ChordGenre.POP, ChordVoicing.THICK),
    ),
    ChordFeeling.SCARY to ChordGenre.POP to IN_CHARTS,
    ChordFeeling.STRANGE to ChordGenre.POP to IN_CHARTS,
    ChordFeeling.SCARY to ChordGenre.BALLAD to IN_LOVE_SONGS,
    ChordFeeling.STRANGE to ChordGenre.BALLAD to IN_LOVE_SONGS,
    ChordFeeling.TENSE to ChordGenre.BALLAD to EmptyCombination(
        "발라드의 긴장은 화음 하나보다, 풀릴 듯한 화음을 한 번 늦추는 데서 나옵니다.",
        exampleOf(
            name = "대답을 한 번 늦추는",
            term = "계류음의 해결",
            Chord(C, ChordKind.ADD_9), Chord(G, ChordKind.SUS_4), Chord(G, ChordKind.MAJOR), Chord(C, ChordKind.ADD_9),
        ),
    ),
    ChordFeeling.STRANGE to ChordGenre.ROCK to EmptyCombination(
        "록의 낯선 소리는 화음보다 박자에서 나옵니다. 프로그레시브 록은 7박자 같은 홀수 박자를 즐겨 씁니다.",
        exampleOf(ChordGenre.ROCK, ChordPattern.SEVEN_EIGHT),
    ),
)
