package com.example.speprove.presentation.screens.forecastTopic.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.speprove.domain.models.forecast.Part2Category
import com.example.speprove.presentation.ui.theme.SpeproveTheme

@Composable
fun Part2CategoriesBody(
    onCategoryClick: (String) -> Unit
){
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {

        items(Part2Category.entries){ category ->
            Part2CategoryItem(
                category = category,
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .clickable{
                        onCategoryClick(category.value)
                    }
            )
        }
    }
}

@Composable
@Preview(showBackground = true, showSystemUi = true)
private fun Part1TopicsBodyPreview(){
    SpeproveTheme() {

    }
}