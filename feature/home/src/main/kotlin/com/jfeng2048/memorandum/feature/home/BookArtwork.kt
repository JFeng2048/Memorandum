package com.jfeng2048.memorandum.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jfeng2048.memorandum.core.designsystem.theme.*
import com.jfeng2048.memorandum.domain.repository.AnswerPage
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val binding = RoundedCornerShape(3.dp, 8.dp, 8.dp, 3.dp)
private val hinge = TransformOrigin(0f, .5f)

@Composable
internal fun BoundBook(accent: Color, opening: Float, riffle: Float) {
    val cloth = lerp(accent, PrintInk, .66f)
    // The parent is the right-hand page. Mirror its unprinted twin around the binding.
    repeat(if (opening == 1f) 2 else 1) { index ->
        Box(Modifier.fillMaxSize().graphicsLayer {
            transformOrigin = hinge
            if (index == 1) scaleX = -1f
        }.shadow(15.dp, binding).background(cloth, binding)) {
            for (edge in 1..3) Box(Modifier.fillMaxSize()
                .padding(top = 3.dp, end = (edge * 2).dp, bottom = (edge * 3).dp)
                .background(BookPaper, binding).border(.6.dp, BookFoil, binding))
            Box(Modifier.fillMaxSize().padding(top = 4.dp, bottom = 10.dp, end = 7.dp)) {
                Leaf(cloth, 0f)
            }
        }
    }
    Box(Modifier.fillMaxSize().wrapContentSize(Alignment.BottomEnd)
        .padding(end = 36.dp).offset(y = 16.dp).size(15.dp, 30.dp).background(accent))
    if (opening < 1f) {
        Box(Modifier.fillMaxSize().padding(bottom = 7.dp, end = 5.dp).graphicsLayer {
            transformOrigin = hinge
            cameraDistance = 18 * density
            rotationY = -180f * opening
        }.clip(binding)) {
            if (opening <= .5f) Cover(cloth) else {
                Box(Modifier.fillMaxSize().background(cloth).padding(end = 4.dp, top = 3.dp, bottom = 4.dp)) {
                    Leaf(cloth, 0f)
                }
            }
        }
    }
    if (riffle > 0f && riffle < 1f) {
        repeat(DrawMotion.LEAVES) { index ->
            val progress = DrawMotion.leaf(riffle, index)
            if (progress > 0f && progress < 1f) {
                Box(Modifier.fillMaxSize().padding(top = 3.dp, end = 6.dp, bottom = 8.dp)
                    .graphicsLayer {
                        transformOrigin = hinge
                        cameraDistance = 16 * density
                        rotationY = -progress * 180f
                        shadowElevation = 8.dp.toPx()
                    }) { Leaf(cloth, sin(PI * progress).toFloat()) }
            }
        }
    }
}

@Composable
private fun Leaf(cloth: Color, bend: Float) {
    Box(Modifier.fillMaxSize().clip(binding).background(BookPaper).drawBehind {
        val line = cloth.copy(alpha = .13f)
        val x = size.width * .16f
        for (row in 0..15) {
            val y = size.height * (.25f + .04f * row)
            val right = size.width * (if (row % 5 == 4) .61f else .86f)
            drawLine(line, Offset(x, y), Offset(right, y), 1.2.dp.toPx())
        }
        drawRect(Brush.horizontalGradient(0f to PrintInk.copy(alpha = .16f), .12f to Color.Transparent,
            .68f to BookFoil.copy(alpha = bend * .24f), 1f to PrintInk.copy(alpha = bend * .18f)))
    }) {
        Icon(painterResource(R.drawable.lucide_sparkles), null, Modifier.align(Alignment.TopCenter)
            .padding(top = 30.dp).size(22.dp), tint = cloth.copy(alpha = .45f))
    }
}

