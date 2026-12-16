package com.kintmin.presentation.ui.listening_mode.chrome

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBackIosNew
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.designsystem.theme.PillShape
import com.kintmin.presentation.designsystem.theme.screenHorizontalMargin
import com.kintmin.presentation.ui.listening_mode.glass.GlassPlate
import com.kintmin.presentation.ui.listening_mode.glass.GlassPlateRegistry
import com.kintmin.presentation.ui.listening_mode.glass.rememberGlassPlateRegistry

internal val GLASS_BUTTON_HEIGHT = 48.dp

@Composable
fun ListeningModeChromeView(
    glassRegistry: GlassPlateRegistry,
    onClickBack: () -> Unit,
    onClickEdit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        GlassButton(
            registry = glassRegistry,
            key = "chrome-back",
            onClick = onClickBack,
            modifier = Modifier.align(Alignment.TopStart).padding(12.dp).size(GLASS_BUTTON_HEIGHT),
        ) {
            Icon(
                imageVector = Icons.Rounded.ArrowBackIosNew,
                contentDescription = "뒤로가기",
                tint = JellyTubeTheme.colors.overlayContent,
                modifier = Modifier.size(20.dp),
            )
        }
        GlassButton(
            registry = glassRegistry,
            key = "chrome-edit",
            onClick = onClickEdit,
            modifier = Modifier.align(Alignment.TopEnd).padding(12.dp),
        ) {
            Row(modifier = Modifier.padding(horizontal = screenHorizontalMargin), verticalAlignment = Alignment.CenterVertically) {
                Icon(imageVector = Icons.Rounded.Tune, contentDescription = null, tint = JellyTubeTheme.colors.overlayContent, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = "배치 편집", color = JellyTubeTheme.colors.overlayContent, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
            }
        }
    }
}

/** 표지 위에 뜬 유리 버튼. 조작부와 같은 유리 판이라 이 화면에서 따로 놀지 않는다. */
@Composable
internal fun GlassButton(
    registry: GlassPlateRegistry,
    key: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    GlassPlate(
        registry = registry,
        key = key,
        shape = PillShape,
        modifier = modifier
            .height(GLASS_BUTTON_HEIGHT)
            .clip(PillShape)
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        Box(modifier = Modifier.align(Alignment.Center), contentAlignment = Alignment.Center, content = content)
    }
}

@Preview
@Composable
private fun ListeningModeChromeViewPreview() {
    JellyTubeTheme {
        ListeningModeChromeView(glassRegistry = rememberGlassPlateRegistry(), onClickBack = {}, onClickEdit = {})
    }
}
