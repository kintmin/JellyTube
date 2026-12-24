package com.kintmin.presentation.ui.ear_training.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme

/**
 * 지금 무엇을 할 차례인지, 채점했으면 어떻게 됐는지. [isCorrect] 는 채점하기 전이면 null 이다. [spokenDescription] 은 화면
 * 낭독기가 [description] 대신 읽는 글이다.
 */
@Composable
internal fun EarTestStatusView(
    title: String,
    description: String,
    isCorrect: Boolean?,
    modifier: Modifier = Modifier,
    spokenDescription: String = description,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.semantics(mergeDescendants = true) {
                // 문제를 들려주는 동안 바뀌는 제목까지 읽으면 맞힐 음과 겹친다.
                if (isCorrect != null) liveRegion = LiveRegionMode.Polite
            },
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isCorrect != null) {
                Icon(
                    modifier = Modifier.size(28.dp),
                    imageVector = if (isCorrect) Icons.Rounded.CheckCircle else Icons.Rounded.Close,
                    contentDescription = null,
                    tint = if (isCorrect) MaterialTheme.colorScheme.tertiary else JellyTubeTheme.colors.destructiveContent,
                )
            }
            Text(text = title, style = MaterialTheme.typography.headlineSmall)
        }
        Text(
            modifier = Modifier.semantics { contentDescription = spokenDescription },
            text = description,
            style = MaterialTheme.typography.bodyLarge,
            color = JellyTubeTheme.colors.contentSubtle,
        )
    }
}

@Preview
@Composable
private fun EarTestStatusViewPreview() {
    JellyTubeTheme {
        Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
            EarTestStatusView(title = "어떤 음이었나요?", description = "건반 소리는 답을 확인한 뒤에 납니다.", isCorrect = null)
            EarTestStatusView(title = "정답입니다", description = "정답: 레", isCorrect = true)
            EarTestStatusView(title = "틀렸습니다", description = "정답: 레", isCorrect = false)
        }
    }
}
