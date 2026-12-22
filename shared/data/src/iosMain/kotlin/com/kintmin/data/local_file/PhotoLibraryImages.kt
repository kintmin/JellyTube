package com.kintmin.data.local_file

import com.kintmin.domain.thumbnail_edit.model.GalleryPermissionDenied
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.Foundation.NSData
import platform.Photos.PHAccessLevelAddOnly
import platform.Photos.PHAssetCreationRequest
import platform.Photos.PHAssetResourceTypePhoto
import platform.Photos.PHAuthorizationStatusAuthorized
import platform.Photos.PHAuthorizationStatusLimited
import platform.Photos.PHPhotoLibrary
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** 읽기까지 묻지 않고 추가 권한만 요청한다. 이미 정한 뒤에는 창 없이 그 답이 바로 온다. */
internal suspend fun addToPhotoLibrary(image: NSData) {
    val status = suspendCancellableCoroutine { continuation ->
        PHPhotoLibrary.requestAuthorizationForAccessLevel(PHAccessLevelAddOnly) { continuation.resume(it) }
    }
    if (status != PHAuthorizationStatusAuthorized && status != PHAuthorizationStatusLimited) {
        throw GalleryPermissionDenied()
    }

    suspendCancellableCoroutine { continuation ->
        PHPhotoLibrary.sharedPhotoLibrary().performChanges(
            changeBlock = {
                PHAssetCreationRequest.creationRequestForAsset()
                    .addResourceWithType(PHAssetResourceTypePhoto, data = image, options = null)
            },
            completionHandler = { isSaved, error ->
                if (isSaved) {
                    continuation.resume(Unit)
                } else {
                    continuation.resumeWithException(
                        IllegalStateException(error?.localizedDescription ?: "사진을 추가할 수 없습니다.")
                    )
                }
            },
        )
    }
}
