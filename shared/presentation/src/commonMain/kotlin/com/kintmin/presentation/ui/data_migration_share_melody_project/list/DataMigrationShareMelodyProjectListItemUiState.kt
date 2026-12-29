package com.kintmin.presentation.ui.data_migration_share_melody_project.list

import com.kintmin.domain.melody_studio.model.MelodyProjectSummary
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.presentation.extension.relativeDateLabel
import com.kintmin.presentation.extension.to_hh_colon_mm_colon_ss
import kotlinx.datetime.LocalDate
import kotlin.time.Duration.Companion.milliseconds

data class DataMigrationShareMelodyProjectListItemUiState(
    val id: Int,
    val name: String,
    val changedDate: String,
    /** 아직 읽지 않았거나 읽을 수 없으면 null. */
    val score: MelodyScore?,
    /** 읽어 봤지만 읽을 수 없다. 보내도 담기지 않으므로 고르지 못한다. */
    val isUnreadable: Boolean,
    val isChecked: Boolean,
) {
    val playTime: String? get() = score?.endMs?.milliseconds?.to_hh_colon_mm_colon_ss()

    companion object {
        fun getMock(index: Int = 1) = DataMigrationShareMelodyProjectListItemUiState(
            id = index,
            name = "새 멜로디 $index",
            changedDate = "${index + 1}일 전",
            score = null,
            isUnreadable = index == 3,
            isChecked = index % 2 == 0,
        )

        fun getMockList() = List(4) { index -> getMock(index) }
    }
}

internal fun MelodyProjectSummary.toDataMigrationShareMelodyProjectListItemUiState(
    score: MelodyScore?,
    isUnreadable: Boolean,
    isChecked: Boolean,
    today: LocalDate,
) =
    DataMigrationShareMelodyProjectListItemUiState(
        id = id,
        name = name,
        changedDate = relativeDateLabel(changedTime.date, today),
        score = score,
        isUnreadable = isUnreadable,
        isChecked = isChecked,
    )
