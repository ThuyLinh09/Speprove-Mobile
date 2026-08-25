package com.example.speprove.domain.repository

import com.example.speprove.domain.models.AllQuotesDC
import com.example.speprove.domain.models.Quote
import retrofit2.Response

interface QuoteRepository {
    suspend fun getAllQuotes(): Response<AllQuotesDC>

    suspend fun getRandomQuote(): Response<Quote>

    suspend fun getSingleQuote(id: String): Response<Quote>
}