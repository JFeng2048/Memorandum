package com.jfeng2048.memorandum.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jfeng2048.memorandum.core.designsystem.component.EntryPhoto
import com.jfeng2048.memorandum.core.designsystem.theme.*
import com.jfeng2048.memorandum.core.util.DateFormats

@Composable
internal fun PeopleWall(people: List<PersonCardUi>, open: (Long) -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(142.dp),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 106.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        items(people, key = { it.id }) { person ->
            val tint = relationshipTint(person.primaryRelationship)
            val cover = person.matchedEntry?.photoIds?.firstOrNull() ?: person.coverId
            val note = when {
                person.matchedEntry != null -> person.matchedEntry.title
                person.matchedConversation -> "匹配到一段对话"
                else -> person.lastNote.ifBlank { person.bio }
            }
            Column(Modifier.clip(RoundedCornerShape(8.dp)).background(Canvas.copy(alpha = .9f)).border(1.dp, Hairline, RoundedCornerShape(8.dp))
                .clickable { open(person.id) }.padding(8.dp)) {
                Box(Modifier.fillMaxWidth().aspectRatio(1.32f).clip(RoundedCornerShape(6.dp)).background(tint.background)) {
                    if (cover != null) {
                        EntryPhoto(Modifier.fillMaxSize(), id = cover, sample = 2)
                    } else {
                        Icon(painterResource(R.drawable.lucide_sparkles), null,
                            Modifier.align(Alignment.TopEnd).padding(12.dp).size(19.dp), tint = tint.foreground.copy(alpha = .55f))
                        Text(person.name.take(1), Modifier.align(Alignment.Center).rotate(-7f),
                            fontSize = 40.sp, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, color = tint.foreground)
                    }
                }
                Column(Modifier.padding(horizontal = 4.dp, vertical = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(person.name, Modifier.weight(1f), fontSize = 18.sp, fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Serif, maxLines = 1, overflow = TextOverflow.Ellipsis, color = Ink)
                        Text(person.primaryRelationship.name, Modifier.widthIn(max = 55.dp), color = tint.foreground,
                            fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(note.ifBlank { "还没有记录" }, color = TextBody, fontSize = 13.sp, lineHeight = 19.sp,
                        minLines = 2, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(12.dp))
                    Text("${DateFormats.formatUpdated(person.updatedAt)}  ·  ${person.entryCount + person.conversationCount} 条记录",
                        color = TextSecondary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
