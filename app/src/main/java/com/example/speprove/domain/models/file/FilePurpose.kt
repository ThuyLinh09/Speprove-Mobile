package com.example.speprove.domain.models.file

enum class FilePurpose(
    val value: String,
    val maxSizeBytes: Long,
    private val mimeTypes: Map<String, String>
) {
    AVATAR(
        "AVATAR",
        5L * 1024 * 1024,
        mapOf(
            "jpg" to "image/jpeg",
            "jpeg" to "image/jpeg",
            "png" to "image/png",
            "webp" to "image/webp"
        )
    ),
    SPEAKING_AUDIO(
        "SPEAKING_AUDIO",
        15L * 1024 * 1024,
        mapOf(
            "m4a" to "audio/mp4",
            "mp4" to "audio/mp4",
            "webm" to "audio/webm",
            "mp3" to "audio/mpeg",
            "ogg" to "audio/ogg",
            "oga" to "audio/ogg",
            "wav" to "audio/wav"
        )
    );

    fun mimeTypeFor(extension: String): String? = mimeTypes[extension.lowercase()]

    fun extensionFor(mimeType: String?): String? =
        mimeTypes.entries.firstOrNull { it.value == mimeType }?.key
}
