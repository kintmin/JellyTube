package com.kintmin.presentation.ui.thumbnail_edit

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.kintmin.domain.audio_media.usecase.ResetAudioMediaImageUseCase
import com.kintmin.domain.playlist.usecase.ResetPlaylistImageUseCase
import com.kintmin.domain.thumbnail_edit.model.GalleryPermissionDenied
import com.kintmin.domain.thumbnail_edit.model.ThumbnailEditDocument
import com.kintmin.domain.thumbnail_edit.model.ThumbnailEditSession
import com.kintmin.domain.thumbnail_edit.model.ThumbnailEditTarget
import com.kintmin.domain.thumbnail_edit.model.ThumbnailImageLayer
import com.kintmin.domain.thumbnail_edit.model.ThumbnailLayerBlend
import com.kintmin.domain.thumbnail_edit.model.ThumbnailRect
import com.kintmin.domain.thumbnail_edit.model.ThumbnailStroke
import com.kintmin.domain.thumbnail_edit.usecase.ApplyThumbnailEditUseCase
import com.kintmin.domain.thumbnail_edit.usecase.FetchThumbnailEditSessionUseCase
import com.kintmin.domain.thumbnail_edit.usecase.ImportThumbnailImageUseCase
import com.kintmin.domain.thumbnail_edit.usecase.SaveThumbnailEditDraftUseCase
import com.kintmin.domain.thumbnail_edit.usecase.SaveThumbnailToGalleryUseCase
import com.kintmin.presentation.mvi.collectIntents
import com.kintmin.presentation.platform.image.EncodedThumbnailImage
import com.kintmin.presentation.platform.image.decodeThumbnailImage
import com.kintmin.presentation.platform.image.decodeThumbnailImageBytes
import com.kintmin.presentation.platform.image.encodeThumbnailImage
import com.kintmin.presentation.ui.thumbnail_edit.tool.ThumbnailColorTarget
import com.kintmin.presentation.ui.thumbnail_edit.canvas.renderThumbnailDocument
import com.kintmin.presentation.ui.thumbnail_edit.navigation.ThumbnailEditScreenRoute
import com.kintmin.presentation.ui.thumbnail_edit.navigation.thumbnailEditTypeMap
import androidx.compose.ui.graphics.ImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ThumbnailEditViewModel constructor(
    savedStateHandle: SavedStateHandle,
    private val fetchThumbnailEditSessionUseCase: FetchThumbnailEditSessionUseCase,
    private val applyThumbnailEditUseCase: ApplyThumbnailEditUseCase,
    private val importThumbnailImageUseCase: ImportThumbnailImageUseCase,
    private val saveThumbnailEditDraftUseCase: SaveThumbnailEditDraftUseCase,
    private val saveThumbnailToGalleryUseCase: SaveThumbnailToGalleryUseCase,
    private val resetAudioMediaImageUseCase: ResetAudioMediaImageUseCase,
    private val resetPlaylistImageUseCase: ResetPlaylistImageUseCase,
) : ViewModel() {

    private val route = savedStateHandle.toRoute<ThumbnailEditScreenRoute>(thumbnailEditTypeMap)

    private val _uiState = MutableStateFlow(
        ThumbnailEditUiState.initial().copy(isPlaylist = route.target.target == ThumbnailEditTarget.Playlist)
    )
    val uiState: StateFlow<ThumbnailEditUiState> = _uiState.asStateFlow()

    private val _eventChannel = Channel<ThumbnailEditEvent>(Channel.BUFFERED)
    val eventFlow: Flow<ThumbnailEditEvent> = _eventChannel.receiveAsFlow()

    private val intents = Channel<ThumbnailEditIntent>(Channel.UNLIMITED)

    private var history = ThumbnailEditHistory()

    /** 불러왔거나 임시 저장한 문서. 지금 문서가 이것과 다르면 나갈 때 잃을 것이 있다. */
    private var loadedDocument: ThumbnailEditDocument? = null

    init {
        intents.collectIntents(viewModelScope, ::handleIntent)
        loadSession()
    }

    fun sendIntent(intent: ThumbnailEditIntent) {
        intents.trySend(intent)
    }

    private fun handleIntent(intent: ThumbnailEditIntent) {
        when (intent) {
            ThumbnailEditIntent.OnClickSave -> save()

            is ThumbnailEditIntent.OnSaveDraft -> saveDraft(intent.isExiting)

            ThumbnailEditIntent.OnClickSaveToDevice -> saveToDevice()

            ThumbnailEditIntent.OnConfirmRevert -> revert()

            is ThumbnailEditIntent.OnClickTool -> _uiState.update { it.clickTool(intent.tool) }

            ThumbnailEditIntent.OnClickMove -> _uiState.update { it.clickMove() }

            ThumbnailEditIntent.OnStylusDetected -> _uiState.update { it.detectStylus() }

            ThumbnailEditIntent.OnToggleStylusOnly -> _uiState.update { it.toggleStylusOnly() }

            ThumbnailEditIntent.OnTouchCanvas -> _uiState.update { it.touchCanvas() }

            is ThumbnailEditIntent.OnCropped -> editDocument { document ->
                document.cropTo(
                    left = intent.left,
                    top = intent.top,
                    right = intent.right,
                    bottom = intent.bottom,
                )
            }

            ThumbnailEditIntent.OnStrokeBlocked -> viewModelScope.launch {
                _eventChannel.send(
                    ThumbnailEditEvent.ShowToast("꾸밀 수 있는 양을 다 썼습니다. 되돌리기로 줄여 주세요.")
                )
            }

            is ThumbnailEditIntent.OnPenStrokeDrawn -> {
                val style = _uiState.value.penStyle
                val before = _uiState.value.document
                editDocument { document ->
                    document.addPenStroke(
                        ThumbnailStroke.Pen(
                            points = intent.points,
                            widthPx = style.widthPx,
                            colorArgb = style.colorArgb,
                            opacity = style.opacity,
                        )
                    )
                }
                if (_uiState.value.document != before) {
                    _uiState.update { it.withRecentColor(style.colorArgb) }
                }
            }

            is ThumbnailEditIntent.OnEraseStrokeDrawn -> editDocument { document ->
                document.eraseOnPen(
                    ThumbnailStroke.Erase(
                        points = intent.points,
                        widthPx = _uiState.value.eraserStyle.widthPx,
                    )
                )
            }

            is ThumbnailEditIntent.OnChangePenStyle -> _uiState.update { it.copy(penStyle = intent.style) }

            is ThumbnailEditIntent.OnChangeEraserStyle -> _uiState.update { it.copy(eraserStyle = intent.style) }

            is ThumbnailEditIntent.OnSelectLayer -> _uiState.update { it.selectLayer(intent.index) }

            ThumbnailEditIntent.OnSelectBackground -> _uiState.update { it.selectBackground() }

            is ThumbnailEditIntent.OnChangeBackgroundColor -> changeBackgroundColor(intent.argb)

            ThumbnailEditIntent.OnFinishBackgroundColorChange -> finishBackgroundColorChange()

            ThumbnailEditIntent.OnTogglePenPalette ->
                _uiState.update { it.copy(isPenPaletteOpen = !it.isPenPaletteOpen) }

            is ThumbnailEditIntent.OnToggleEyedropper -> _uiState.update { it.toggleEyedropper(intent.target) }

            is ThumbnailEditIntent.OnColorPicked -> pickColor(intent.argb)

            ThumbnailEditIntent.OnClickAddImage -> viewModelScope.launch {
                _eventChannel.send(
                    if (_uiState.value.document.canAddImageLayer) ThumbnailEditEvent.OpenImagePicker
                    else imageLimitToast()
                )
            }

            is ThumbnailEditIntent.OnPickImage -> importImage(intent.imageData)

            is ThumbnailEditIntent.OnLayerTransformed -> editDocument { document ->
                val layer = document.imageLayers.getOrNull(intent.index) ?: return@editDocument document
                document.replaceImageLayer(index = intent.index, layer = layer.copy(dstRect = intent.dstRect))
            }

            is ThumbnailEditIntent.OnChangeLayer -> editDocument { document ->
                document.replaceImageLayer(index = intent.index, layer = intent.layer)
            }

            is ThumbnailEditIntent.OnSlideLayer -> editDocument(isGesture = true) { document ->
                document.replaceImageLayer(index = intent.index, layer = intent.layer)
            }

            ThumbnailEditIntent.OnFinishSlideLayer -> history.endGesture()

            is ThumbnailEditIntent.OnDeleteLayer -> {
                // 없는 자리를 가리킨 채로 두면 설정 패널이 엉뚱한 레이어를 고친다.
                _uiState.update { it.copy(selectedLayerIndex = null) }
                editDocument { document -> document.removeImageLayer(intent.index) }
            }

            is ThumbnailEditIntent.OnMoveLayer -> {
                val before = _uiState.value.document
                editDocument { document -> document.moveImageLayer(from = intent.from, to = intent.to) }
                // 자리가 바뀌었으면 고른 것도 따라간다.
                if (_uiState.value.document != before) {
                    _uiState.update { it.copy(selectedLayerIndex = intent.to) }
                }
            }

            ThumbnailEditIntent.OnClickUndo -> undo()

            ThumbnailEditIntent.OnClickRedo -> redo()
        }
    }

    /**
     * 고른 그림을 레이어로 들인다.
     *
     * 읽은 뒤 **무손실로 다시 담아** 보관한다 — 투명한 자리를 지키고, 레이어를 옮길 때마다
     * 손실이 쌓이지 않게 한다. 보관하는 크기는 캔버스 상한과 같아 확대해도 흐려지지 않는다.
     */
    private fun importImage(imageData: ByteArray) {
        if (_uiState.value.isLoading) return
        if (!_uiState.value.document.canAddImageLayer) {
            viewModelScope.launch { _eventChannel.send(imageLimitToast()) }
            return
        }

        val startedHistory = history
        viewModelScope.launch {
            val bitmap = decodeThumbnailImageBytes(
                imageData = imageData,
                maxSidePx = ThumbnailEditDocument.MAX_SIDE_PX,
            )
            val encoded = bitmap?.let { encodeThumbnailImage(bitmap = it, lossless = true) }
            if (bitmap == null || encoded == null) {
                _eventChannel.send(ThumbnailEditEvent.ShowToast("그림을 읽을 수 없습니다."))
                return@launch
            }

            importThumbnailImageUseCase(imageData = encoded.bytes, ext = encoded.ext)
                .onFailure { _eventChannel.send(ThumbnailEditEvent.ShowToast("그림을 들여오지 못했습니다.")) }
                .onSuccess { imported ->
                    // 들이는 사이 원본으로 되돌렸으면 버린다. 되돌린 문서에 지운 편집이 다시 붙는다.
                    if (history !== startedHistory) return@launch
                    _uiState.update { it.copy(images = it.images + (imported.fileNameWithExt to bitmap)) }
                    editDocument { document ->
                        document.addImageLayer(
                            document.placedLayer(
                                imageFileNameWithExt = imported.fileNameWithExt,
                                imageWidthPx = bitmap.width,
                                imageHeightPx = bitmap.height,
                            )
                        )
                    }
                    _uiState.update { it.selectLayer(it.document.imageLayers.lastIndex) }
                }
        }
    }

    private fun imageLimitToast() = ThumbnailEditEvent.ShowToast(
        "그림은 ${ThumbnailEditDocument.MAX_IMAGE_LAYER_COUNT}장까지 넣을 수 있습니다."
    )

    /** 캔버스 가운데에 원래 비율대로 놓는다. 너무 크면 손댈 자리가 없어 캔버스의 일부만 차지한다. */
    private fun ThumbnailEditDocument.placedLayer(
        imageFileNameWithExt: String,
        imageWidthPx: Int,
        imageHeightPx: Int,
    ): ThumbnailImageLayer {
        // 가로로 긴 그림이든 세로로 긴 그림이든 캔버스 안에 들어오게 맞춘다.
        val scale = minOf(
            canvasWidthPx.toFloat() / imageWidthPx,
            canvasHeightPx.toFloat() / imageHeightPx,
        ) * PLACED_LAYER_RATIO
        val width = imageWidthPx * scale
        val height = imageHeightPx * scale
        val left = (canvasWidthPx - width) / 2f
        val top = (canvasHeightPx - height) / 2f

        return ThumbnailImageLayer(
            imageFileNameWithExt = imageFileNameWithExt,
            isBase = false,
            dstRect = ThumbnailRect(
                left = left,
                top = top,
                right = left + width,
                bottom = top + height,
            ),
            rotationDeg = 0f,
            opacity = 1f,
            blend = ThumbnailLayerBlend.Normal,
        )
    }

    /**
     * 문서를 바꾸고 되돌릴 자리를 남긴다. 바뀐 것이 없으면 기록하지 않는다.
     * [isGesture] 이면 끝날 때까지의 변경이 한 단계로 묶인다.
     * 불러오는 중에는 받지 않는다. 원본으로 되돌리며 지운 문서가 되돌릴 자리로 남는다.
     */
    private fun editDocument(
        isGesture: Boolean = false,
        transform: (ThumbnailEditDocument) -> ThumbnailEditDocument,
    ) {
        if (_uiState.value.isLoading) return
        val current = _uiState.value.document
        val next = transform(current)
        if (next == current) return

        if (isGesture) history.recordOnce(current) else history.record(current)
        applyDocument(next)
    }

    private fun changeBackgroundColor(argb: Int) {
        if (_uiState.value.isLoading) return
        val current = _uiState.value.document
        // 바탕이 투명하면 jpg 로 담길 때 검게 변한다. 팔레트가 무엇을 주든 불투명으로 둔다.
        val next = current.withBackground(argb or ThumbnailEditDocument.OPAQUE_BLACK_ARGB)
        if (next == current) return

        history.recordOnce(current)
        applyDocument(next)
    }

    private fun finishBackgroundColorChange() {
        history.endGesture()
        _uiState.update { it.withRecentColor(it.document.backgroundArgb) }
    }

    private fun pickColor(argb: Int) {
        when (_uiState.value.colorPickTarget) {
            ThumbnailColorTarget.Pen -> _uiState.update {
                it.copy(penStyle = it.penStyle.copy(colorArgb = argb), colorPickTarget = null)
            }

            ThumbnailColorTarget.Background -> {
                changeBackgroundColor(argb)
                _uiState.update { it.copy(colorPickTarget = null) }
                finishBackgroundColorChange()
            }

            null -> Unit
        }
    }

    private fun undo() {
        restoreDocument(history.undo(_uiState.value.document) ?: return)
    }

    private fun redo() {
        restoreDocument(history.redo(_uiState.value.document) ?: return)
    }

    private fun restoreDocument(document: ThumbnailEditDocument) {
        _uiState.update { it.withRestoredDocument(document) }
        applyDocument(document)
    }

    private fun applyDocument(document: ThumbnailEditDocument) {
        _uiState.update {
            it.copy(
                document = document,
                canUndo = history.canUndo,
                canRedo = history.canRedo,
                isDirty = document != loadedDocument,
            )
        }
    }

    private fun loadSession() {
        viewModelScope.launch {
            fetchThumbnailEditSessionUseCase(target = route.target.target, targetId = route.targetId)
                .onFailure { _eventChannel.send(ThumbnailEditEvent.ShowToast("썸네일을 열 수 없습니다.")) }
                .onSuccess { session ->
                    val images = session.decodeImages()
                    val document = session.document ?: session.newDocument(images)
                    loadedDocument = document
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            document = document,
                            images = images,
                            hasSavedChange = session.document != null || session.isCustomImage,
                            canRestoreOriginal = session.canRestoreOriginal,
                        )
                    }
                }
        }
    }

    /**
     * 꾸민 결과를 굽고 저장한다. 저장 중에는 다시 받지 않는다 — 수 초가 걸리는 일은 연타 거르기로
     * 막히지 않는다.
     */
    private fun save() {
        val state = _uiState.value
        if (!state.canSave) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }

            val encoded = state.renderImage(lossless = false)
            if (encoded == null) {
                _uiState.update { it.copy(isSaving = false) }
                _eventChannel.send(ThumbnailEditEvent.ShowToast("썸네일을 만들지 못했습니다."))
                return@launch
            }

            applyThumbnailEditUseCase(
                target = route.target.target,
                targetId = route.targetId,
                document = state.document,
                imageData = encoded.bytes,
                imageExt = encoded.ext,
            )
                .onSuccess { _eventChannel.send(ThumbnailEditEvent.NavigateToBack) }
                .onFailure {
                    _uiState.update { state -> state.copy(isSaving = false) }
                    _eventChannel.send(ThumbnailEditEvent.ShowToast("썸네일을 저장하지 못했습니다."))
                }
        }
    }

    // 2048px 까지 그리는 일이라 메인 스레드에서 하면 화면이 멈춘다.
    private suspend fun ThumbnailEditUiState.renderImage(lossless: Boolean): EncodedThumbnailImage? =
        withContext(Dispatchers.Default) {
            encodeThumbnailImage(
                bitmap = renderThumbnailDocument(document = document, images = images),
                lossless = lossless,
            )
        }

    private fun saveDraft(isExiting: Boolean) {
        val state = _uiState.value
        if (!state.canSaveDraft) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            saveThumbnailEditDraftUseCase(
                target = route.target.target,
                targetId = route.targetId,
                document = state.document,
            )
                .onSuccess {
                    loadedDocument = state.document
                    _eventChannel.send(ThumbnailEditEvent.ShowToast("임시 저장했습니다. 보이는 썸네일은 그대로입니다."))
                    if (isExiting) {
                        _eventChannel.send(ThumbnailEditEvent.NavigateToBack)
                    } else {
                        _uiState.update {
                            it.copy(isSaving = false, hasSavedChange = true, isDirty = it.document != loadedDocument)
                        }
                    }
                }
                .onFailure {
                    _uiState.update { it.copy(isSaving = false) }
                    _eventChannel.send(ThumbnailEditEvent.ShowToast("임시 저장하지 못했습니다."))
                }
        }
    }

    private fun saveToDevice() {
        val state = _uiState.value
        if (!state.canSave) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSavingToDevice = true) }
            val encoded = state.renderImage(lossless = true)
            val message = if (encoded == null) {
                "썸네일을 만들지 못했습니다."
            } else {
                saveThumbnailToGalleryUseCase(imageData = encoded.bytes, ext = encoded.ext).fold(
                    onSuccess = { "기기의 사진에 저장했습니다." },
                    onFailure = {
                        (it as? GalleryPermissionDenied)?.message
                            ?: "기기에 저장하지 못했습니다. 저장 공간을 확인하고 다시 시도해 주세요."
                    },
                )
            }
            _uiState.update { it.copy(isSavingToDevice = false) }
            _eventChannel.send(ThumbnailEditEvent.ShowToast(message))
        }
    }

    private fun revert() {
        if (!_uiState.value.canRevert) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            when (route.target.target) {
                ThumbnailEditTarget.AudioMedia -> resetAudioMediaImageUseCase(route.targetId)
                ThumbnailEditTarget.Playlist -> resetPlaylistImageUseCase(route.targetId)
            }
                .onSuccess {
                    history = ThumbnailEditHistory()
                    _uiState.update {
                        it.copy(
                            isLoading = true,
                            isSaving = false,
                            isDirty = false,
                            canUndo = false,
                            canRedo = false,
                            selectedLayerIndex = null,
                        )
                    }
                    _eventChannel.send(ThumbnailEditEvent.ShowToast("원본으로 되돌렸습니다."))
                    loadSession()
                }
                .onFailure {
                    _uiState.update { it.copy(isSaving = false) }
                    _eventChannel.send(ThumbnailEditEvent.ShowToast("원본으로 되돌리지 못했습니다."))
                }
        }
    }

    private suspend fun ThumbnailEditSession.decodeImages(): Map<String, ImageBitmap> =
        imageFullPaths.mapNotNull { (fileName, fullPath) ->
            decodeThumbnailImage(
                imageFileFullPath = fullPath,
                maxSidePx = ThumbnailEditDocument.MAX_SIDE_PX,
            )?.let { fileName to it }
        }.toMap()

    /** 꾸민 적이 없을 때. 받아온 그림을 읽어 봐야 캔버스 크기를 정할 수 있다. */
    private fun ThumbnailEditSession.newDocument(images: Map<String, ImageBitmap>): ThumbnailEditDocument {
        val fileName = baseImageFileNameWithExt ?: return ThumbnailEditDocument.empty()
        val baseImage = images[fileName] ?: return ThumbnailEditDocument.empty()
        return ThumbnailEditDocument.fromBaseImage(
            imageFileNameWithExt = fileName,
            imageWidthPx = baseImage.width,
            imageHeightPx = baseImage.height,
        )
    }

    private companion object {

        /** 들여온 그림이 캔버스에서 차지할 크기. 가장자리가 남아 있어야 잡고 옮길 수 있다. */
        const val PLACED_LAYER_RATIO = 0.6f
    }
}
