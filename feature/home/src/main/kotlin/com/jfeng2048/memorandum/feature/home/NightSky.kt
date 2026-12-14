package com.jfeng2048.memorandum.feature.home

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.unit.dp
import com.jfeng2048.memorandum.core.designsystem.theme.*
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

@Composable
internal fun NightSky(accent: Color, book: Boolean) {
    val depth by animateFloatAsState(if (book) 1f else 0f, tween(520), label = "夜色")
    val clock = if (book) rememberInfiniteTransition(label = "夜幕").animateFloat(
        0f, 1f, infiniteRepeatable(tween(18000, easing = LinearEasing)), label = "星流"
    ) else null
    Canvas(Modifier.fillMaxSize().drawWithCache {
        val random = Random(718)
        val w = size.width
        val h = size.height
        val sky = Brush.verticalGradient(0f to NightInk, .52f to lerp(NightInk, accent, .18f),
            .79f to NightHaze, .91f to NightHorizon, 1f to NightInk)
        val stars = List(410) { Offset(random.nextFloat() * w, random.nextFloat() * h * .84f) }
        val ridges = List(4) { layer ->
            Path().apply {
                moveTo(0f, h)
                for (i in 0..100) {
                    val x = i / 100f
                    val v = .85f + layer * .039f + .04f * sin(x * 5f + layer) +
                        .018f * sin(x * 17f + layer * 2) + random.nextFloat() * .009f
                    lineTo(x * w, v * h)
                }
                lineTo(w, h); close()
            }
        }
        onDrawBehind {
            drawRect(sky)
            val t = clock?.value ?: 0f
            val light = depth
            stars.forEachIndexed { i, pos ->
                if (light == 0f && i % 3 != 0) return@forEachIndexed
                val pulse = (.58f + .27f * sin((t * 4 * PI + i).toFloat())) * (if (i % 3 == 0) 1f else light)
                val point = pos + Offset(0f, 2.dp.toPx() * sin((t * 2 * PI + i).toFloat()))
                val color = (if (i % 5 == 0) BookFoil else BookPaper).copy(alpha = pulse)
                drawCircle(color, (if (i % 17 == 0) 1.2f else .35f + (i % 5) * .10f).dp.toPx(), point)
                if (i % 29 == 0) {
                    val arm = Offset(0f, (2f + 3f * pulse).dp.toPx())
                    drawLine(color, point - arm, point + arm, .7.dp.toPx())
                    val cross = Offset(arm.y * .65f, 0f)
                    drawLine(color, point - cross, point + cross, .7.dp.toPx())
                }
            }
            if (book && t < .14f) {
                val progress = t / .14f
                val head = Offset(w * (.94f - .78f * progress), h * (.03f + .21f * progress))
                val tail = head + Offset(.19f * w, -.05f * h)
                drawLine(Brush.linearGradient(listOf(BookPaper.copy(alpha = sin(progress * PI).toFloat()), Color.Transparent),
                    head, tail), head, tail, 1.dp.toPx())
            }
            ridges.forEachIndexed { i, path -> drawPath(path, lerp(NightHaze, NightInk, .34f + i * .22f)) }
            drawRect(NightInk.copy(alpha = .74f - .65f * light))
        }
    }) {}
}
