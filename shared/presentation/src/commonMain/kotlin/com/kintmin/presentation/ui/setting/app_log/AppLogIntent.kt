package com.kintmin.presentation.ui.setting.app_log

import com.kintmin.presentation.mvi.ThrottledIntent

sealed interface AppLogIntent {
    data object OnInit : AppLogIntent
    data class OnClickLogDate(val date: String) : AppLogIntent
    data object OnRequestNextPage : AppLogIntent
    data object OnClickShare : AppLogIntent, ThrottledIntent
}
