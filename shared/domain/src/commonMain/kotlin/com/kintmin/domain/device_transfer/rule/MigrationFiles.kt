package com.kintmin.domain.device_transfer.rule

import com.kintmin.domain.device_transfer.model.MigrationAudioMedia
import com.kintmin.domain.device_transfer.model.MigrationFile
import com.kintmin.domain.device_transfer.model.MigrationFileKind
import com.kintmin.domain.device_transfer.model.MigrationPlan
import com.kintmin.domain.device_transfer.model.MigrationPlaylist
import com.kintmin.domain.device_transfer.model.MigrationSnapshot
import com.kintmin.domain.device_transfer.model.MigrationThumbnailEdit
import com.kintmin.domain.melody_studio.model.MelodyMaterial

object MigrationFiles {

    /** 행이 가리키는 파일. 플레이리스트는 커스텀 이미지만 — 대표 이미지는 첫 곡에서 다시 정해진다. */
    fun referencedBy(
        audioMedias: List<MigrationAudioMedia>,
        playlists: List<MigrationPlaylist>,
        thumbnailEdits: List<MigrationThumbnailEdit> = emptyList(),
        melodyMaterials: Collection<MelodyMaterial> = emptyList(),
    ): Set<MigrationFile> = buildSet {
        // 꾸미는 데 쓴 그림도 따라가야 옮겨 간 기기에서 문서를 다시 그릴 수 있다.
        thumbnailEdits.forEach { edit ->
            edit.imageFileNames.forEach { add(MigrationFile(MigrationFileKind.IMAGE, it)) }
        }
        audioMedias.forEach { audio ->
            audio.appAudioFile?.let(::add)
            audio.editedAudioFileName?.let { add(MigrationFile(MigrationFileKind.AUDIO, it)) }
            audio.imageFileName?.let { add(MigrationFile(MigrationFileKind.IMAGE, it)) }
            audio.lyricFileName?.let { add(MigrationFile(MigrationFileKind.LYRIC, it)) }
        }
        playlists.forEach { playlist ->
            playlist.customImageFileName?.let { add(MigrationFile(MigrationFileKind.IMAGE, it)) }
        }
        melodyMaterials.forEach { material -> material.migrationFile?.let(::add) }
    }

    /**
     * 보내는 기기에 실제로 없는 파일을 가리키는 값을 지운다. 음원 파일이 없는 곡은 통째로 뺀다 —
     * 재생할 수 없는 곡을 들여오지 않는다. 그 곡의 소속은 계획에서 저절로 빠진다.
     */
    fun keepAvailable(snapshot: MigrationSnapshot, available: Set<MigrationFile>): MigrationSnapshot {
        fun String?.ifAvailable(kind: MigrationFileKind) = this?.takeIf { MigrationFile(kind, it) in available }

        return snapshot.copy(
            audioMedias = snapshot.audioMedias
                .filter { it.appAudioFile in available }
                .map { audio ->
                    val editedAudioFileName = audio.editedAudioFileName.ifAvailable(MigrationFileKind.AUDIO)
                    audio.copy(
                        imageFileName = audio.imageFileName.ifAvailable(MigrationFileKind.IMAGE),
                        lyricFileName = audio.lyricFileName.ifAvailable(MigrationFileKind.LYRIC),
                        editedAudioFileName = editedAudioFileName,
                        editedAudioDurationSeconds = audio.editedAudioDurationSeconds.takeIf { editedAudioFileName != null },
                    )
                },
            playlists = snapshot.playlists.map { playlist ->
                playlist.copy(customImageFileName = playlist.customImageFileName.ifAvailable(MigrationFileKind.IMAGE))
            },
            // 이름을 남기면 다시 이을 때를 알 수 없고, 거른 이름이 이 기기의 경로가 된다.
            melodyProjects = snapshot.melodyProjects.map { project ->
                project.copy(
                    score = project.score.mapMaterials { material ->
                        when (material) {
                            is MelodyMaterial.AppAudio -> material
                            // 보내는 쪽이 파일로 바꾸지 못한 것이다. 남의 기기 주소라 쓸 수 없다.
                            is MelodyMaterial.DeviceAudio -> material.disconnected()
                            is MelodyMaterial.CopiedAudio -> if (material.migrationFile in available) material else material.disconnected()
                        }
                    },
                )
            },
        )
    }

    /**
     * 꾸민 썸네일의 그림은 없어도 그 레이어만 빠지므로, [available] 에 없으면 옮길 파일에서 뺀다. 나머지는 빼지 않는다 —
     * 음원이 사라진 것을 넘어가면 재생할 수 없는 곡이 들어온다.
     */
    fun withoutMissingEditImages(plan: MigrationPlan, available: Set<MigrationFile>): MigrationPlan {
        val editImages = referencedBy(emptyList(), emptyList(), plan.audioMediaThumbnailEdits + plan.playlistThumbnailEdits)
        val optional = editImages - referencedBy(plan.newAudioMedias, plan.newPlaylists)
        return plan.copy(requiredFiles = plan.requiredFiles - (optional - available))
    }

    /** 받는 기기는 이 이름으로 파일을 만든다. 보내는 쪽이 준 이름이 디렉터리를 벗어나지 못하게 한다. */
    fun isSafeName(name: String): Boolean =
        name.isNotEmpty() && name != "." && name != ".." && name.none { it == '/' || it == '\\' || it == '\u0000' }
}

/** 함께 옮겨야 하는 파일. 앱의 곡과 기기 원본에는 없다. */
internal val MelodyMaterial.migrationFile: MigrationFile?
    get() = (this as? MelodyMaterial.CopiedAudio)?.let { MigrationFile(MigrationFileKind.MELODY_MATERIAL, it.fileNameWithExt) }
