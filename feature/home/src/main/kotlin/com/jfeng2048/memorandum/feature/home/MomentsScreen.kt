package com.jfeng2048.memorandum.feature.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jfeng2048.memorandum.core.designsystem.component.EntryPhoto
import com.jfeng2048.memorandum.core.designsystem.component.PhotoViewer
import com.jfeng2048.memorandum.core.designsystem.component.FormTextField
import com.jfeng2048.memorandum.core.designsystem.theme.*
import com.jfeng2048.memorandum.core.floatingtheme.FloatingPet
import com.jfeng2048.memorandum.core.floatingtheme.FloatingTheme
import com.jfeng2048.memorandum.core.floatingtheme.PetState
import com.jfeng2048.memorandum.core.floatingtheme.R as ThemeR
import com.jfeng2048.memorandum.core.util.DateFormats
import com.jfeng2048.memorandum.domain.usecase.DailyPrompt
import com.jfeng2048.memorandum.core.navigation.WidgetTarget
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun MomentsScreen(theme: FloatingTheme, open: (Long, Long) -> Unit, widget: WidgetTarget?,
    consumed: () -> Unit, vm: MomentsViewModel = hiltViewModel()) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val day by produceState(DailyPrompt.day()) {
        while (true) {
            value = DailyPrompt.day()
            delay(60_000)
        }
    }
    var offset by rememberSaveable(day) { mutableIntStateOf(0) }
    var section by rememberSaveable { mutableIntStateOf(0) }
    val scroll = androidx.compose.foundation.lazy.rememberLazyListState()
    LaunchedEffect(widget) {
        if (widget == WidgetTarget.MOOD || widget == WidgetTarget.MOMENTS) {
            section = if (widget == WidgetTarget.MOOD) 2 else 0
            offset = 0
            scroll.scrollToItem(0)
            if (widget == WidgetTarget.MOMENTS && state.question == null) vm.compose(DailyPrompt.question(day))
            consumed()
        }
    }
    val photosOnly = section == 1
    var preview by remember { mutableStateOf<Int?>(null) }
    val question = DailyPrompt.question(day, offset)
    val haptic = LocalHapticFeedback.current
    val touch = LocalTouchFeedback.current
    val photos = remember(state.moments) {
        state.moments.flatMap { memory -> memory.entry.photoIds.map { id -> memory.entry.createdAt to id } }
    }
    val groups = remember(photos) {
        val month = SimpleDateFormat("yyyy 年 M 月", Locale.CHINA)
        photos.indices.groupBy { month.format(Date(photos[it].first)) }
    }
    LaunchedEffect(state.saved) {
        if (state.saved) {
            if (touch) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            section = 0
            delay(2600)
            vm.compose(null)
        }
    }
    LazyColumn(Modifier.fillMaxSize(), state = scroll, contentPadding = PaddingValues(horizontal = 22.dp, vertical = 20.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("拾光", Modifier.weight(1f), style = MaterialTheme.typography.headlineMedium, color = Ink)
                Text(remember(day) { SimpleDateFormat("M月d日  EEEE", Locale.CHINA).format(Date()) },
                    style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }
            Row(Modifier.horizontalScroll(rememberScrollState()).selectableGroup().padding(top = 10.dp)) {
                listOf("时光簿", "相册", "情绪日历", "时间胶囊").forEachIndexed { i, label ->
                    val active = section == i
                    Column(Modifier.selectable(active, role = Role.Tab) { section = i }.padding(end = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(label, Modifier.padding(vertical = 13.dp), color = if (active) AppAccent else TextSecondary,
                            fontSize = 15.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal)
                        if (active) Box(Modifier.width(22.dp).height(2.dp).background(AppAccent))
                    }
                }
            }
            HorizontalDivider(color = Hairline)
        }
        if (section >= 2) {
            item(key = "journal-$section") { JournalPanel(section == 2) }
            return@LazyColumn
        }
        item {
            if (!photosOnly) DailyLetter(theme, question, state.saved, { offset++ }, { vm.compose(question) })
            state.error?.let { Text(it, color = DangerRed) }
            if (!photosOnly) HorizontalDivider(color = Hairline)
            Row(Modifier.fillMaxWidth().heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(if (photosOnly) "${photos.size} 张照片" else "${state.moments.size} 条记录", color = TextSecondary, fontSize = 13.sp)
                Spacer(Modifier.weight(1f))
                if (!photosOnly && state.moments.size > 1) {
                    TextButton(onClick = {
                        val entry = state.moments.random().entry
                        open(entry.personId, entry.id)
                    }) {
                        Icon(Icons.Outlined.Refresh, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("翻一张", fontSize = 13.sp)
                    }
                }
            }
        }
        if (state.moments.isEmpty() || (photosOnly && photos.isEmpty())) item {
            Box(Modifier.fillMaxWidth().padding(vertical = 52.dp), contentAlignment = Alignment.Center) {
                Text(if (photosOnly) "还没有照片" else "第一句话，留给自己也很好。", color = TextSecondary)
            }
        }
        if (photosOnly) {
            groups.forEach { (month, indices) ->
                item { Text(month, Modifier.padding(top = 8.dp, bottom = 10.dp), style = NumericTextStyle, color = TextBody) }
                items((indices.size + 2) / 3) { line ->
                    Row(Modifier.fillMaxWidth().padding(bottom = 5.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        repeat(3) { column ->
                            val index = indices.getOrNull(line * 3 + column)
                            if (index == null) Spacer(Modifier.weight(1f))
                            else EntryPhoto(Modifier.weight(1f).aspectRatio(1f).clickable { preview = index }, id = photos[index].second)
                        }
                    }
                }
            }
        } else {
            itemsIndexed(state.moments, key = { _, moment -> moment.entry.id }) { index, memory ->
                val date = DateFormats.formatFull(memory.entry.createdAt)
                val first = index == 0 || date != DateFormats.formatFull(state.moments[index - 1].entry.createdAt)
                JournalRow(memory, if (first) date else null) { open(memory.entry.personId, memory.entry.id) }
            }
        }
    }
    preview?.let { index ->
        PhotoViewer(photos.size, index, { preview = null }) { page ->
            EntryPhoto(Modifier.fillMaxSize(), id = photos[page].second, sample = 1, fit = true)
        }
    }
    state.question?.let { prompt ->
        AnswerSheet(state, prompt, { vm.compose(null) }, vm::save)
    }
}

@Composable
private fun DailyLetter(theme: FloatingTheme, question: String, saved: Boolean, next: () -> Unit, write: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 32.dp, bottom = 24.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(if (saved) "这一刻，收好了" else "今日一问", color = AppAccent, style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(10.dp))
                AnimatedContent(question, label = "每日一问") {
                    Text(it, style = MaterialTheme.typography.titleLarge.copy(lineBreak = LineBreak.Heading),
                        fontSize = 23.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold, color = Ink)
                }
            }
            Box(Modifier.size(96.dp)) {
                Box(Modifier.align(Alignment.CenterEnd).padding(end = 6.dp).rotate(9f), contentAlignment = Alignment.Center) {
                    Image(painterResource(ThemeR.drawable.paper_stamp), null, Modifier.size(72.dp, 82.dp))
                    FloatingPet(theme, if (saved) PetState.HAPPY else PetState.IDLE, 44.dp)
                }
                Image(painterResource(ThemeR.drawable.postmark), null, Modifier.align(Alignment.BottomStart).size(52.dp, 28.dp))
            }
        }
        Spacer(Modifier.height(22.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.clip(CircleShape).background(AppAccent).clickable(onClick = write)
                .heightIn(min = 44.dp).padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(if (saved) Icons.Outlined.Check else Icons.Outlined.Edit, null, Modifier.size(17.dp), tint = OnAccent)
                Spacer(Modifier.width(8.dp))
                Text(if (saved) "再写一句" else "写一句", color = OnAccent, fontWeight = FontWeight.Medium)
            }
            Spacer(Modifier.width(12.dp))
            TextButton(onClick = next) {
                Icon(Icons.Outlined.Refresh, null, Modifier.size(17.dp), tint = TextSecondary)
                Spacer(Modifier.width(4.dp))
                Text("换一题", color = TextSecondary)
            }
        }
    }
}

