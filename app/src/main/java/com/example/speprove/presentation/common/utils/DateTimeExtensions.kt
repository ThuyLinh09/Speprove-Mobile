package com.example.speprove.presentation.common.utils

import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

fun String.toDisplayDateTime(): String {
    return try {
        val inputFormat = SimpleDateFormat(
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            Locale.US
        )
        inputFormat.timeZone = TimeZone.getTimeZone("UTC")

        val outputFormat = SimpleDateFormat(
            "dd/MM/yyyy • HH:mm",
            Locale.getDefault()
        )

        outputFormat.format(inputFormat.parse(this)!!)
    } catch (e: Exception) {
        this
    }
}