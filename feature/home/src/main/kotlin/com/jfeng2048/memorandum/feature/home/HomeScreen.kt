package com.jfeng2048.memorandum.feature.home

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.draw.scale
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.material3.IconButton
import androidx.compose.runtime.setValue
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.TextButton
import androidx.compose.foundation.verticalScroll
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.jfeng2048.memorandum.service.floating.FloatingAssistantService
import com.jfeng2048.memorandum.core.floatingtheme.FloatingTheme
import com.jfeng2048.memorandum.core.floatingtheme.FloatingAvatar
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jfeng2048.memorandum.core.designsystem.component.CategoryDot
import com.jfeng2048.memorandum.core.designsystem.component.EmptyPeopleState
import com.jfeng2048.memorandum.core.designsystem.component.ErrorView
import com.jfeng2048.memorandum.core.designsystem.component.LoadingView
import com.jfeng2048.memorandum.core.designsystem.component.SearchField
import com.jfeng2048.memorandum.core.designsystem.theme.AppAccent
import com.jfeng2048.memorandum.core.designsystem.theme.Canvas
import com.jfeng2048.memorandum.core.designsystem.theme.Hairline
import com.jfeng2048.memorandum.core.designsystem.theme.Ink
import com.jfeng2048.memorandum.core.designsystem.theme.OnAccent
import com.jfeng2048.memorandum.core.designsystem.theme.Muted
import com.jfeng2048.memorandum.core.designsystem.theme.SurfaceMuted
import com.jfeng2048.memorandum.core.designsystem.theme.TouchTarget
import com.jfeng2048.memorandum.core.designsystem.theme.TextSecondary
import com.jfeng2048.memorandum.core.designsystem.theme.TrackGrey
import com.jfeng2048.memorandum.core.designsystem.theme.relationshipTint
import com.jfeng2048.memorandum.domain.model.HomeSort
import com.jfeng2048.memorandum.core.navigation.WidgetTarget
import com.jfeng2048.memorandum.domain.model.Relationship
import com.jfeng2048.memorandum.feature.home.components.PersonRow

