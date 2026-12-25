package com.example.speprove.presentation.common.components.voiceRoom

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.domain.models.voiceRoom.VoiceRoom
import com.example.speprove.domain.models.voiceRoom.VoiceRoomLevel
import com.example.speprove.domain.models.voiceRoom.VoiceRoomTopicType
import com.example.speprove.presentation.common.components.NodeIcon
import com.example.speprove.presentation.common.components.ProfileAvatar
import com.example.speprove.presentation.common.components.cardBorder
import com.example.speprove.presentation.ui.theme.extendedColors

@Composable
internal fun VoiceRoomCard(
    room: VoiceRoom,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null
) {
    val clickModifier = if (onClick != null) Modifier.clickable(enabled = enabled, role = Role.Button, onClick = onClick) else Modifier
    Card(
        modifier = modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).then(clickModifier),
        shape = MaterialTheme.shapes.large,
        border = cardBorder(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceBright)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                        Text(
                            text = stringResource(room.topicType.labelRes()),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                        Text(
                            text = stringResource(room.level.labelRes()),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                if (room.isPrivate) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = stringResource(R.string.voice_room_private),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = room.title,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${room.host.name} · ${stringResource(R.string.voice_room_host)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            RoomSeats(room)
        }
    }
}

@Composable
private fun RoomSeats(room: VoiceRoom) {
    val colors = MaterialTheme.colorScheme
    val dash = MaterialTheme.extendedColors.path.roadDash
    val isFull = room.currentParticipants >= room.maxParticipants
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FlowRow(
            Modifier.weight(1f).clearAndSetSemantics {},
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            repeat(room.maxParticipants) { seat ->
                when {
                    seat >= room.currentParticipants -> Box(
                        Modifier.size(32.dp).drawBehind {
                            val width = 1.5.dp.toPx()
                            drawCircle(
                                dash, (size.minDimension - width) / 2,
                                style = Stroke(width, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx())))
                            )
                        }
                    )
                    seat == 0 -> ProfileAvatar(
                        room.host.name, room.host.avatar, Modifier.size(32.dp), MaterialTheme.typography.labelMedium
                    )
                    else -> NodeIcon(Icons.Default.Person, size = 32.dp)
                }
            }
        }
        Text(
            text = stringResource(R.string.voice_room_participant_count, room.currentParticipants, room.maxParticipants),
            style = MaterialTheme.typography.labelMedium,
            color = if (isFull) colors.error else colors.onSurfaceVariant
        )
    }
}

@StringRes
internal fun VoiceRoomTopicType.labelRes(): Int = when (this) {
    VoiceRoomTopicType.FREE_TALK -> R.string.voice_room_topic_free_talk
    VoiceRoomTopicType.PART_1 -> R.string.voice_room_topic_part_1
    VoiceRoomTopicType.PART_2 -> R.string.voice_room_topic_part_2
    VoiceRoomTopicType.PART_3 -> R.string.voice_room_topic_part_3
}

@StringRes
internal fun VoiceRoomLevel.labelRes(): Int = when (this) {
    VoiceRoomLevel.ALL -> R.string.voice_room_level_all
    VoiceRoomLevel.BEGINNER -> R.string.voice_room_level_beginner
    VoiceRoomLevel.INTERMEDIATE -> R.string.voice_room_level_intermediate
    VoiceRoomLevel.ADVANCED -> R.string.voice_room_level_advanced
}
