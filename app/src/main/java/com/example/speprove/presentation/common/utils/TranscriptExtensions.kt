package com.example.speprove.presentation.common.utils

import com.example.speprove.presentation.common.models.TranscriptWord

fun String.toTranscriptWords(): List<TranscriptWord> {
    return trim()
        .split(Regex("\\s+"))
        .filter { it.isNotBlank() }
        .mapIndexed { index, word ->
            TranscriptWord(
                index = index,
                text = word
            )
        }
}