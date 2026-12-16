package com.kintmin.presentation.component.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.theme.JellyTubeTheme
import com.kintmin.presentation.ui.setting.data_migration_receive.DataMigrationFailureItem

/** 실패한 곡을 다시 하면 받을 수 있는 쪽과 다시 해도 받을 수 없는 쪽으로 나눠 보인다. 무엇을 다시 해 볼지가 거기서 갈린다. */
@Composable
fun FailureListView(failures: List<DataMigrationFailureItem>) {
    val (retryable, permanent) = failures.partition { it.isRetryable }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        FailureGroup("다시 하면 받을 수 있는 곡 ${retryable.size}곡", retryable)
        FailureGroup("다시 해도 받을 수 없는 곡 ${permanent.size}곡", permanent)
    }
}

@Composable
private fun FailureGroup(title: String, failures: List<DataMigrationFailureItem>) {
    if (failures.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        failures.forEach { failure ->
            Column {
                Text(failure.audioMediaName, style = MaterialTheme.typography.bodyMedium)
                Text(failure.reason, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Preview
@Composable
private fun FailureListViewPreview() {
    JellyTubeTheme {
        FailureListView(
            listOf(
                DataMigrationFailureItem("밤편지", "네트워크 연결 문제", isRetryable = true),
                DataMigrationFailureItem("[Private video]", "비공개 영상", isRetryable = false),
                DataMigrationFailureItem("커버곡", "저작권 신고로 내려간 영상", isRetryable = false),
            ),
        )
    }
}
