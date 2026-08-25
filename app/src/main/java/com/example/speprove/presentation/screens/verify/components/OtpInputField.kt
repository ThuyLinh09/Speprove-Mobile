package com.example.speprove.presentation.screens.verify.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.speprove.presentation.screens.verify.VerifyUiState
import com.example.speprove.presentation.ui.theme.SpeproveTheme
import kotlinx.coroutines.delay

@Composable
fun OtpInputField(
    modifier: Modifier = Modifier,
    state: VerifyUiState,
    otpLength: Int = 6,
    shouldShowCursor: Boolean = false,
    shouldCursorBlink: Boolean = false,
    onOtpModified: (String, Boolean) -> Unit

){
    LaunchedEffect(Unit) {
        if(state.otpText.length == otpLength){
            throw IllegalArgumentException("otp should be $otpLength digits")
        }
    }
    BasicTextField(
        modifier = modifier,
        value = TextFieldValue(state.otpText, selection = TextRange(state.otpText.length)),
        onValueChange = {
            if(it.text.length <= otpLength){
                onOtpModified.invoke(it.text, it.text.length == otpLength)
            }
        },
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.NumberPassword,
            imeAction = ImeAction.Done
        ),
        decorationBox = {
            Row(horizontalArrangement = Arrangement.Center) {
                repeat(otpLength){ index ->
                    CharacterContainer(
                        index = index,
                        text = state.otpText,
                        shouldShowCursor = shouldShowCursor,
                        shouldCursorBlink = shouldCursorBlink
                    )
                    if(index != otpLength -1 ){
                        Spacer(modifier = Modifier.width(10.dp))
                    }
                }
            }
        }
    )
}

@Composable
internal fun CharacterContainer(
    index: Int,
    text: String,
    shouldShowCursor: Boolean,
    shouldCursorBlink: Boolean
){
    val isFocused = text.length == index
    val character = when {
        index < text.length -> text[index].toString()
        else -> ""
    }

    val cursorVisibile = remember { mutableStateOf(shouldShowCursor) }

    LaunchedEffect(key1 = isFocused) {
        if(isFocused && shouldShowCursor && shouldCursorBlink){
            while (true){
                delay(800)
                cursorVisibile.value = !cursorVisibile.value
            }
        }
    }

    Box(
        modifier = Modifier
            .width(44.dp)
            .height(44.dp)
            .border(
                width = when{
                    isFocused -> 2.dp
                    else -> 1.dp
                },
                color = when{
                    isFocused -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.outline
                },
                shape = RoundedCornerShape(6.dp)
            )
            .padding(4.dp),
        contentAlignment = Alignment.Center
    ){
        Text(
            text = character,
            style = MaterialTheme.typography.titleLarge,
            color = if(isFocused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )

        AnimatedVisibility(visible = isFocused && cursorVisibile.value) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .width(2.dp)
                    .height(24.dp)
                    .background(MaterialTheme.colorScheme.outline)
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun OtpInputFieldPreview() {
    SpeproveTheme() {
        OtpInputField(
            state = VerifyUiState(),
            onOtpModified = { _, _ -> }
        )
    }

}