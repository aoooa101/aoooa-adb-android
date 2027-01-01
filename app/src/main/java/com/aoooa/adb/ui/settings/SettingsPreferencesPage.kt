package com.aoooa.adb.ui.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.aoooa.adb.Prefs
import com.aoooa.adb.ui.SettingsSubPage
import com.aoooa.adb.ui.i18n.Strings
import com.aoooa.adb.ui.i18n.localized
import com.aoooa.adb.ui.theme.ThemeMode

/**
 * 偏好设置二级视图：外观、主题强调色、语言及局域网扫描偏好
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SettingsPreferencesPage(
    s: Strings,
    lang: String,
    themeMode: ThemeMode,
    primaryColorLong: Long,
    onThemeChange: (ThemeMode) -> Unit,
    onPrimaryColorChange: (Long) -> Unit,
    onLangChange: (String) -> Unit,
    onNavigate: (SettingsSubPage) -> Unit,
    onShowCustomColor: (Boolean) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { onNavigate(SettingsSubPage.ROOT) }) {
                Icon(Icons.Filled.ArrowBack, contentDescription = s.back)
            }
            Text(
                text = s.settingsPrefTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 主题模式
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text(s.themeLabel, style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(8.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ThemeMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = themeMode == mode,
                                    onClick = { onThemeChange(mode) },
                                    label = { Text(s.localized(mode.labelZh, mode.labelEn, mode.labelRu)) },
                                )
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        Text(s.themeColorLabel, style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(8.dp))

                        val presetColors = listOf(
                            0xFF2563EBL to s.colorDefaultBlue,
                            0xFF8B5CF6L to s.colorPurple,
                            0xFF10B981L to s.colorGreen,
                            0xFFF97316L to s.colorOrange,
                            0xFFEC4899L to s.colorPink,
                            0xFFEF4444L to s.colorRed,
                            0xFF06B6D4L to s.colorCyan
                        )

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            presetColors.forEach { (colorVal, colorName) ->
                                FilterChip(
                                    selected = primaryColorLong == colorVal,
                                    onClick = { onPrimaryColorChange(colorVal) },
                                    label = { Text(colorName) }
                                )
                            }
                            val isCustom = presetColors.none { it.first == primaryColorLong }
                            FilterChip(
                                selected = isCustom,
                                onClick = { onShowCustomColor(true) },
                                label = { Text(s.colorCustom) }
                            )
                        }
                    }
                }
            }

            // 语言设置
            item {
                var langMenuExpanded by remember { mutableStateOf(false) }
                var followSystem by remember { mutableStateOf(Prefs.isLanguageFollowSystem) }
                val currentLabel = when {
                    followSystem -> s.langSystem
                    lang == "zh" -> s.langZh
                    lang == "en" -> s.langEn
                    else -> s.langRu
                }
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text(s.langLabel, style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(8.dp))
                        Box(Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { langMenuExpanded = true },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = currentLabel,
                                    modifier = Modifier.weight(1f),
                                    textAlign = TextAlign.Start
                                )
                                Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
                            }
                            DropdownMenu(
                                expanded = langMenuExpanded,
                                onDismissRequest = { langMenuExpanded = false }
                            ) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            s.langSystem,
                                            fontWeight = if (followSystem) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    trailingIcon = { if (followSystem) Icon(Icons.Filled.Check, contentDescription = null) },
                                    onClick = {
                                        followSystem = true
                                        langMenuExpanded = false
                                        onLangChange("system")
                                    }
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            s.langZh,
                                            fontWeight = if (!followSystem && lang == "zh") FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    trailingIcon = { if (!followSystem && lang == "zh") Icon(Icons.Filled.Check, contentDescription = null) },
                                    onClick = {
                                        followSystem = false
                                        langMenuExpanded = false
                                        onLangChange("zh")
                                    }
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            s.langEn,
                                            fontWeight = if (!followSystem && lang == "en") FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    trailingIcon = { if (!followSystem && lang == "en") Icon(Icons.Filled.Check, contentDescription = null) },
                                    onClick = {
                                        followSystem = false
                                        langMenuExpanded = false
                                        onLangChange("en")
                                    }
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            s.langRu,
                                            fontWeight = if (!followSystem && lang == "ru") FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    trailingIcon = { if (!followSystem && lang == "ru") Icon(Icons.Filled.Check, contentDescription = null) },
                                    onClick = {
                                        followSystem = false
                                        langMenuExpanded = false
                                        onLangChange("ru")
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // 局域网 ADB 扫描设备点击行为
            item {
                var scanAction by remember { mutableIntStateOf(Prefs.lanScanAction) }
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text(s.lanScanActionPrefTitle, style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(8.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = scanAction == 0,
                                onClick = {
                                    scanAction = 0
                                    Prefs.lanScanAction = 0
                                },
                                label = { Text(s.lanScanActionFill) }
                            )
                            FilterChip(
                                selected = scanAction == 1,
                                onClick = {
                                    scanAction = 1
                                    Prefs.lanScanAction = 1
                                },
                                label = { Text(s.lanScanActionConnect) }
                            )
                        }
                    }
                }
            }
        }
    }
}
