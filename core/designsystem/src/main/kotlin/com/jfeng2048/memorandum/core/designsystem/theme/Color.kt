package com.jfeng2048.memorandum.core.designsystem.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * 设计令牌：颜色全部集中在这里，页面里不允许再出现 Color(0xFF...)。
 * 取值来自原型 docs/prototype/prototype.html。
 */

enum class Accent(val key: String, val label: String, val color: Color) {
    Blue("blue", "晴空蓝", Color(0xFF3478F6)),
    Pine("pine", "松针绿", Color(0xFF207765)),
    Rose("rose", "玫瑰红", Color(0xFFC54566)),
    Apricot("apricot", "落日橙", Color(0xFFBD551C)),
    Iris("iris", "鸢尾紫", Color(0xFF7755BE)),
    Graphite("graphite", "石墨黑", Color(0xFF34363C));

    fun foreground(night: Boolean): Color = if (night) lerp(color, BookPaper, .63f) else color

    companion object {
        fun from(key: String) = entries.firstOrNull { it.key == key } ?: Blue
    }
}

val AppAccent: Color @Composable get() = MaterialTheme.colorScheme.primary
val OnAccent: Color @Composable get() = MaterialTheme.colorScheme.onPrimary
val LocalNight = staticCompositionLocalOf { false }
val LocalTouchFeedback = staticCompositionLocalOf { true }
val PrintInk = Color(0xFF1D1D1F)
val PrintGrey = Color(0xFF6E727B)
val NightPaper = Color(0xFF1C2037)
val NightPanel = Color(0xFF282D46)
val NightText = Color(0xFFF4F1EB)
val NightSecondary = Color(0xFFCACDE0)
val BookFoil = Color(0xFFF2D8A1)
val BookPaper = Color(0xFFFFFCF5)
val NightInk = Color(0xFF101128)
val NightHaze = Color(0xFF665982)
val NightHorizon = Color(0xFFD59F91)

/** 正文墨色 */
val Ink: Color @Composable get() = if (LocalNight.current) NightText else PrintInk

/** 次级文字 / 说明文字 */
val Muted: Color @Composable get() = if (LocalNight.current) Color(0xFFAFB6CF) else Color(0xFF8A8F9B)

/** 发丝线 */
val Hairline: Color @Composable get() = if (LocalNight.current) Color(0x33D3D6F0) else Color(0xFFE6E7EC)

/** 页面底色 */
val Canvas: Color @Composable get() = if (LocalNight.current) NightPaper else Color.White

/** 分组输入框、次级卡片底色 */
val SurfaceMuted: Color @Composable get() = if (LocalNight.current) NightPanel else Color(0xFFF7F7FA)

/** 分段控件、搜索框底色 */
val TrackGrey: Color @Composable get() = if (LocalNight.current) Color(0xFF30354E) else Color(0xFFF2F2F6)

/** 列表简介、次要说明 */
val TextSecondary: Color @Composable get() = if (LocalNight.current) NightSecondary else PrintGrey

/** 人物简介正文 */
val TextBody: Color @Composable get() = if (LocalNight.current) Color(0xFFE2E3EF) else Color(0xFF4C4F57)

/** 未选中的 chip 文字 */
val TextTertiary: Color @Composable get() = if (LocalNight.current) NightSecondary else Color(0xFF5A5E66)

/** 列表右侧箭头 */
val ChevronGrey: Color @Composable get() = if (LocalNight.current) Color(0xFF858DA8) else Color(0xFFC3C6CE)

/** 堆叠空态卡片的浅色 */
val DividerSoft: Color @Composable get() = if (LocalNight.current) Color(0xFF3D435D) else Color(0xFFEDEEF2)

/** 空态卡片描边 */
val CardBorder: Color @Composable get() = if (LocalNight.current) DividerSoft else Color(0xFFDCDDE3)

/** 空态卡片里的占位线 */
val PlaceholderLine: Color @Composable get() = if (LocalNight.current) ChevronGrey else Color(0xFFE4E5EA)

/** 词条浮层顶部的小横条 */
val HandleGrey: Color @Composable get() = if (LocalNight.current) ChevronGrey else Color(0xFFE3E4E9)

/** 词条浮层正文 */
val TextCardBody: Color @Composable get() = if (LocalNight.current) TextBody else Color(0xFF3E4147)

/** 统计卡片底色 */
val SurfaceStrong: Color @Composable get() = if (LocalNight.current) NightPanel else Color(0xFFF4F4F7)

/** 删除等危险动作 */
val DangerRed: Color @Composable get() = if (LocalNight.current) Color(0xFFFFA4A9) else Color(0xFFE5484D)

/** Toast 里的绿色对勾 */
val SuccessGreen = Color(0xFF37C978)

/** 主按钮禁用态 */
val DisabledGrey: Color @Composable get() = if (LocalNight.current) Color(0xFF646B84) else Color(0xFFC9CACE)