@Composable
private fun Cover(cloth: Color) {
    Box(Modifier.fillMaxSize().background(cloth).drawBehind {
        val spine = size.width * .085f
        drawRect(Brush.horizontalGradient(0f to PrintInk.copy(alpha = .42f), .28f to Color.White.copy(alpha = .11f),
            .78f to Color.Black.copy(alpha = .24f), 1f to Color.Transparent, endX = spine))
        for (y in listOf(.09f, .11f, .89f, .91f)) {
            drawLine(BookFoil.copy(alpha = .72f), Offset(0f, size.height * y), Offset(spine * .74f, size.height * y), 1.dp.toPx())
        }
    }) {
        Box(Modifier.fillMaxSize().padding(start = 30.dp, end = 15.dp, top = 16.dp, bottom = 16.dp)
            .border(.8.dp, BookFoil.copy(alpha = .7f), RoundedCornerShape(3.dp))
            .padding(5.dp).border(.5.dp, BookFoil.copy(alpha = .42f)).drawBehind {
                val w = size.width
                val h = size.height
                val center = Offset(w / 2f, h * .63f)
                val r = w * .305f
                val fine = Stroke(.8.dp.toPx())
                drawCircle(BookFoil.copy(alpha = .66f), r, center, style = fine)
                rotate(-28f, center) {
                    drawOval(BookFoil.copy(alpha = .58f), center - Offset(1.52f * r, .42f * r), Size(3.04f * r, .84f * r), style = fine)
                }
                repeat(24) { i ->
                    val a = i * PI / 12
                    val vector = Offset(cos(a).toFloat(), sin(a).toFloat())
                    drawLine(BookFoil, center + vector * (r * 1.05f), center + vector * (r * (if (i % 3 == 0) 1.16f else 1.09f)), .8.dp.toPx())
                }
                repeat(4) { i ->
                    star(Offset(w * (if (i % 2 == 0) .065f else .935f), h * (if (i < 2) .05f else .95f)), 5.dp.toPx(), BookFoil)
                }
                star(Offset(w * .5f, h * .125f), 7.dp.toPx(), BookFoil)
            }) {
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.weight(.24f))
                Text("答案之书", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Medium,
                    fontSize = 29.sp, color = BookFoil, maxLines = 1)
                Spacer(Modifier.weight(.47f))
                Icon(painterResource(R.drawable.lucide_moon_star), null, Modifier.size(44.dp), tint = BookFoil)
                Spacer(Modifier.weight(.39f))
            }
        }
    }
}

private fun DrawScope.star(point: Offset, radius: Float, color: Color) {
    val path = Path()
    repeat(8) { i ->
        val length = if (i % 2 == 0) radius else radius * .28f
        val x = point.x + length * cos(i * PI / 4).toFloat()
        val y = point.y + length * sin(i * PI / 4).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color)
}

@Composable
internal fun DrawSparks(opening: Float, reveal: Float, accent: Color, lift: Dp) {
    if (opening < .8f || reveal == 0f) return
    Box(Modifier.fillMaxSize().drawBehind {
        val alpha = sin(PI * reveal).toFloat().coerceIn(0f, 1f)
        repeat(28) { i ->
            val theta = (i * 137.5) * PI / 180
            val distance = size.minDimension * (.27f + (i % 7) * .054f) * (1f - (1f - reveal) * (1f - reveal))
            val point = center + Offset(cos(theta).toFloat() * distance,
                lift.toPx() * (1f - 1.6f * reveal) + sin(theta).toFloat() * distance * 1.35f)
            val color = if (i % 3 == 0) accent else BookFoil
            star(point, (3 + i % 5).dp.toPx() * alpha, color.copy(alpha = alpha))
        }
    })
}

@Composable
internal fun AnswerTicket(accent: Color, page: AnswerPage?) {
    val edge = RoundedCornerShape(8.dp)
    val dark = lerp(accent, PrintInk, .65f)
    Box(Modifier.fillMaxSize().shadow(18.dp, edge).background(if (page == null) dark else BookPaper)
        .padding(10.dp).border(1.dp, BookFoil, edge).padding(5.dp).border(.5.dp, BookFoil, edge),
        contentAlignment = Alignment.Center) {
        if (page == null) {
            Icon(painterResource(R.drawable.lucide_orbit), null, Modifier.size(82.dp), tint = BookFoil)
        } else {
            Column(Modifier.fillMaxSize().padding(horizontal = 25.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(painterResource(R.drawable.lucide_sparkles), null, Modifier.size(28.dp), tint = dark)
                Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Text(page.answer, style = MaterialTheme.typography.titleLarge.copy(lineBreak = LineBreak.Heading),
                        fontSize = if (page.answer.length > 18) 22.sp else 29.sp, lineHeight = 40.sp,
                        textAlign = TextAlign.Center, color = dark, fontFamily = FontFamily.Serif)
                    if (page.english.isNotEmpty()) {
                        Spacer(Modifier.height(22.dp))
                        Box(Modifier.width(32.dp).height(1.dp).background(BookFoil))
                        Spacer(Modifier.height(18.dp))
                        Text(page.english, fontFamily = FontFamily.Serif, textAlign = TextAlign.Center,
                            lineHeight = 24.sp, color = PrintGrey)
                    }
                }
                if (page.number.isNotEmpty()) Text("第 ${page.number} 页", style = NumericTextStyle, color = dark)
            }
        }
    }
}
