package com.example.speprove.presentation.screens.payment

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.payment.PaymentStatus
import com.example.speprove.domain.useCases.PaymentUseCase
import com.example.speprove.presentation.common.UiRequestState
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@HiltViewModel
class PaymentVM @Inject constructor(
    private val paymentUseCase: PaymentUseCase
) : ViewModel() {
    private val _uiState = MutableStateFlow(PaymentUiState())
    val uiState: StateFlow<PaymentUiState> = _uiState.asStateFlow()
    private var packagesJob: Job? = null
    private var createPaymentJob: Job? = null
    private var paymentPollingJob: Job? = null
    private var screenActive = false

    init {
        loadPackages()
    }

    fun loadPackages() {
        val state = _uiState.value
        if (state.packagesState == UiRequestState.Loading ||
            state.createPaymentState == UiRequestState.Loading || state.payment != null
        ) return
        _uiState.update { it.copy(packagesState = UiRequestState.Loading) }
        packagesJob = viewModelScope.launch {
            try {
                val packages = paymentUseCase.getPackages()
                ensureActive()
                _uiState.update { current ->
                    current.copy(
                        packages = packages,
                        selectedId = current.selectedId?.takeIf { id -> packages.any { it._id == id } }
                            ?: packages.firstOrNull()?._id,
                        packagesState = UiRequestState.Success
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ensureActive()
                val error = appError(e, "Failed to load credit packages")
                _uiState.update { it.copy(packagesState = UiRequestState.Error(error)) }
            }
        }
    }

    fun select(id: String) {
        val state = _uiState.value
        if (state.packagesState != UiRequestState.Success || state.createPaymentState == UiRequestState.Loading ||
            state.payment != null || state.packages.none { it._id == id }
        ) return
        if (state.selectedId == id) return
        _uiState.update { it.copy(selectedId = id, createPaymentState = UiRequestState.Idle) }
    }

    fun create() {
        val state = _uiState.value
        val id = state.selectedId ?: return
        if (state.packagesState != UiRequestState.Success || state.createPaymentState == UiRequestState.Loading ||
            state.payment != null || state.packages.none { it._id == id }
        ) return
        _uiState.update {
            it.copy(createPaymentState = UiRequestState.Loading, paymentStatusState = UiRequestState.Idle)
        }
        createPaymentJob = viewModelScope.launch {
            try {
                val payment = paymentUseCase.createPayment(id)
                ensureActive()
                if (payment.id.isBlank()) throw AppException.InvalidServerResponse
                _uiState.update {
                    it.copy(payment = payment, createPaymentState = UiRequestState.Success)
                }
                startPaymentPolling()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ensureActive()
                val error = appError(e, "Failed to create payment")
                _uiState.update { it.copy(createPaymentState = UiRequestState.Error(error)) }
            }
        }
    }

    fun retryPaymentStatus() {
        startPaymentPolling(checkImmediately = true)
    }

    private fun startPaymentPolling(checkImmediately: Boolean = false) {
        val payment = _uiState.value.payment ?: return
        if (!screenActive || payment.status != PaymentStatus.PENDING || paymentPollingJob?.isActive == true) return
        _uiState.update { it.copy(paymentStatusState = UiRequestState.Loading) }
        paymentPollingJob = viewModelScope.launch {
            if (!checkImmediately) delay(5_000)
            while (isActive && _uiState.value.payment?.id == payment.id &&
                _uiState.value.payment?.status == PaymentStatus.PENDING
            ) {
                _uiState.update { it.copy(paymentStatusState = UiRequestState.Loading) }
                try {
                    val updatedPayment = paymentUseCase.getPayment(payment.id)
                    ensureActive()
                    if (_uiState.value.payment?.id != payment.id) return@launch
                    if (updatedPayment.id != payment.id) throw AppException.InvalidServerResponse
                    _uiState.update {
                        it.copy(payment = updatedPayment, paymentStatusState = UiRequestState.Success)
                    }
                    if (updatedPayment.status != PaymentStatus.PENDING) break
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    ensureActive()
                    val error = appError(e, "Failed to check payment status")
                    if (_uiState.value.payment?.id == payment.id) {
                        _uiState.update { it.copy(paymentStatusState = UiRequestState.Error(error)) }
                    }
                    break
                }
                delay(5_000)
            }
        }
    }

    fun onScreenStarted() {
        screenActive = true
        if (_uiState.value.packagesState == UiRequestState.Idle) loadPackages()
        startPaymentPolling(checkImmediately = true)
    }

    fun onScreenStopped() {
        screenActive = false
        stopPaymentPolling()
    }

    fun closePayment() {
        createPaymentJob?.cancel()
        createPaymentJob = null
        stopPaymentPolling()
        _uiState.update {
            it.copy(payment = null, createPaymentState = UiRequestState.Idle, paymentStatusState = UiRequestState.Idle)
        }
    }

    fun stopWork() {
        onScreenStopped()
        packagesJob?.cancel()
        createPaymentJob?.cancel()
        packagesJob = null
        createPaymentJob = null
        _uiState.update {
            it.copy(
                packagesState = if (it.packagesState == UiRequestState.Loading) UiRequestState.Idle else it.packagesState,
                createPaymentState = if (it.createPaymentState == UiRequestState.Loading) UiRequestState.Idle else it.createPaymentState
            )
        }
    }

    private fun stopPaymentPolling() {
        paymentPollingJob?.cancel()
        paymentPollingJob = null
        _uiState.update {
            if (it.paymentStatusState == UiRequestState.Loading) it.copy(paymentStatusState = UiRequestState.Idle) else it
        }
    }

    private fun appError(error: Exception, message: String): AppException {
        if (error is AppException) return error
        Log.e("PaymentVM", message, error)
        return AppException.Unknow
    }
}
