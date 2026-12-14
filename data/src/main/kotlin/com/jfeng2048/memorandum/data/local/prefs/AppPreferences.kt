package com.jfeng2048.memorandum.data.local.prefs

import android.content.Context
import com.jfeng2048.memorandum.domain.repository.AnswerEndpoint
import com.jfeng2048.memorandum.domain.repository.Atmosphere
import com.jfeng2048.memorandum.domain.repository.ReadingSettings
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AppPreferences @Inject constructor(
    @ApplicationContext context: Context,
) : ReadingSettings {
    private val preferences =
        context.getSharedPreferences("memorandum_prefs", Context.MODE_PRIVATE)

    private val accentKey = MutableStateFlow(preferences.getString("accent", null) ?: "blue")
    private val baseUrl = MutableStateFlow(preferences.getString("answer_url", null) ?: AnswerEndpoint.OFFICIAL)
    override val accent = accentKey.asStateFlow()
    override val server = baseUrl.asStateFlow()
    private val ambiance = MutableStateFlow(Atmosphere(
        night = preferences.getBoolean("starry_night", true),
        touchFeedback = preferences.getBoolean("touch_feedback", true),
    ))
    override val atmosphere = ambiance.asStateFlow()

    override fun setAtmosphere(value: Atmosphere) {
        preferences.edit().putBoolean("starry_night", value.night)
            .putBoolean("touch_feedback", value.touchFeedback).apply()
        ambiance.value = value
    }

    override fun chooseAccent(key: String) {
        preferences.edit().putString("accent", key).apply()
        accentKey.value = key
    }

    override fun saveServer(url: String) {
        val valid = requireNotNull(AnswerEndpoint.normalize(url))
        preferences.edit().putString("answer_url", valid).apply()
        baseUrl.value = valid
    }

    private val _floatingEnabledFlow =
        MutableStateFlow(preferences.getBoolean(KEY_FLOATING, false))
    val floatingEnabledFlow: StateFlow<Boolean> = _floatingEnabledFlow.asStateFlow()

    private val _floatingThemeIdFlow =
        MutableStateFlow(preferences.getString(KEY_FLOATING_THEME, DEFAULT_THEME_ID) ?: DEFAULT_THEME_ID)
    val floatingThemeIdFlow: StateFlow<String> = _floatingThemeIdFlow.asStateFlow()

    var isSeeded: Boolean
        get() = preferences.getBoolean(KEY_SEEDED, false)
        set(value) = preferences.edit().putBoolean(KEY_SEEDED, value).apply()

    var floatingAssistantEnabled: Boolean
        get() = preferences.getBoolean(KEY_FLOATING, false)
        set(value) {
            preferences.edit().putBoolean(KEY_FLOATING, value).apply()
            _floatingEnabledFlow.value = value
        }

    var floatingThemeId: String
        get() = preferences.getString(KEY_FLOATING_THEME, DEFAULT_THEME_ID) ?: DEFAULT_THEME_ID
        set(value) {
            preferences.edit().putString(KEY_FLOATING_THEME, value).apply()
            _floatingThemeIdFlow.value = value
        }

    var floatingBallIsLeft: Boolean
        get() = preferences.getBoolean(KEY_BALL_LEFT, false)
        set(value) = preferences.edit().putBoolean(KEY_BALL_LEFT, value).apply()

    /** 悬浮球纵向位置占屏幕高度的比例，适配横竖屏 */
    var floatingBallYRatio: Float
        get() = preferences.getFloat(KEY_BALL_Y, 0.4f)
        set(value) = preferences.edit().putFloat(KEY_BALL_Y, value).apply()

    private companion object {
        const val KEY_FLOATING = "floating_enabled"
        const val KEY_FLOATING_THEME = "floating_theme_id"
        const val DEFAULT_THEME_ID = "cat"
        const val KEY_BALL_LEFT = "floating_ball_left"
        const val KEY_BALL_Y = "floating_ball_y_ratio"

        /**
         * 带版本号：数据库结构升级（fallbackToDestructiveMigration 会清库）后，
         * 更换 key 等同于把标记重置为 false，保证默认关系与演示数据重新写入。
         */
        const val KEY_SEEDED = "seed_done_v9"
    }
}
