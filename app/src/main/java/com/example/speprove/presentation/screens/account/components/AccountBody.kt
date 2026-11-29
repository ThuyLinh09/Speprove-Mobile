package com.example.speprove.presentation.screens.account.components

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.domain.models.voice.Voice
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.screens.account.AccountUiState
import com.example.speprove.presentation.ui.theme.SpeproveTheme
import com.example.speprove.presentation.common.components.SkeletonBlock
import com.example.speprove.presentation.common.components.SkeletonCard
import com.example.speprove.presentation.common.components.SkeletonCircle
import com.example.speprove.presentation.common.ErrorMessageProvider

@Composable
fun AccountBody(
    state: AccountUiState,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onEditProfile: () -> Unit = {},
    onChangePassword: () -> Unit = {},
    onChooseVoice: () -> Unit = {},
    onRetryProfile: () -> Unit = {},
    onMockTestHistory: () -> Unit = {},
    onBalanceHistory: () -> Unit = {},
    onPayment: () -> Unit = {},
    onLogout: () -> Unit = {}
) {
    val context = LocalContext.current
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(
            snackbarHostState,
            modifier = Modifier.padding(bottom = 70.dp)
        ) },
    ) { contentPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding),
            contentPadding = PaddingValues(
                10.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (state.account == null && state.accountState == UiRequestState.Loading) {
                item {
                    SettingsGroup {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SkeletonCircle(size = 56.dp)
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SkeletonBlock(Modifier.fillMaxWidth(0.65f).height(18.dp))
                                SkeletonBlock(Modifier.fillMaxWidth(0.85f).height(12.dp))
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        SkeletonBlock(Modifier.fillMaxWidth().height(50.dp).padding(16.dp))
                    }
                }
                items(4) { SkeletonCard(height = 78.dp, showLeading = true) }
            } else {
            val profileError = state.accountState as? UiRequestState.Error
            if (profileError != null) {
                item {
                    SettingsGroup {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = stringResource(ErrorMessageProvider.get(profileError.exception)),
                                color = MaterialTheme.colorScheme.error
                            )
                            TextButton(onClick = onRetryProfile) { Text(stringResource(R.string.retry)) }
                        }
                    }
                }
            }
            if (state.account != null) {
                item {
                    ProfileCard(
                        displayName = state.account.fullName,
                        email = state.account.email,
                        coinBalance = state.account.balance,
                        avatarUrl = state.account.avatarUrl,
                        onEdit = onEditProfile,
                        onPayment = onPayment
                    )
                }
            }

            item { SectionTitle(stringResource(R.string.settings_account)) }
            item {
                SettingsGroup {
                    SettingsRow(
                        icon = Icons.Default.Lock,
                        title = stringResource(R.string.settings_change_password),
                        subtitle = stringResource(R.string.settings_change_password_desc),
                        onClick = onChangePassword,
                        enabled = state.account != null
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsRow(
                        icon = Icons.Default.RecordVoiceOver,
                        title = stringResource(R.string.settings_voice),
                        subtitle = state.voices.firstOrNull { it.id == state.selectedVoiceId }
                            ?.displayName ?: stringResource(R.string.settings_voice_desc),
                        onClick = onChooseVoice,
                        enabled = state.account != null
                    )
                }
            }
            item { SectionTitle(stringResource(R.string.settings_activity)) }
            item {
                SettingsGroup {
                    SettingsRow(
                        icon = Icons.Default.History,
                        title = stringResource(R.string.settings_mock_test_history),
                        subtitle = stringResource(R.string.settings_mock_test_history_desc),
                        onClick = onMockTestHistory
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsRow(
                        icon = Icons.Default.AccountBalanceWallet,
                        title = stringResource(R.string.settings_balance_history),
                        subtitle = stringResource(R.string.settings_balance_history_desc),
                        onClick = onBalanceHistory
                    )
                }
            }

            item { SectionTitle("Chia sẻ & hỗ trợ") }
            item {
                SettingsGroup {
                    SettingsRow(
                        icon = Icons.Default.Share,
                        title = "Chia sẻ Speprove",
                        subtitle = "Giới thiệu ứng dụng cho bạn bè",
                        onClick = {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    "Thử ngay Speprove – ứng dụng luyện nói tiếng Anh thông minh!"
                                )
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Chia sẻ Speprove"))
                        }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsRow(
                        icon = Icons.Default.MailOutline,
                        title = "Gửi phản hồi",
                        subtitle = "Chia sẻ ý kiến với đội ngũ Speprove",
                        onClick = {
                            val feedbackIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Phản hồi Speprove")
                            }
                            context.startActivity(Intent.createChooser(feedbackIntent, "Gửi phản hồi"))
                        }
                    )
                }
            }

            item {
                Button(
                    onClick = onLogout,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                    Spacer(Modifier.size(10.dp))
                    Text("Đăng xuất", fontWeight = FontWeight.SemiBold)
                }
            }
            item {
                Spacer(Modifier.height(70.dp))
            }
            }
        }
    }

}

@Composable
private fun ProfileCard(
    displayName: String,
    email: String,
    coinBalance: Int,
    avatarUrl: String?,
    onEdit: () -> Unit,
    onPayment: () -> Unit
) {
    SettingsGroup {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ProfileAvatar(displayName = displayName, model = avatarUrl, modifier = Modifier.size(56.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = email.ifBlank { "Chưa có email" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Default.Edit, contentDescription = "Chỉnh sửa thông tin cá nhân",
                    tint = MaterialTheme.colorScheme.primary)
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AccountBalanceWallet,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )

                    Text(
                        text = "Ví credit",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Text(
                    text = "$coinBalance điểm",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            Surface(
                onClick = onPayment,
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ) {
                Row(
                    modifier = Modifier.padding(
                        horizontal = 14.dp,
                        vertical = 10.dp
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AddCircleOutline,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )

                    Text(
                        text = "Nạp",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 4.dp, top = 2.dp)
    )
}

@Composable
private fun SettingsGroup(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(content = { content() })
    }
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    enabled: Boolean = true
) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 76.dp),
        shape = RoundedCornerShape(18.dp),
        contentPadding = PaddingValues(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = subtitle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Preview(name = "Account · Light", showBackground = true, widthDp = 393, heightDp = 1852)
@Preview(name = "Account · Dark", showBackground = true, widthDp = 393, heightDp = 1852,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun AccountScreenPreview() {
    SpeproveTheme {
        AccountBody(
            state = AccountUiState(
                account = null,
                voices = listOf(
                    Voice("voice-1", "Emma", "", 0, "en-US", "", true),
                    Voice("voice-2", "James", "", 1, "en-GB", "", false)
                ),
                selectedVoiceId = "voice-1",
                voiceState = UiRequestState.Success,
            )
        )
    }
}
