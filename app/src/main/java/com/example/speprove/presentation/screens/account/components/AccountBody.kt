package com.example.speprove.presentation.screens.account.components

import android.content.res.Configuration
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material3.Button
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.domain.models.account.Account
import com.example.speprove.domain.models.voice.Voice
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.ProfileAvatar
import com.example.speprove.presentation.common.components.SkeletonBlock
import com.example.speprove.presentation.common.components.SkeletonCircle
import com.example.speprove.presentation.common.navigation.AppDestinations
import com.example.speprove.presentation.common.navigation.BottomNavigationBar
import com.example.speprove.presentation.common.navigation.MainTabBottomPadding
import com.example.speprove.presentation.screens.account.AccountUiState
import com.example.speprove.presentation.screens.main.MainTopBar
import com.example.speprove.presentation.ui.theme.screenListPadding
import com.example.speprove.presentation.ui.theme.CardPadding
import com.example.speprove.presentation.ui.theme.SpeproveTheme
import java.text.NumberFormat

@Composable
fun AccountBody(
    state: AccountUiState,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onEditProfile: () -> Unit = {},
    onChangePassword: () -> Unit = {},
    onChooseVoice: () -> Unit = {},
    onMicrophone: () -> Unit = {},
    onRetryProfile: () -> Unit = {},
    onMockTestHistory: () -> Unit = {},
    onBalanceHistory: () -> Unit = {},
    onPayment: () -> Unit = {},
    onLogout: () -> Unit = {}
) {
    val account = state.account
    val profileError = state.accountState as? UiRequestState.Error
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState, Modifier.padding(bottom = MainTabBottomPadding)) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = screenListPadding(top = 20.dp, bottom = MainTabBottomPadding),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Text(
                    stringResource(R.string.account),
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.semantics { heading() }
                )
            }
            if (account == null && profileError == null) {
                item { AccountLoading() }
                return@LazyColumn
            }
            if (profileError != null) {
                item {
                    SettingsGroup {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(start = CardPadding, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                stringResource(ErrorMessageProvider.get(profileError.exception)),
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                            TextButton(onClick = onRetryProfile) { Text(stringResource(R.string.retry)) }
                        }
                    }
                }
            }
            if (account != null) {
                item { ProfileCard(account, onEditProfile, onPayment) }
            }
            item {
                SettingsGroup(title = stringResource(R.string.settings_account)) {
                    SettingsRow(
                        icon = Icons.Default.RecordVoiceOver,
                        title = stringResource(R.string.settings_voice),
                        value = state.voices.firstOrNull { it.id == state.selectedVoiceId }?.name,
                        onClick = onChooseVoice,
                        enabled = account != null
                    )
                    SettingsRow(
                        icon = Icons.Default.Mic,
                        title = stringResource(R.string.settings_microphone),
                        onClick = onMicrophone
                    )
                    SettingsRow(
                        icon = Icons.Default.Lock,
                        title = stringResource(
                            if (account?.hasPassword == false) R.string.set_password else R.string.change_password
                        ),
                        onClick = onChangePassword,
                        enabled = account != null
                    )
                }
            }
            item {
                SettingsGroup(title = stringResource(R.string.settings_activity)) {
                    SettingsRow(
                        icon = Icons.AutoMirrored.Filled.ReceiptLong,
                        title = stringResource(R.string.settings_balance_history),
                        onClick = onBalanceHistory
                    )
                    SettingsRow(
                        icon = Icons.Default.History,
                        title = stringResource(R.string.mock_test_history_title),
                        onClick = onMockTestHistory
                    )
                }
            }
            item {
                SettingsGroup {
                    SettingsRow(
                        icon = Icons.AutoMirrored.Filled.Logout,
                        title = stringResource(R.string.account_logout),
                        onClick = onLogout,
                        destructive = true
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileCard(account: Account, onEdit: () -> Unit, onPayment: () -> Unit) {
    val name = account.fullName.ifBlank { account.email.substringBefore('@') }
    SettingsGroup {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = CardPadding, end = 4.dp, top = 16.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ProfileAvatar(displayName = name, model = account.avatarUrl, modifier = Modifier.size(60.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    name,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    account.email.ifBlank { stringResource(R.string.account_no_email) },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onEdit) {
                Icon(
                    Icons.Default.Edit,
                    contentDescription = stringResource(R.string.edit_profile),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
        CreditBalanceRow(account.balance, onPayment)
    }
}

@Composable
private fun CreditBalanceRow(balance: Int, onPayment: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(color = colors.primaryContainer, contentColor = colors.onPrimaryContainer) {
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(Modifier.semantics(mergeDescendants = true) {}) {
                Text(stringResource(R.string.account_credit_balance), style = MaterialTheme.typography.bodySmall)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Image(painterResource(R.drawable.credit), contentDescription = null, modifier = Modifier.size(28.dp))
                    Text(NumberFormat.getIntegerInstance().format(balance), style = MaterialTheme.typography.headlineSmall)
                }
            }
            Button(
                onClick = onPayment,
                modifier = Modifier.align(Alignment.CenterVertically),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                Text(
                    stringResource(R.string.account_top_up),
                    modifier = Modifier.padding(start = 4.dp),
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}

@Composable
private fun SettingsGroup(
    title: String? = null,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (title != null) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 4.dp).semantics { heading() }
            )
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceBright,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Column { content() }
        }
    }
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    value: String? = null,
    enabled: Boolean = true,
    destructive: Boolean = false
) {
    val colors = MaterialTheme.colorScheme
    val titleColor = when {
        !enabled -> colors.onSurface.copy(alpha = 0.38f)
        destructive -> colors.error
        else -> colors.onSurface
    }
    val iconColor = if (enabled && !destructive) colors.onSurfaceVariant else titleColor
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(horizontal = CardPadding, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(24.dp))
        Text(
            title,
            modifier = if (value.isNullOrBlank()) Modifier.weight(1f) else Modifier,
            color = titleColor,
            style = MaterialTheme.typography.bodyMedium
        )
        if (!value.isNullOrBlank()) {
            Text(
                value,
                modifier = Modifier.weight(1f),
                color = iconColor,
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.End,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (!destructive) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun AccountLoading() {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SettingsGroup {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = CardPadding, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SkeletonCircle(size = 60.dp)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SkeletonBlock(Modifier.fillMaxWidth(0.6f).height(20.dp))
                    SkeletonBlock(Modifier.fillMaxWidth(0.8f).height(16.dp))
                }
            }
            SkeletonBlock(Modifier.fillMaxWidth().height(82.dp), RoundedCornerShape(0.dp))
        }
        repeat(2) {
            SkeletonBlock(Modifier.padding(top = 4.dp).fillMaxWidth(0.4f).height(28.dp))
            SkeletonBlock(Modifier.fillMaxWidth().height(112.dp), MaterialTheme.shapes.large)
        }
        SkeletonBlock(Modifier.fillMaxWidth().height(56.dp), MaterialTheme.shapes.large)
    }
}

@Preview(name = "Account · Light", device = Devices.PIXEL_7_PRO, showSystemUi = true)
@Preview(
    name = "Account · Dark", device = Devices.PIXEL_7_PRO, showSystemUi = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun AccountScreenPreview() {
    val account = Account(
        id = "preview",
        email = "nguyenan@example.com",
        fullName = "Nguyễn Văn An",
        avatarUrl = "",
        status = "ACTIVE",
        createdAt = "",
        selectedVoiceId = "voice-1",
        balance = 1250,
        hasPassword = true
    )
    SpeproveTheme {
        Scaffold(
            modifier = Modifier.fillMaxSize().statusBarsPadding(),
            topBar = { MainTopBar() }
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                AccountBody(
                    state = AccountUiState(
                        account = account,
                        accountState = UiRequestState.Success,
                        voices = listOf(Voice("voice-1", "Emma", 0, "en-US", true)),
                        selectedVoiceId = account.selectedVoiceId.orEmpty(),
                        voiceState = UiRequestState.Success
                    )
                )
                BottomNavigationBar(currentRoute = AppDestinations.PROFILE.route, onSelect = {})
            }
        }
    }
}
