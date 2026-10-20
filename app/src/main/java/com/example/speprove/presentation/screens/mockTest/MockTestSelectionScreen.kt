package com.example.speprove.presentation.screens.mockTest

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.AllInclusive
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Notes
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.speprove.domain.models.speakingSession.SpeakingSessionType
import com.example.speprove.presentation.common.config.mockTestModeConfigs
import com.example.speprove.presentation.common.models.MockTestModeInfo
import com.example.speprove.presentation.ui.theme.SpeproveTheme
import com.example.speprove.presentation.ui.theme.extendedColors

@Composable
fun MockTestSelectionScreen(
    onPartClick: (SpeakingSessionType) -> Unit
){
    Scaffold(
        modifier = Modifier.fillMaxSize()
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize(),
            contentAlignment = Alignment.Center
        ){
            Column(
                verticalArrangement = Arrangement.spacedBy(20.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp)
                    .background(MaterialTheme.colorScheme.background)

            ) {
                mockTestModeConfigs.forEach { info ->
                    when (info.type) {
                        SpeakingSessionType.MOCK_PART_1 -> PartTestCard(
                            info = info,
                            leadingIcon = Icons.Default.GraphicEq,
                            accentColor = Color(0xFF1687E8),
                            backgroundColor = MaterialTheme.extendedColors.mockPart1Background,
                            onClick = {
                                onPartClick(info.type)            }
                        )

                        SpeakingSessionType.MOCK_PART_2 -> PartTestCard(
                            info = info,
                            leadingIcon = Icons.Default.Notes,
                            accentColor = Color(0xFF00A98F),
                            backgroundColor = MaterialTheme.extendedColors.mockPart2Background,
                            onClick = {
                                onPartClick(info.type)            }
                        )

                        SpeakingSessionType.MOCK_PART_3 -> PartTestCard(
                            info = info,
                            leadingIcon = Icons.Default.ChatBubbleOutline,
                            accentColor = Color(0xFF8050F5),
                            backgroundColor = MaterialTheme.extendedColors.mockPart3Background,
                            onClick = {
                                onPartClick(info.type)            }
                        )

                        SpeakingSessionType.FULL_TEST -> FullTestCard(
                            info = info,
                            onClick = {
                                onPartClick(info.type)            }
                        )

                    }
                }
            }
        }
    }

}

@Composable
private fun PartTestCard(
    info: MockTestModeInfo,
    accentColor: Color,
    backgroundColor: Color,
    onClick: () -> Unit,
    leadingIcon: ImageVector = Icons.Default.GraphicEq,
) {
    val cardShape = RoundedCornerShape(20.dp)
    val iconShape = RoundedCornerShape(16.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(backgroundColor)
            .border(
                width = 3.dp,
                color = accentColor,
                shape = cardShape
            )
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(62.dp)
                .clip(iconShape)
                .background(accentColor.copy(alpha = 0.10f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(34.dp)
            )
        }

        Column() {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ){
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        accentColor,
                                        accentColor.copy(alpha = 0.82f)
                                    )
                                )
                            )
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = info.partLabel.uppercase(),
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(
                        text = info.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = info.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        minLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                    contentDescription = "Open ${info.partLabel}",
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            Row(
                modifier = Modifier.padding(top = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row{
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp).padding(end = 1.dp)
                    )

                    Text(
                        text = info.duration,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelSmall
                    )
                }

                VerticalDivider(
                    Modifier.padding(horizontal = 3.dp)
                        .height(10.dp),
                )

                Row {
                    Icon(
                        imageVector = Icons.Default.Description,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp).padding(end = 1.dp)
                    )

                    Text(
                        text = info.questionInfo,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelSmall
                    )
                }


                Spacer(Modifier.weight(1f))
                Row{
                    Icon(
                        imageVector = Icons.Default.ConfirmationNumber,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp).padding(end = 1.dp)
                    )

                    Text(
                        text = info.credits,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )
                }


            }
        }


    }
}

@Composable
private fun FullTestCard(
    onClick: () -> Unit,
    info: MockTestModeInfo
) {
    val shape = RoundedCornerShape(22.dp)

    val rainbowColors = listOf(
        Color(0xFF00D9FF),
        Color(0xFF4776FF),
        Color(0xFF9B45FF),
        Color(0xFFFF3DAD),
        Color(0xFFFF9F43),
        Color(0xFFFFE14A),
        Color(0xFF00D9A6),
        Color(0xFF00D9FF)
    )

    Box(
        modifier = Modifier.fillMaxWidth()
    ) {
        // Rainbow border
        Canvas(Modifier.matchParentSize()) {
            val stroke = 3.dp.toPx()
            val inset = stroke / 2

            drawRoundRect(
                brush = Brush.sweepGradient(
                    colors = rainbowColors,
                    center = Offset(
                        size.width / 2f,
                        size.height / 2f
                    )
                ),
                topLeft = Offset(inset, inset),
                size = Size(
                    size.width - stroke,
                    size.height - stroke
                ),
                cornerRadius = CornerRadius(22.dp.toPx()),
                style = Stroke(width = stroke)
            )
        }

        Row(
            modifier = Modifier
                .padding(3.dp)
                .clip(shape)
                .background(MaterialTheme.extendedColors.mockFullTestBackground)
                .clickable(onClick = onClick)
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Leading icon
            Box(
                modifier = Modifier
                    .size(62.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                Color(0xFF4776FF).copy(0.1f),
                                Color(0xFF9B45FF).copy(0.1f),
                                Color(0xFFFF3DAD).copy(0.1f)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.AllInclusive,
                    contentDescription = null,
                    tint = Color(0xFFFF3DAD),
                    modifier = Modifier.size(34.dp)
                )
            }

            Column() {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp),


                        ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            Color(0xFF4776FF),
                                            Color(0xFF9B45FF),
                                            Color(0xFFFF3DAD)
                                        )
                                    )
                                )
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = info.partLabel.uppercase(),
                                color = Color.White,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }


                        Text(
                            text = info.title,
                            color = MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            text = info.description,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall
                        )


                    }

                    Icon(
                        imageVector =
                            Icons.AutoMirrored.Filled.ArrowForwardIos,
                        contentDescription = "Open Full Test",
                        tint = Color(0xFF7442DD),
                        modifier = Modifier.size(18.dp),

                        )
                }


                Row(
                    modifier = Modifier.padding(top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row{
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp).padding(end = 1.dp)
                        )

                        Text(
                            text = info.duration,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }

                    VerticalDivider(
                        Modifier.padding(horizontal = 3.dp)
                            .height(10.dp),
                    )

                    Row {
                        Icon(
                            imageVector = Icons.Default.Description,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp).padding(end = 1.dp)
                        )

                        Text(
                            text = info.questionInfo,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    VerticalDivider(
                        Modifier.padding(horizontal = 3.dp)
                            .height(10.dp),
                    )
                    Spacer(Modifier.weight(1f))
                    Row{
                        Icon(
                            imageVector = Icons.Default.ConfirmationNumber,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp).padding(end = 1.dp)
                        )

                        Text(
                            text = info.credits,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }


                }
            }

        }
    }
}

@Composable
@Preview(showBackground = true, showSystemUi = true)
private fun MockTestSelectionScreenPreview(){
    SpeproveTheme(
        darkTheme = true
    ) {
        MockTestSelectionScreen(
            {}
        )
    }
}