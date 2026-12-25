package com.example.speprove.presentation.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.RemoteViews
import com.example.speprove.R
import com.example.speprove.data.local.LearningPathStore
import com.example.speprove.domain.useCases.LearningPathUseCase
import com.example.speprove.presentation.MainActivity
import com.example.speprove.presentation.common.utils.todayIso
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Calendar
import javax.inject.Inject

const val EXTRA_LEARNING_PATH_REQUEST = "learningPathRequest"

enum class LearningPathRequest { OPEN, NEXT_TASK }

private const val REFRESH_TIMEOUT_MS = 8_000L
private const val SMALL_HEIGHT_LIMIT = 150
private const val SMALL_THREE_LINES = 90
private const val NOTE_HEIGHT = 180
private const val SPACE_FOR_TEXT = 80
private const val DEFAULT_WIDTH = 168
private const val DEFAULT_HEIGHT = 109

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
                withTimeoutOrNull(REFRESH_TIMEOUT_MS) { learningPath.getLearningPath() }
            } catch (error: Exception) {
                Log.w("LearningPathWidget", "Could not refresh the widget: ${error.javaClass.simpleName}")
            } finally {
                pending.finish()
            }
        }
    }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) {
        manager.updateAppWidget(id, createViews(context, store, options))
    }

    private fun showAll(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        manager.getAppWidgetIds(ComponentName(context, LearningPathWidget::class.java)).forEach { id ->
            manager.updateAppWidget(id, createViews(context, store, manager.getAppWidgetOptions(id)))
        }
    }
}

private fun createViews(context: Context, store: LearningPathStore, options: Bundle): RemoteViews {
    val resources = context.resources
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    val sky = SkyTime.at(hour)
    val size = options.sceneSize(resources.configuration.orientation == Configuration.ORIENTATION_PORTRAIT)
    val isSmall = size.height < SMALL_HEIGHT_LIMIT
    val isSignedIn = store.isSignedIn
    val content = WidgetContentBuilder(resources, todayIso(), hour, isSmall)
        .build(if (isSignedIn) store.read() else null, isSignedIn)
    val density = resources.displayMetrics.density
    val textHeight = size.height / resources.configuration.fontScale.coerceAtLeast(1f)
    val views = RemoteViews(
        context.packageName,
        if (isSmall) R.layout.widget_learning_path_small else R.layout.widget_learning_path
    )
    views.setImageViewBitmap(R.id.widget_scene, drawMountain(size, density, sky, content.climb, isSmall))
    views.setTextViewText(R.id.widget_title, content.text)
    val request = if (content.opensTask) LearningPathRequest.NEXT_TASK else LearningPathRequest.OPEN
    if (isSmall) {
        views.setTextColor(R.id.widget_title, sky.text)
        views.showNote(content.note, sky.text)
        views.setInt(R.id.widget_title, "setMaxLines", if (content.note == null && textHeight >= SMALL_THREE_LINES) 3 else 2)
        views.setOnClickPendingIntent(R.id.widget_root, openApp(context, request))
        return views
    }

    val margin = (14 * density).toInt()
    val clearance = if (size.spaceAbove > SPACE_FOR_TEXT) margin else (size.textClearance * density).toInt()
    views.setViewPadding(R.id.widget_content, margin, margin, clearance, margin)
    views.setInt(
        R.id.widget_title, "setMaxLines",
        when {
            textHeight >= 210 -> 4
            textHeight >= 190 -> 3
            else -> 2
        }
    )
    views.showNote(content.note?.takeIf { textHeight >= NOTE_HEIGHT }, sky.note)
    views.setTextViewText(R.id.widget_button_text, content.button)
    views.setTextColor(R.id.widget_button_text, sky.onButton)
    views.setInt(R.id.widget_button_icon, "setColorFilter", sky.onButton)
    views.setViewVisibility(R.id.widget_button_icon, visibleIf(content.showsMic))
    views.setInt(R.id.widget_button, "setBackgroundResource", sky.button)
    views.setOnClickPendingIntent(R.id.widget_root, openApp(context, LearningPathRequest.OPEN))
    views.setOnClickPendingIntent(R.id.widget_button, openApp(context, request))
    return views
}

private fun RemoteViews.showNote(note: String?, color: Int) {
    setTextViewText(R.id.widget_note, note.orEmpty())
    setTextColor(R.id.widget_note, color)
    setViewVisibility(R.id.widget_note, visibleIf(note != null))
}

private fun Bundle.sceneSize(isPortrait: Boolean): SceneSize {
    val width = getInt(
        if (isPortrait) AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH else AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH
    )
    val height = getInt(
        if (isPortrait) AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT else AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT
    )
    return if (width > 0 && height > 0) SceneSize(width, height) else SceneSize(DEFAULT_WIDTH, DEFAULT_HEIGHT)
}

private fun openApp(context: Context, request: LearningPathRequest): PendingIntent {
    val intent = Intent(context, MainActivity::class.java)
        .putExtra(EXTRA_LEARNING_PATH_REQUEST, request.name)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    return PendingIntent.getActivity(
        context, request.ordinal, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
}

private fun visibleIf(isVisible: Boolean): Int = if (isVisible) View.VISIBLE else View.GONE

internal fun canOfferLearningPathWidget(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
    val manager = AppWidgetManager.getInstance(context)
    return manager.isRequestPinAppWidgetSupported &&
        manager.getAppWidgetIds(ComponentName(context, LearningPathWidget::class.java)).isEmpty()
}

internal fun requestLearningPathWidget(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
    val manager = AppWidgetManager.getInstance(context)
    return manager.isRequestPinAppWidgetSupported &&
        manager.requestPinAppWidget(ComponentName(context, LearningPathWidget::class.java), null, null)
}
