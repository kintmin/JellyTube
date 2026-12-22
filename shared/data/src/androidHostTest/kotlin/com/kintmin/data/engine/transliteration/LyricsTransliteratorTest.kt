package com.kintmin.data.engine.transliteration

import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import okio.ByteString.Companion.toByteString
import okio.Path.Companion.toOkioPath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.file.Files

class LyricsTransliteratorTest {

    private val transliterator = LyricsTransliteratorImpl { DICTIONARY }

    /** 기대값은 MeCab 과 같은 IPADIC 으로 끊고 같은 규칙으로 묶어 옮긴 결과다. 조사 は·へ 는 부르는 소리로 적는다. */
    @Test
    fun matchesMecabWithSameDictionary() = runTest {
        val mismatches = MECAB_EXPECTED.mapNotNull { (line, expected) ->
            val actual = transliterator.transliterate(line, toHangul = true).getOrThrow()
            "$line\n  expected: $expected\n  actual:   $actual".takeIf { actual != expected }
        }
        assertTrue(mismatches.joinToString("\n"), mismatches.isEmpty())
    }

    @Test
    fun keepsLineStructure_andBlankLines() = runTest {
        val result = transliterator.transliterate("君の名は\n\nさようなら", toHangul = true).getOrThrow()

        assertEquals(listOf("키미 노 나 와", "", "사요우나라"), result.split("\n"))
    }

    @Test
    fun haAndHe_areReadAsParticles_onlyWhenTheyFollowAWord() = runTest {
        val expected = mapOf(
            "はなればなれ" to "하 나레바나레",
            "ははは" to "하 하 하",
            "(ははは)" to "( 하 하 하 )",
            "あはは" to "아 하 하",
            "えへへ" to "에 헤 헤",
            "君ははなればなれ" to "키미 와 하 나레바나레",
            "「愛」は" to "「 아이 」 와",
            "君には" to "키미 니 와",
        )

        assertEquals(expected, expected.mapValues { (line, _) -> transliterator.transliterate(line, toHangul = true).getOrThrow() })
    }

    @Test
    fun japanese_isReadInRoman() = runTest {
        val result = transliterator.transliterate("今日は東京へ行こう\nI don't know\nこんにちは", toHangul = false).getOrThrow()

        assertEquals(listOf("kyou wa toukyou e ikou", "I don't know", "konnichiwa"), result.split("\n"))
    }

    @Test
    fun korean_isReadInRoman_withoutDictionary() = runTest {
        val withoutDictionary = LyricsTransliteratorImpl { error("사전을 받지 않아야 한다") }

        val result = withoutDictionary.transliterate("너를 사랑해 baby\n\nI don't know", toHangul = false).getOrThrow()

        assertEquals("neoreul saranghae baby\n\nI don't know", result)
    }

    @Test
    fun crcConstant_matchesRepositoryDictionary() {
        val compressed = RESOURCE.readBytes()
        val trailerCrc = ByteBuffer.wrap(compressed, compressed.size - 8, 4).order(ByteOrder.LITTLE_ENDIAN).int

        assertEquals(trailerCrc.toUInt().toString(16).padStart(8, '0'), IPADIC_CRC)
    }

    @Test
    fun sha256Constant_matchesRepositoryDictionary() {
        assertEquals(RESOURCE.readBytes().toByteString().sha256().hex(), IPADIC_SHA256)
    }

