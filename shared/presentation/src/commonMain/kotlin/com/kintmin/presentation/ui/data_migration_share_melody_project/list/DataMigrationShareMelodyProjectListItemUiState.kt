package com.kintmin.presentation.ui.data_migration_share_melody_project.list

import com.kintmin.domain.melody_studio.model.MelodyProjectSummary
import com.kintmin.presentation.extension.relativeDateLabel
import kotlinx.datetime.LocalDate

data class DataMigrationShareMelodyProjectListItemUiState(
    val id: Int,
    val name: String,
    val changedDate: String,
    val isChecked: Boolean,
) {
    companion object {
        fun getMock(index: Int = 1) = DataMigrationShareMelodyProjectListItemUiState(
            id = index,
            name = "새 멜로디 $index",
            changedDate = "${index + 1}일 전",
            isChecked = index % 2 == 0,
        )

        fun getMockList() = List(4) { index -> getMock(index) }
    }
}

internal fun MelodyProjectSummary.toDataMigrationShareMelodyProjectListItemUiState(isChecked: Boolean, today: LocalDate) =
    DataMigrationShareMelodyProjectListItemUiState(
        id = id,
        name = name,
        changedDate = relativeDateLabel(changedTime.date, today),
        isChecked = isChecked,
    )
