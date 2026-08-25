package com.example.speprove.domain.models

data class HomeQuotesDC(
    val randomQuote: Quote? = null,
    val allQuotesList: List<Quote>? = null
) {
}