@Composable
private fun JournalRow(memory: Moment, date: String?, open: () -> Unit) {
    val entry = memory.entry
    Row(Modifier.fillMaxWidth().clickable(onClick = open).padding(top = 8.dp)) {
        Column(Modifier.width(64.dp)) {
            if (date != null) {
                Text(date.takeLast(2), color = Ink, fontSize = 23.sp, lineHeight = 27.sp, fontWeight = FontWeight.SemiBold)
                Text("${date.substring(5, 7).toInt()}月", fontSize = 12.sp, color = TextSecondary)
                if (DateFormats.formatShort(entry.createdAt).length > 5) Text(date.take(4), fontSize = 11.sp, color = Muted)
            }
        }
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(memory.name, Modifier.weight(1f), fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold,
                    fontSize = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, color = Ink)
                Text(entry.category.name, Modifier.widthIn(max = 100.dp), maxLines = 1, overflow = TextOverflow.Ellipsis,
                    fontSize = 12.sp, color = TextSecondary)
            }
            Spacer(Modifier.height(6.dp))
            Text(entry.title, maxLines = 2, overflow = TextOverflow.Ellipsis, color = TextBody, fontSize = 15.sp, lineHeight = 23.sp)
            if (entry.content.isNotBlank()) Text(entry.content, maxLines = 3, overflow = TextOverflow.Ellipsis,
                color = TextSecondary, fontSize = 14.sp, lineHeight = 22.sp)
            if (entry.photoIds.isNotEmpty()) Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                entry.photoIds.forEach { id ->
                    val single = entry.photoIds.size == 1
                    EntryPhoto(Modifier.weight(1f).aspectRatio(if (single) 1.75f else 1f), id = id, sample = if (single) 2 else 4)
                }
            }
            HorizontalDivider(Modifier.padding(top = 18.dp, bottom = 10.dp), color = Hairline)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AnswerSheet(state: MomentsUiState, prompt: String, close: () -> Unit, save: (Long?, String) -> Unit) {
    var answer by rememberSaveable { mutableStateOf("") }
    val self = state.people.firstOrNull { it.second == "自己" }
    var selected by rememberSaveable(self?.first) { mutableStateOf(self?.first) }
    val focus = remember { FocusRequester() }
    ModalBottomSheet(onDismissRequest = close, containerColor = Canvas,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp).imePadding()) {
            Text(prompt, style = MaterialTheme.typography.titleLarge, color = Ink)
            Spacer(Modifier.height(18.dp))
            FormTextField(answer, { answer = it.take(500) }, "哪怕只有几个字…", Modifier.focusRequester(focus), singleLine = false, minLines = 4)
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 12.dp).selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val choices = listOf(self?.first to (self?.second ?: "新建「自己」")) + state.people.filterNot { it == self }
                choices.forEach { (id, name) ->
                    val active = selected == id
                    Text(name, color = if (active) AppAccent else TextBody, fontSize = 14.sp,
                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(if (active) AppAccent.copy(alpha = .09f) else SurfaceMuted)
                            .selectable(active, role = Role.RadioButton) { selected = id }.padding(horizontal = 14.dp, vertical = 10.dp))
                }
            }
            state.error?.let { Text(it, color = DangerRed) }
            Row(Modifier.fillMaxWidth().padding(bottom = 18.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = close) { Text("取消", color = TextSecondary) }
                Button(onClick = { save(selected, answer) }, enabled = answer.isNotBlank() && !state.saving) { Text("收好") }
            }
        }
        LaunchedEffect(Unit) { focus.requestFocus() }
    }
}
