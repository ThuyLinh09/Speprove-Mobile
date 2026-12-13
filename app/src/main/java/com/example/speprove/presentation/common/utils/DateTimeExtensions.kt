package com.example.speprove.presentation.common.utils

import java.text.SimpleDateFormat
import java.text.ParsePosition
import java.util.Locale
import java.util.TimeZone

fun String.toDisplayDateTime(): String {
    val patterns = listOf("yyyy-MM-dd'T'HH:mm:ss.SSSXXX", "yyyy-MM-dd'T'HH:mm:ssXXX")
    val date = patterns.firstNotNullOfOrNull { pattern ->
        val inputFormat = SimpleDateFormat(pattern, Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
            isLenient = false
        }
        val position = ParsePosition(0)
        inputFormat.parse(this, position)?.takeIf { position.index == length }
    } ?: return this

    return SimpleDateFormat("dd/MM/yyyy • HH:mm", Locale.getDefault()).format(date)
}
