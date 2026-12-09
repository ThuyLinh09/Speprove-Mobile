package com.example.speprove.data.local

import android.content.Context
import android.util.Base64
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

    private fun accountKey(): String? {
        val payload = tokens.getAccessToken()?.split('.')?.getOrNull(1) ?: return null
        return runCatching {
            val json = String(Base64.decode(payload, Base64.URL_SAFE), Charsets.UTF_8)
            JSONObject(json).getString("_id").takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    fun read(): PracticeBookmark? {
        val key = accountKey() ?: return null
        val raw = preferences.getString(key, null) ?: return null
        return runCatching {
            val json = JSONObject(raw)
            PracticeBookmark(json.getString("forecast"), json.getString("question"),
                json.getInt("part"), json.getString("content"))
        }.getOrNull()
    }

    fun save(bookmark: PracticeBookmark) {
        val key = accountKey() ?: return
        val json = JSONObject().put("forecast", bookmark.forecastId)
            .put("question", bookmark.forecastQuestionId).put("part", bookmark.part)
            .put("content", bookmark.content)
        preferences.edit().putString(key, json.toString()).apply()
    }

    fun forgetIfMissing(questionId: String) {
        val key = accountKey() ?: return
        if (read()?.forecastQuestionId == questionId) preferences.edit().remove(key).apply()
    }
}
