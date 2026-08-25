package com.example.speprove.presentation.screens.home.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.lazy.items
import com.example.speprove.domain.models.HomeQuotesDC

@Composable
fun HomeBody(
    homeQuotesDC : HomeQuotesDC,
    onClick : (id:String) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(10.dp)
    ) {
        item{
            homeQuotesDC.randomQuote?.let {
                HeadingTitle(title = "Random Quotes")
                RandomQuotesItem(homeQuotesDC.randomQuote)
            }

        }
        item{
            HeadingTitle(title = "Quotes")
        }
        items(homeQuotesDC.allQuotesList ?: emptyList()){
            QuotesItem(
                quoteDC = it,
                modifier = Modifier.clickable{
                    onClick(it.id.toString())
                }

            )
        }

    }
}

@Preview(showBackground = true)
@Composable
private fun HomeBodyPreview(){
    HomeBody(HomeQuotesDC()){}
}