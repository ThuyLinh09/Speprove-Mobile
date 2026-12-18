package com.example.speprove.data.local

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import org.json.JSONObject
import javax.inject.Inject

data class PracticeBookmark(
    val forecastId: String,
    val forecastQuestionId: String,
    val part: Int,
    val content: String
)

class PracticeProgressStore @Inject constructor(
    @ApplicationContext context: Context,
    private val tokens: TokenStorage
) {
    private val preferences = context.getSharedPreferences("practice_positions", Context.MODE_PRIVATE)

    fun read(): PracticeBookmark? = tokens.getAccountId()?.let(::readForAccount)

    private fun readForAccount(accountId: String): PracticeBookmark? {
        val raw = preferences.getString(accountId, null) ?: return null
        return runCatching {
            val json = JSONObject(raw)
            PracticeBookmark(json.getString("forecast"), json.getString("question"),
                json.getInt("part"), json.getString("content"))
        }.getOrNull()
    }

    fun save(bookmark: PracticeBookmark) {
        val key = tokens.getAccountId() ?: return
        val json = JSONObject().put("forecast", bookmark.forecastId)
            .put("question", bookmark.forecastQuestionId).put("part", bookmark.part)
            .put("content", bookmark.content)
        preferences.edit().putString(key, json.toString()).apply()
    }

    fun forgetIfMissing(questionId: String) {
        val key = tokens.getAccountId() ?: return
        if (readForAccount(key)?.forecastQuestionId == questionId) preferences.edit().remove(key).apply()
    }
}
