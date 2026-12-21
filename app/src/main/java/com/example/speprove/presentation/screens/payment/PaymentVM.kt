package com.example.speprove.presentation.screens.payment

import android.util.Log
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.R
import com.example.speprove.data.local.PendingPaymentStore
import com.example.speprove.data.remote.socket.PaymentSocketClient
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.payment.PaymentMethod
import com.example.speprove.domain.models.payment.PaymentResult
import com.example.speprove.domain.models.payment.PaymentStatus
import com.example.speprove.domain.useCases.AccountUseCase
import com.example.speprove.domain.useCases.PaymentUseCase
import com.example.speprove.presentation.common.UiRequestState
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

@HiltViewModel
class PaymentVM @Inject constructor(
    private val paymentUseCase: PaymentUseCase,
    private val accountUseCase: AccountUseCase,
    private val pendingPayments: PendingPaymentStore,
    private val socket: PaymentSocketClient
) : ViewModel() {
    private val _uiState = MutableStateFlow(PaymentUiState())
    val uiState: StateFlow<PaymentUiState> = _uiState.asStateFlow()
    private var packagesJob: Job? = null
    private var createPaymentJob: Job? = null
    private var monitorJob: Job? = null
    private var checks: Channel<Unit>? = null
    private var screenActive = false
    private var accountId: String? = null
    private var restoringId: String? = null

    fun loadPackages() {
        val state = _uiState.value
        if (state.packagesState == UiRequestState.Loading ||
            state.createPaymentState == UiRequestState.Loading || state.payment != null
        ) return
        _uiState.update { it.copy(packagesState = UiRequestState.Loading) }
        packagesJob = viewModelScope.launch {
            try {
                if (accountId == null) {
                    val owner = accountUseCase.getAccountId()
                    ensureActive()
                    accountId = owner
                    restoringId = pendingPayments.read(owner)
                    if (restoringId != null) {
                        startMonitoring()
                        return@launch
                    }
                }
                val packages = paymentUseCase.getPackages()
                ensureActive()
                _uiState.update { current ->
                    current.copy(
                        packages = packages,
                        selectedId = current.selectedId?.takeIf { id -> packages.any { it.id == id } }
                            ?: packages.firstOrNull()?.id?.takeUnless { current.packageNotice != null },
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
            state.payment != null || state.packages.none { it.id == id }
        ) return
        if (state.selectedId == id) return
        _uiState.update { it.copy(selectedId = id, packageNotice = null, createPaymentState = UiRequestState.Idle) }
    }

    fun selectPaymentMethod(method: PaymentMethod) {
        val state = _uiState.value
        if (state.paymentMethod == method || state.packagesState != UiRequestState.Success ||
            state.createPaymentState == UiRequestState.Loading || state.payment != null
        ) return
        _uiState.update { it.copy(paymentMethod = method, createPaymentState = UiRequestState.Idle) }
    }

    fun create() {
        val state = _uiState.value
        val owner = accountId ?: return
        val id = state.selectedId ?: return
        if (state.packagesState != UiRequestState.Success || state.createPaymentState == UiRequestState.Loading ||
            state.payment != null || state.packages.none { it.id == id }
        ) return
        _uiState.update {
            it.copy(createPaymentState = UiRequestState.Loading, paymentStatusState = UiRequestState.Idle)
        }
        createPaymentJob = viewModelScope.launch {
            try {
                val payment = paymentUseCase.createPayment(id, state.paymentMethod)
                ensureActive()
                if (payment.id.isBlank()) throw AppException.InvalidServerResponse
                if (payment.status == PaymentStatus.PENDING) pendingPayments.save(owner, payment.id)
                _uiState.update {
                    it.copy(
                        payment = payment,
                        qrRemainingSeconds = payment.remainingSeconds(),
                        createPaymentState = UiRequestState.Success
                    )
                }
                startMonitoring()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ensureActive()
                val error = appError(e, "Failed to create payment")
                if (error == AppException.NotFound || error == AppException.BusinessRuleViolation) {
                    _uiState.update {
                        it.copy(
                            packages = emptyList(),
                            selectedId = null,
                            packageNotice = R.string.payment_package_unavailable,
                            createPaymentState = UiRequestState.Idle
                        )
                    }
                    loadPackages()
                } else {
                    _uiState.update { it.copy(createPaymentState = UiRequestState.Error(error)) }
                }
            }
        }
    }

    fun retryPaymentStatus() {
        checks?.trySend(Unit)
    }

    private fun startMonitoring() {
        if (!screenActive || monitorJob?.isActive == true) return
        val owner = accountId ?: return
        val current = _uiState.value.payment
        val id = restoringId ?: current?.takeUnless { it.status == PaymentStatus.SUCCESS }?.id ?: return
        val requests = Channel<Unit>(Channel.CONFLATED)
        checks = requests
        monitorJob = viewModelScope.launch {
            var expiry = current?.let { watchExpiry(it, requests) }
            var retry: Job? = null
            var retryDelay = 2_000L
            val firstCheck = launch {
                delay(1_500L)
                requests.trySend(Unit)
            }
            val connection = launch {
                socket.updates(id).collect { signal ->
                    val needsFallback = restoringId != null || _uiState.value.payment?.hasActiveQr() == true
                    if (signal == PaymentSocketClient.Signal.REFRESH || (needsFallback && retry?.isActive != true)) {
                        requests.trySend(Unit)
                    }
                }
            }
            try {
                for (request in requests) {
                    firstCheck.cancel()
                    retry?.cancel()
                    val restoring = restoringId != null
                    try {
                        val previousDeadline = _uiState.value.payment?.expiresAtMillis
                        val payment = checkPaymentStatus(owner, id, restoring) ?: break
                        if (payment.status == PaymentStatus.SUCCESS) break
                        if (payment.status != PaymentStatus.PENDING || payment.expiresAtMillis != previousDeadline) {
                            expiry?.cancel()
                            expiry = watchExpiry(payment, requests)
                        }
                        retryDelay = 2_000L
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        ensureActive()
                        val error = appError(e, "Failed to check payment status")
                        if (error == AppException.NotFound) {
                            pendingPayments.clear(owner, id)
                            closePayment()
                            return@launch
                        }
                        if (restoring) {
                            showPackages(R.string.payment_restore_unavailable)
                            return@launch
                        }
                        _uiState.update { it.copy(paymentStatusState = UiRequestState.Error(error)) }
                        if ((error == AppException.NetworkUnavailable || error == AppException.ServiceTimeout) &&
                            (_uiState.value.payment?.hasActiveQr() == true || retryDelay <= 4_000L)
                        ) {
                            val waitMillis = retryDelay
                            retry = launch {
                                delay(waitMillis)
                                requests.trySend(Unit)
                            }
                            retryDelay = (retryDelay * 2).coerceAtMost(30_000L)
                        }
                    }
                }
            } finally {
                firstCheck.cancel()
                connection.cancel()
                expiry?.cancel()
                retry?.cancel()
                requests.close()
                if (checks === requests) checks = null
            }
        }
    }

    private suspend fun checkPaymentStatus(owner: String, id: String, restoring: Boolean): PaymentResult? {
        val payment = if (restoring) {
            withTimeoutOrNull(10_000L) { paymentUseCase.getPayment(id) }
                ?: throw AppException.ServiceTimeout
        } else {
            _uiState.update { it.copy(paymentStatusState = UiRequestState.Loading) }
            paymentUseCase.getPayment(id)
        }
        currentCoroutineContext().ensureActive()
        if (payment.id != id) throw AppException.InvalidServerResponse
        if (payment.status == PaymentStatus.SUCCESS) {
            pendingPayments.clear(owner, id)
        } else if (restoring && payment.status != PaymentStatus.PENDING) {
            closePayment()
            return null
        }
        restoringId = null
        _uiState.update {
            it.copy(
                payment = payment,
                packagesState = if (restoring) UiRequestState.Idle else it.packagesState,
                paymentStatusState = UiRequestState.Success,
                qrRemainingSeconds = payment.remainingSeconds()
            )
        }
        return payment
    }

    private fun CoroutineScope.watchExpiry(payment: PaymentResult, requests: Channel<Unit>): Job? {
        if (payment.status != PaymentStatus.PENDING) return null
        val seconds = payment.remainingSeconds()
        _uiState.update { it.copy(qrRemainingSeconds = seconds) }
        if (seconds == 0L) return null
        return launch {
            var remaining = seconds
            while (remaining > 0) {
                val nextTick = payment.expiresAtMillis - (remaining - 1) * 1_000L
                delay((nextTick - System.currentTimeMillis()).coerceIn(0L, 1_000L))
                remaining = payment.remainingSeconds()
                _uiState.update { it.copy(qrRemainingSeconds = remaining) }
            }
            requests.trySend(Unit)
        }
    }

    private fun PaymentResult.remainingSeconds(): Long {
        if (status != PaymentStatus.PENDING) return 0
        val millis = expiresAtMillis - System.currentTimeMillis()
        return if (millis > 0) (millis + 999) / 1_000 else 0
    }

    private fun PaymentResult.hasActiveQr() = remainingSeconds() > 0

    fun onScreenStarted() {
        screenActive = true
        val state = _uiState.value
        if (state.payment == null && restoringId == null && state.packagesState == UiRequestState.Idle) {
            loadPackages()
        } else {
            startMonitoring()
        }
    }

    fun onScreenStopped() {
        screenActive = false
        stopMonitoring()
    }

    private fun stopMonitoring() {
        monitorJob?.cancel()
        monitorJob = null
        checks = null
    }

    fun closePayment() = showPackages(null)

    private fun showPackages(@StringRes notice: Int?) {
        stopMonitoring()
        restoringId = null
        _uiState.update {
            it.copy(
                payment = null,
                packageNotice = notice,
                qrRemainingSeconds = 0,
                packagesState = if (it.packages.isEmpty()) UiRequestState.Idle else it.packagesState,
                createPaymentState = UiRequestState.Idle,
                paymentStatusState = UiRequestState.Idle
            )
        }
        if (_uiState.value.packagesState == UiRequestState.Idle) loadPackages()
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

    private fun appError(error: Exception, message: String): AppException {
        if (error is AppException) return error
        Log.e("PaymentVM", message, error)
        return AppException.Unknow
    }
}
