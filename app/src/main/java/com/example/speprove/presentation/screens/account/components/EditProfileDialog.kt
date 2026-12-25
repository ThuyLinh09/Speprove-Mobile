package com.example.speprove.presentation.screens.account.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.domain.models.account.ProfileDetails
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.ProfileAvatar
import com.example.speprove.presentation.screens.account.MAX_DISPLAY_NAME_LENGTH
import com.example.speprove.presentation.ui.theme.SpeproveTheme

@Composable
fun EditProfileDialog(
    displayName: String,
    avatarUrl: String?,
    details: ProfileDetails,
    requestState: UiRequestState,
    imageError: Int?,
    onAvatarChange: () -> Unit,
    onDismiss: () -> Unit,
    onConfirm: (String?, Uri?, Boolean, ProfileDetails?) -> Unit
) {
    AccountFormDialog(saving = requestState == UiRequestState.Loading, onDismiss = onDismiss) {
        EditProfileBody(
            displayName = displayName,
            avatarUrl = avatarUrl,
            details = details,
            requestState = requestState,
            imageError = imageError,
            onAvatarChange = onAvatarChange,
            onDismiss = onDismiss,
            onConfirm = onConfirm
        )
    }
}

@Composable
private fun EditProfileBody(
    displayName: String,
    avatarUrl: String?,
    details: ProfileDetails,
    requestState: UiRequestState,
    imageError: Int?,
    onAvatarChange: () -> Unit,
    onDismiss: () -> Unit,
    onConfirm: (String?, Uri?, Boolean, ProfileDetails?) -> Unit
) {
    var nameDraft by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedAvatar by rememberSaveable { mutableStateOf<Uri?>(null) }
    var avatarToRemove by rememberSaveable { mutableStateOf<String?>(null) }
    var detailsDraft by rememberSaveable(stateSaver = ProfileDetailsSaver) { mutableStateOf(null) }
    val savedAvatar = avatarUrl?.takeIf { it.isNotBlank() }
    val removeAvatar = savedAvatar != null && avatarToRemove == savedAvatar
    val editedName = nameDraft ?: displayName
    val saving = requestState == UiRequestState.Loading
    val name = editedName.trim()
    val changedName = name.takeUnless { it == displayName.trim() }
    val editedDetails = detailsDraft ?: details
    val changedDetails = editedDetails.takeUnless { it.normalized() == details }
    val changed = changedName != null || selectedAvatar != null || removeAvatar || changedDetails != null
    val nameError = when {
        name.isEmpty() -> stringResource(R.string.display_name_required)
        name.length > MAX_DISPLAY_NAME_LENGTH -> stringResource(R.string.display_name_too_long, MAX_DISPLAY_NAME_LENGTH)
        else -> null
    }
    LaunchedEffect(imageError) {
        if (imageError != null) selectedAvatar = null
    }
    val imagePicker =
        rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) {
                onAvatarChange()
                avatarToRemove = null
                selectedAvatar = uri
            }
        }

    val focus = LocalFocusManager.current
    AccountFormBody(
        title = stringResource(R.string.edit_profile),
        saving = saving,
        canSave = nameError == null && editedDetails.isValid && changed,
        error = if (imageError == null) (requestState as? UiRequestState.Error)?.exception else null,
        onDismiss = onDismiss,
        onSave = { onConfirm(changedName, selectedAvatar, removeAvatar, changedDetails) }
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AvatarPicker(
                displayName = editedName,
                avatar = if (removeAvatar) null else selectedAvatar ?: savedAvatar,
                hasSelection = selectedAvatar != null,
                removeAvatar = removeAvatar,
                enabled = !saving,
                onPick = {
                    imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                onRemove = {
                    avatarToRemove = savedAvatar
                    onAvatarChange()
                },
                onUndo = {
                    selectedAvatar = null
                    avatarToRemove = null
                    onAvatarChange()
                }
            )
            if (imageError != null) {
                Text(
                    stringResource(imageError),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center
                )
            }
        }
        OutlinedTextField(
            value = editedName,
            onValueChange = { value -> nameDraft = value.takeUnless { it == displayName } },
            enabled = !saving,
            label = { Text(stringResource(R.string.display_name)) },
            singleLine = true,
            shape = MaterialTheme.shapes.medium,
            textStyle = MaterialTheme.typography.bodyMedium,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
            isError = nameError != null,
            supportingText = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (nameError == null) Spacer(Modifier.weight(1f))
                    else Text(nameError, modifier = Modifier.weight(1f))
                    Text("${name.length}/$MAX_DISPLAY_NAME_LENGTH")
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
        ProfileDetailsFields(editedDetails, enabled = !saving) { detailsDraft = it }
    }
}

@Composable
private fun AvatarPicker(
    displayName: String,
    avatar: Any?,
    hasSelection: Boolean,
    removeAvatar: Boolean,
    enabled: Boolean,
    onPick: () -> Unit,
    onRemove: () -> Unit,
    onUndo: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val focus = LocalFocusManager.current
    var showActions by rememberSaveable { mutableStateOf(false) }
    var showViewer by rememberSaveable { mutableStateOf(false) }
    val hasChange = hasSelection || removeAvatar
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(96.dp)
                .clickable(
                    interactionSource = null,
                    indication = ripple(bounded = false, radius = 48.dp),
                    enabled = enabled,
                    role = Role.Button,
                    onClickLabel = stringResource(R.string.edit_avatar),
                    onClick = {
                        focus.clearFocus()
                        showActions = true
                    }
                )
        ) {
            ProfileAvatar(displayName, avatar, Modifier.fillMaxSize())
            Icon(
                Icons.Default.PhotoCamera,
                contentDescription = null,
                tint = colors.onPrimary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(32.dp)
                    .background(colors.primary, CircleShape)
                    .border(2.dp, colors.surfaceBright, CircleShape)
                    .padding(7.dp)
            )
        }
        if (hasChange) {
            IconButton(onClick = onUndo, enabled = enabled, modifier = Modifier.align(Alignment.CenterEnd)) {
                Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = stringResource(R.string.profile_undo_avatar_change))
            }
        }
    }
    if (hasChange) {
        Text(
            text = stringResource(if (removeAvatar) R.string.profile_avatar_removal_pending else R.string.profile_image_pending),
            color = colors.onSurfaceVariant,
            style = MaterialTheme.typography.labelSmall,
            textAlign = TextAlign.Center
        )
    }
    if (showActions) {
        AvatarActionSheet(
            hasPhoto = avatar != null,
            isNewPhoto = hasSelection,
            onView = { showViewer = true },
            onPick = onPick,
            onRemove = if (hasSelection) onUndo else onRemove,
            onDismiss = { showActions = false }
        )
    }
    if (showViewer && avatar != null) {
        AvatarViewer(avatar, displayName, onDismiss = { showViewer = false })
    }
}

@Preview(name = "Edit profile · Light", widthDp = 392, showBackground = true)
@Preview(
    name = "Edit profile · Dark", widthDp = 392, showBackground = true,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun EditProfileDialogPreview() {
    SpeproveTheme {
        Box(Modifier.background(MaterialTheme.colorScheme.background)) {
            EditProfileBody(
                displayName = "Nguyễn Văn An",
                avatarUrl = null,
                details = ProfileDetails(),
                requestState = UiRequestState.Idle,
                imageError = null,
                onAvatarChange = {},
                onDismiss = {},
                onConfirm = { _, _, _, _ -> }
            )
        }
    }
}
