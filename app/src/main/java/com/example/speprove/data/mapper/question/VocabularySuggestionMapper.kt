package com.example.speprove.data.mapper.question

import com.example.speprove.data.mapper.BaseMapper
import com.example.speprove.data.remote.dto.question.VocabularySuggestionResponse
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.vocabulary.VocabularySuggestion

object VocabularySuggestionMapper: BaseMapper<VocabularySuggestionResponse, VocabularySuggestion> {
    override fun toDomain(response: VocabularySuggestionResponse): VocabularySuggestion {
        return VocabularySuggestion(
            id = response.id,
            questionId = response.questionId,
            text = response.text,
            type = response.type ?: throw AppException.InvalidServerResponse,
            meaning = response.meaning,
            example = response.example,
            level = response.level ?: throw AppException.InvalidServerResponse,
            ipaUs = response.ipaUs?.trim()?.takeIf { it.isNotEmpty() },
            ipaUk = response.ipaUk?.trim()?.takeIf { it.isNotEmpty() },
            cefr = response.cefr?.trim()?.takeIf { it.isNotEmpty() }
        )
    }
}
