package com.example.speprove.presentation.common

import com.example.speprove.domain.models.credit.Pricing
import com.example.speprove.domain.useCases.CreditUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class PricingUiState(val prices: Pricing? = null, val loading: Boolean = false)

class PricingStateHolder(
    private val scope: CoroutineScope,
    private val credits: CreditUseCase
) {
    private val _state = MutableStateFlow(PricingUiState(loading = true))
    val state = _state.asStateFlow()
    private var request: Job? = null

    fun load() {
        if (request?.isActive == true) return
        val known = _state.value.prices
        _state.value = PricingUiState(known, loading = true)
        request = scope.launch {
            _state.value = try {
                PricingUiState(prices = credits.getPricing())
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                PricingUiState(known)
            }
        }
    }
}
