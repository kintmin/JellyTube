package com.kintmin.presentation.ui.player_detail

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SideBySideLayoutTest {

    @Test
    fun `세워 둔 폰은 위아래로 쌓는다`() {
        assertFalse(isSideBySideLayout(width = 412.dp, height = 915.dp))
    }

    @Test
    fun `눕힌 폰은 나란히 놓는다`() {
        assertTrue(isSideBySideLayout(width = 915.dp, height = 412.dp))
    }

    @Test
    fun `눕힌 태블릿은 높이가 넉넉해도 나란히 놓는다`() {
        assertTrue(isSideBySideLayout(width = 1280.dp, height = 800.dp))
    }
}
