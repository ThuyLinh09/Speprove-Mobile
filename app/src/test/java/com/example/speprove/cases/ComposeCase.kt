package com.example.speprove.cases

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.data.audio.AudioPlayer
import com.example.speprove.domain.models.attempt.Attempt
import com.example.speprove.domain.useCases.AttemptUseCase
import com.example.speprove.domain.useCases.VoiceUseCase
import com.example.speprove.presentation.common.components.attempt.AttemptAudioController
import com.example.speprove.presentation.ui.theme.SpeproveTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "vi-rVN-w411dp-h891dp")
abstract class ComposeCase {
    @get:Rule val ui = createAndroidComposeRule<ComponentActivity>()

    fun render(content: @Composable () -> Unit) = ui.setContent { SpeproveTheme { content() } }

    fun label(id: Int, vararg args: Any) = RuntimeEnvironment.getApplication().getString(id, *args)
    fun node(id: Int) = ui.onNodeWithText(label(id))
    fun icon(id: Int) = ui.onNodeWithContentDescription(label(id))
    fun field(index: Int = 0) = ui.onAllNodes(hasSetTextAction())[index]
    fun click(id: Int) = node(id).performClick()
    fun text(value: String) = ui.onNodeWithText(value)
    fun action(id: Int) = ui.onNode(hasText(label(id)) and hasClickAction())
    fun audioFactory(attempts: AttemptUseCase, voices: VoiceUseCase, player: AudioPlayer) =
        object : AttemptAudioController.Factory {
            override fun create(scope: CoroutineScope, currentAttempt: () -> Attempt?) =
                AttemptAudioController(attempts, voices, player, player, scope, currentAttempt)
        }

    fun advanceMainLooper() {
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(500))
        settle()
    }

    fun settle() {
        ui.mainClock.advanceTimeBy(700)
        ui.waitForIdle()
    }

    private val models = mutableListOf<ViewModel>()
    fun <T : ViewModel> track(vm: T) = vm.also { models.add(it) }

    @After
    fun cancelScopes() {
        models.forEach { it.viewModelScope.cancel() }
    }
}