@Composable
fun HomeScreen(
    widgetPreview: @Composable (FloatingTheme) -> Unit,
    onOpenPerson: (Long) -> Unit,
    onCreatePerson: () -> Unit,
    onManageRelationships: () -> Unit,
    onManageCategories: () -> Unit,
    onBackups: () -> Unit,
    onPinWidget: () -> Unit,
    onOpenEntry: (Long, Long) -> Unit,
    widget: WidgetTarget?,
    onWidgetOpened: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is HomeEffect.OpenPerson -> onOpenPerson(effect.personId)
            }
        }
    }

    val context = LocalContext.current
    val floatingEnabled by viewModel.floatingEnabled.collectAsStateWithLifecycle()
    val selectedTheme by viewModel.selectedTheme.collectAsStateWithLifecycle()
    val accent by viewModel.accent.collectAsStateWithLifecycle()
    val atmosphere by viewModel.atmosphere.collectAsStateWithLifecycle()
    val server by viewModel.server.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current

    fun startOrStop(enabled: Boolean) {
        viewModel.setFloatingEnabled(enabled)
        if (enabled) FloatingAssistantService.start(context) else FloatingAssistantService.stop(context)
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { }

    // 从系统授权页返回后，若已授权则自动启动
    DisposableEffect(lifecycleOwner, floatingEnabled) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && floatingEnabled) {
                if (Settings.canDrawOverlays(context)) {
                    FloatingAssistantService.start(context)
                } else {
                    viewModel.setFloatingEnabled(false)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val toggle: (Boolean) -> Unit = { want ->
            if (!want) {
                startOrStop(false)
            } else {
                if (Build.VERSION.SDK_INT >= 33) {
                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                if (Settings.canDrawOverlays(context)) {
                    startOrStop(true)
                } else {
                    viewModel.setFloatingEnabled(true)
                    context.startActivity(
                        Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:${context.packageName}"),
                        ),
                    )
                }
            }
    }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(widget) {
        if (widget != null) {
            tab = if (widget == WidgetTarget.BOOK) 2 else 1
            if (widget == WidgetTarget.BOOK) onWidgetOpened()
        }
    }
    BackHandler(tab != 0) { tab = 0 }
    val holder = rememberSaveableStateHolder()
    val base = MaterialTheme.colorScheme.background
    Column(Modifier.fillMaxSize().background(base).windowInsetsPadding(WindowInsets.systemBars)) {
        Box(Modifier.fillMaxWidth().weight(1f).clip(androidx.compose.ui.graphics.RectangleShape)) {
            if (atmosphere.night) NightSky(AppAccent, book = tab == 2)
            holder.SaveableStateProvider(tab) {
                when (tab) {
                    0 -> HomeContent(
                        state = state,
                        onQueryChange = { viewModel.onEvent(HomeEvent.QueryChanged(it)) },
                        onFilterChange = { viewModel.onEvent(HomeEvent.FilterChanged(it)) },
                        onToggleSort = { viewModel.onEvent(HomeEvent.ToggleSort) },
                        onRandom = { viewModel.onEvent(HomeEvent.RandomPick) },
                        onOpenPerson = onOpenPerson,
                        onCreatePerson = onCreatePerson,
                        onRetry = { viewModel.onEvent(HomeEvent.Retry) },
                    )
                    1 -> MomentsScreen(selectedTheme, onOpenEntry, widget, onWidgetOpened)
                    2 -> AnswerBookScreen()
                    else -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(22.dp)) {
                        Text("设置", style = MaterialTheme.typography.headlineMedium, color = Ink)
                        Spacer(Modifier.height(26.dp))
                        AtmosphereSettings(atmosphere, viewModel::setAtmosphere)
                        ReadingPreferences(accent, viewModel::setAccent)
                        HorizontalDivider(Modifier.padding(vertical = 18.dp), color = Hairline)
                        FloatingAssistantCard(floatingEnabled, selectedTheme, viewModel.allThemes, toggle, viewModel::selectTheme)
                        Spacer(Modifier.height(22.dp))
                        HorizontalDivider(color = Hairline)
                        Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("桌面小组件", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, color = Ink)
                            TextButton(onClick = onPinWidget) {
                                Icon(Icons.Outlined.Add, null, Modifier.size(18.dp))
                                Text("添加到桌面")
                            }
                        }
                        Box(Modifier.fillMaxWidth().background(TrackGrey, RoundedCornerShape(12.dp)).padding(14.dp)) {
                            widgetPreview(selectedTheme)
                        }
                        Spacer(Modifier.height(26.dp))
                        Text("整理与数据", style = MaterialTheme.typography.titleMedium, color = Ink)
                        Spacer(Modifier.height(6.dp))
                        SettingRow(Icons.Outlined.Person, "人物关系", "${state.relationships.size} 种", onManageRelationships)
                        SettingRow(Icons.AutoMirrored.Outlined.List, "词条分类", "", onManageCategories)
                        SettingRow(Icons.Outlined.Lock, "备份与恢复", "本机 · 蓝牙迁移", onBackups)
                        AdvancedServerSettings(server, viewModel::setServer)
                    }
                }
            }
        }
        HorizontalDivider(color = Hairline)
        Row(Modifier.fillMaxWidth().background(base).selectableGroup()) {
            listOf("人物" to R.drawable.lucide_images, "拾光" to R.drawable.lucide_orbit,
                "答案" to R.drawable.lucide_book_open_text, "设置" to R.drawable.lucide_palette)
                .forEachIndexed { index, (label, icon) ->
                    val target = if (index == tab) AppAccent else TextSecondary
                    val color by animateColorAsState(target, tween(160), label = "tab")
                    Column(Modifier.weight(1f).selectable(index == tab, role = Role.Tab) { tab = index }
                        .padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        val size by animateFloatAsState(if (tab == index) 1.1f else 1f, label = "nav")
                        Icon(painterResource(icon), null, Modifier.size(23.dp).scale(size), tint = color)
                        Spacer(Modifier.height(3.dp))
                        Text(label, color = color, fontSize = 12.sp, lineHeight = 16.sp,
                            fontWeight = if (tab == index) FontWeight.Bold else FontWeight.Normal)
                    }
                }
        }
    }
}

