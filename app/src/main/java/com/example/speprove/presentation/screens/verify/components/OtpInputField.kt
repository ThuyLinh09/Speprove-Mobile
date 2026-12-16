package com.example.speprove.presentation.screens.verify.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.example.speprove.presentation.screens.verify.OTP_LENGTH

@Composable
internal fun OtpInputField(
    value: String,
    onValueChange: (String) -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(12.dp)
    val focus = LocalFocusManager.current
    var focused by remember { mutableStateOf(false) }

    BasicTextField(
        modifier = modifier
            .widthIn(max = 328.dp)
            .fillMaxWidth()
            .onFocusChanged { focused = it.isFocused },
        value = TextFieldValue(value, selection = TextRange(value.length)),
        enabled = enabled,
        onValueChange = {
            if (it.text.length <= OTP_LENGTH && it.text.all { digit -> digit in '0'..'9' }) {
                onValueChange(it.text)
            }
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.NumberPassword,
            imeAction = ImeAction.Done
        ),
        keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
        decorationBox = { innerTextField ->
            Box {
                Box(Modifier.matchParentSize().alpha(0f)) { innerTextField() }
                Row(
                    modifier = Modifier.fillMaxWidth().clearAndSetSemantics {},
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    repeat(OTP_LENGTH) { index ->
                        val active = enabled && focused && index == value.length
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 56.dp)
                                .background(if (active) colors.primaryContainer else colors.surface, shape)
                                .border(
                                    width = if (active) 2.dp else 1.dp,
                                    color = if (active) colors.primary else colors.outline,
                                    shape = shape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = value.getOrNull(index)?.toString().orEmpty(),
                                style = MaterialTheme.typography.titleLarge,
                                color = colors.onSurface
                            )
                        }
                    }
                }
            }
        }
    )
}
