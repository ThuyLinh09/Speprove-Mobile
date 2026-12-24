package com.example.speprove.presentation.common

import android.util.Log
import com.example.speprove.domain.models.learningPath.PaceOption
import com.example.speprove.domain.useCases.LearningPathUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** The estimates shown while a goal is chosen. The goal can be saved without them. */
class PaceOptionsLoader(private val scope: CoroutineScope, private val learningPath: LearningPathUseCase) {
    private val _options = MutableStateFlow<List<PaceOption>>(emptyList())
    val options = _options.asStateFlow()
    private var loaded: Pair<Double?, Double>? = null
    private var job: Job? = null

    fun load(speakingBand: Double?, targetBand: Double) {
        val request = speakingBand to targetBand
        if (loaded == request) return
        loaded = request
        job?.cancel()
        job = scope.launch {
            try {
                _options.value = learningPath.getPaceOptions(speakingBand, targetBand)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Log.w("PaceOptionsLoader", "Could not load the estimates", error)
                _options.value = emptyList()
                loaded = null
            }
        }
    }
}
