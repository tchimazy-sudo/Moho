package com.example.data

import com.example.model.SceneSerializer
import com.example.model.StudioScene
import kotlinx.coroutines.flow.Flow

class OfflineStudioRepository(private val dao: StudioDao) {

    val projects: Flow<List<ProjectEntity>> = dao.observeProjects()
    val leaderboard: Flow<List<LeaderboardEntity>> = dao.observeLeaderboard()

    suspend fun ensureSeeded(): StudioScene {
        val projectCount = dao.countProjects()
        if (projectCount == 0) {
            val hero = SceneSerializer.createStarterScene("hero_rig", "Cyber Rig Intro")
            val lip = SceneSerializer.createStarterScene("lip_sync_stage", "Papagayo Dialogue")
            val phys = SceneSerializer.createStarterScene("physics_lab", "Gravity & Pin Physics")
            val now = System.currentTimeMillis()
            saveScene(hero, createdAtOverride = now - 60000L)
            saveScene(lip, createdAtOverride = now - 120000L)
            saveScene(phys, createdAtOverride = now - 180000L)

            if (dao.countLeaderboard() == 0) {
                dao.upsertLeaderboard(
                    LeaderboardEntity(
                        id = "local_user",
                        animatorName = "Tinotenda Arthur Chimhawi",
                        studioTitle = "Founder • Master Rigger",
                        projectTitle = hero.title,
                        keyframesCount = hero.keyframes.size,
                        bonesCount = hero.bones.size,
                        exportsCount = 1,
                        score = 1850,
                        isCurrentUser = true,
                        achievedAt = now
                    )
                )
                dao.upsertLeaderboard(
                    LeaderboardEntity(
                        id = "studio_bot_1",
                        animatorName = "Studio Benchmark: Pro Rig",
                        studioTitle = "Target Milestone",
                        projectTitle = "24fps Action Reel",
                        keyframesCount = 42,
                        bonesCount = 12,
                        exportsCount = 2,
                        score = 1500,
                        isCurrentUser = false,
                        achievedAt = now - 86400000L
                    )
                )
                dao.upsertLeaderboard(
                    LeaderboardEntity(
                        id = "studio_bot_2",
                        animatorName = "Studio Benchmark: Starter",
                        studioTitle = "Keyframer Challenge",
                        projectTitle = "Lip Sync Test",
                        keyframesCount = 18,
                        bonesCount = 6,
                        exportsCount = 1,
                        score = 920,
                        isCurrentUser = false,
                        achievedAt = now - 172800000L
                    )
                )
            }
            return hero
        }
        return loadLatestScene() ?: SceneSerializer.createStarterScene("hero_rig", "Cyber Rig Intro")
    }

    suspend fun loadLatestScene(): StudioScene? {
        val entity = dao.getLatestProject() ?: return null
        return SceneSerializer.fromJson(entity.sceneJson)
    }

    suspend fun loadSceneById(id: String): StudioScene? {
        val entity = dao.getProjectById(id) ?: return null
        return SceneSerializer.fromJson(entity.sceneJson)
    }

    suspend fun saveScene(scene: StudioScene, createdAtOverride: Long? = null) {
        val existing = dao.getProjectById(scene.projectId)
        val now = System.currentTimeMillis()
        val entity = ProjectEntity(
            id = scene.projectId,
            title = scene.title.ifBlank { "Untitled Project" },
            templateId = scene.templateId,
            fps = scene.fps,
            layerCount = scene.layers.size,
            boneCount = scene.bones.size,
            keyframeCount = scene.keyframes.size,
            smartBoneCount = scene.smartBones.size,
            sceneJson = SceneSerializer.toJson(scene),
            createdAt = createdAtOverride ?: existing?.createdAt ?: now,
            updatedAt = now
        )
        dao.upsertProject(entity)
    }

    suspend fun deleteProject(id: String) {
        dao.deleteProject(id)
    }

    suspend fun updateLocalScore(
        projectTitle: String,
        keyframesCount: Int,
        bonesCount: Int,
        smartBoneCount: Int,
        incrementExport: Boolean = false
    ) {
        val existing = dao.getLeaderboardById("local_user")
        val exports = (existing?.exportsCount ?: 0) + if (incrementExport) 1 else 0
        val computedScore = (keyframesCount * 45) + (bonesCount * 75) + (smartBoneCount * 120) + (exports * 350) + 400
        val bestScore = maxOf(computedScore, existing?.score ?: 0)
        val rankTitle = when {
            bestScore >= 3500 -> "Grandmaster Director"
            bestScore >= 2400 -> "Master Bone Rigger"
            bestScore >= 1400 -> "Senior 2D Animator"
            else -> "Studio Keyframer"
        }
        dao.upsertLeaderboard(
            LeaderboardEntity(
                id = "local_user",
                animatorName = existing?.animatorName ?: "Tinotenda Arthur Chimhawi",
                studioTitle = rankTitle,
                projectTitle = projectTitle,
                keyframesCount = maxOf(keyframesCount, existing?.keyframesCount ?: 0),
                bonesCount = maxOf(bonesCount, existing?.bonesCount ?: 0),
                exportsCount = exports,
                score = bestScore,
                isCurrentUser = true,
                achievedAt = System.currentTimeMillis()
            )
        )
    }
}
