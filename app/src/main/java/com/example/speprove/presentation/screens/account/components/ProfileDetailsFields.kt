package com.example.speprove.presentation.screens.account.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.domain.models.account.Interest
import com.example.speprove.domain.models.account.Introduction
import com.example.speprove.domain.models.account.Occupation
import com.example.speprove.domain.models.account.ProfileDetails
import com.example.speprove.presentation.common.components.labelRes

internal val ProfileDetailsSaver = listSaver<ProfileDetails?, String>(
    save = { details ->
        if (details == null) emptyList()
        else with(details.introduction) {
            listOf(details.phone, bio, occupation?.name.orEmpty()) + interests.map { it.name }
        }
    },
    restore = { saved ->
        ProfileDetails(
            phone = saved[0],
            introduction = Introduction(
                bio = saved[1],
                occupation = Occupation.entries.firstOrNull { it.name == saved[2] },
                interests = saved.drop(3).map(Interest::valueOf)
            )
        )
    }
)

@Composable
internal fun ProfileDetailsFields(details: ProfileDetails, enabled: Boolean, onChange: (ProfileDetails) -> Unit) {
    val introduction = details.introduction
    val changeIntroduction = { value: Introduction -> onChange(details.copy(introduction = value)) }
    PhoneField(details, enabled) { onChange(details.copy(phone = it)) }
    HorizontalDivider()
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            stringResource(R.string.introduction_title),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() }
        )
        Text(
            stringResource(R.string.introduction_description),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    ChipGroup(
        title = stringResource(R.string.introduction_occupation),
        options = Occupation.entries,
        label = { stringResource(it.labelRes) },
        isSelected = { it == introduction.occupation },
        isEnabled = { enabled }
    ) { occupation ->
        changeIntroduction(introduction.copy(occupation = occupation.takeIf { it != introduction.occupation }))
    }
    val interests = introduction.interests
    ChipGroup(
        title = stringResource(R.string.introduction_interests, Introduction.MAX_INTERESTS),
        options = Interest.entries,
        label = { stringResource(it.labelRes) },
        isSelected = { it in interests },
        isEnabled = { enabled && (it in interests || interests.size < Introduction.MAX_INTERESTS) }
    ) { interest ->
        changeIntroduction(
            introduction.copy(interests = if (interest in interests) interests - interest else interests + interest)
        )
    }
    OutlinedTextField(
        value = introduction.bio,
        onValueChange = { changeIntroduction(introduction.copy(bio = it.take(Introduction.MAX_BIO_LENGTH))) },
        enabled = enabled,
        label = { Text(stringResource(R.string.introduction_bio)) },
        minLines = 3,
        maxLines = 5,
        shape = MaterialTheme.shapes.medium,
        textStyle = MaterialTheme.typography.bodyMedium,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        supportingText = {
            Text(
                "${introduction.bio.length}/${Introduction.MAX_BIO_LENGTH}",
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.End
            )
        },
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun PhoneField(details: ProfileDetails, enabled: Boolean, onChange: (String) -> Unit) {
    val isError = !details.hasValidPhone
    OutlinedTextField(
        value = details.phone,
        onValueChange = onChange,
        enabled = enabled,
        label = { Text(stringResource(R.string.phone_number)) },
        singleLine = true,
        shape = MaterialTheme.shapes.medium,
        textStyle = MaterialTheme.typography.bodyMedium,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Done),
        isError = isError,
        supportingText = {
            Text(stringResource(if (isError) R.string.phone_number_invalid else R.string.phone_number_private))
        },
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun <T> ChipGroup(
    title: String,
    options: List<T>,
    label: @Composable (T) -> String,
    isSelected: (T) -> Boolean,
    isEnabled: (T) -> Boolean,
    onClick: (T) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { option ->
                FilterChip(
                    selected = isSelected(option),
                    onClick = { onClick(option) },
                    label = { Text(label(option), style = MaterialTheme.typography.labelMedium) },
                    enabled = isEnabled(option),
                    modifier = Modifier.heightIn(min = 40.dp)
                )
            }
        }
    }
}
