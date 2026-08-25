package com.example.speprove.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.example.speprove.presentation.ui.theme.SpeproveTheme

@Composable
fun AppButton(
    title: String,
    onClick: () -> Unit,
    onEnabled: Boolean = false
){

    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
            .dropShadow(
                shape = RoundedCornerShape(40.dp),
                shadow = Shadow(
                    radius = 14.dp,
                    spread = 2.dp,
                    color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.25f),
                    offset = DpOffset(
                        x = 0.dp,
                        y = 6.dp
                    )
                )
            )
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.secondaryContainer,
                        MaterialTheme.colorScheme.primary.copy(0.7f),
                        MaterialTheme.colorScheme.primary
                    )
                )
            )
            ,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ),
        enabled = onEnabled
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(3.dp)
        )
    }
//    Button(
//        onClick = onClick,
//        shape = RoundedCornerShape(16.dp),
//        modifier = Modifier.fillMaxWidth(),
//        colors = ButtonDefaults.buttonColors(
//            containerColor = MaterialTheme.colorScheme.primary,
//            contentColor = MaterialTheme.colorScheme.onPrimary
//        ),
//        enabled = onEnabled
//
//    ) {
//        Text(
//            text = title,
//            style = MaterialTheme.typography.labelLarge,
//            modifier = Modifier.padding(3.dp)
//        )
//    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun AppButtonPreview(){
    SpeproveTheme(

    ) {
        AppButton(
            title = "Đăng nhập",
            onClick = {}
        )
    }
}