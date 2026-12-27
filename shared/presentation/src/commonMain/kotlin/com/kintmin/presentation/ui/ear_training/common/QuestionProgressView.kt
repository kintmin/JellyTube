package com.kintmin.presentation.ui.ear_training.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.presentation.component.core.ProgressBar

/** 문제 수를 정해 두고 푸는 화면에서 어디까지 왔는지. [hitCount] 가 null 이면 맞힌 수를 알리지 않는다. */
@Composable
internal fun QuestionProgressView(answeredCount: Int, number: Int, count: Int, hitCount: Int?, modifier: Modifier = Modifier) {
    val text = "${count}문제 중 ${number}번째" + hitCount?.let { ", ${it}개 맞힘" }.orEmpty()
    Column(
        modifier = modifier
            .padding(horizontal = screenHorizontalMargin)
            .padding(top = 12.dp, bottom = 4.dp)
            .clearAndSetSemantics { contentDescription = text },
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        ProgressBar(modifier = Modifier.fillMaxWidth(), progress = answeredCount.toFloat() / count)
        Text(text = text, style = MaterialTheme.typography.labelMedium, color = JellyTubeTheme.colors.contentMuted)
    }
}

@Preview
@Composable
private fun QuestionProgressViewPreview() {
    JellyTubeTheme { QuestionProgressView(answeredCount = 3, number = 4, count = 20, hitCount = 3) }
}
