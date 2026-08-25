package com.example.speprove.presentation.screens.home.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import com.example.speprove.domain.models.Quote

@Composable
fun RandomQuotesItem(quoteDC: Quote){
    QuotesItem(
        quoteDC = quoteDC,
        color = Color.Red,
        textColor = Color.White
    )
}

@Preview(showBackground = true)
@Composable
fun RandomQuotesItemReview(){
    RandomQuotesItem(Quote())
}