package com.example.speprove.presentation.screens.account.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.speprove.presentation.screens.account.AccountRequestState
import com.example.speprove.presentation.ui.theme.SpeproveTheme
import com.example.speprove.R
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState


@Composable
fun EditProfileDialog(
    displayName: String,
    avatarUrl: String?,
    requestState: UiRequestState = UiRequestState.Idle,
    onDismiss: () -> Unit,
    onConfirm: (String, Uri?) -> Unit
) {
    var editedName by rememberSaveable { mutableStateOf(displayName) }
    var selectedAvatar by rememberSaveable { mutableStateOf<String?>(null) }
    val saving = requestState == UiRequestState.Loading
    val changed = editedName.trim() != displayName || selectedAvatar != null
    val imagePicker =
        rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) selectedAvatar = uri.toString()
        }
    val chooseImage = {
        imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false
        )
    ){
        Card(
            modifier = Modifier
                .fillMaxWidth(),
            shape = RoundedCornerShape(20.dp)
        ){
            Column(
                modifier = Modifier.padding(16.dp)
            ) {

                Text(
                    text = stringResource(R.string.edit_profile),
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                HorizontalDivider( color = MaterialTheme.colorScheme.outlineVariant )
                Spacer(Modifier.height(16.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        ProfileAvatar(
                            displayName = editedName,
                            model = selectedAvatar?.let(Uri::parse) ?: avatarUrl,
                            modifier = Modifier
                                .size(96.dp)
                                .clip(CircleShape)
                                .clickable(
                                    enabled = !saving,
                                    onClickLabel = stringResource(R.string.edit_avater),
                                    onClick = chooseImage
                                )
                        )
                        TextButton(enabled = !saving, onClick = chooseImage) {
                            Icon(
                                Icons.Default.PhotoCamera,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.edit_avater))
                        }
                    }
                    OutlinedTextField(
                        value = editedName,
                        onValueChange = { editedName = it },
                        enabled = !saving,
                        label = { Text(stringResource(R.string.display_name)) },
                        singleLine = true,
                        isError = editedName.isBlank(),
                        supportingText = { if (editedName.isBlank()) Text(stringResource(R.string.display_name_required)) },
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (requestState is UiRequestState.Error) {
                        Text(
                            stringResource(ErrorMessageProvider.get(requestState.exception)),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        enabled = !saving,
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        border = BorderStroke(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                    ) {
                        Text(
                            text = stringResource(R.string.cancel),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }

                    Button(
                        enabled = !saving && editedName.isNotBlank() && changed,
                        onClick = { onConfirm(editedName.trim(), selectedAvatar?.let(Uri::parse)) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        if (saving) {
                            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(
                            if (saving) stringResource(R.string.saving) else stringResource(R.string.save),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }
    }
}

@Preview(name = "Edit profile · Light", showBackground = true, showSystemUi = true)
@Preview(
    name = "Edit profile · Dark", showBackground = true,
    showSystemUi = true,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun EditProfileDialogPreview() {
    SpeproveTheme {
        EditProfileDialog(
            displayName = "Nguyễn Linh",
            avatarUrl = null,
            onDismiss = {},
            onConfirm = { _, _ -> }
        )
    }
}
