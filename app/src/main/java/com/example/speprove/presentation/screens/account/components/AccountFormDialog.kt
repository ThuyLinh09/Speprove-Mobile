package com.example.speprove.presentation.screens.account.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.speprove.R
import com.example.speprove.domain.exception.AppException
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.ui.theme.DialogMargin
import com.example.speprove.presentation.ui.theme.DialogShape

@Composable
internal fun AccountFormDialog(
    saving: Boolean,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    Dialog(
        onDismissRequest = { if (!saving) onDismiss() },
        properties = DialogProperties(
            dismissOnBackPress = !saving,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        ),
        content = content
    )
}

@Composable
internal fun AccountFormBody(
    title: String,
    saving: Boolean,
    canSave: Boolean,
    error: AppException?,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
    confirmLabel: String = stringResource(R.string.save),
    confirmColors: ButtonColors = ButtonDefaults.buttonColors(),
    content: @Composable () -> Unit
) {
    val focus = LocalFocusManager.current
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.padding(DialogMargin).widthIn(max = 480.dp).fillMaxWidth(),
        shape = DialogShape,
        color = colors.surfaceBright,
        contentColor = colors.onSurface
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                content()
                if (error != null) {
                    Text(
                        stringResource(ErrorMessageProvider.get(error)),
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
                    enabled = !saving && canSave,
                    colors = confirmColors,
                    onClick = {
                        focus.clearFocus()
                        onSave()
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
                        if (saving) stringResource(R.string.saving) else confirmLabel,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
}
