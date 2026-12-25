package com.example.speprove.domain.models.account

private val phonePattern = Regex("\\+?[0-9]{8,15}")
private val spaces = Regex("\\s+")

data class ProfileDetails(
    val phone: String = "",
    val introduction: Introduction = Introduction()
) {
    val hasValidPhone: Boolean get() = phone.replace(spaces, "").let { it.isEmpty() || phonePattern.matches(it) }

    val isValid: Boolean
        get() = hasValidPhone && introduction.bio.trim().length <= Introduction.MAX_BIO_LENGTH &&
            introduction.interests.size <= Introduction.MAX_INTERESTS

    fun normalized(): ProfileDetails = ProfileDetails(
        phone = phone.replace(spaces, ""),
        introduction = introduction.copy(bio = introduction.bio.trim())
    )
}
