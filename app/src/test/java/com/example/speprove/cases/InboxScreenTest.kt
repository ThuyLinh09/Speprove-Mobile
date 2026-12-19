package com.example.speprove.cases

import androidx.compose.ui.test.*
import com.example.speprove.R
import com.example.speprove.domain.repository.NotificationRepository
import com.example.speprove.domain.useCases.NotificationUseCase
import com.example.speprove.presentation.screens.notification.NotificationScreen
import com.example.speprove.presentation.screens.notification.NotificationVM
import com.example.speprove.testing.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.mockito.kotlin.*

class InboxScreenTest : ComposeCase() {
    private val repo = mock<NotificationRepository>()
    private var inbox = notices()
    private var result: String? = null
    private var balanceOpened = false

    private fun open() {
        runBlocking {
            whenever(repo.updates()).thenReturn(emptyFlow())
            whenever(repo.getUnreadCount()).thenAnswer { inbox.count { it.unread } }
            whenever(repo.getNotifications(any(), any(), any())).thenAnswer { call ->
                val unread = call.getArgument<Boolean>(2)
                pageOf(*inbox.filter { !unread || it.unread }.toTypedArray())
            }
            whenever(repo.markRead(any())).thenAnswer { call ->
                val id = call.getArgument<String>(0)
                val updated = inbox.single { it.id == id }.copy(unread = false)
                inbox = inbox.map { if (it.id == id) updated else it }
                updated
            }
        }
        val vm = track(NotificationVM(NotificationUseCase(repo)))
        render {
            NotificationScreen(
                viewModel = vm,
                pendingNotification = null,
                consumeNotification = {},
                onBack = {},
                onBalanceHistory = { balanceOpened = true },
                onMockTestResult = { result = it }
            )
        }
    }

    @Test
    fun `TC-AND-UI-027 reading a result opens its session and keeps the payment unread`() {
        open()
        text(label(R.string.notifications_unread_count, 2)).performClick()
        text("Already read").assertDoesNotExist()
        text("Test results").performClick()
        settle()
        assertEquals("session", result)
        assertFalse(balanceOpened)
        text("Test results").assertDoesNotExist()
        text("Payment received").assertExists()
        text(label(R.string.notifications_unread_count, 1)).assertExists()
    }

    @Test
    fun `TC-AND-UI-028 payment notification opens transaction history and clears only its badge`() {
        open()
        text("Payment received").performClick()
        settle()
        assertTrue(balanceOpened)
        assertNull(result)
        text(label(R.string.notifications_unread_count, 1)).performClick()
        text("Payment received").assertDoesNotExist()
        text("Test results").assertExists()
    }
}