    private companion object {
        val RESOURCE = File("dictionary/ipadic.bin.gzip")

        val DICTIONARY: MappedBytes by lazy {
            val directory = Files.createTempDirectory("ipadic").toOkioPath()
            mapFile(runBlocking { extractDictionary(directory, IPADIC_CRC) { RESOURCE.readBytes() } })
        }

        val MECAB_EXPECTED = listOf(
        "君の名前を呼んでいた" to "키미 노 나마에 오 욘데이타",
        "夜空に光る星を見上げて" to "요조라 니 히카루 호시 오 미아게테",
        "明日もきっと晴れるだろう" to "아시타 모 킷토 하레루다로우",
        "忘れられない夏の日の思い出" to "와스레라레나이 나츠 노 히 노 오모이데",
        "僕たちはまだ夢の途中" to "보쿠타치 와 마다 유메 노 토츄우",
        "涙が止まらない夜もある" to "나미다 가 토마라나이 요루 모 아루",
        "風に吹かれて歩き出す" to "카제 니 후카레테 아루키다스",
        "さよならは言わないで" to "사요나라 와 이와나이데",
        "桜の花びらが舞い落ちる" to "사쿠라 노 하나비라 가 마이 오치루",
        "遠く離れた街で暮らしている" to "토오쿠 하나레타 마치 데 쿠라시테이루",
        "心の中で叫んでいる" to "코코로 노 나카 데 사켄데이루",
        "愛してると言えなかった" to "아이시테루 토 이에나캇타",
        "時間よ止まれと願った" to "지칸요 토마레 토 네갓타",
        "走り続けた道の先に" to "하시리츠즈케타 미치 노 사키 니",
        "もう一度だけ会いたい" to "모우이치도 다케 아이타이",
        "笑顔の裏に隠した気持ち" to "에가오 노 우라 니 카쿠시타 키모치",
        "世界が終わるその日まで" to "세카이 가 오와루 소노 히 마데",
        "雨上がりの空に虹が架かる" to "아메아가리 노 소라 니 니지 가 카카루",
        "大切な人を守りたい" to "타이세츠나 히토 오 마모리타이",
        "今日は何曜日だっけ" to "쿄우 와 나니 요우비닷케",
        "彼女は静かに微笑んだ" to "카노죠 와 시즈카 니 호호엔다",
        "声が枯れるまで歌おう" to "코에 가 카레루 마데 우타오우",
        "青い海と白い雲" to "아오이 우미 토 시로이 쿠모",
        "手を繋いで帰ろう" to "테 오 츠나이데 카에로우",
        "運命なんて信じない" to "운메이 난테 신지나이",
        "一人きりの部屋で泣いた" to "이치닌 키리 노 헤야 데 나이타",
        "生まれ変わってもまた君に" to "우마레카왓테 모 마타 키미 니",
        "朝焼けが街を染めていく" to "아사야케 가 마치 오 소메테이쿠",
        "永遠に続く物語" to "에이엔 니 츠즈쿠 모노가타리",
        "初めて見た景色を覚えている" to "하지메테 미타 케시키 오 오보에테이루",
        "東京の夜は眩しすぎる" to "토우쿄우 노 요루 와 마부시스기루",
        "北海道の札幌に行きたい" to "홋카이도우 노 삿포로 니 이키타이",
        "約束を守れなくてごめん" to "야쿠소쿠 오 마모레나쿠테 고멘",
        "未来へ向かって飛び立つ" to "미라이 에 무캇테 토비타츠",
        "春夏秋冬いつも一緒" to "슌카슈우토우 이츠모 잇쇼",
        "花火が夜空を彩った" to "하나비 가 요조라 오 이로돗타",
        "本当の気持ちを教えて" to "혼토우 노 키모치 오 오시에테",
        "優しい嘘をついた" to "야사시이 우소 오 츠이타",
        "新しい朝が来た" to "아타라시이 아사 가 키타",
        "私の心は君のもの" to "와타시 노 코코로 와 키미 노 모노",
        "I love you 愛してる" to "I love you 아이시테루",
        "ラブソングを歌おう　ずっと" to "라부손구 오 우타오우 즛토",
        "コーヒーとケーキ" to "코오히이 토 케에키",
        "さっぽろの雪まつり" to "삿포 로 노 유키 마츠리",
        "東京タワーが見える" to "토우쿄우 타와와 가 미에루",
        "2026年の夏に" to "2026넨 노 나츠 니",
        "きゃりーぱみゅぱみゅ" to "캬리 파뮤파뮤",
        "ヴァイオリンの音色" to "부아이오린 노 네이로",
        "好きだよ、ずっと好きだった" to "스키다요 、 즛토 스키닷타",
        "ありがとう！また会おうね" to "아리가토우 ！ 마타 아오우네",
        "あなたのことが好きです" to "아나타 노 코토 가 스키데스",
        "どうして泣いているの？" to "도우시테 나이테이루노 ？",
        "キミのことばかり考えてる" to "키미 노 코토 바카리 칸가에테루",
        "星空の下で踊ろう" to "호시조라 노 시타 데 오도로우",
        "Hello, world" to "Hello, world",
        "ららら　るるる" to "라라라 루루루",
        )
    }
}
