package com.example.speprove.domain.models.voiceRoom

data class VoiceRoomInvite(val roomId: String, val code: String? = null) {
    companion object {
        private const val ROOMS_URL = "https://speprove.app/voice-rooms"
        private val link = Regex(
            """https?://(?:www\.)?speprove\.app/(?:[a-z]{2}/)?voice-rooms/([0-9a-f]{24})/?(\?[^\s#]*)?""",
            RegexOption.IGNORE_CASE
        )
        private val codeParam = Regex("""[?&]invite=([\w-]+)""")

        fun parse(text: String): VoiceRoomInvite? {
            val match = link.find(text) ?: return null
            return VoiceRoomInvite(match.groupValues[1], codeParam.find(match.groupValues[2])?.groupValues?.get(1))
        }

        fun linkTo(room: VoiceRoom): String? = when {
            !room.isPrivate -> "$ROOMS_URL/${room.id}"
            room.inviteCode != null -> "$ROOMS_URL/${room.id}?invite=${room.inviteCode}"
            else -> null
        }
    }
}
