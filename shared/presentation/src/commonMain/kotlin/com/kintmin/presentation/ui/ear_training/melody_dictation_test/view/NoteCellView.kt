package com.kintmin.presentation.ui.ear_training.melody_dictation_test.view

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.ui.ear_training.common.AnswerMark
import com.kintmin.presentation.ui.ear_training.melody_dictation_test.solfegeOf

/** 박자 한 칸의 한 음. */
@Composable
internal fun NoteCellView(
    step: Int,
    mark: AnswerMark,
    isGiven: Boolean,
    isBeat: Boolean,
    isClosed: Boolean,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.extraSmall
    val isFilled = mark == AnswerMark.CHOSEN || mark == AnswerMark.HIT
    val fill = when {
        isGiven -> colorScheme.onSurface
        isFilled -> colorScheme.tertiary
        isClosed -> colorScheme.background
        isBeat -> colorScheme.surfaceContainerHighest
        else -> colorScheme.surface
    }
    val decorated = Modifier.padding(1.dp).background(fill, shape)
    Box(
        modifier = modifier.then(
            when {
                mark == AnswerMark.MISSED -> decorated.border(2.dp, colorScheme.tertiary, shape)
                mark == AnswerMark.WRONG -> decorated.border(2.dp, JellyTubeTheme.colors.destructiveContent, shape)
                isFilled || isClosed -> decorated
                else -> decorated.border(1.dp, colorScheme.outline, shape)
            },
        ),
        contentAlignment = Alignment.Center,
    ) {
        if (mark == AnswerMark.WRONG) {
            Icon(
                modifier = Modifier.size(20.dp),
                imageVector = Icons.Rounded.Close,
                contentDescription = null,
                tint = JellyTubeTheme.colors.destructiveContent,
            )
        } else if (mark != AnswerMark.IDLE) {
            Text(
                text = solfegeOf(step),
                style = MaterialTheme.typography.labelLarge,
                color = when {
                    isGiven -> colorScheme.surface
                    isFilled -> colorScheme.onTertiary
                    else -> colorScheme.tertiary
                },
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Preview
@Composable
private fun NoteCellViewPreview() {
    JellyTubeTheme {
        NoteCellView(
            modifier = Modifier.size(40.dp),
            step = 2,
            mark = AnswerMark.MISSED,
            isGiven = false,
            isBeat = true,
            isClosed = false,
        )
    }
}
