package com.kintmin.presentation.ui.music_making

import com.kintmin.domain.melody_studio.model.MelodyAudioLayer
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyMaterial
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore
import kotlinx.datetime.LocalDateTime

data class MelodyProjectsUiState(
    /** 최근에 고친 순. 아직 읽지 않았으면 null. */
    val projectList: List<Project>? = null,
    /** 고르지 않았으면 null. */
    val selectedFilter: Filter? = null,
    val nameDialog: NameDialog? = null,
    val projectToDelete: Project? = null,
) {
    val unfinishedList: List<Project> get() = projectList.orEmpty().filter { it.isUnfinished }

    /** 만드는 중인 것이 없으면 빈 목록 대신 저장한 프로젝트부터 보인다. */
    val filter: Filter get() = selectedFilter ?: if (unfinishedList.isEmpty()) Filter.ALL else Filter.UNFINISHED

    fun listOf(filter: Filter): List<Project> = when (filter) {
        Filter.UNFINISHED -> unfinishedList
        Filter.ALL -> projectList.orEmpty()
    }

    enum class Filter(val label: String) {
        UNFINISHED("만드는 중"),
        ALL("전체"),
    }

    data class Project(
        val id: Int,
        val name: String,
        /** 아직 읽지 않았거나 읽을 수 없으면 null. */
        val score: MelodyScore?,
        /** [score] 를 읽어야 알 수 있다. */
        val playTime: String?,
        val changedTime: LocalDateTime,
        val changedDate: String,
        val isUnfinished: Boolean,
        /** 이 프로젝트로 저장한 곡이 있다. */
        val hasSong: Boolean,
        /** 곡으로 저장하는 중. 읽고 있는 프로젝트를 지우지 못하게 한다. */
        val isSaving: Boolean = false,
    )

    /** [projectId] 가 없으면 새로 만든다. */
    data class NameDialog(val projectId: Int?, val initialName: String)

    companion object {
        fun getMock(): MelodyProjectsUiState {
            val score = MelodyScore(
                layers = listOf(
                    MelodyNoteLayer(MelodyInstrument.LEAD, listOf(64, 67, 69, 67).mapIndexed { i, midi -> MelodyNote(i * 480, 480, midi) }),
                    MelodyNoteLayer(MelodyInstrument.BASS, listOf(MelodyNote(0, 960, 40), MelodyNote(960, 960, 45))),
                    MelodyAudioLayer.initial(MelodyMaterial.AppAudio(1), durationMs = 1_500),
                ),
            )
            val changedTime = LocalDateTime(2026, 1, 1, 0, 0)
            return MelodyProjectsUiState(
                projectList = listOf(
                    Project(1, "새 멜로디 1", score, "00:02", changedTime, "오늘", isUnfinished = true, hasSong = false),
                    Project(2, "비 오는 날", score, "00:02", changedTime, "어제", isUnfinished = true, hasSong = false, isSaving = true),
                    Project(3, "여름밤", score, "00:02", changedTime, "3일 전", isUnfinished = true, hasSong = true),
                    Project(4, "아침 산책", score, "00:02", changedTime, "2주 전", isUnfinished = false, hasSong = true),
                ),
            )
        }
    }
}
