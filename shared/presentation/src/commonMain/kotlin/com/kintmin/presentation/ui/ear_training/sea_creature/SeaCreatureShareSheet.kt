package com.kintmin.presentation.ui.ear_training.sea_creature

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.AchievementStatus
import com.kintmin.domain.ear_training.model.SeaCreatureGrowth
import com.kintmin.presentation.component.core.JellyTubeBottomSheet
import com.kintmin.presentation.component.core.keepScrollInsideSheet
import com.kintmin.presentation.extension.lengthText
import com.kintmin.presentation.extension.text
import com.kintmin.presentation.layout.isLandscapeWindow
import com.kintmin.presentation.platform.image.encodeThumbnailImage
import com.kintmin.presentation.platform.rememberToaster
import com.kintmin.presentation.platform.share.rememberImageSharer
import kotlinx.coroutines.launch

/** 보낼 그림을 먼저 보여 주고, 보이는 그대로 보낸다. */
@Composable
internal fun SeaCreatureShareSheet(growth: SeaCreatureGrowth, achievements: AchievementStatus, onDismissRequest: () -> Unit) {
    val imageSharer = rememberImageSharer()
    val toaster = rememberToaster()
    val scope = rememberCoroutineScope()
    val layer = rememberGraphicsLayer()
    var isPreparing by remember { mutableStateOf(false) }

    JellyTubeBottomSheet(onDismissRequest = onDismissRequest) {
        SeaCreatureShareView(
            growth = growth,
            achievements = achievements,
            layer = layer,
            isPreparing = isPreparing,
            onClickShare = {
                isPreparing = true
                scope.launch {
                    val image = encodeThumbnailImage(layer.toImageBitmap(), lossless = true)
                    val title = "${growth.creature.text.name} ${lengthText(growth.lengthMillimeters)}"
                    if (image == null || !imageSharer.share(image, title)) toaster.show("그림을 공유할 수 없습니다.")
                    isPreparing = false
                }
            },
        )
    }
}

@Composable
internal fun SeaCreatureShareView(
    growth: SeaCreatureGrowth,
    achievements: AchievementStatus,
    layer: GraphicsLayer,
    isPreparing: Boolean,
    onClickShare: () -> Unit,
) {
    val image = @Composable { modifier: Modifier ->
        SeaCreatureShareImage(
            modifier = modifier.clip(MaterialTheme.shapes.large),
            growth = growth,
            achievements = achievements,
            layer = layer,
        )
    }
    val shareButton = @Composable { modifier: Modifier ->
        Button(modifier = modifier.heightIn(min = 48.dp), enabled = !isPreparing, onClick = onClickShare) { Text("이미지로 공유") }
    }
    val contentModifier = Modifier
        .fillMaxWidth()
        .keepScrollInsideSheet()
        .verticalScroll(rememberScrollState())
        .padding(start = 24.dp, end = 24.dp, bottom = 16.dp)
    if (isLandscapeWindow()) {
        Row(
            modifier = contentModifier,
            horizontalArrangement = Arrangement.spacedBy(32.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            image(Modifier.height(240.dp))
            shareButton(Modifier.weight(1f))
        }
    } else {
        Column(
            modifier = contentModifier,
            verticalArrangement = Arrangement.spacedBy(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            image(Modifier.widthIn(max = 300.dp).fillMaxWidth())
            shareButton(Modifier.fillMaxWidth())
        }
    }
}

@Preview
@Composable
private fun SeaCreatureShareSheetPreview() {
    JellyTubeTheme {
        SeaCreatureShareSheet(
            growth = SeaCreatureGrowth(lengthMillimeters = 420),
            achievements = previewAchievements,
            onDismissRequest = {},
        )
    }
}

@Preview
@Composable
private fun SeaCreatureShareViewPreview() {
    JellyTubeTheme {
        SeaCreatureShareView(
            growth = SeaCreatureGrowth(lengthMillimeters = 420),
            achievements = previewAchievements,
            layer = rememberGraphicsLayer(),
            isPreparing = false,
            onClickShare = {},
        )
    }
}
