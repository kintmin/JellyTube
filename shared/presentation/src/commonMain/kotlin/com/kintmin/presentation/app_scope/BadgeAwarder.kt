package com.kintmin.presentation.app_scope

import com.kintmin.domain.ear_training.usecase.AwardBadgesUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** 화면과 무관하게 앱이 떠 있는 동안 이룬 뱃지를 남긴다. 여러 화면의 기록을 함께 보고 정하므로 앱에 하나만 둔다. */
class BadgeAwarder(awardBadgesUseCase: AwardBadgesUseCase, scope: CoroutineScope) {

    init {
        scope.launch { awardBadgesUseCase() }
    }
}
