package com.kintmin.data.file_share.server.advertisement

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class MigrationInstanceNameTest {

    @Test
    fun `인스턴스 이름은 63바이트를 넘지 않고 한글을 중간에서 자르지 않는다`() {
        val name = "가".repeat(30)

        val instanceName = toDnsSdInstanceName(name)

        assertEquals("가".repeat(21), instanceName)
        assertEquals(63, instanceName.encodeToByteArray().size)
    }

    @Test
    fun `서로게이트 쌍은 쪼개지 않는다`() {
        val name = "a".repeat(60) + "😀"

        assertEquals("a".repeat(60), toDnsSdInstanceName(name))
    }

    @Test
    fun `이름이 같은 두 기기도 식별자가 다르면 이름이 다르다`() {
        assertNotEquals(
            toMigrationInstanceName("iPhone", "a1b2c3d4-0000-4000-8000-000000000000"),
            toMigrationInstanceName("iPhone", "ffffffff-0000-4000-8000-000000000000"),
        )
    }

    @Test
    fun `이름이 길면 식별자가 남도록 기기 이름을 자른다`() {
        val instanceName = toMigrationInstanceName("가".repeat(30), "a1b2c3d4-0000-4000-8000-000000000000")

        assertNotEquals(instanceName, toMigrationInstanceName("가".repeat(30), "ffffffff-0000-4000-8000-000000000000"))
        assertEquals(true, instanceName.encodeToByteArray().size <= 63)
    }
}
