package com.example.speprove.presentation.screens.payment

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.R
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.payment.PaymentStatus
import com.example.speprove.domain.useCases.PaymentUseCase
import com.example.speprove.presentation.common.ErrorMessageProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

@HiltViewModel
class PaymentVM @Inject constructor(
    private val paymentUseCase: PaymentUseCase
) : ViewModel() {
    private val _uiState = MutableStateFlow(PaymentUiState())
    val uiState: StateFlow<PaymentUiState> = _uiState.asStateFlow()

    init { loadPackages() }

    fun loadPackages() = viewModelScope.launch {
        _uiState.update {
            it.copy(loading = true, error = null)
        }

        try {
            val packages = paymentUseCase.getPackages()

            _uiState.update {
                it.copy(
                    packages = packages,
                    selectedId = packages.firstOrNull()?._id,
                    loading = false
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: AppException) {
            _uiState.update {
                it.copy(
                    loading = false,
                    error = ErrorMessageProvider.get(e)
                )
            }
        } catch (e: Exception) {
            _uiState.update {
                it.copy(
                    loading = false,
                    error = R.string.error_unknown
                )
            }
        }
    }

    fun select(id: String) { _uiState.value = _uiState.value.copy(selectedId = id) }

    fun create() = viewModelScope.launch {
        val id = _uiState.value.selectedId ?: return@launch

        _uiState.update {
            it.copy(creating = true, error = null)
        }

        try {
            val payment = paymentUseCase.createPayment(id)

            _uiState.update {
                it.copy(
                    payment = payment,
                    creating = false
                )
            }

            while (
                isActive &&
                _uiState.value.payment?.id == payment.id &&
                _uiState.value.payment?.status == PaymentStatus.PENDING
            ) {
                delay(5000)

                try {
                    val updatedPayment = paymentUseCase.getPayment(payment.id)

                    _uiState.update {
                        it.copy(payment = updatedPayment)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: AppException) {
                    _uiState.update {
                        it.copy(error = ErrorMessageProvider.get(e))
                    }
                    break
                } catch (e: Exception) {
                    _uiState.update {
                        it.copy(error = R.string.error_unknown)
                    }
                    break
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: AppException) {
            _uiState.update {
                it.copy(
                    creating = false,
                    error = ErrorMessageProvider.get(e)
                )
            }
        } catch (e: Exception) {
            _uiState.update {
                it.copy(
                    creating = false,
                    error = R.string.error_unknown
                )
            }
        }
    }

    fun closePayment() { _uiState.value = _uiState.value.copy(payment = null) }
}