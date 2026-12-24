package com.kintmin.presentation.ui.ear_training

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.PitchTest
import com.kintmin.presentation.component.core.list.ActionRow
import com.kintmin.presentation.component.core.list.ActionRowNavigateIcon
import com.kintmin.presentation.component.core.list.SectionHeader
import com.kintmin.presentation.component.core.top_app_bar.DetailTopAppBar

@Composable
fun EarTrainingScreen(navigateToBack: () -> Unit, navigateToPitchTest: (PitchTest) -> Unit) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = { DetailTopAppBar(title = "음감 테스트", onClickBack = navigateToBack) },
    ) { innerPadding ->
        Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(innerPadding)) {
            PitchTest.entries.groupBy { it.senseName }.entries.forEachIndexed { index, (senseName, tests) ->
                SectionHeader(text = senseName, showDivider = index > 0)
                tests.forEach { test ->
                    ActionRow(
                        title = test.amountName,
                        description = test.summary,
                        onClick = { navigateToPitchTest(test) },
                        trailing = { ActionRowNavigateIcon(contentDescription = null) },
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun EarTrainingScreenPreview() {
    JellyTubeTheme { EarTrainingScreen(navigateToBack = {}, navigateToPitchTest = {}) }
}
