package com.example.speprove.domain.models

import com.google.gson.annotations.SerializedName

data class Quote(
    val author: String? = null,
    val id: Int? = null,
    @SerializedName("quote")
    val quote: String? = null
)