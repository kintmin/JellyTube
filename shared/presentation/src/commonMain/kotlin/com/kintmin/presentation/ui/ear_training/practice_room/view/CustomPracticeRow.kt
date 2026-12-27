package com.kintmin.presentation.ui.ear_training.practice_room.view

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.tooling.preview.Preview
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.CustomPractice
import com.kintmin.domain.ear_training.model.EarInterval
import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.LessonQuestions
import com.kintmin.presentation.component.core.JellyTubeDropdownMenu
import com.kintmin.presentation.component.core.list.ActionRow
import com.kintmin.presentation.ui.ear_training.practice_room.summary

/** 직접 만든 연습 하나. 누르면 풀고, 고치기와 삭제는 끝의 메뉴에 둔다. */
@Composable
internal fun CustomPracticeRow(
    practice: CustomPractice,
    onClick: () -> Unit,
    onClickEdit: () -> Unit,
    onClickDelete: () -> Unit,
) {
    ActionRow(
        title = practice.name,
        description = practice.summary,
        onClick = onClick,
        trailing = { CustomPracticeMenu(practiceName = practice.name, onClickEdit = onClickEdit, onClickDelete = onClickDelete) },
    )
}

@Composable
private fun CustomPracticeMenu(practiceName: String, onClickEdit: () -> Unit, onClickDelete: () -> Unit) {
    var isExpanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { isExpanded = true }) {
            Icon(imageVector = Icons.Rounded.MoreVert, contentDescription = "$practiceName 더보기")
        }
        JellyTubeDropdownMenu(expanded = isExpanded, onDismissRequest = { isExpanded = false }) {
            DropdownMenuItem(
                text = { Text("연습 고치기") },
                onClick = {
                    isExpanded = false
                    onClickEdit()
                },
            )
            DropdownMenuItem(
                text = { Text("연습 삭제") },
                colors = MenuDefaults.itemColors(textColor = JellyTubeTheme.colors.destructiveContent),
                onClick = {
                    isExpanded = false
                    onClickDelete()
                },
            )
        }
    }
}

@Preview
@Composable
private fun CustomPracticeRowPreview() {
    JellyTubeTheme {
        CustomPracticeRow(
            practice = CustomPractice(
                createdAtMillis = 0,
                name = "연습 1",
                questions = LessonQuestions.Intervals(EarTestLevel.ADVANCED, listOf(EarInterval.PERFECT_FOURTH, EarInterval.PERFECT_FIFTH)),
                listenLimit = 1,
                questionCount = 20,
            ),
            onClick = {},
            onClickEdit = {},
            onClickDelete = {},
        )
    }
}

@Preview
@Composable
private fun CustomPracticeMenuPreview() {
    JellyTubeTheme { CustomPracticeMenu(practiceName = "연습 1", onClickEdit = {}, onClickDelete = {}) }
}
