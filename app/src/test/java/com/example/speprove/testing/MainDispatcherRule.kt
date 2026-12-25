@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.example.speprove.testing

import android.os.Bundle
import android.os.SystemClock
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import org.mockito.Mockito
import org.mockito.kotlin.any
import org.mockito.kotlin.doAnswer
import org.mockito.kotlin.whenever

class MainDispatcherRule : TestWatcher() {
    private val dispatcher = StandardTestDispatcher()

    override fun starting(description: Description) {
        Dispatchers.setMain(dispatcher)
    }

    override fun finished(description: Description) {
        Dispatchers.resetMain()
    }

    fun runClockTest(block: suspend TestScope.() -> Unit) {
        Mockito.mockStatic(SystemClock::class.java).use { clock ->
            clock.`when`<Long> { SystemClock.elapsedRealtime() }.thenAnswer { dispatcher.scheduler.currentTime }
            Mockito.mockStatic(Log::class.java).use { runTest(testBody = block) }
        }
    }

    fun runEmailTest(block: suspend TestScope.() -> Unit) {
        Mockito.mockConstruction(Bundle::class.java) { bundle, _ ->
            val deadlines = mutableMapOf<String, Long>()
            whenever(bundle.keySet()).thenAnswer { deadlines.keys }
            whenever(bundle.getLong(any())).thenAnswer { deadlines[it.getArgument<String>(0)] ?: 0L }
            doAnswer {
                deadlines[it.getArgument<String>(0)] = it.getArgument(1)
            }.whenever(bundle).putLong(any(), any())
            doAnswer { deadlines.remove(it.getArgument<String>(0)) }.whenever(bundle).remove(any())
        }.use { runClockTest(block) }
    }
}
