package com.example.speprove.domain.repository

import com.example.speprove.domain.models.learningPath.LearningPath
import com.example.speprove.domain.models.learningPath.LearningProgress
import com.example.speprove.domain.models.learningPath.PaceOption
import com.example.speprove.domain.models.learningPath.PathHistoryWeek
import com.example.speprove.domain.models.pagination.Page
import com.example.speprove.domain.params.learningPath.SaveGoalParams

interface LearningPathRepository {
    suspend fun getLearningPath(): LearningPath
    suspend fun saveGoal(params: SaveGoalParams): LearningPath
    suspend fun getPaceOptions(speakingBand: Double?, targetBand: Double): List<PaceOption>

    /** Returns the ID of the free test, which is the unfinished one if there is one. */
    suspend fun startLevelTest(): String
    suspend fun completeTask(taskId: String): LearningPath
    suspend fun getProgress(): LearningProgress
    suspend fun getWeeks(page: Int, limit: Int): Page<PathHistoryWeek>
}
