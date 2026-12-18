package com.example.speprove.testing

import com.example.speprove.domain.models.account.Account
import com.example.speprove.domain.models.attempt.Attempt
import com.example.speprove.domain.models.attempt.AttemptScores
import com.example.speprove.domain.models.attempt.AttemptStatus
import com.example.speprove.domain.models.notification.AppNotification
import com.example.speprove.domain.models.notification.NotificationRefType
import com.example.speprove.domain.models.pagination.Page
import com.example.speprove.domain.models.pagination.Pagination
import com.example.speprove.domain.models.question.Question
import com.example.speprove.domain.models.speakingSession.SpeakingSession
import com.example.speprove.domain.models.speakingSession.SpeakingSessionStatus
import com.example.speprove.domain.models.speakingSession.SpeakingSessionType
import com.example.speprove.domain.models.voiceRoom.VoiceRoom
import com.example.speprove.domain.models.voiceRoom.VoiceRoomHost
import com.example.speprove.domain.models.voiceRoom.VoiceRoomLevel
import com.example.speprove.domain.models.voiceRoom.VoiceRoomMember
import com.example.speprove.domain.models.voiceRoom.VoiceRoomPolicy
import com.example.speprove.domain.models.voiceRoom.VoiceRoomStatus
import com.example.speprove.domain.models.voiceRoom.VoiceRoomTopicType

fun <T> pageOf(vararg items: T) = Page(items.toList(), Pagination(1, 10, items.size, 1, false, false))

fun user(id: String = "an", name: String = "Minh An", balance: Int = 20) =
    Account(id, "an@example.com", name, "https://example.com/avatar.png", "ACTIVE",
        "2026-01-01", null, balance, true)

fun session(id: String, status: SpeakingSessionStatus) =
    SpeakingSession(id, "an", "forecast", "v1", SpeakingSessionType.MOCK_PART_1, status,
        null, "2026-01-01T00:00:00Z", null, null, null, 0)

fun question(id: String, order: Int, part: Int = 1, title: String = "Travel question $order") =
    Question(id, "source-$id", title, part, order, order - 1, order + 1, null, null, null, null)

fun answer(id: String, status: AttemptStatus = AttemptStatus.DONE) =
    Attempt(id, 1, 1, null, false, status, null, null,
        if (status == AttemptStatus.DONE) AttemptScores(6.5, 6.0, 6.5, 7.0, 5.5) else null,
        null, "2026-01-01T10:00:00Z", "2026-01-01T10:00:00Z", null, null, null, null, "q1")

fun room() = VoiceRoom(
    "room", "Travel A", VoiceRoomTopicType.PART_1, VoiceRoomLevel.BEGINNER, 4, false,
    VoiceRoomHost("minh", "Minh", null), VoiceRoomStatus.ACTIVE, 3,
    listOf(VoiceRoomMember("minh", "Minh", null), VoiceRoomMember("an", "An", null),
        VoiceRoomMember("binh", "Bình", null)),
    VoiceRoomPolicy.ALL, VoiceRoomPolicy.HOST_ONLY, "2026-01-01T10:00:00Z"
)

fun notices() = listOf(
    AppNotification("test", "Test results", "Result ready", "2026-01-01T10:00:00Z",
        true, NotificationRefType.MOCK_TEST, "session"),
    AppNotification("credit", "Payment received", "Added 50", "2026-01-01T09:00:00Z",
        true, NotificationRefType.PAYMENT, "payment"),
    AppNotification("old", "Already read", "", "2026-01-01T08:00:00Z", false, null, null)
)
