package com.jfeng2048.memorandum.feature.home

import kotlin.math.sin

/** One spread, a short overlapping riffle, then one two-sided ticket. */
internal object DrawMotion {
    const val LEAVES = 7

    fun leaf(progress: Float, index: Int): Float {
        val stagger = index.toFloat() / (LEAVES - 1)
        val start = .7f * stagger
        return ((progress - start) / .3f).coerceIn(0f, 1f)
    }

    fun face(progress: Float) = ((progress - .32f) / .54f).coerceIn(0f, 1f)
    fun showAnswer(progress: Float) = face(progress) >= .5f
    fun angle(progress: Float): Float {
        val rotation = face(progress) * 180f
        return if (showAnswer(progress)) rotation - 180f else rotation
    }

    fun scale(progress: Float): Float {
        val p = progress.coerceIn(0f, 1f)
        return .12f + .88f * p + .18f * sin(Math.PI * p).toFloat()
    }
}
