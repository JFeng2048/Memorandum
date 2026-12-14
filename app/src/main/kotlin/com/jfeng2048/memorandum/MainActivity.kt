package com.jfeng2048.memorandum

import android.os.Bundle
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
        setContent {
            val atmosphere = settings.atmosphere.collectAsState().value
            SideEffect {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !atmosphere.night
                    isAppearanceLightNavigationBars = !atmosphere.night
                }
            }
            MemorandumTheme(Accent.from(settings.accent.collectAsState().value), atmosphere) {
                CompositionLocalProvider(LocalPhotos provides photos) {
                    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                        AppNavHost()
                    }
                }
            }
        }
    }
}
