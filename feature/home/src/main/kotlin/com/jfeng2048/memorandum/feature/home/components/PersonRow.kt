package com.jfeng2048.memorandum.feature.home.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jfeng2048.memorandum.core.designsystem.component.CategoryDot
import com.jfeng2048.memorandum.core.designsystem.component.PersonAvatar
import com.jfeng2048.memorandum.core.designsystem.theme.Hairline
import com.jfeng2048.memorandum.core.designsystem.theme.Ink
import com.jfeng2048.memorandum.core.designsystem.theme.Muted
import com.jfeng2048.memorandum.core.designsystem.theme.SurfaceMuted
import com.jfeng2048.memorandum.core.designsystem.theme.TextBody
import com.jfeng2048.memorandum.core.designsystem.theme.TextSecondary
import com.jfeng2048.memorandum.core.designsystem.theme.categoryColor
import com.jfeng2048.memorandum.core.designsystem.theme.relationshipTint
import com.jfeng2048.memorandum.core.util.DateFormats
import com.jfeng2048.memorandum.feature.home.PersonCardUi

/** 首页人物行：关系色头像 + 姓名 + 一行简介 + 关系/词条数/更新时间 */
@Composable
fun PersonRow(
    person: PersonCardUi,
    showDivider: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val primary = person.primaryRelationship
    val tint = relationshipTint(primary)
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PersonAvatar(
                name = person.name,
                relationship = primary,
                size = 48.dp,
            )
            Spacer(Modifier.width(13.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(person.name, Modifier.weight(1f, fill = false), fontFamily = FontFamily.Serif,
                        fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Ink,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.width(9.dp))
                    Text(person.relationships.joinToString(" · ") { it.name },
                        Modifier.widthIn(max = 92.dp).background(tint.background, RoundedCornerShape(5.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp), color = tint.foreground,
                        fontSize = 11.sp, lineHeight = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = person.bio.ifBlank {
                        buildList {
                            if (person.entryCount > 0) add("${person.entryCount} 条词条")
                            if (person.conversationCount > 0) add("${person.conversationCount} 段对话")
                        }.joinToString("  ·  ").ifEmpty { "还没有记录" }
                    },
                    fontSize = 13.sp,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                person.matchedEntry?.let { entry ->
                    val entryColor = categoryColor(entry.category)
                    Spacer(Modifier.height(5.dp))
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(SurfaceMuted)
                            .padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CategoryDot(color = entryColor, size = 5.dp)
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "${entry.category.label} · ${entry.title}",
                            fontSize = 11.sp,
                            color = TextBody,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (person.matchedConversation) {
                    Spacer(Modifier.height(5.dp))
                    Text(
                        text = "命中原始对话",
                        fontSize = 11.sp,
                        color = TextBody,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(SurfaceMuted)
                            .padding(horizontal = 7.dp, vertical = 3.dp),
                    )
                }
            }
            Text(
                text = DateFormats.formatUpdated(person.updatedAt),
                modifier = Modifier.align(Alignment.Top).padding(start = 8.dp, top = 3.dp),
                fontSize = 12.sp,
                color = Muted,
            )
        }
        if (showDivider) {
            HorizontalDivider(Modifier.padding(start = 61.dp), color = Hairline)
        }
    }
}
