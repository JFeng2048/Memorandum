package com.jfeng2048.memorandum

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.graphics.BitmapFactory
import android.util.TypedValue
import android.view.View
import android.widget.FrameLayout
import android.widget.RemoteViews
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import com.jfeng2048.memorandum.core.designsystem.theme.Accent
import com.jfeng2048.memorandum.core.designsystem.theme.AppAccent
import com.jfeng2048.memorandum.core.designsystem.theme.LocalNight
import com.jfeng2048.memorandum.core.designsystem.theme.NightSecondary
import com.jfeng2048.memorandum.core.designsystem.theme.NightText
import com.jfeng2048.memorandum.core.designsystem.theme.NightPanel
import com.jfeng2048.memorandum.core.designsystem.theme.PrintGrey
import com.jfeng2048.memorandum.core.designsystem.theme.PrintInk
import com.jfeng2048.memorandum.domain.repository.ReadingSettings
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.jfeng2048.memorandum.core.floatingtheme.FloatingTheme
import com.jfeng2048.memorandum.core.floatingtheme.FloatingThemeRepository
import com.jfeng2048.memorandum.domain.repository.FloatingSettings
import com.jfeng2048.memorandum.domain.usecase.DailyPrompt
import dagger.hilt.android.AndroidEntryPoint
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject

@AndroidEntryPoint
class DailyWidget : AppWidgetProvider() {
    @Inject lateinit var settings: FloatingSettings
    @Inject lateinit var reading: ReadingSettings

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        refresh(context, settings.themeId, reading.accent.value, reading.atmosphere.value.night, ids)
    }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) {
        onUpdate(context, manager, intArrayOf(id))
    }

    companion object {
        const val OPEN = "com.jfeng2048.memorandum.OPEN_MOMENTS"
        const val MOOD = "com.jfeng2048.memorandum.OPEN_MOOD"
        const val DRAW = "com.jfeng2048.memorandum.OPEN_BOOK"

        fun refresh(context: Context, themeId: String, accentKey: String, night: Boolean, ids: IntArray? = null) {
            val manager = AppWidgetManager.getInstance(context)
            val targets = ids ?: manager.getAppWidgetIds(ComponentName(context, DailyWidget::class.java))
            if (targets.isEmpty()) return
            val theme = FloatingThemeRepository.get(context).fromId(themeId)
            fun tap(action: String): PendingIntent {
                val intent = Intent(context, MainActivity::class.java).setAction(action).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
                return PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_IMMUTABLE)
            }
            for (id in targets) {
                val options = manager.getAppWidgetOptions(id)
                val width = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250)
                val portrait = context.resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_PORTRAIT
                val height = options.getInt(if (portrait) AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT else AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 72)
                val views = postcard(context, theme, width, height, night)
                views.setTextColor(R.id.widget_action, Accent.from(accentKey).foreground(night).toArgb())
                views.setOnClickPendingIntent(R.id.widget, tap(OPEN))
                views.setOnClickPendingIntent(R.id.widget_mood, tap(MOOD))
                views.setOnClickPendingIntent(R.id.widget_book, tap(DRAW))
                manager.updateAppWidget(id, views)
            }
        }

        private fun postcard(context: Context, theme: FloatingTheme, width: Int, height: Int, night: Boolean): RemoteViews {
            val ref = theme.images.avatar
            val portrait = runCatching {
                val path = ref.assetPath
                if (path != null) context.assets.open(path).use { BitmapFactory.decodeStream(it) }
                else BitmapFactory.decodeFile(ref.filePath)
            }.getOrNull()
            val stamp = width >= 240 && height >= 54 && portrait != null
            val tools = height >= 130 && width >= 210
            val space = (height - if (tools) 50 else 0) / context.resources.configuration.fontScale
            val date = SimpleDateFormat("M月d日  EEE", Locale.CHINA).format(Date())
            return RemoteViews(context.packageName, R.layout.daily_widget).apply {
                setInt(R.id.widget, "setBackgroundResource", if (night) R.drawable.widget_night else R.drawable.widget_paper)
                setTextColor(R.id.prompt, (if (night) NightText else PrintInk).toArgb())
                val secondary = (if (night) NightSecondary else PrintGrey).toArgb()
                setTextColor(R.id.widget_date, secondary)
                setTextColor(R.id.widget_mood, secondary)
                setTextColor(R.id.widget_book, secondary)
                setInt(R.id.widget_tools, "setBackgroundColor", if (night) NightPanel.toArgb() else 0xFFF7F7FA.toInt())
                setTextViewText(R.id.widget_date, date)
                setTextViewText(R.id.prompt, DailyPrompt.question(DailyPrompt.day()))
                setTextViewTextSize(R.id.prompt, TypedValue.COMPLEX_UNIT_SP, if (space >= 84) 17f else 14f)
                setInt(R.id.prompt, "setMaxLines", if (space >= 62 || space < 48) 2 else 1)
                setViewVisibility(R.id.widget_stamp, if (stamp) View.VISIBLE else View.GONE)
                setViewVisibility(R.id.widget_heading, if (space >= 48) View.VISIBLE else View.GONE)
                setViewVisibility(R.id.widget_action, if (width >= 225) View.VISIBLE else View.GONE)
                setViewVisibility(R.id.widget_tools, if (tools) View.VISIBLE else View.GONE)
                if (stamp) setImageViewBitmap(R.id.widget_pet, portrait)
            }
        }

        @Composable
        fun Preview(theme: FloatingTheme) {
            val accent = AppAccent.toArgb()
            val night = LocalNight.current
            key(theme.id, DailyPrompt.day(), accent, night) {
                AndroidView(modifier = Modifier.fillMaxWidth().height(78.dp), factory = { context ->
                    val views = postcard(context, theme, 310, 78, night)
                    views.setTextColor(R.id.widget_action, accent)
                    views.apply(context, FrameLayout(context))
                })
            }
        }

        fun pin(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, DailyWidget::class.java)
            if (Build.VERSION.SDK_INT >= 26 && manager.isRequestPinAppWidgetSupported &&
                manager.requestPinAppWidget(component, null, null)) return
            Toast.makeText(context, "长按桌面空白处，在小组件中选择「拾光 · 每日一问」", Toast.LENGTH_LONG).show()
        }
    }
}
