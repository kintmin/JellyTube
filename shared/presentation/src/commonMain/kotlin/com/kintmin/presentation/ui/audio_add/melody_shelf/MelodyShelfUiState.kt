package com.kintmin.presentation.ui.audio_add.melody_shelf

import com.kintmin.domain.melody_studio.model.MelodyScore

data class MelodyShelfUiState(
    val projectList: List<Project> = emptyList(),
    val nameDialog: NameDialog? = null,
    val projectToDelete: Project? = null,
) {
    data class Project(
        val id: Int,
        val name: String,
        val score: MelodyScore,
        val playTime: String,
        val changedDate: String,
        /** 곡으로 저장하는 중. 읽고 있는 프로젝트를 지우지 못하게 한다. */
        val isSaving: Boolean = false,
    )

    /** [projectId] 가 없으면 새로 만든다. */
    data class NameDialog(val projectId: Int?, val initialName: String)
}
