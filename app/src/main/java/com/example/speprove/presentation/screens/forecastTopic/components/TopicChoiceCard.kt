package com.example.speprove.presentation.screens.forecastTopic.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.speprove.presentation.common.components.NodeIcon
import com.example.speprove.presentation.common.components.cardBorder
import com.example.speprove.presentation.ui.theme.CardPadding

@Composable
internal fun TopicTile(text: String, icon: ImageVector, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        modifier = modifier.semantics { role = Role.Button },
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceBright,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = cardBorder()
    ) {
        Column(Modifier.padding(CardPadding), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            NodeIcon(icon)
            Text(text, style = MaterialTheme.typography.titleSmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
        }
    }
}

private val topicIcons = listOf(
    "gift|present" to Icons.Rounded.CardGiftcard,
    "pet|animal|bird|dog|cat|insect" to Icons.Rounded.Pets,
    "food|cook|eat|meal|breakfast|fruit|vegetable|coffee|tea|drink|chocolate|snack|dinner" to Icons.Rounded.Restaurant,
    "music|sing|song|instrument|concert" to Icons.Rounded.MusicNote,
    "film|movie|tv|television|video|cinema|actor" to Icons.Rounded.Movie,
    "photo|picture|camera|art|paint|drawing|museum" to Icons.Rounded.CameraAlt,
    "book|read|story|library|writing|handwriting|newspaper" to Icons.Rounded.AutoStories,
    "phone|app|apps|internet|computer|technology|website|ai|robot|social" to Icons.Rounded.PhoneAndroid,
    "clothes|cloth|shoes|fashion|jewellery|jewelry|hat|bag|dress|wear" to Icons.Rounded.Checkroom,
    "shop|shopping|store|money|market|mall" to Icons.Rounded.ShoppingBag,
    "bus|transport|car|train|travel|traffic|driving|bike|bicycle|plane|trip|holiday|holidays" to Icons.Rounded.DirectionsBus,
    "walk|walking|run|running|exercise|gym|dance|dancing" to Icons.Rounded.DirectionsRun,
    "sport|sports|football|swimming|game|games|team" to Icons.Rounded.SportsSoccer,
    "weather|sun|summer|winter|rain|season|sky|stars" to Icons.Rounded.WbSunny,
    "flower|flowers|plant|plants|tree|trees|garden|nature|park|environment|forest" to Icons.Rounded.LocalFlorist,
    "study|studies|school|teacher|subject|learn|learning|university|language|exam|student|science|maths" to Icons.Rounded.School,
    "work|job|office|company|career" to Icons.Rounded.Work,
    "time|morning|routine|day|daily|weekend|weekends|sleep|early|late|patience" to Icons.Rounded.Schedule,
    "friend|friends|family|people|neighbour|neighbours|neighbor|child|children|childhood|person" to Icons.Rounded.Groups,
    "home|house|hometown|live|city|town|room|building|accommodation|place|village|area" to Icons.Rounded.Home,
    "party|event|festival|birthday|celebration|plan|plans" to Icons.Rounded.Event,
    "favourite|favorite|happy|love|feeling|smile|fun" to Icons.Rounded.Favorite
).map { (words, icon) -> words.split('|').toSet() to icon }

@Composable
internal fun rememberTopicIcon(name: String): ImageVector = remember(name) {
    val words = name.lowercase().split(Regex("[^a-z]+")).flatMap { listOf(it, it.removeSuffix("s")) }.toSet()
    topicIcons.firstOrNull { (keys, _) -> keys.any { it in words } }?.second ?: Icons.Rounded.Forum
}
