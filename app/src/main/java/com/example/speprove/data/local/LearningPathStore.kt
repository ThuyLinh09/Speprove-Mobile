package com.example.speprove.data.local

import android.content.Context
import android.content.Intent
import com.example.speprove.domain.models.learningPath.LearningPath
import com.example.speprove.domain.models.learningPath.PathStage
import dagger.hilt.android.qualifiers.ApplicationContext
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

/** What the home screen widget shows without a request. */
data class LearningPathSnapshot(
    val stage: PathStage,
    val order: Int?,
    val date: String?,
    val taskCount: Int,
    val tasksDone: Int,
    val minutes: Int,
    val isScoring: Boolean,
    val sessionsDone: Int,
    val sessionsPlanned: Int,
    val starterLeft: Int,
    val level: Double?,
    val targetBand: Double?
)

@Singleton
class LearningPathStore @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val tokens: TokenStorage
) {
    private val preferences = context.getSharedPreferences("learning_path", Context.MODE_PRIVATE)

    fun save(path: LearningPath, generation: Long?) {
        val account = tokens.getAccountIdForSession(generation) ?: return
        val session = path.session
        val json = JSONObject()
            .put("stage", path.stage.name)
            .put("order", session?.order)
            .put("date", session?.date)
            .put("taskCount", session?.tasks?.size ?: 0)
            .put("tasksDone", session?.tasks?.count { it.done } ?: 0)
            .put("minutes", session?.minutes ?: 0)
            .put("isScoring", session != null && session.nextTask == null && session.tasks.any { it.scoring })
            .put("sessionsDone", path.week?.sessionsDone ?: 0)
            .put("sessionsPlanned", path.week?.sessionsPlanned ?: 0)
            .put("starterLeft", path.starterParts?.count { !it.done } ?: 0)
            .put("level", path.level?.overall)
            .put("targetBand", path.goal?.targetBand)
        preferences.edit().putString(SNAPSHOT_KEY + account, json.toString()).apply()
        notifyChanged()
    }

    /** Null for a guest and for an account that has not opened its path here. */
    fun read(): LearningPathSnapshot? {
        val raw = preferences.getString(SNAPSHOT_KEY + (tokens.getAccountId() ?: return null), null) ?: return null
        return runCatching {
            val json = JSONObject(raw)
            fun number(key: String) = json.optDouble(key).takeUnless(Double::isNaN)
            LearningPathSnapshot(
                stage = PathStage.valueOf(json.getString("stage")),
                order = number("order")?.toInt(),
                date = json.optString("date").takeIf { it.isNotBlank() },
                taskCount = json.getInt("taskCount"),
                tasksDone = json.getInt("tasksDone"),
                minutes = json.getInt("minutes"),
                isScoring = json.getBoolean("isScoring"),
                sessionsDone = json.getInt("sessionsDone"),
                sessionsPlanned = json.getInt("sessionsPlanned"),
                starterLeft = json.getInt("starterLeft"),
                level = number("level"),
                targetBand = number("targetBand")
            )
        }.getOrNull()
    }

    val isSignedIn: Boolean get() = tokens.accountSessionGeneration() != null

    fun readSeenNews(): Set<String> = tokens.getAccountId()
        ?.let { preferences.getStringSet(NEWS_KEY + it, null)?.toSet() }.orEmpty()

    fun saveSeenNews(keys: Set<String>) {
        val account = tokens.getAccountId() ?: return
        preferences.edit().putStringSet(NEWS_KEY + account, keys).apply()
    }

    fun notifyChanged() {
        context.sendBroadcast(Intent(ACTION_LEARNING_PATH_CHANGED).setPackage(context.packageName))
    }

    companion object {
        const val ACTION_LEARNING_PATH_CHANGED = "com.speprove.app.LEARNING_PATH_CHANGED"
        private const val SNAPSHOT_KEY = "snapshot:"
        private const val NEWS_KEY = "news:"
    }
}
