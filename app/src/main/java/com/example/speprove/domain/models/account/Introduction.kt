package com.example.speprove.domain.models.account

enum class Occupation { PUPIL, STUDENT, WORKING, OTHER }

enum class Interest { TRAVEL, MOVIES, MUSIC, SPORTS, READING, COOKING, TECHNOLOGY, GAMES }

data class Introduction(
    val bio: String = "",
    val occupation: Occupation? = null,
    val interests: List<Interest> = emptyList()
) {
    val isEmpty: Boolean
        get() = bio.isBlank() && interests.isEmpty() && (occupation == null || occupation == Occupation.OTHER)

    companion object {
        const val MAX_BIO_LENGTH = 150
        const val MAX_INTERESTS = 3
    }
}
