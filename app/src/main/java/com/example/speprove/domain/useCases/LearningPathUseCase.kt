package com.example.speprove.domain.useCases

import com.example.speprove.domain.models.learningPath.LearningPath
import com.example.speprove.domain.models.learningPath.LearningProgress
import com.example.speprove.domain.models.learningPath.PaceOption
import com.example.speprove.domain.models.learningPath.PathHistoryWeek
import com.example.speprove.domain.models.pagination.Page
import com.example.speprove.domain.params.learningPath.SaveGoalParams
import com.example.speprove.domain.repository.LearningPathRepository
import javax.inject.Inject

class LearningPathUseCase @Inject constructor(private val repository: LearningPathRepository) {
    suspend fun getLearningPath(): LearningPath = repository.getLearningPath()

    suspend fun saveGoal(params: SaveGoalParams): LearningPath = repository.saveGoal(params)

    suspend fun getPaceOptions(speakingBand: Double?, targetBand: Double): List<PaceOption> =
        repository.getPaceOptions(speakingBand, targetBand)

    suspend fun startLevelTest(): String = repository.startLevelTest()

    suspend fun completeTask(taskId: String): LearningPath = repository.completeTask(taskId)

    suspend fun getProgress(): LearningProgress = repository.getProgress()

    suspend fun getWeeks(page: Int, limit: Int): Page<PathHistoryWeek> = repository.getWeeks(page, limit)
}
