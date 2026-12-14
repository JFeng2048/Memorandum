package com.jfeng2048.memorandum.feature.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jfeng2048.memorandum.core.designsystem.theme.*
import kotlinx.coroutines.delay

@Composable
internal fun AnswerBookScreen(vm: AnswerBookViewModel = hiltViewModel()) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val feedback = LocalHapticFeedback.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val touch = LocalTouchFeedback.current
    val spread = remember { Animatable(if (state.page != null) 1f else 0f) }
    val leaves = remember { Animatable(0f) }
    val ticket = remember { Animatable(if (state.page != null) 1f else 0f) }
    var displayed by remember { mutableStateOf(state.page) }
    var drawing by remember { mutableStateOf(state.loading) }
    val busy = drawing || state.loading

    fun draw() {
        if (drawing || vm.uiState.value.loading) return
        drawing = true
        vm.turn()
    }

    fun close() {
        drawing = false
        vm.close()
    }

    // Network completion must not restart the choreography or expose the next answer early.
    LaunchedEffect(drawing) {
        if (!drawing) {
            if (vm.uiState.value.page == null) {
                ticket.snapTo(0f)
                leaves.snapTo(0f)
                spread.snapTo(0f)
                displayed = null
            }
            return@LaunchedEffect
        }
        if (ticket.value > 0f) ticket.animateTo(0f, tween(250))
        leaves.snapTo(0f)
        spread.animateTo(1f, tween(480, easing = FastOutSlowInEasing))
        do {
            leaves.snapTo(0f)
            leaves.animateTo(1f, tween(970, easing = CubicBezierEasing(.19f, .34f, .46f, 1f)))
            // Prevent a tight loop with system animations disabled.
            if (vm.uiState.value.loading) delay(100)
        } while (vm.uiState.value.loading)
        val response = vm.uiState.value
        if (response.error == null && response.page != null) {
            displayed = response.page
            ticket.animateTo(.32f, tween(330, easing = LinearOutSlowInEasing))
            ticket.animateTo(.65f, tween(265, easing = FastOutLinearInEasing))
            if (touch && lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                feedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            ticket.animateTo(1f, tween(350, easing = LinearOutSlowInEasing))
        } else if (displayed != null) {
            ticket.animateTo(1f, tween(280))
        } else {
            spread.animateTo(0f, tween(380))
        }
        drawing = false
    }
    BackHandler(busy || displayed != null || state.error != null) { close() }
    val label = when {
        state.error != null -> "重试"
        displayed != null -> "再抽一次"
        else -> "抽取答案"
    }
    BoxWithConstraints(Modifier.fillMaxSize().clipToBounds()
        .clickable(remember { MutableInteractionSource() }, indication = null, enabled = !busy,
            role = Role.Button, onClickLabel = label, onClick = ::draw)
        .pointerInput(busy, displayed) {
            if (busy) return@pointerInput
            var dx = 0f
            detectHorizontalDragGestures(onDragStart = { dx = 0f }, onDragEnd = {
                if (dx < -size.width * .14f) draw() else if (dx > size.width * .14f) close()
            }) { change, delta -> change.consume(); dx += delta }
        }, contentAlignment = Alignment.Center) {
        val width = minOf(maxWidth * .73f, maxHeight * .54f, 345.dp)
        val openWidth = minOf(maxWidth * .397f, maxHeight * .47f, 330.dp)
        val cardWidth = minOf(maxWidth * .85f, maxHeight * .594f, 378.dp)
        val bookScale = openWidth / width
        val reveal = ticket.value
        val opening = spread.value
        val lift = (maxHeight * .19f).coerceAtMost(154.dp)
        val ink = AppAccent
        if (LocalNight.current && reveal > 0f) Box(Modifier.fillMaxSize().background(NightInk.copy(alpha = reveal * .22f)))

        if (reveal < 1f) {
            Box(Modifier.size(width, width * 1.42f).graphicsLayer {
                compositingStrategy = CompositingStrategy.ModulateAlpha
                val scale = 1f + (bookScale - 1f) * opening - reveal * .095f
                scaleX = scale
                scaleY = scale
                translationX = size.width * scale * (opening * .5f + opening * .028f)
                translationY = lift.toPx() * (opening + reveal * .5f)
                cameraDistance = 18 * density
                rotationX = 46f * opening
                alpha = (1.3f - reveal * 1.5f).coerceIn(0f, 1f)
            }) {
                BoundBook(ink, opening, leaves.value)
            }
            DrawSparks(opening, reveal, ink, lift)
        }
        val page = displayed
        if (page != null && reveal > 0f) {
            Box(Modifier.size(cardWidth, cardWidth * 1.47f).graphicsLayer {
                cameraDistance = 18 * density
                val scale = DrawMotion.scale(reveal)
                scaleX = scale
                scaleY = scale
                translationY = lift.toPx() * (1f - reveal) - size.height * .22f * kotlin.math.sin(Math.PI * reveal).toFloat()
                rotationX = 42f * (1f - reveal)
                rotationZ = -10f * (1f - reveal)
                rotationY = DrawMotion.angle(reveal)
                alpha = (reveal * 8f).coerceAtMost(1f)
            }) {
                AnswerTicket(ink, if (DrawMotion.showAnswer(reveal)) page else null)
            }
        }
        if (!busy) state.error?.let {
            Text(it, Modifier.align(Alignment.BottomCenter).padding(10.dp)
                .background(SurfaceMuted, RoundedCornerShape(8.dp)).padding(12.dp),
                color = TextBody, textAlign = TextAlign.Center)
        }
    }
}
