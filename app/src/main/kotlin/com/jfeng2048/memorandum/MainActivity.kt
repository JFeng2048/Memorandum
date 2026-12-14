package com.jfeng2048.memorandum

import android.os.Bundle
import android.content.Intent
import android.net.Uri
import com.jfeng2048.memorandum.core.navigation.Routes
import com.jfeng2048.memorandum.core.navigation.WidgetTarget
import com.jfeng2048.memorandum.core.designsystem.component.LocalMediaStore
import com.jfeng2048.memorandum.domain.repository.EntryMedia
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.SideEffect
import androidx.core.view.WindowCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import com.jfeng2048.memorandum.core.designsystem.theme.Accent
import com.jfeng2048.memorandum.domain.repository.ReadingSettings
import com.jfeng2048.memorandum.core.designsystem.component.LocalPhotos
import com.jfeng2048.memorandum.domain.repository.EntryPhotos
import javax.inject.Inject
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.jfeng2048.memorandum.core.designsystem.theme.MemorandumTheme
import com.jfeng2048.memorandum.navigation.AppNavHost
import dagger.hilt.android.AndroidEntryPoint

/**
 * 唯一 Activity：只负责挂主题与 NavHost，其余页面全部是 Compose。
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var photos: EntryPhotos
    @Inject lateinit var settings: ReadingSettings
    @Inject lateinit var media: EntryMedia
    private val widget = mutableStateOf<WidgetTarget?>(null)
    private val incoming = mutableStateOf<Pair<Long, String?>?>(null)

    @Suppress("DEPRECATION")
    private fun handle(intent: Intent) {
        when (intent.action) {
            DailyWidget.OPEN -> widget.value = WidgetTarget.MOMENTS
            DailyWidget.DRAW -> widget.value = WidgetTarget.BOOK
            DailyWidget.MOOD -> widget.value = WidgetTarget.MOOD
            Routes.ACTION_MEDIA -> {
                val id = intent.getLongExtra(Routes.ARG_PERSON_ID, 0)
                if (id > 0) incoming.value = id to null
            }
            Intent.ACTION_SEND -> {
                val uri = runCatching {
                    intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM) ?: intent.clipData?.getItemAt(0)?.uri
                }.getOrNull()
                if (uri?.scheme == "content" && (intent.type?.substringBefore('/') in listOf("audio", "video"))) {
                    incoming.value = 0L to uri.toString()
                } else android.widget.Toast.makeText(this, "没有可读取的音视频", android.widget.Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT,
            ),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT,
            ),
        )
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) handle(intent)
        setContent {
            val atmosphere = settings.atmosphere.collectAsState().value
            SideEffect {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !atmosphere.night
                    isAppearanceLightNavigationBars = !atmosphere.night
                }
            }
            MemorandumTheme(Accent.from(settings.accent.collectAsState().value), atmosphere) {
                CompositionLocalProvider(LocalPhotos provides photos, LocalMediaStore provides media) {
                    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                        AppNavHost(
                            widget = widget.value,
                            onWidgetOpened = { widget.value = null },
                            incoming = incoming.value,
                            onImportOpened = { incoming.value = null },
                            onPinWidget = { DailyWidget.pin(this@MainActivity) },
                        )
                    }
                }
            }
        }
    }
}
