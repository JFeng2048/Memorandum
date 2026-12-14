package com.jfeng2048.memorandum.feature.home

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jfeng2048.memorandum.core.designsystem.component.EntryPhoto
import com.jfeng2048.memorandum.core.designsystem.theme.*
import kotlin.math.*

@Composable
internal fun RelationshipPlanets(people: List<PersonCardUi>, open: (Long) -> Unit) {
    val groups = remember(people) { people.chunked(6) }
    val pager = rememberPagerState { groups.size }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 88.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        HorizontalPager(pager, modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth()) { page ->
            val group = groups[page]
            val accent = AppAccent
            val orbit = Hairline
            BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(.94f), contentAlignment = Alignment.Center) {
                val radius = maxWidth * .36f
                Box(Modifier.matchParentSize().drawBehind {
                    val r = radius.toPx()
                    drawCircle(orbit, r, style = Stroke(1.dp.toPx()))
                    drawCircle(accent.copy(alpha = .15f), r * .58f, style = Stroke(.7.dp.toPx()))
                    repeat(20) { i ->
                        val theta = PI * i / 10
                        drawCircle(accent.copy(alpha = .35f), 1.6.dp.toPx(), center +
                            androidx.compose.ui.geometry.Offset(cos(theta).toFloat(), sin(theta).toFloat()) * (r * .58f))
                    }
                })
                Icon(painterResource(R.drawable.lucide_sparkles), null, Modifier.size(60.dp)
                    .background(accent.copy(alpha = .09f), CircleShape).padding(17.dp), tint = accent)
                val drift = rememberInfiniteTransition(label = "星球浮动")
                val phase by drift.animateFloat(0f, 2f * PI.toFloat(), infiniteRepeatable(tween(6500, easing = LinearEasing)), label = "轨迹")
                group.forEachIndexed { i, person ->
                    val angle = PI * (2.0 * i / group.size - .5)
                    val tint = relationshipTint(person.primaryRelationship)
                    val count = person.entryCount + person.conversationCount
                    val diameter = (46 + (sqrt(count.toDouble()) * 6).toInt().coerceAtMost(24)).dp
                    Column(Modifier.offset(radius * cos(angle).toFloat(), radius * sin(angle).toFloat() + 12.dp)
                        .graphicsLayer { translationY = sin(phase + i) * 4.dp.toPx() }
                        .width(maxWidth * .26f).clickable { open(person.id) }, horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.size(diameter).clip(CircleShape).border(1.dp, tint.foreground.copy(alpha = .2f), CircleShape)
                            .background(Brush.radialGradient(listOf(tint.background, tint.foreground.copy(alpha = .24f)))),
                            contentAlignment = Alignment.Center) {
                            if (person.coverId != null) EntryPhoto(Modifier.fillMaxSize(), id = person.coverId)
                            else Text(person.name.take(1), fontSize = 20.sp, fontFamily = FontFamily.Serif, color = tint.foreground)
                        }
                        Text(person.name, Modifier.padding(top = 4.dp), fontFamily = FontFamily.Serif, color = Ink,
                            fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
        if (groups.size > 1) Text("${pager.currentPage + 1} / ${groups.size}", color = TextSecondary, style = NumericTextStyle)
    }
}
