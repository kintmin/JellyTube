package com.kintmin.presentation.component.artwork

import com.kintmin.presentation.component.dialog.DiscardEditedThumbnailDialog
import com.kintmin.presentation.component.JellyTubeDropdownMenu
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.theme.JellyTubeTheme
import com.kintmin.presentation.theme.overlayContent
import com.kintmin.presentation.theme.overlayScrim

/**
 * 눌러서 썸네일을 바꿀 수 있는 아트워크. 크기·모양·바닥색은 [modifier] 가 정한다.
 *
 * **고를 길이 둘 이상이라 늘 메뉴로 연다.** 되돌리기는 고른 사진이 있을 때만 들어온다.
 *
 * [hasEditedThumbnail] 이면 사진 선택과 되돌리기는 꾸민 기록을 버리므로 먼저 묻는다.
 */
@Composable
fun EditableArtwork(
    imageFileFullPath: String?,
    isCustomImage: Boolean,
    hasEditedThumbnail: Boolean,
    onClickPickImage: () -> Unit,
    onClickEditThumbnail: () -> Unit,
    onClickResetImage: () -> Unit,
    modifier: Modifier = Modifier,
    /** 참이면 자르지 않고 [FittedArtwork] 로 그림 전체를 보인다. */
    fitToImage: Boolean = false,
    fitAspectRatio: Float? = null,
) {
    var isMenuExpanded by remember { mutableStateOf(false) }
    var pendingDiscard by remember { mutableStateOf<DiscardAction?>(null) }

    DiscardEditedThumbnailDialog(
        showDialog = pendingDiscard != null,
        result = when (pendingDiscard) {
            DiscardAction.Reset -> "받아온 기본 썸네일로 돌아갑니다."
            else -> "이어서 갤러리에서 사진을 고르면 그 사진이 새 썸네일이 됩니다."
        },
        confirmText = if (pendingDiscard == DiscardAction.Reset) "버리고 되돌리기" else "버리고 고르기",
        onConfirm = {
            val action = pendingDiscard
            pendingDiscard = null
            if (action == DiscardAction.Reset) onClickResetImage() else onClickPickImage()
        },
        onDismiss = { pendingDiscard = null },
    )

    val artworkModifier = modifier
        .clickable { isMenuExpanded = true }
        .semantics { contentDescription = "썸네일 변경" }
    val menuOverlay: @Composable BoxScope.() -> Unit = {
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 12.dp, bottom = 12.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = null,
                modifier = Modifier
                    .size(32.dp)
                    .background(
                        color = overlayScrim,
                        shape = CircleShape,
                    )
                    .padding(6.dp),
                tint = overlayContent,
            )
            JellyTubeDropdownMenu(
                expanded = isMenuExpanded,
                onDismissRequest = { isMenuExpanded = false },
            ) {
                DropdownMenuItem(
                    text = { Text("사진 선택") },
                    onClick = {
                        isMenuExpanded = false
                        if (hasEditedThumbnail) pendingDiscard = DiscardAction.Pick else onClickPickImage()
                    },
                )
                DropdownMenuItem(
                    text = { Text("썸네일 편집") },
                    onClick = {
                        isMenuExpanded = false
                        onClickEditThumbnail()
                    },
                )
                if (isCustomImage) {
                    DropdownMenuItem(
                        text = { Text("기본 썸네일로 되돌리기") },
                        onClick = {
                            isMenuExpanded = false
                            if (hasEditedThumbnail) pendingDiscard = DiscardAction.Reset else onClickResetImage()
                        },
                    )
                }
            }
        }
    }
    if (fitToImage) {
        FittedArtwork(
            imageFileFullPath = imageFileFullPath,
            aspectRatio = fitAspectRatio,
            modifier = artworkModifier,
            overlay = menuOverlay,
        )
    } else {
        AudioArtwork(imageFileFullPath = imageFileFullPath, modifier = artworkModifier, placeholderIconSize = 36.dp, overlay = menuOverlay)
    }
}

private enum class DiscardAction { Pick, Reset }

@Preview
@Composable
private fun EditableArtworkPreview() {
    JellyTubeTheme {
        EditableArtwork(
            imageFileFullPath = null,
            isCustomImage = false,
            hasEditedThumbnail = false,
            onClickPickImage = {},
            onClickEditThumbnail = {},
            onClickResetImage = {},
            modifier = Modifier
                .height(220.dp)
                .background(MaterialTheme.colorScheme.surface),
        )
    }
}
