package com.example.speprove.data.remote

import com.example.speprove.domain.models.attempt.AlignmentStatus
import com.example.speprove.domain.models.attempt.AnalysisProfile
import com.example.speprove.domain.models.attempt.AnalysisStage
import com.example.speprove.domain.models.attempt.AttemptStatus
import com.example.speprove.domain.models.attempt.IssueSeverity
import com.example.speprove.domain.models.file.FilePurpose
import com.example.speprove.domain.models.notification.NotificationRefType
import com.example.speprove.domain.models.payment.PaymentStatus
import com.example.speprove.domain.models.speakingSession.SpeakingSessionMode
import com.example.speprove.domain.models.speakingSession.SpeakingSessionStatus
import com.example.speprove.domain.models.speakingSession.SpeakingSessionType
import com.example.speprove.domain.models.vocabulary.VocabularySuggestionKind
import com.example.speprove.domain.models.vocabulary.VocabularySuggestionLevel
import com.example.speprove.domain.models.voiceRoom.VoiceRoomLevel
import com.example.speprove.domain.models.voiceRoom.VoiceRoomPolicy
import com.example.speprove.domain.models.voiceRoom.VoiceRoomStatus
import com.example.speprove.domain.models.voiceRoom.VoiceRoomTopicType
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.JsonDeserializer
import com.google.gson.JsonSerializer

internal fun createApiGson(): Gson = GsonBuilder()
    .registerEnumValues(AnalysisProfile::value)
    .registerEnumValues(AnalysisStage::value)
    .registerEnumValues(AlignmentStatus::value)
    .registerEnumValues(AttemptStatus::value, names = true, aliases = mapOf("scoring" to AttemptStatus.PROCESSING))
    .registerEnumValues(IssueSeverity::value)
    .registerEnumValues(FilePurpose::value, exact = true)
    .registerEnumValues(NotificationRefType::value, exact = true)
    .registerEnumValues(SpeakingSessionMode::value)
    .registerEnumValues(SpeakingSessionStatus::value, names = true)
    .registerEnumValues(SpeakingSessionType::value)
    .registerEnumValues(PaymentStatus::value, exact = true)
    .registerEnumValues(VocabularySuggestionKind::value)
    .registerEnumValues(VocabularySuggestionLevel::value)
    .registerEnumValues(VoiceRoomLevel::value, exact = true)
    .registerEnumValues(VoiceRoomPolicy::value, exact = true)
    .registerEnumValues(VoiceRoomStatus::value, exact = true)
    .registerEnumValues(VoiceRoomTopicType::value, exact = true)
    .create()

private inline fun <reified E : Enum<E>> GsonBuilder.registerEnumValues(
    crossinline value: (E) -> Any,
    exact: Boolean = false,
    names: Boolean = false,
    aliases: Map<String, E> = emptyMap()
): GsonBuilder {
    val byValue = enumValues<E>().associateBy { value(it).toString() }.toMutableMap()
    if (names) byValue.putAll(enumValues<E>().associateBy { it.name.lowercase() })
    byValue.putAll(aliases)
    val serializer = JsonSerializer<E> { item, _, context -> context.serialize(value(item)) }
    val deserializer = JsonDeserializer<E?> { json, _, _ ->
        if (!json.isJsonPrimitive || json.asJsonPrimitive.isBoolean) return@JsonDeserializer null
        val key = json.asString
        byValue[if (exact) key else key.trim().lowercase()]
    }
    return registerTypeAdapter(E::class.java, deserializer)
        .registerTypeAdapter(E::class.java, serializer)
}
