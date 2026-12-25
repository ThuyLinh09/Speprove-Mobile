package com.example.speprove.presentation.screens.account.components

import android.content.res.Configuration
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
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
import com.example.speprove.domain.models.account.Interest
import com.example.speprove.domain.models.account.Introduction
import com.example.speprove.domain.models.account.Occupation
import com.example.speprove.domain.models.account.ProfileDetails
import com.example.speprove.domain.models.voice.Voice
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.AppCard
import com.example.speprove.presentation.common.components.IntroductionText
import com.example.speprove.presentation.common.components.NodeIcon
import com.example.speprove.presentation.common.components.ProfileAvatar
import com.example.speprove.presentation.common.components.RoundIconButton
import com.example.speprove.presentation.common.components.SkeletonCard
import com.example.speprove.presentation.common.components.TabHero
import com.example.speprove.presentation.common.components.cardBorder
import com.example.speprove.presentation.common.navigation.AppDestinations
import com.example.speprove.presentation.common.navigation.BottomNavigationBar
import com.example.speprove.presentation.common.navigation.MainTabBottomPadding
import com.example.speprove.presentation.common.utils.toBand
import com.example.speprove.presentation.screens.account.AccountUiState
import com.example.speprove.presentation.ui.theme.ScreenHorizontalPadding
import com.example.speprove.presentation.ui.theme.CardPadding
import com.example.speprove.presentation.ui.theme.SpeproveTheme
import java.text.NumberFormat

@Composable
fun AccountBody(
    state: AccountUiState,
    targetBand: Double? = null,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onEditProfile: () -> Unit = {},
    onChangePassword: () -> Unit = {},
    onChooseVoice: () -> Unit = {},
    onMicrophone: () -> Unit = {},
    onAddWidget: () -> Unit = {},
    onRetryProfile: () -> Unit = {},
    onMockTestHistory: () -> Unit = {},
    onBalanceHistory: () -> Unit = {},
    onPayment: () -> Unit = {},
    onLogout: () -> Unit = {}
) {
    val account = state.account
    val sides = Modifier.padding(horizontal = ScreenHorizontalPadding)
    val profileError = state.accountState as? UiRequestState.Error
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState, Modifier.padding(bottom = MainTabBottomPadding)) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(bottom = MainTabBottomPadding),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                TabHero(stringResource(R.string.account), stringResource(R.string.account_subtitle)) {
                    if (account != null) {
                        ProfileHeader(account, targetBand, onEditProfile)
                        CreditCard(account.balance, onPayment)
                    } else if (profileError == null) {
                        SkeletonCard(height = 96.dp)
                        SkeletonCard(height = 88.dp)
                    }
                }
            }
            if (account == null && profileError == null) {
                items(2) { SkeletonCard(sides, height = 160.dp) }
                return@LazyColumn
            }
            if (profileError != null) {
                item {
                    SettingsGroup(sides) {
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
            item {
                SettingsGroup(sides, title = stringResource(R.string.settings_account)) {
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
                        icon = Icons.Default.Widgets,
                        title = stringResource(R.string.path_widget_add),
                        onClick = onAddWidget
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
                SettingsGroup(sides, title = stringResource(R.string.settings_activity)) {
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
                SettingsGroup(sides) {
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
private fun ProfileHeader(account: Account, targetBand: Double?, onEdit: () -> Unit) {
    val name = account.fullName.ifBlank { account.email.substringBefore('@') }
    AppCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ProfileAvatar(displayName = name, model = account.avatarUrl, modifier = Modifier.size(64.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    name,
                    style = MaterialTheme.typography.titleMedium,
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
                if (targetBand != null) {
                    Text(
                        stringResource(R.string.account_target, targetBand.toBand()),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            RoundIconButton(Icons.Default.Edit, stringResource(R.string.edit_profile), onEdit)
        }
        IntroductionText(account.details.introduction, stringResource(R.string.introduction_empty))
    }
}

@Composable
private fun CreditCard(balance: Int, onPayment: () -> Unit) {
    AppCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Image(painterResource(R.drawable.credit), contentDescription = null, modifier = Modifier.size(44.dp))
            Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}) {
                Text(
                    stringResource(R.string.account_credit_balance),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(NumberFormat.getIntegerInstance().format(balance), style = MaterialTheme.typography.titleLarge)
            }
            Button(
                onClick = onPayment,
                modifier = Modifier.heightIn(min = 48.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Text(stringResource(R.string.account_top_up), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun SettingsGroup(
    modifier: Modifier = Modifier,
    title: String? = null,
    content: @Composable () -> Unit
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = cardBorder()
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
            .heightIn(min = 60.dp)
            .padding(horizontal = CardPadding, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        NodeIcon(
            icon,
            size = 40.dp,
            container = if (destructive) colors.errorContainer else colors.primaryContainer,
            content = when {
                destructive -> colors.onErrorContainer
                enabled -> colors.onPrimaryContainer
                else -> colors.onSurface.copy(alpha = 0.38f)
            }
        )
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
        hasPassword = true,
        details = ProfileDetails(
            introduction = Introduction(
                "Mình muốn luyện nói tự nhiên hơn.", Occupation.STUDENT, listOf(Interest.TRAVEL, Interest.MUSIC)
            )
        )
    )
    SpeproveTheme {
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
