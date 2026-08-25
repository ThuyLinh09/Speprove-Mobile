package com.example.speprove.data.repositoryImpl

import com.example.speprove.data.remote.ApiInterface
import com.example.speprove.domain.models.AllQuotesDC
import com.example.speprove.domain.models.Quote
import com.example.speprove.domain.repository.QuoteRepository
import retrofit2.Response
import javax.inject.Inject

class QuoteRepositoryImpl @Inject constructor(
    private val apiInterface: ApiInterface
): QuoteRepository {
    override suspend fun getAllQuotes(): Response<AllQuotesDC> {
        return apiInterface.getAllQuotes()
    }

    override suspend fun getRandomQuote(): Response<Quote> {
        return apiInterface.getRandomQuote()
    }

    override suspend fun getSingleQuote(id: String): Response<Quote> {
        return apiInterface.getSingleQuotes(id = id)
    }

}