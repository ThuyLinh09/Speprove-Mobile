package com.example.speprove.presentation.screens.account.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.speprove.R
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.screens.account.MAX_DISPLAY_NAME_LENGTH
import com.example.speprove.presentation.ui.theme.SpeproveTheme

@Composable
fun EditProfileDialog(
    displayName: String,
    avatarUrl: String?,
    requestState: UiRequestState,
    imageError: Int?,
    onAvatarChange: () -> Unit,
    onDismiss: () -> Unit,
    onConfirm: (String?, Uri?, Boolean) -> Unit
) {
    val saving = requestState == UiRequestState.Loading
    Dialog(
        onDismissRequest = { if (!saving) onDismiss() },
        properties = DialogProperties(
            dismissOnBackPress = !saving,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        EditProfileBody(
            displayName = displayName,
            avatarUrl = avatarUrl,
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
    requestState: UiRequestState,
    imageError: Int?,
    onAvatarChange: () -> Unit,
    onDismiss: () -> Unit,
    onConfirm: (String?, Uri?, Boolean) -> Unit
) {
    var nameDraft by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedAvatar by rememberSaveable { mutableStateOf<Uri?>(null) }
    var avatarToRemove by rememberSaveable { mutableStateOf<String?>(null) }
    val savedAvatar = avatarUrl?.takeIf { it.isNotBlank() }
    val removeAvatar = savedAvatar != null && avatarToRemove == savedAvatar
    val editedName = nameDraft ?: displayName
    val saving = requestState == UiRequestState.Loading
    val name = editedName.trim()
    val changedName = name.takeUnless { it == displayName.trim() }
    val changed = changedName != null || selectedAvatar != null || removeAvatar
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
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.padding(12.dp).widthIn(max = 480.dp).fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = colors.surfaceBright,
        contentColor = colors.onSurface
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(stringResource(R.string.edit_profile), style = MaterialTheme.typography.titleLarge)
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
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
                            color = colors.error,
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
                    shape = RoundedCornerShape(12.dp),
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
                if (requestState is UiRequestState.Error && imageError == null) {
                    Text(
                        stringResource(ErrorMessageProvider.get(requestState.exception)),
                        color = colors.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(
                    enabled = !saving,
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Text(stringResource(R.string.cancel), style = MaterialTheme.typography.labelMedium)
                }
                Button(
                    enabled = !saving && nameError == null && changed,
                    onClick = {
                        focus.clearFocus()
                        onConfirm(changedName, selectedAvatar, removeAvatar)
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    if (saving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = LocalContentColor.current,
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        stringResource(if (saving) R.string.saving else R.string.save),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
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
                requestState = UiRequestState.Idle,
                imageError = null,
                onAvatarChange = {},
                onDismiss = {},
                onConfirm = { _, _, _ -> }
            )
        }
    }
}
