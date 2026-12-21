package com.example.speprove.presentation.common.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.presentation.ui.theme.AppButtonShape

@Composable
internal fun AuthForm(
    isRegistration: Boolean,
    submitEnabled: Boolean,
    errorMessage: String?,
    onSubmit: () -> Unit,
    onGoogleLogin: () -> Unit,
    onSwitchForm: () -> Unit,
    onContinueAsGuest: (() -> Unit)? = null,
    fields: @Composable ColumnScope.() -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    AuthPage(logoSize = 32.dp, brandWeight = FontWeight.Medium, horizontalPadding = 20.dp) {
        Column(
            modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(if (isRegistration) R.string.create_account else R.string.login),
                style = typography.headlineSmall,
                color = colors.onSurface,
                modifier = Modifier.semantics { heading() }
            )
            Spacer(Modifier.height(24.dp))
            fields()
            if (errorMessage != null) {
                Text(
                    text = errorMessage,
                    style = typography.bodySmall,
                    color = colors.error,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
            }
            AppButton(
                title = stringResource(if (isRegistration) R.string.register else R.string.login),
                onClick = onSubmit,
                enabled = submitEnabled
            )
            GoogleAuthButton(
                label = stringResource(if (isRegistration) R.string.register_with_google else R.string.login_with_google),
                onClick = onGoogleLogin
            )
            Row(
                modifier = Modifier.padding(top = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(
                        if (isRegistration) R.string.already_have_account else R.string.dont_have_account
                    ),
                    style = typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.weight(1f, fill = false)
                )
                TextButton(onClick = onSwitchForm) {
                    Text(
                        text = stringResource(if (isRegistration) R.string.login else R.string.register),
                        style = typography.labelMedium
                    )
                }
            }
            if (onContinueAsGuest != null) {
                TextButton(onClick = onContinueAsGuest) {
                    Text(stringResource(R.string.continue_as_guest), style = typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun GoogleAuthButton(label: String, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        HorizontalDivider(Modifier.weight(1f))
        Text(stringResource(R.string.or), style = typography.bodySmall, color = colors.onSurfaceVariant)
        HorizontalDivider(Modifier.weight(1f))
    }
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = AppButtonShape,
        contentPadding = ButtonDefaults.ContentPadding
    ) {
        Row(
            modifier = Modifier.padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(R.drawable.google),
                contentDescription = null,
                modifier = Modifier.size(22.dp),
                tint = Color.Unspecified
            )
            Text(
                text = label,
                style = typography.labelLarge,
                color = colors.onSurface,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
internal fun AuthField(
    @StringRes label: Int,
    @StringRes placeholder: Int,
    value: String,
    onValueChange: (String) -> Unit,
    errorMessage: String?,
    onFocusLost: () -> Unit,
    keyboardType: KeyboardType,
    imeAction: ImeAction = ImeAction.Next
) {
    val isPassword = keyboardType == KeyboardType.Password
    val focus = LocalFocusManager.current
    var wasFocused by remember { mutableStateOf(false) }
    var passwordVisible by remember { mutableStateOf(false) }

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth().onFocusChanged {
            if (wasFocused && !it.isFocused) onFocusLost()
            wasFocused = it.isFocused
        },
        label = { Text(stringResource(label)) },
        placeholder = { Text(stringResource(placeholder)) },
        singleLine = true,
        shape = MaterialTheme.shapes.medium,
        textStyle = MaterialTheme.typography.bodyMedium,
        keyboardOptions = KeyboardOptions(
            capitalization = if (keyboardType == KeyboardType.Text) {
                KeyboardCapitalization.Words
            } else KeyboardCapitalization.None,
            keyboardType = keyboardType,
            imeAction = imeAction
        ),
        keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
        visualTransformation = if (isPassword && !passwordVisible) {
            PasswordVisualTransformation()
        } else VisualTransformation.None,
        trailingIcon = if (isPassword) {
            {
                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                    Icon(
                        imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = stringResource(
                            if (passwordVisible) R.string.account_hide_password else R.string.account_show_password
                        )
                    )
                }
            }
        } else null,
        isError = errorMessage != null,
        supportingText = if (errorMessage != null) {
            { Text(errorMessage, style = MaterialTheme.typography.bodySmall) }
        } else null
    )
}
