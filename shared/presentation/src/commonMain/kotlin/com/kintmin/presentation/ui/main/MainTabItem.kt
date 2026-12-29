package com.kintmin.presentation.ui.main

import com.kintmin.domain.edition.rule.EditionFeatures
import kotlinx.serialization.Serializable

@Serializable
enum class MainTabItem {
    Search,
    Playlist,
    AddAudio,
    MusicMaking,
    MusicLab,
}

/** 탭 막대에 보이는 탭. 유튜브 탭은 출시 버전에 따라 없다. */
val visibleMainTabItems: List<MainTabItem> =
    MainTabItem.entries.filter { it != MainTabItem.Search || EditionFeatures.YOUTUBE }
