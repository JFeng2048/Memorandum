package com.jfeng2048.memorandum.core.designsystem.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.runtime.Composable
import com.jfeng2048.memorandum.domain.model.EntryCategory
import com.jfeng2048.memorandum.domain.model.Relationship

/** 一种色板：浅底色 + 深文字色，用于关系标签与关系头像 */
data class Tint(
    val background: Color,
    val foreground: Color,
)

/**
 * 关系色：只做底色与文字色，不喧哗。
 * 前六个取值与原型 REL_STYLE 一致，后两个留给用户新增的关系。
 * 颜色由关系自身的 [Relationship.colorIndex] 决定，保证改名、排序后颜色稳定。
 */
private val relationshipPalette = listOf(
    Tint(Color(0xFFFFE7DE), Color(0xFFB4431F)),
    Tint(Color(0xFFE3ECFF), Color(0xFF2C56B8)),
    Tint(Color(0xFFE2F1E6), Color(0xFF2E7048)),
    Tint(Color(0xFFEFE7FF), Color(0xFF6446A0)),
    Tint(Color(0xFFFBEFD3), Color(0xFF8F6416)),
    Tint(Color(0xFFECEDF1), Color(0xFF5A5F68)),
    Tint(Color(0xFFDFF1F4), Color(0xFF2C7A8C)),
    Tint(Color(0xFFFBE6EF), Color(0xFF9C3D65)),
)

@Composable
fun relationshipTint(colorIndex: Int): Tint {
    val index = Math.floorMod(colorIndex, relationshipPalette.size)
    val tint = relationshipPalette[index]
    if (!LocalNight.current) return tint
    return Tint(lerp(NightPaper, tint.foreground, .33f), lerp(tint.foreground, tint.background, .79f))
}

@Composable
fun relationshipTint(relationship: Relationship): Tint = relationshipTint(relationship.colorIndex)

/**
 * 词条分类色：9 个分类，只以点状出现。
 * 取值与原型 CAT_STYLE 一致。
 */
private val categoryPalette = listOf(
    Color(0xFFE0703A),
    Color(0xFF8B5BB8),
    Color(0xFF3C8C63),
    Color(0xFFC4433C),
    Color(0xFF2C56B8),
    Color(0xFFC9932B),
    Color(0xFF3A7CA8),
    Color(0xFF5C6AC4),
    Color(0xFF8A8F9B),
)

@Composable
fun categoryColor(colorIndex: Int): Color {
    val index = Math.floorMod(colorIndex, categoryPalette.size)
    return if (LocalNight.current) lerp(categoryPalette[index], BookPaper, .55f) else categoryPalette[index]
}

@Composable
fun categoryColor(category: EntryCategory): Color = categoryColor(category.colorIndex)
