package com.example.speprove.data.remote

import com.example.speprove.domain.models.attempt.AlignmentStatus
import com.example.speprove.domain.models.attempt.AnalysisProfile
import com.example.speprove.domain.models.attempt.AnalysisStage
import com.example.speprove.domain.models.attempt.AttemptStatus
import com.example.speprove.domain.models.payment.PaymentStatus
import com.example.speprove.domain.models.speakingSession.SpeakingSessionStatus
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.JsonDeserializer

internal fun createApiGson(): Gson = GsonBuilder()
    .registerEnumValues(AnalysisProfile::value)
    .registerEnumValues(AnalysisStage::value)
    .registerEnumValues(AlignmentStatus::value)
    .registerEnumValues(AttemptStatus::value)
    .registerEnumValues(SpeakingSessionStatus::value)
    .registerEnumValues(PaymentStatus::value, exact = true)
    .create()

private inline fun <reified E : Enum<E>> GsonBuilder.registerEnumValues(
    value: (E) -> Any,
    exact: Boolean = false
): GsonBuilder {
    val byValue = enumValues<E>().associateBy { value(it).toString() }
    val deserializer = JsonDeserializer<E?> { json, _, _ ->
        if (!json.isJsonPrimitive || json.asJsonPrimitive.isBoolean) return@JsonDeserializer null
        val key = json.asString
        byValue[if (exact) key else key.trim().lowercase()]
    }
    return registerTypeAdapter(E::class.java, deserializer)
}
