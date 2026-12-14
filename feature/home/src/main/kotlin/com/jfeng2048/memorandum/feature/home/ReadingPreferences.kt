package com.jfeng2048.memorandum.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jfeng2048.memorandum.core.designsystem.theme.*
import com.jfeng2048.memorandum.domain.repository.Atmosphere

@Composable
internal fun AtmosphereSettings(options: Atmosphere, update: (Atmosphere) -> Unit) {
    Row(Modifier.fillMaxWidth().selectableGroup().clip(RoundedCornerShape(8.dp)).background(TrackGrey).padding(4.dp)) {
        listOf(false to "白纸", true to "星夜").forEach { (night, name) ->
            val active = options.night == night
            Row(Modifier.weight(1f).clip(RoundedCornerShape(6.dp))
                .background(if (active) Canvas else Color.Transparent)
                .selectable(active, role = Role.RadioButton) { update(options.copy(night = night)) }
                .heightIn(min = 44.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                val color = if (active) AppAccent else TextSecondary
                Icon(painterResource(if (night) R.drawable.lucide_moon_star else R.drawable.lucide_book_open_text),
                    null, Modifier.size(18.dp), tint = color)
                Spacer(Modifier.width(8.dp))
                Text(name, color = color)
            }
        }
    }
    Spacer(Modifier.height(12.dp))
    PreferenceSwitch("轻触反馈", options.touchFeedback) { update(options.copy(touchFeedback = it)) }
    Spacer(Modifier.height(16.dp))
}

@Composable
private fun PreferenceSwitch(name: String, checked: Boolean, update: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().toggleable(checked, role = Role.Switch, onValueChange = update)
        .heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(name, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Switch(checked, onCheckedChange = null)
    }
}

@Composable
internal fun ReadingPreferences(key: String, choose: (String) -> Unit) {
    val selected = Accent.from(key)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("主题色", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
        Text(selected.label, color = AppAccent, style = MaterialTheme.typography.bodyMedium)
    }
    Row(Modifier.selectableGroup().padding(vertical = 12.dp).horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Accent.entries.forEach { accent ->
            val active = selected == accent
            val swatch = accent.foreground(LocalNight.current)
            Box(Modifier.size(48.dp).clip(CircleShape).semantics { contentDescription = accent.label }
                .selectable(active, role = Role.RadioButton) { choose(accent.key) }.padding(2.dp)
                .border(1.5.dp, if (active) swatch else Color.Transparent, CircleShape)
                .padding(5.dp).background(swatch, CircleShape), contentAlignment = Alignment.Center) {
                if (active) Icon(Icons.Outlined.Check, null, Modifier.size(19.dp), tint = OnAccent)
            }
        }
    }
}
