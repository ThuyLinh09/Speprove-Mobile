package com.example.speprove.presentation.common.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.domain.models.account.Interest
import com.example.speprove.domain.models.account.Introduction
import com.example.speprove.domain.models.account.Occupation

@get:StringRes
internal val Occupation.labelRes: Int
    get() = when (this) {
        Occupation.PUPIL -> R.string.occupation_pupil
        Occupation.STUDENT -> R.string.occupation_student
        Occupation.WORKING -> R.string.occupation_working
        Occupation.OTHER -> R.string.occupation_other
    }

@get:StringRes
internal val Interest.labelRes: Int
    get() = when (this) {
        Interest.TRAVEL -> R.string.interest_travel
        Interest.MOVIES -> R.string.interest_movies
        Interest.MUSIC -> R.string.interest_music
        Interest.SPORTS -> R.string.interest_sports
        Interest.READING -> R.string.interest_reading
        Interest.COOKING -> R.string.interest_cooking
        Interest.TECHNOLOGY -> R.string.interest_technology
        Interest.GAMES -> R.string.interest_games
    }

@Composable
internal fun IntroductionText(introduction: Introduction, emptyText: String, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (introduction.isEmpty) {
            Text(emptyText, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            return@Column
        }
        introduction.occupation?.takeIf { it != Occupation.OTHER }?.let {
            Text(stringResource(it.labelRes), style = MaterialTheme.typography.titleSmall)
        }
        if (introduction.interests.isNotEmpty()) {
            val likes = introduction.interests.map { stringResource(it.labelRes).lowercase() }.joinToString(", ")
            Text(
                stringResource(R.string.introduction_likes, likes),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )
        }
        if (introduction.bio.isNotBlank()) {
            Text(introduction.bio, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
