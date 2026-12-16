package com.kintmin.presentation.platform.device

import com.kintmin.presentation.platform.share.isRingtoneShareSupported
import platform.UIKit.UIDevice

actual val deviceSaveFlow: DeviceSaveFlow =
    if (isRingtoneShareSupported(UIDevice.currentDevice.systemVersion)) {
        DeviceSaveFlow.RingtoneShareSheet
    } else {
        DeviceSaveFlow.RingtoneNeedsNewerOs
    }
