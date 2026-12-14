package com.jfeng2048.memorandum.feature.home

import android.app.DatePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jfeng2048.memorandum.core.designsystem.component.FormTextField
import com.jfeng2048.memorandum.core.designsystem.theme.*
import com.jfeng2048.memorandum.domain.repository.*
import java.util.Calendar
import kotlinx.coroutines.delay

@Composable
internal fun JournalPanel(calendar: Boolean, vm: JournalViewModel = hiltViewModel()) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val today by produceState(JournalDay.today()) {
        while (true) { value = JournalDay.today(); delay(30000) }
    }
    Column(Modifier.fillMaxWidth().padding(top = 12.dp)) {
        if (calendar) MoodCalendar(today, state, vm) else Capsules(today, state, vm)
        state.error?.let { Text(it, color = DangerRed) }
    }
}

private val Feeling.tint: Tint @Composable get() = relationshipTint(when (this) {
    Feeling.HAPPY -> 4
    Feeling.CALM -> 2
    Feeling.TIRED -> 3
    Feeling.SAD -> 1
    Feeling.ANGRY -> 0
})

@Composable
private fun ColumnScope.MoodCalendar(today: Int, state: JournalUiState, vm: JournalViewModel) {
    var selected by rememberSaveable(today) { mutableIntStateOf(today) }
    val month = selected / 100 * 100 + 1
    val first = remember(month) { JournalDay.calendar(month) }
    val blanks = (first.get(Calendar.DAY_OF_WEEK) + 5) % 7
    val days = first.getActualMaximum(Calendar.DAY_OF_MONTH)
    val saved = state.moods[selected]
    var feeling by rememberSaveable(selected, saved) { mutableStateOf(saved?.feeling) }
    var note by rememberSaveable(selected, saved) { mutableStateOf(saved?.note.orEmpty()) }
    var confirm by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text("${month / 10000} 年 ${month / 100 % 100} 月", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
        if (selected != today) TextButton({ selected = today }) { Text("今天") }
        IconButton({ selected = JournalDay.add(month, Calendar.MONTH, -1) }) {
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, "上个月")
        }
        IconButton({ selected = JournalDay.add(month, Calendar.MONTH, 1) }, enabled = month / 100 < today / 100) {
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, "下个月")
        }
    }
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        "一二三四五六日".forEach { Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            Text(it.toString(), color = TextSecondary, fontSize = 12.sp)
        } }
    }
    repeat((blanks + days + 6) / 7) { week ->
        Row(Modifier.fillMaxWidth()) {
            repeat(7) { column ->
                val number = week * 7 + column - blanks + 1
                val key = month + number - 1
                val mood = state.moods[key]
                Box(Modifier.weight(1f).height(44.dp), contentAlignment = Alignment.Center) {
                    if (number in 1..days) {
                        Box(Modifier.size(40.dp).clip(CircleShape).clickable(enabled = key <= today) { selected = key }
                            .semantics { contentDescription = JournalDay.label(key) + (mood?.feeling?.label ?: "") }
                            .then(if (selected == key) Modifier.border(1.5.dp, AppAccent, CircleShape) else Modifier)
                            .padding(3.dp).background(mood?.feeling?.tint?.background ?: Canvas, CircleShape),
                            contentAlignment = Alignment.Center) {
                            Text(number.toString(), fontSize = 14.sp,
                                color = if (key > today) ChevronGrey else mood?.feeling?.tint?.foreground ?: Ink,
                                fontWeight = if (key == today) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                }
            }
        }
    }
    HorizontalDivider(Modifier.padding(vertical = 18.dp), color = Hairline)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(if (selected == today) "今天的心情" else JournalDay.label(selected), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
        if (saved != null) IconButton({ confirm = true }) { Icon(Icons.Outlined.Delete, "删除心情", tint = Muted) }
    }
    Row(Modifier.fillMaxWidth().padding(vertical = 14.dp)) {
        Feeling.entries.forEach { value ->
            Column(Modifier.weight(1f).clickable { feeling = value }, horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(34.dp).background(value.tint.background, CircleShape), contentAlignment = Alignment.Center) {
                    if (value == feeling) Icon(Icons.Outlined.Check, value.label, Modifier.size(20.dp), tint = value.tint.foreground)
                    else Box(Modifier.size(9.dp).background(value.tint.foreground, CircleShape))
                }
                Text(value.label, Modifier.padding(top = 4.dp), fontSize = 13.sp, color = if (feeling == value) Ink else TextSecondary)
            }
        }
    }
    val invitation = when (feeling) {
        Feeling.HAPPY -> "想把哪一刻留住？"
        Feeling.CALM -> "周围有什么细小的声音？"
        Feeling.TIRED -> "累了，今天只记个心情也好。"
        Feeling.SAD -> "不用急着好起来。想写多少都可以。"
        Feeling.ANGRY -> "有什么话想先写在这里？"
        null -> "这一刻，想记住什么？"
    }
    FormTextField(note, { note = it.take(500) }, invitation, singleLine = false, minLines = 2)
    val unchanged = saved != null && feeling == saved.feeling && note.trim() == saved.note
    Button({ feeling?.let { vm.record(Mood(selected, it, note)) } }, Modifier.align(Alignment.End).padding(vertical = 14.dp),
        enabled = feeling != null && !state.busy && !unchanged) { Text(if (unchanged) "已记录" else "记录心情") }
    if (confirm) ConfirmRemoval("删除这天的心情和短记？", { confirm = false }) { vm.clear(selected) }
}

@Composable
private fun Capsules(today: Int, state: JournalUiState, vm: JournalViewModel) {
    var writing by rememberSaveable(state.revision) { mutableStateOf(false) }
    var removing by remember { mutableStateOf<Capsule?>(null) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text("${state.capsules.size} 封信", Modifier.weight(1f), color = TextSecondary)
        TextButton({ writing = true }) { Icon(Icons.Outlined.Edit, null, Modifier.size(18.dp)); Text(" 写一封信") }
    }
    if (state.capsules.isEmpty()) {
        Column(Modifier.fillMaxWidth().padding(vertical = 72.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Outlined.MailOutline, null, Modifier.size(56.dp), tint = AppAccent)
            Spacer(Modifier.height(18.dp))
            Text("给未来的自己，留一封信。", color = TextBody)
        }
    }
    state.capsules.forEach { capsule ->
        val ready = capsule.opens <= today
        Row(Modifier.fillMaxWidth().clickable(enabled = ready && !state.busy) { vm.open(capsule) }
            .padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(if (ready) Icons.Outlined.MailOutline else Icons.Outlined.Lock, if (ready) "拆信" else "未到期",
                Modifier.size(26.dp), tint = if (ready) AppAccent else Muted)
            Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                Text(capsule.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(JournalDay.label(capsule.opens) + if (ready) " · 可拆阅" else " 开启", color = TextSecondary, fontSize = 13.sp)
            }
            IconButton({ removing = capsule }) { Icon(Icons.Outlined.Delete, "删除胶囊", tint = Muted) }
        }
        HorizontalDivider(color = Hairline)
    }
    if (writing) WriteLetter(today, state, { writing = false; vm.dismiss() }, vm::seal)
    removing?.let { capsule -> ConfirmRemoval("永久删除「${capsule.title}」？", { removing = null }) { vm.remove(capsule.id) } }
    state.letter?.let { (capsule, body) ->
        AlertDialog(onDismissRequest = vm::dismiss, containerColor = Canvas,
            title = { Text(capsule.title, maxLines = 2, overflow = TextOverflow.Ellipsis) },
            text = { Text(body, Modifier.verticalScroll(rememberScrollState()), lineHeight = 27.sp) },
            confirmButton = { TextButton(vm::dismiss) { Text("收起") } })
    }
}

@Composable
private fun WriteLetter(today: Int, state: JournalUiState, close: () -> Unit, seal: (String, String, Int) -> Unit) {
    val context = LocalContext.current
    var title by rememberSaveable { mutableStateOf("") }
    var body by rememberSaveable { mutableStateOf("") }
    var date by rememberSaveable { mutableIntStateOf(JournalDay.add(today, Calendar.YEAR, 1)) }
    AlertDialog(onDismissRequest = { if (!state.busy) close() }, containerColor = Canvas,
        title = { Text("写给未来的我", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                FormTextField(title, { title = it.take(50) }, "信封上的名字 · 选填")
                Spacer(Modifier.height(10.dp))
                FormTextField(body, { body = it.take(5000) }, "见字如面。", singleLine = false, minLines = 5)
                Row(Modifier.horizontalScroll(rememberScrollState())) {
                    TextButton({ date = JournalDay.add(today, Calendar.MONTH, 1) }) { Text("一个月后") }
                    TextButton({ date = JournalDay.add(today, Calendar.YEAR, 1) }) { Text("一年后") }
                }
                Row(Modifier.fillMaxWidth().clickable {
                    val picker = DatePickerDialog(context, { _, year, month, day -> date = JournalDay.of(year, month + 1, day) },
                        date / 10000, date / 100 % 100 - 1, date % 100)
                    picker.datePicker.minDate = JournalDay.calendar(JournalDay.add(today, Calendar.DAY_OF_MONTH, 1)).timeInMillis
                    picker.show()
                }.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("开启日", Modifier.weight(1f))
                    Text(JournalDay.label(date), color = AppAccent)
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, "自选日期", tint = AppAccent)
                }
                state.error?.let { Text(it, color = DangerRed) }
            }
        }, confirmButton = { TextButton({ seal(title, body, date) }, enabled = body.isNotBlank() && date > today && !state.busy) { Text("封存") } },
        dismissButton = { TextButton(close, enabled = !state.busy) { Text("取消") } })
}

@Composable
private fun ConfirmRemoval(title: String, close: () -> Unit, remove: () -> Unit) {
    AlertDialog(onDismissRequest = close, containerColor = Canvas, title = { Text(title, style = MaterialTheme.typography.titleMedium) },
        confirmButton = { TextButton({ close(); remove() }) { Text("删除", color = DangerRed) } },
        dismissButton = { TextButton(close) { Text("取消") } })
}
