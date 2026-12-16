package com.kintmin.data.file_share.server

import com.kintmin.data.device.localDeviceName
import com.kintmin.data.file_share.server.advertisement.AdvertisementRegistration
import com.kintmin.data.file_share.server.advertisement.BonjourAdvertiser
import com.kintmin.data.file_share.server.advertisement.BonjourRegistration
import com.kintmin.data.file_share.server.advertisement.toMigrationInstanceName
import com.kintmin.domain.pc_file_share.port.ReceiveKeepAlive
import com.kintmin.domain.user.repository.UserRepository
import com.kintmin.log.AppLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.Foundation.NSTemporaryDirectory
import platform.UIKit.UIApplicationWillEnterForegroundNotification

/** 앱이 서스펜드되면 서버와 광고가 함께 멈춘다. 복귀할 때 되살린다. */
internal fun createIosSharedFileShareServer(
    appLog: AppLog,
    receiveKeepAlive: ReceiveKeepAlive,
    userRepository: UserRepository,
): SharedFileShareServer {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    val server = SharedFileShareServer(
        scope = scope,
        appLog = appLog,
        uploadTempDir = NSTemporaryDirectory(),
        receiveKeepAlive = receiveKeepAlive,
        advertiser = BonjourAdvertiser(
            scope = scope,
            resolveMigrationInstanceName = {
                toMigrationInstanceName(localDeviceName(), userRepository.getUserId().getOrNull())
            },
            register = { serviceType, advertised ->
                BonjourRegistration(scope, appLog, serviceType, advertised).let { AdvertisementRegistration(it::publish, it::stop) }
            },
        ),
        // iOS 곡은 모두 앱 파일이다.
        openDeviceAudio = { null },
    )
    NSNotificationCenter.defaultCenter.addObserverForName(
        name = UIApplicationWillEnterForegroundNotification,
        `object` = null,
        queue = NSOperationQueue.mainQueue,
    ) { _ -> server.resumeAfterSuspension() }
    return server
}
