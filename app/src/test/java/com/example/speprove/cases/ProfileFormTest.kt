package com.example.speprove.cases

import androidx.compose.ui.test.*
import com.example.speprove.R
import com.example.speprove.domain.models.account.ProfileDetails
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.screens.account.components.EditProfileDialog
import org.junit.Assert.*
import org.junit.Test

class ProfileFormTest : ComposeCase() {
    private fun edit(onSave: (String?, android.net.Uri?, Boolean, ProfileDetails?) -> Unit = { _, _, _, _ -> }) {
        render { EditProfileDialog("Minh An", null, ProfileDetails(), UiRequestState.Idle, null, {}, {}, onSave) }
    }

    @Test
    fun `TC-AND-UI-001 name counter and save follow the 56 character limit`() {
        edit()
        field().performTextClearance()
        ui.onNodeWithText("0/56").assertExists()
        node(R.string.display_name_required).assertExists()
        node(R.string.save).assertIsNotEnabled()
        field().performTextReplacement("A".repeat(57))
        ui.onNodeWithText("57/56").assertExists()
        val error = ui.onNodeWithText(label(R.string.display_name_too_long, 56))
        error.assertExists()
        node(R.string.save).assertIsNotEnabled()
        field().performTextReplacement("A".repeat(56))
        ui.onNodeWithText("56/56").assertExists()
        error.assertDoesNotExist()
        node(R.string.save).assertIsEnabled()
    }

    @Test
    fun `TC-AND-UI-002 only a trimmed changed name is submitted`() {
        var saved: String? = null
        edit { name, uri, remove, _ ->
            saved = name
            assertNull(uri)
            assertFalse(remove)
        }
        field().performTextReplacement(" Minh An ")
        node(R.string.save).assertIsNotEnabled()
        field().performTextReplacement(" An ")
        click(R.string.save)
        ui.runOnIdle { assertEquals("An", saved) }
    }
}
