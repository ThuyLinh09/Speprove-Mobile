package com.example.speprove.presentation.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import android.view.View
import android.widget.RemoteViews
import com.example.speprove.R
import com.example.speprove.data.local.LearningPathSnapshot
import com.example.speprove.data.local.LearningPathStore
import com.example.speprove.domain.models.learningPath.PathStage
import com.example.speprove.domain.useCases.LearningPathUseCase
import com.example.speprove.presentation.MainActivity
import com.example.speprove.presentation.common.utils.dayInSentence
import com.example.speprove.presentation.common.utils.toBand
import com.example.speprove.presentation.common.utils.todayIso
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

const val EXTRA_OPEN_LEARNING_PATH = "openLearningPath"

// A broadcast receiver has about ten seconds
private const val REFRESH_TIMEOUT_MS = 8_000L

/** The next session on the home screen. It shows the last known path at once, then asks the server. */
@AndroidEntryPoint
class LearningPathWidget : AppWidgetProvider() {
    @Inject lateinit var store: LearningPathStore
    @Inject lateinit var learningPath: LearningPathUseCase

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == LearningPathStore.ACTION_LEARNING_PATH_CHANGED) showAll(context)
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        showAll(context)
        if (!store.isSignedIn) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Saving the new path sends the broadcast that shows it
                withTimeoutOrNull(REFRESH_TIMEOUT_MS) { learningPath.getLearningPath() }
            } catch (error: Exception) {
                Log.w("LearningPathWidget", "Could not refresh the widget: ${error.javaClass.simpleName}")
            } finally {
                pending.finish()
            }
        }
    }

    private fun showAll(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, LearningPathWidget::class.java))
        if (ids.isNotEmpty()) manager.updateAppWidget(ids, createViews(context, store))
    }
}

private fun createViews(context: Context, store: LearningPathStore): RemoteViews {
    val views = RemoteViews(context.packageName, R.layout.widget_learning_path)
    val path = if (store.isSignedIn) store.read() else null
    val hasSession = path?.stage == PathStage.ACTIVE && path.order != null

    views.setTextViewText(R.id.widget_title, title(context, path, store.isSignedIn))
    views.setOptionalText(R.id.widget_detail, path?.takeIf { hasSession }?.let {
        if (it.isScoring) context.getString(R.string.path_scoring_last)
        else context.getString(R.string.widget_tasks, it.tasksDone, it.taskCount, it.minutes)
    })
    views.setOptionalText(R.id.widget_band, path?.targetBand?.let { target ->
        path.level?.let { context.getString(R.string.widget_band, it.toBand(), target.toBand()) }
            ?: context.getString(R.string.widget_target, target.toBand())
    })
    val showsWeek = path?.stage == PathStage.ACTIVE && path.sessionsPlanned > 0
    views.setOptionalText(R.id.widget_week, path?.takeIf { showsWeek }?.let {
        context.getString(R.string.widget_week, it.sessionsDone, it.sessionsPlanned)
    })
    views.setViewVisibility(R.id.widget_progress, if (showsWeek) View.VISIBLE else View.GONE)
    if (path != null && showsWeek) {
        views.setProgressBar(R.id.widget_progress, path.sessionsPlanned, path.sessionsDone, false)
    }
    val canStudy = hasSession || path?.stage == PathStage.STARTER
    views.setTextViewText(R.id.widget_button, context.getString(if (canStudy) R.string.widget_study else R.string.widget_open))

    val intent = Intent(context, MainActivity::class.java)
        .putExtra(EXTRA_OPEN_LEARNING_PATH, true)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    views.setOnClickPendingIntent(
        R.id.widget_root,
        PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    )
    return views
}

private fun title(context: Context, path: LearningPathSnapshot?, isSignedIn: Boolean): String = when {
    !isSignedIn -> context.getString(R.string.widget_signed_out)
    path == null -> context.getString(R.string.widget_no_path)
    path.stage == PathStage.SURVEY -> context.getString(R.string.widget_survey)
    path.stage == PathStage.STARTER -> context.getString(R.string.widget_starter, path.starterLeft)
    path.stage == PathStage.PAUSED -> context.getString(R.string.widget_paused)
    path.stage == PathStage.COMPLETED -> context.getString(R.string.widget_completed)
    path.order == null || path.date == null -> context.getString(R.string.widget_week_done)
    path.date <= todayIso() -> context.getString(R.string.path_session_today)
    else -> context.getString(R.string.path_session_on, path.order, path.date.dayInSentence(context.resources))
}

private fun RemoteViews.setOptionalText(id: Int, text: String?) {
    setTextViewText(id, text.orEmpty())
    setViewVisibility(id, if (text == null) View.GONE else View.VISIBLE)
}

/** Asks the launcher to add the widget. False when it cannot, so the learner has to do it by hand. */
internal fun requestLearningPathWidget(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
    val manager = AppWidgetManager.getInstance(context)
    return manager.isRequestPinAppWidgetSupported &&
        manager.requestPinAppWidget(ComponentName(context, LearningPathWidget::class.java), null, null)
}
