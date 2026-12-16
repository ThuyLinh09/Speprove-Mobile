package com.example.speprove.presentation.screens.account.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import coil3.compose.SubcomposeAsyncImage
import com.example.speprove.R
import com.example.speprove.presentation.ui.theme.DialogMargin
import com.example.speprove.presentation.ui.theme.DialogShape
import com.example.speprove.presentation.ui.theme.SpeproveTheme

@Composable
internal fun ProfileAvatar(displayName: String, model: Any?, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center
    ) {
        var imageLoaded by remember(model) { mutableStateOf(false) }
        if (!imageLoaded) {
            Text(
                displayName.trim().take(1).uppercase().ifBlank { "?" },
                style = MaterialTheme.typography.headlineMedium,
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AvatarActionSheet(
    hasPhoto: Boolean,
    isNewPhoto: Boolean,
    onView: () -> Unit,
    onPick: () -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceBright,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        AvatarActions(
            hasPhoto = hasPhoto,
            isNewPhoto = isNewPhoto,
            onView = { onDismiss(); onView() },
            onPick = { onDismiss(); onPick() },
            onRemove = { onDismiss(); onRemove() }
        )
    }
}

@Composable
private fun AvatarActions(
    hasPhoto: Boolean,
    isNewPhoto: Boolean,
    onView: () -> Unit,
    onPick: () -> Unit,
    onRemove: () -> Unit
) {
    Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 12.dp)) {
        if (hasPhoto) {
            AvatarAction(Icons.Outlined.Visibility, stringResource(R.string.profile_view_avatar), onView)
        }
        AvatarAction(Icons.Outlined.PhotoLibrary, stringResource(R.string.profile_pick_avatar), onPick)
        if (isNewPhoto) {
            AvatarAction(Icons.AutoMirrored.Filled.Undo, stringResource(R.string.profile_undo_image), onRemove)
        } else if (hasPhoto) {
            AvatarAction(Icons.Outlined.Delete, stringResource(R.string.profile_remove_avatar), onRemove, destructive = true)
        }
    }
}

@Composable
private fun AvatarAction(icon: ImageVector, label: String, onClick: () -> Unit, destructive: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = if (destructive) colors.error else colors.onSurfaceVariant)
        Text(label, color = if (destructive) colors.error else colors.onSurface, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
internal fun AvatarViewer(avatar: Any, displayName: String, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.padding(DialogMargin).widthIn(max = 560.dp).fillMaxWidth(),
            shape = DialogShape,
            color = MaterialTheme.colorScheme.surfaceBright,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        stringResource(R.string.profile_avatar_title),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(R.string.close))
                    }
                }
                var retry by remember(avatar) { mutableIntStateOf(0) }
                key(retry) {
                    SubcomposeAsyncImage(
                        model = avatar,
                        contentDescription = stringResource(R.string.account_avatar_description, displayName),
                        modifier = Modifier.aspectRatio(1f).background(MaterialTheme.colorScheme.surfaceContainer),
                        contentScale = ContentScale.Fit,
                        loading = {
                            Box(contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                        },
                        error = {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(stringResource(R.string.profile_view_avatar_failed), style = MaterialTheme.typography.bodySmall)
                                TextButton(onClick = { retry++ }) { Text(stringResource(R.string.retry)) }
                            }
                        }
                    )
                }
            }
        }
    }
}

@Preview(name = "Avatar actions · Light", widthDp = 392)
@Preview(name = "Avatar actions · Dark", widthDp = 392, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun AvatarActionsPreview() {
    SpeproveTheme {
        Surface(color = MaterialTheme.colorScheme.surfaceBright) {
            AvatarActions(hasPhoto = true, isNewPhoto = false, onView = {}, onPick = {}, onRemove = {})
        }
    }
}
