package com.kintmin.domain

import com.kintmin.domain.app_setting.ListeningModeTexts
import com.kintmin.domain.app_setting.model.ListeningModePanel
import com.kintmin.domain.app_setting.model.ListeningModeText
import org.junit.Assert.assertEquals
import org.junit.Test

class ListeningModeTextsTest {

    @Test
    fun `글씨는 다섯 개를 넘게 넣을 수 없다`() {
        val five = (1..5).fold(emptyList<ListeningModeText>()) { acc, i ->
            ListeningModeTexts.add(acc, "글씨 $i")
        }

        assertEquals(5, five.size)
        assertEquals(five, ListeningModeTexts.add(five, "여섯 번째"))
    }

    @Test
    fun `빈 글씨는 넣지도 바꾸지도 않는다`() {
        val one = ListeningModeTexts.add(emptyList(), "안녕")

        assertEquals(emptyList<Any>(), ListeningModeTexts.add(emptyList(), "  \n "))
        assertEquals(one, ListeningModeTexts.edit(one, one.single().id, "   "))
    }

    @Test
    fun `여러 줄은 한 줄로 이어 붙인다`() {
        val texts = ListeningModeTexts.add(emptyList(), " 비 오는 \n 밤 ")

        assertEquals("비 오는 밤", texts.single().content)
    }

    @Test
    fun `글씨는 정한 길이에서 자른다`() {
        val texts = ListeningModeTexts.add(emptyList(), "가".repeat(ListeningModeTexts.MAX_LENGTH + 5))

        assertEquals(ListeningModeTexts.MAX_LENGTH, texts.single().content.length)
    }

    @Test
    fun `길이 끝에 걸친 이모지는 반으로 자르지 않고 뺀다`() {
        val texts = ListeningModeTexts.add(emptyList(), "가".repeat(ListeningModeTexts.MAX_LENGTH - 1) + "🌧")

        assertEquals("가".repeat(ListeningModeTexts.MAX_LENGTH - 1), texts.single().content)
    }

    @Test
    fun `지운 뒤에 넣어도 남은 글씨와 id 가 겹치지 않는다`() {
        val three = (1..3).fold(emptyList<ListeningModeText>()) { acc, i ->
            ListeningModeTexts.add(acc, "글씨 $i")
        }
        val removed = ListeningModeTexts.remove(three, three[0].id)

        val added = ListeningModeTexts.add(removed, "새 글씨")

        assertEquals(3, added.map { it.id }.toSet().size)
    }

    @Test
    fun `고치고 옮기는 것은 그 글씨에만 닿는다`() {
        val two = ListeningModeTexts.add(ListeningModeTexts.add(emptyList(), "하나"), "둘")
        val panel = ListeningModePanel(x = 0.1f, y = 0.2f, width = 0.3f)

        val edited = ListeningModeTexts.move(ListeningModeTexts.edit(two, two[1].id, "셋"), two[1].id, panel)

        assertEquals(two[0], edited[0])
        assertEquals("셋", edited[1].content)
        assertEquals(panel, edited[1].panel)
    }
}
