package com.example.speprove.presentation.common.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import com.example.speprove.R

@Composable
internal fun ProfileAvatar(
    displayName: String,
    model: Any?,
    modifier: Modifier = Modifier,
    initialStyle: TextStyle = MaterialTheme.typography.headlineMedium
) {
    Box(
        modifier = modifier.clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center
    ) {
        var imageLoaded by remember(model) { mutableStateOf(false) }
        if (!imageLoaded) {
            Text(
                displayName.trim().take(1).uppercase().ifBlank { "?" },
                style = initialStyle,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
        if (!LocalInspectionMode.current && model != null && !(model is String && model.isBlank())) {
            AsyncImage(
                model = model,
                contentDescription = stringResource(R.string.account_avatar_description, displayName),
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                onState = { imageLoaded = it is AsyncImagePainter.State.Success }
            )
        }
    }
}