@Composable
private fun HomeContent(
    state: HomeUiState,
    onQueryChange: (String) -> Unit,
    onFilterChange: (Long?) -> Unit,
    onToggleSort: () -> Unit,
    onRandom: () -> Unit,
    onOpenPerson: (Long) -> Unit,
    onCreatePerson: () -> Unit,
    onRetry: () -> Unit,
) {
    var compact by rememberSaveable { mutableStateOf(false) }
    var planets by rememberSaveable { mutableStateOf(false) }
    Box(Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.padding(horizontal = 22.dp)) {
                Spacer(Modifier.height(20.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(if (planets) "关系星球" else "人物簿", Modifier.weight(1f), style = MaterialTheme.typography.headlineMedium, color = Ink)
                    if (state.totalPeople > 1) IconButton(onClick = onRandom) {
                        Icon(painterResource(R.drawable.lucide_shuffle), "随便翻翻", Modifier.size(19.dp))
                    }
                    TextButton({ planets = !planets }) {
                        Icon(painterResource(if (planets) R.drawable.lucide_images else R.drawable.lucide_orbit), null, Modifier.size(18.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(if (planets) "人物簿" else "关系星球", fontSize = 13.sp)
                    }
                    if (!planets) IconButton({ compact = !compact }) {
                        if (compact) Icon(painterResource(R.drawable.lucide_layout_grid), "切换到相片墙", tint = Ink)
                        else Icon(Icons.AutoMirrored.Outlined.List, "切换到列表", tint = Ink)
                    }
                }

                Spacer(Modifier.height(12.dp))
                SearchField(value = state.query, onValueChange = onQueryChange)

                Spacer(Modifier.height(10.dp))
                FilterTabs(
                    relationships = state.relationships,
                    totalPeople = state.totalPeople,
                    relationshipCounts = state.relationshipCounts,
                    selectedId = state.selectedRelationshipId,
                    onSelect = onFilterChange,
                )
            }

            HorizontalDivider(color = Hairline)
            if (state.totalPeople > 0) Row(Modifier.padding(horizontal = 22.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("${state.people.size} 人  ·  ${state.people.sumOf { it.entryCount }} 条记录", Modifier.weight(1f),
                    color = TextSecondary, fontSize = 12.sp)
                Row(Modifier.clickable(onClick = onToggleSort).heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(if (state.sort == HomeSort.RECENT) "最近更新" else "按姓名", color = TextSecondary, fontSize = 12.sp)
                    Icon(Icons.Outlined.KeyboardArrowDown, "切换排序", Modifier.size(17.dp), tint = TextSecondary)
                }
            }

            Box(modifier = Modifier.weight(1f)) {
                val errorMessage = state.errorMessage
                when {
                    errorMessage != null -> ErrorView(
                        message = errorMessage,
                        onRetry = onRetry,
                    )

                    state.isLoading -> LoadingView()

                    planets && state.people.isNotEmpty() -> RelationshipPlanets(state.people, onOpenPerson)
                    !compact && state.people.isNotEmpty() -> PeopleWall(state.people, onOpenPerson)
                    else -> PeopleList(state = state, onOpenPerson = onOpenPerson)
                }
            }
        }

        // 右下角单动作按钮：一屏只服务一件事——新建人物
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 22.dp)
                .size(TouchTarget.fab)
                .shadow(5.dp, CircleShape)
                .clip(CircleShape)
                .background(AppAccent)
                .clickable(onClick = onCreatePerson),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = "新建人物",
                tint = OnAccent,
                modifier = Modifier.size(26.dp),
            )
        }
    }
}

