package com.nova.audio.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nova.audio.data.NovaTabKeys
import com.nova.audio.data.NovaUiPreferences
import com.nova.audio.ui.library.LibraryThemePreview
import com.nova.audio.ui.player.SleepTimerOptions
import com.nova.audio.ui.player.formatPlaybackTime
import com.nova.audio.ui.theme.LocalNovaTheme
import com.nova.audio.ui.theme.NovaBasicThemes
import com.nova.audio.ui.theme.NovaFeaturedThemes
import com.nova.audio.ui.theme.NovaPillSelected
import com.nova.audio.ui.theme.NovaPillText
import com.nova.audio.ui.theme.NovaPlayerChrome
import com.nova.audio.ui.theme.NovaTextPrimary
import com.nova.audio.ui.theme.NovaTextSecondary
import com.nova.audio.ui.theme.NovaTheme
import com.nova.audio.ui.theme.novaTheme
import com.nova.audio.ui.theme.novaThemeBrush
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay

private const val LONG_PRESS_PREVIEW_MS = 220L

private fun tabLabel(key: String): String = when (key) {
    NovaTabKeys.ALL -> "الكل"
    NovaTabKeys.FAVORITES -> "المفضلة"
    NovaTabKeys.PLAYLISTS -> "قوائم التشغيل"
    NovaTabKeys.COLLECTIONS -> "المجموعات"
    NovaTabKeys.FOLDERS -> "المجلدات"
    else -> key
}

/**
 * Dedicated full-screen settings surface: theme picker (basic + featured gradient rows with
 * long-press live preview), library tab customization and playback defaults.
 */
@Composable
fun SettingsScreen(
    preferences: NovaUiPreferences,
    onBack: () -> Unit,
    onSelectTheme: (Int) -> Unit,
    onToggleTab: (String) -> Unit,
    onMoveTab: (String, Int) -> Unit,
    onAutoPlayNextChange: (Boolean) -> Unit,
    onIgnoreShortAudioChange: (Boolean) -> Unit,
    onDefaultSleepTimerChange: (Long) -> Unit,
    onRescan: () -> Unit,
) {
    val theme = LocalNovaTheme.current
    var previewThemeId by remember { mutableStateOf<Int?>(null) }
    var showSleepDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(novaThemeBrush(theme)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            SettingsTopBar(onBack = onBack)

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 36.dp),
            ) {
                item {
                    SectionHeader(title = "المظهر والثيمات", subtitle = "اختر تدرجًا كامل الشاشة")
                }
                item {
                    ThemeRow(
                        title = "الأساسية",
                        themes = NovaBasicThemes,
                        selectedThemeId = preferences.themeId,
                        onSelect = onSelectTheme,
                        onPreviewStart = { previewThemeId = it },
                        onPreviewEnd = { previewThemeId = null },
                    )
                }
                item {
                    ThemeRow(
                        title = "مميز",
                        themes = NovaFeaturedThemes,
                        selectedThemeId = preferences.themeId,
                        onSelect = onSelectTheme,
                        onPreviewStart = { previewThemeId = it },
                        onPreviewEnd = { previewThemeId = null },
                    )
                }
                item {
                    Spacer(Modifier.height(6.dp))
                    SectionHeader(
                        title = "أقسام المكتبة",
                        subtitle = "أظهر أو أخفِ الأقسام وتحكم في ترتيبها",
                    )
                }
                items(items = preferences.tabOrder, key = { it }) { key ->
                    val index = preferences.tabOrder.indexOf(key)
                    TabOrderRow(
                        key = key,
                        hidden = key in preferences.hiddenTabs,
                        canMoveUp = index > 0,
                        canMoveDown = index >= 0 && index < preferences.tabOrder.lastIndex,
                        onToggle = { onToggleTab(key) },
                        onMoveUp = { onMoveTab(key, -1) },
                        onMoveDown = { onMoveTab(key, 1) },
                    )
                }
                item {
                    Spacer(Modifier.height(6.dp))
                    SectionHeader(title = "إعدادات التشغيل", subtitle = "افتراضيات المشغل")
                }
                item {
                    SleepTimerRow(
                        currentMs = preferences.defaultSleepTimerMs,
                        onClick = { showSleepDialog = true },
                    )
                }
                item {
                    SwitchRow(
                        title = "التشغيل التلقائي للملف التالي",
                        subtitle = "انتقل تلقائيًا إلى الملف التالي بعد الانتهاء",
                        checked = preferences.autoPlayNext,
                        onCheckedChange = onAutoPlayNextChange,
                    )
                }
                item {
                    SwitchRow(
                        title = "تجاهل الملفات الصوتية القصيرة",
                        subtitle = "أخفِ الملفات الأقصر من ٣٠ ثانية",
                        checked = preferences.ignoreShortAudio,
                        onCheckedChange = onIgnoreShortAudioChange,
                    )
                }
                item {
                    ActionRow(
                        title = "إعادة فحص مكتبة الصوت",
                        subtitle = "ابحث عن الملفات الجديدة على هذا الجهاز",
                        onClick = onRescan,
                    )
                }
            }
        }

        val preview = previewThemeId
        if (preview != null) {
            LibraryThemePreview(theme = novaTheme(preview))
        }
    }

    if (showSleepDialog) {
        AlertDialog(
            onDismissRequest = { showSleepDialog = false },
            containerColor = NovaPlayerChrome,
            title = { Text(text = "مؤقت النوم الافتراضي") },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    SleepTimerOptions.forEach { duration ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onDefaultSleepTimerChange(duration)
                                    showSleepDialog = false
                                }
                                .padding(horizontal = 4.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (duration == 0L) {
                                    "معطّل"
                                } else {
                                    "${duration / 60_000L} دقيقة"
                                },
                                style = MaterialTheme.typography.bodyLarge,
                                color = Color.White.copy(alpha = 0.9f),
                                modifier = Modifier.weight(1f),
                            )
                            if (duration == preferences.defaultSleepTimerMs) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSleepDialog = false }) {
                    Text(text = "إغلاق")
                }
            },
        )
    }
}

