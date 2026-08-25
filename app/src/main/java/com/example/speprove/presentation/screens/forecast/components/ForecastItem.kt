package com.example.speprove.presentation.screens.forecast.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.example.speprove.R
import com.example.speprove.domain.models.forecast.Forecast
import com.example.speprove.presentation.ui.theme.SpeproveTheme

@Composable
fun ForecastItem(
    forecast: Forecast,
    modifier: Modifier = Modifier
){
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = modifier
                .dropShadow(
                    shape = RoundedCornerShape(15.dp),
                    shadow = Shadow(
                        radius = 5.dp,
                        spread = 2.dp,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.1f),
                    )
                )
                .width(160.dp)
                .height(280.dp),
            border = BorderStroke(
                width = 2.dp,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
            ),
            colors = CardDefaults.cardColors(MaterialTheme.colorScheme.primaryContainer.copy(0.01f))
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AsyncImage(
                    model = forecast.thumbnail,
                    contentDescription = forecast.name,
                    placeholder = painterResource(R.drawable.forecast_thumbnail),
                    error = painterResource(R.drawable.forecast_thumbnail),
                    fallback = painterResource(R.drawable.forecast_thumbnail),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth()
                        .weight(1f)
                )

                Text(
                    text = forecast.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp)
                        .padding(top = 10.dp),
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

}