@Composable
private fun PeopleList(
    state: HomeUiState,
    onOpenPerson: (Long) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 22.dp,
            end = 22.dp,
            top = 2.dp,
            bottom = 100.dp,
        ),
    ) {
        if (state.people.isEmpty()) {
            item {
                EmptyPeopleState(filtered = state.totalPeople > 0)
            }
        } else {
            itemsIndexed(
                items = state.people,
                key = { _, person -> person.id },
            ) { index, person ->
                PersonRow(
                    person = person,
                    showDivider = index != state.people.lastIndex,
                    onClick = { onOpenPerson(person.id) },
                )
            }
        }
    }
}

@Composable
private fun FloatingAssistantCard(
    enabled: Boolean,
    selectedTheme: FloatingTheme,
    allThemes: List<FloatingTheme>,
    onToggle: (Boolean) -> Unit,
    onSelectTheme: (FloatingTheme) -> Unit,
) {
    Column(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "悬浮助手",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Ink,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (enabled) {
                        "拖回${selectedTheme.copy.homeName}可让它回家休息"
                    } else {
                        selectedTheme.copy.idleHint
                    },
                    fontSize = 13.sp,
                    color = TextSecondary,
                )
            }
            Switch(
                checked = enabled,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(
                    checkedTrackColor = AppAccent,
                    checkedThumbColor = OnAccent,
                    uncheckedTrackColor = TrackGrey,
                    uncheckedThumbColor = Color.White,
                    uncheckedBorderColor = Hairline,
                ),
            )
        }
        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            allThemes.forEach { theme ->
                val isSelected = theme.id == selectedTheme.id
                Column(Modifier.width(66.dp).selectable(isSelected, role = Role.RadioButton) { onSelectTheme(theme) },
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(56.dp).border(1.5.dp, if (isSelected) AppAccent else Color.Transparent, CircleShape)
                        .padding(4.dp).background(if (isSelected) theme.palette.softBg else SurfaceMuted, CircleShape),
                        contentAlignment = Alignment.Center) { FloatingAvatar(theme, 36.dp) }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = theme.copy.displayName,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isSelected) AppAccent else TextSecondary,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingRow(icon: ImageVector, label: String, detail: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, Modifier.size(21.dp), tint = TextSecondary)
        Spacer(Modifier.width(14.dp))
        Text(label, Modifier.weight(1f), color = Ink, fontSize = 15.sp)
        Text(detail, fontSize = 13.sp, color = TextSecondary)
        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, Modifier.padding(start = 6.dp).size(18.dp), tint = Muted)
    }
    HorizontalDivider(Modifier.padding(start = 35.dp), color = Hairline)
}

@Composable
private fun FilterTabs(
    relationships: List<Relationship>,
    totalPeople: Int,
    relationshipCounts: Map<Long, Int>,
    selectedId: Long?,
    onSelect: (Long?) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        FilterTab(
            label = "全部",
            count = totalPeople,
            dotColor = null,
            selected = selectedId == null,
            onClick = { onSelect(null) },
        )
        relationships.forEach { relationship ->
            FilterTab(
                label = relationship.name,
                count = relationshipCounts[relationship.id] ?: 0,
                dotColor = relationshipTint(relationship).foreground,
                selected = selectedId == relationship.id,
                onClick = { onSelect(relationship.id) },
            )
        }
    }
}

@Composable
private fun FilterTab(
    label: String,
    count: Int,
    dotColor: Color?,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val accent = dotColor ?: AppAccent
    val textColor by animateColorAsState(
        targetValue = if (selected) accent else TextSecondary,
        animationSpec = tween(160),
        label = "filterTabTextColor",
    )
    val indicatorColor by animateColorAsState(
        targetValue = if (selected) accent else Color.Transparent,
        animationSpec = tween(180),
        label = "filterTabIndicatorColor",
    )
    Column(
        modifier = Modifier
            .width(IntrinsicSize.Max)
            .clickable(onClick = onClick)
            .padding(top = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (dotColor != null) {
                CategoryDot(
                    color = dotColor,
                    alpha = if (selected) 1f else 0.45f,
                )
                Spacer(Modifier.width(5.dp))
            }
            Text(
                text = if (count > 0) "$label $count" else label,
                fontSize = 14.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = textColor,
            )
        }
        Spacer(Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(indicatorColor),
        )
    }
}
