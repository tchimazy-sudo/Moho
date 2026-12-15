package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "leaderboard")
data class LeaderboardEntity(
    @PrimaryKey val id: String,
    val animatorName: String,
    val studioTitle: String,
    val projectTitle: String,
    val keyframesCount: Int,
    val bonesCount: Int,
    val exportsCount: Int,
    val score: Int,
    val isCurrentUser: Boolean = false,
    val achievedAt: Long
)