@Composable
private fun SettingsTopBar(onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 8.dp, end = 20.dp, top = 10.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(
                imageVector = Icons.Default.ArrowBack,
                contentDescription = "رجوع",
                tint = Color.White,
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "الإعدادات",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = NovaTextPrimary,
            )
            Text(
                text = "المظهر والثيمات، أقسام المكتبة، وإعدادات التشغيل",
                fontSize = 12.sp,
                color = NovaTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SectionHeader(title: String, subtitle: String? = null) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 8.dp),
    ) {
        Text(
            text = title,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = NovaTextPrimary,
        )
        if (subtitle != null) {
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = NovaTextSecondary,
            )
        }
    }
}

@Composable
private fun ThemeRow(
    title: String,
    themes: List<NovaTheme>,
    selectedThemeId: Int,
    onSelect: (Int) -> Unit,
    onPreviewStart: (Int) -> Unit,
    onPreviewEnd: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = NovaTextSecondary,
            modifier = Modifier.padding(start = 20.dp, bottom = 6.dp),
        )
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(items = themes, key = { it.id }) { theme ->
                ThemeCard(
                    theme = theme,
                    selected = theme.id == selectedThemeId,
                    onSelect = { onSelect(theme.id) },
                    onPreviewStart = { onPreviewStart(theme.id) },
                    onPreviewEnd = onPreviewEnd,
                )
            }
        }
    }
}

@Composable
private fun ThemeCard(
    theme: NovaTheme,
    selected: Boolean,
    onSelect: () -> Unit,
    onPreviewStart: () -> Unit,
    onPreviewEnd: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    var pressing by remember { mutableStateOf(false) }

    LaunchedEffect(pressing) {
        if (!pressing) return@LaunchedEffect
        delay(LONG_PRESS_PREVIEW_MS)
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        onPreviewStart()
        try {
            awaitCancellation()
        } finally {
            onPreviewEnd()
        }
    }

    Box(
        modifier = Modifier
            .width(84.dp)
            .height(110.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.verticalGradient(theme.gradient))
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) Color.White else Color.White.copy(alpha = 0.22f),
                shape = RoundedCornerShape(20.dp),
            )
            .pointerInput(theme.id) {
                detectTapGestures(
                    onPress = {
                        pressing = true
                        try {
                            tryAwaitRelease()
                        } finally {
                            pressing = false
                        }
                    },
                    onLongPress = { },
                    onTap = { onSelect() },
                )
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            verticalArrangement = Arrangement.Bottom,
        ) {
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(Color.White),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = Color(0xFF181A1F),
                        modifier = Modifier.size(13.dp),
                    )
                }
                Spacer(Modifier.height(6.dp))
            }
            Text(
                text = theme.name,
                fontSize = 11.sp,
                lineHeight = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun TabOrderRow(
    key: String,
    hidden: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onToggle: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = tabLabel(key),
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = NovaTextPrimary,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onMoveUp, enabled = canMoveUp) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowUp,
                    contentDescription = "أعلى",
                    tint = Color.White.copy(alpha = if (canMoveUp) 1f else 0.3f),
                )
            }
            IconButton(onClick = onMoveDown, enabled = canMoveDown) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = "أسفل",
                    tint = Color.White.copy(alpha = if (canMoveDown) 1f else 0.3f),
                )
            }
            Switch(
                checked = !hidden,
                onCheckedChange = { onToggle() },
                colors = NovaSwitchColors(),
            )
        }
        HorizontalDivider(
            thickness = 0.7.dp,
            color = Color.White.copy(alpha = 0.12f),
            modifier = Modifier.padding(start = 20.dp, end = 20.dp),
        )
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = NovaTextPrimary,
                )
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = NovaTextSecondary,
                )
            }
            Spacer(Modifier.width(12.dp))
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = NovaSwitchColors(),
            )
        }
        HorizontalDivider(
            thickness = 0.7.dp,
            color = Color.White.copy(alpha = 0.12f),
            modifier = Modifier.padding(start = 20.dp, end = 20.dp),
        )
    }
}

@Composable
private fun NovaSwitchColors() = SwitchDefaults.colors(
    checkedThumbColor = Color(0xFF181A1F),
    checkedTrackColor = NovaPillSelected,
    uncheckedThumbColor = Color.White,
    uncheckedTrackColor = Color.White.copy(alpha = 0.25f),
)

@Composable
private fun SleepTimerRow(currentMs: Long, onClick: () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "مؤقت النوم الافتراضي",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = NovaTextPrimary,
                )
                Text(
                    text = "يبدأ تلقائيًا مع كل تشغيل جديد",
                    fontSize = 12.sp,
                    color = NovaTextSecondary,
                )
            }
            Text(
                text = if (currentMs <= 0L) "معطّل" else formatPlaybackTime(currentMs),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = NovaPillText,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(NovaPillSelected)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
        HorizontalDivider(
            thickness = 0.7.dp,
            color = Color.White.copy(alpha = 0.12f),
            modifier = Modifier.padding(start = 20.dp, end = 20.dp),
        )
    }
}

@Composable
private fun ActionRow(title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = NovaTextPrimary,
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = NovaTextSecondary,
            )
        }
        Icon(
            imageVector = Icons.Default.Refresh,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(20.dp),
        )
    }
}
