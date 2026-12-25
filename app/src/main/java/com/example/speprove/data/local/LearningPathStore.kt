package com.example.speprove.data.local

import android.content.Context
import android.content.Intent
import androidx.core.content.edit
import com.example.speprove.domain.models.learningPath.LearningPath
import com.example.speprove.domain.models.learningPath.PathStage
import com.example.speprove.domain.models.learningPath.PathTaskType
import com.example.speprove.domain.models.learningPath.StudyDayState
import dagger.hilt.android.qualifiers.ApplicationContext
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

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
    val targetBand: Double?,
    val lastDoneDate: String?,
    val nextTaskType: PathTaskType?,
    val nextPart: Int,
    val nextWordCount: Int,
    val nextQuestion: String?
)

@Singleton
class LearningPathStore @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val tokens: TokenStorage
) {
    private val preferences = context.getSharedPreferences("learning_path", Context.MODE_PRIVATE)

    fun save(path: LearningPath, generation: Long?) {
        val account = tokens.getAccountIdForSession(generation) ?: return
        val isNewPath = path.stage == PathStage.ACTIVE && read()?.stage in setOf(PathStage.SURVEY, PathStage.STARTER)
        val session = path.session
        val nextTask = session?.nextTask
        val json = JSONObject()
            .put("stage", path.stage.name)
            .put("order", session?.order)
            .put("date", session?.date)
            .put("taskCount", session?.tasks?.size ?: 0)
            .put("tasksDone", session?.tasks?.count { it.done } ?: 0)
            .put("minutes", session?.minutes ?: 0)
            .put("isScoring", session != null && nextTask == null && session.tasks.any { it.scoring })
            .put("sessionsDone", path.week?.sessionsDone ?: 0)
            .put("sessionsPlanned", path.week?.sessionsPlanned ?: 0)
            .put("starterLeft", path.starterParts?.count { !it.done } ?: 0)
            .put("level", path.level?.overall)
            .put("targetBand", path.goal?.targetBand)
            .put("lastDoneDate", path.week?.days?.filter { it.state == StudyDayState.DONE }?.maxOfOrNull { it.date.take(10) })
            .put("nextTaskType", nextTask?.type?.name)
            .put("nextPart", nextTask?.part ?: 0)
            .put("nextWordCount", nextTask?.wordCount ?: 0)
            .put("nextQuestion", nextTask?.question?.content)
        preferences.edit {
            putString(SNAPSHOT_KEY + account, json.toString())
            if (isNewPath) putBoolean(WIDGET_OFFER_KEY + account, true)
        }
        notifyChanged()
    }

    fun read(): LearningPathSnapshot? {
        val raw = preferences.getString(SNAPSHOT_KEY + (tokens.getAccountId() ?: return null), null) ?: return null
        return runCatching {
            val json = JSONObject(raw)
            fun text(key: String) = json.optString(key).takeIf { it.isNotBlank() }
            fun number(key: String) = json.optDouble(key).takeUnless(Double::isNaN)
            LearningPathSnapshot(
                stage = PathStage.valueOf(json.getString("stage")),
                order = number("order")?.toInt(),
                date = text("date"),
                taskCount = json.getInt("taskCount"),
                tasksDone = json.getInt("tasksDone"),
                minutes = json.getInt("minutes"),
                isScoring = json.getBoolean("isScoring"),
                sessionsDone = json.getInt("sessionsDone"),
                sessionsPlanned = json.getInt("sessionsPlanned"),
                starterLeft = json.getInt("starterLeft"),
                level = number("level"),
                targetBand = number("targetBand"),
                lastDoneDate = text("lastDoneDate"),
                nextTaskType = text("nextTaskType")?.let(PathTaskType::valueOf),
                nextPart = json.optInt("nextPart"),
                nextWordCount = json.optInt("nextWordCount"),
                nextQuestion = text("nextQuestion")
            )
        }.getOrNull()
    }

    val isSignedIn: Boolean get() = tokens.accountSessionGeneration() != null

    val shouldOfferWidget: Boolean
        get() = tokens.getAccountId()?.let { preferences.getBoolean(WIDGET_OFFER_KEY + it, false) } == true

    fun closeWidgetOffer() {
        val account = tokens.getAccountId() ?: return
        preferences.edit { remove(WIDGET_OFFER_KEY + account) }
    }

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
        private const val WIDGET_OFFER_KEY = "widget_offer:"
    }
}
