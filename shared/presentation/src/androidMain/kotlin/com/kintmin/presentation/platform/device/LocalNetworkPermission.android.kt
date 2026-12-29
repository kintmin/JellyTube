package com.kintmin.presentation.platform.device

/** targetSdk 37 부터는 Android 도 `ACCESS_LOCAL_NETWORK` 허용을 받아야 한다. */
actual val requiresLocalNetworkPermission: Boolean = false
