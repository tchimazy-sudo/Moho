package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val title: String,
    val templateId: String,
    val fps: Int,
    val layerCount: Int,
    val boneCount: Int,
    val keyframeCount: Int,
    val smartBoneCount: Int,
    val sceneJson: String,
    val createdAt: Long,
    val updatedAt: Long
)
