package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.DisplaySettings
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ControlHandedness
import com.example.data.GameSettings
import com.example.data.GraphicsQuality
import com.example.data.HudLayoutPreset
import com.example.i18n.AppLanguage
import com.example.i18n.SenoLocalizedStrings
import com.example.model.UserProfile
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.FfGlassBorder
import com.example.ui.theme.FfGlassDark
import com.example.ui.theme.FfGlassDeep
import com.example.ui.theme.FfGoldBright
import com.example.ui.theme.FfGoldPrimary
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.SquadEmerald
import com.example.ui.theme.TextSecondary

/**
 * Free Fire Styled 5-Category Settings Screen:
 * - Left vertical dark-glass sidebar with solid amber-gold active highlight
 * - Right translucent glass panel with real Graphics, Controls, Sensitivity + Aim Assist,
 *   Audio + Voice Volume, Language, Network Status & Account Controls + Gold Apply button
 */
@Composable
fun SettingsTab(
    profile: UserProfile,
    settings: GameSettings,
    isNetworkConnected: Boolean,
    strings: SenoLocalizedStrings,
    onLanguage: (AppLanguage) -> Unit,
    onQuality: (GraphicsQuality) -> Unit,
    onHandedness: (ControlHandedness) -> Unit,
    onSensitivity: (Float) -> Unit,
    onControlOpacity: (Float) -> Unit,
    onControlScale: (Float) -> Unit = {},
    onControlLayoutPreset: (HudLayoutPreset) -> Unit = {},
    onSfx: (Boolean) -> Unit,
    onMusic: (Boolean) -> Unit,
    onBloodVfx: (Float) -> Unit,
    onVoiceVolume: (Float) -> Unit,
    onAimAssist: (Boolean) -> Unit,
    onCameraSmoothing: (Float) -> Unit,
    onSignOut: () -> Unit,
    onApplyNotify: () -> Unit = {},
    onOpenHudCustomizer: () -> Unit = {}
) {
    var activeCat by remember { mutableIntStateOf(0) } // 0=Graphics, 1=Controls, 2=Sensitivity, 3=Audio, 4=Language & Account

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. LEFT VERTICAL CATEGORY SIDEBAR
        Column(
            modifier = Modifier
                .width(150.dp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(4.dp))
                .background(FfGlassDeep)
                .border(0.8.dp, FfGlassBorder, RoundedCornerShape(4.dp))
                .padding(6.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val cats = listOf(
                Triple(0, strings.settingsGraphics, Icons.Default.DisplaySettings),
                Triple(1, strings.settingsControls, Icons.Default.Gamepad),
                Triple(2, strings.settingsSensitivity, Icons.Default.Tune),
                Triple(3, strings.audioTab, Icons.Default.VolumeUp),
                Triple(4, strings.languageShortLabel, Icons.Default.Language)
            )
            cats.forEach { (idx, label, icon) ->
                val active = activeCat == idx
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(if (active) FfGoldPrimary else Color(0x99121622))
                        .border(
                            width = if (active) 1.dp else 0.6.dp,
                            color = if (active) FfGoldBright else FfGlassBorder,
                            shape = RoundedCornerShape(3.dp)
                        )
                        .clickable { activeCat = idx }
                        .padding(horizontal = 8.dp)
                        .testTag("settings_cat_$idx")
                ) {
                    Icon(
                        icon,
                        contentDescription = null,
                        tint = if (active) ObsidianNight else FfGoldBright,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (active) ObsidianNight else Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // 2. RIGHT TRANSLUCENT SETTINGS PANEL
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(4.dp))
                .background(
                    Brush.verticalGradient(listOf(FfGlassDark, FfGlassDeep))
                )
                .border(0.8.dp, FfGlassBorder, RoundedCornerShape(4.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (activeCat) {
                    0 -> {
                        FfSettingsSectionHeader(strings.settingsGraphics)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(GraphicsQuality.entries) { q ->
                                val label = when (q) {
                                    GraphicsQuality.LOW -> strings.qualityLow
                                    GraphicsQuality.MEDIUM -> strings.qualityMedium
                                    GraphicsQuality.HIGH -> strings.qualityHigh
                                    GraphicsQuality.ULTRA -> strings.qualityUltra
                                }
                                FfOptionPill(
                                    label = label,
                                    selected = settings.graphicsQuality == q,
                                    tag = "settings_quality_${q.name}",
                                    onClick = { onQuality(q) }
                                )
                            }
                        }

                        FfSettingsRowBox {
                            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(strings.settingsBloodVfx, style = MaterialTheme.typography.titleSmall, color = Color.White, fontWeight = FontWeight.Bold)
                                    Text("${(settings.bloodVfxIntensity * 100).toInt()}%", style = MaterialTheme.typography.labelLarge, color = FfGoldBright, fontWeight = FontWeight.ExtraBold)
                                }
                                Slider(
                                    value = settings.bloodVfxIntensity,
                                    onValueChange = onBloodVfx,
                                    valueRange = 0f..1f,
                                    colors = ffSliderColors(),
                                    modifier = Modifier.testTag("settings_blood_slider")
                                )
                            }
                        }
                    }

                    1 -> {
                        FfSettingsSectionHeader(strings.settingsControls)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ControlHandedness.entries.forEach { h ->
                                FfOptionPill(
                                    label = if (h == ControlHandedness.RIGHT_HANDED) strings.rightHanded else strings.leftHanded,
                                    selected = settings.controlHandedness == h,
                                    tag = "settings_hand_${h.name}",
                                    onClick = { onHandedness(h) }
                                )
                            }
                        }

                        FfSettingsRowBox {
                            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(strings.hudLayoutLabel, style = MaterialTheme.typography.titleSmall, color = Color.White, fontWeight = FontWeight.Bold)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(HudLayoutPreset.entries) { preset ->
                                        val label = when (preset) {
                                            HudLayoutPreset.DEFAULT -> strings.layoutDefault
                                            HudLayoutPreset.CLAW -> strings.layoutClaw
                                            HudLayoutPreset.COMPACT -> strings.layoutCompact
                                        }
                                        FfOptionPill(
                                            label = label,
                                            selected = settings.controlLayoutPreset == preset,
                                            tag = "settings_hud_layout_${preset.name}",
                                            onClick = { onControlLayoutPreset(preset) }
                                        )
                                    }
                                }
                            }
                        }

                        FfSettingsRowBox {
                            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(strings.hudScaleLabel, style = MaterialTheme.typography.titleSmall, color = Color.White, fontWeight = FontWeight.Bold)
                                    Text("${(settings.controlScale * 100).toInt()}%", style = MaterialTheme.typography.labelLarge, color = FfGoldBright, fontWeight = FontWeight.ExtraBold)
                                }
                                Slider(
                                    value = settings.controlScale,
                                    onValueChange = onControlScale,
                                    valueRange = 0.75f..1.35f,
                                    colors = ffSliderColors(),
                                    modifier = Modifier.testTag("settings_hud_scale_slider")
                                )
                            }
                        }

                        FfSettingsRowBox {
                            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(strings.settingsControlOpacity, style = MaterialTheme.typography.titleSmall, color = Color.White, fontWeight = FontWeight.Bold)
                                    Text("${(settings.controlOpacity * 100).toInt()}%", style = MaterialTheme.typography.labelLarge, color = FfGoldBright, fontWeight = FontWeight.ExtraBold)
                                }
                                Slider(
                                    value = settings.controlOpacity,
                                    onValueChange = onControlOpacity,
                                    valueRange = 0.35f..1f,
                                    colors = ffSliderColors(),
                                    modifier = Modifier.testTag("settings_opacity_slider")
                                )
                            }
                        }

                        FfSettingsRowBox {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(strings.customizeHudBtn, style = MaterialTheme.typography.titleSmall, color = FfGoldBright, fontWeight = FontWeight.ExtraBold)
                                    Text(strings.dragHintLabel, fontSize = 11.sp, color = TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                                FfGoldActionButton(
                                    text = strings.hudTestModeLabel,
                                    height = 48.dp,
                                    onClick = onOpenHudCustomizer,
                                    modifier = Modifier.testTag("settings_customize_hud_btn")
                                )
                            }
                        }
                    }

                    2 -> {
                        FfSettingsSectionHeader(strings.settingsSensitivity)
                        FfSettingsRowBox {
                            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(strings.settingsSensitivity, style = MaterialTheme.typography.titleSmall, color = Color.White, fontWeight = FontWeight.Bold)
                                    Text("${"%.2f".format(settings.joystickSensitivity)}x", style = MaterialTheme.typography.labelLarge, color = FfGoldBright, fontWeight = FontWeight.ExtraBold)
                                }
                                Slider(
                                    value = settings.joystickSensitivity,
                                    onValueChange = onSensitivity,
                                    valueRange = 0.6f..1.8f,
                                    colors = ffSliderColors(),
                                    modifier = Modifier.testTag("settings_sensitivity_slider")
                                )
                            }
                        }

                        FfSettingsRowBox {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(strings.aimAssistLabel, style = MaterialTheme.typography.titleSmall, color = Color.White, fontWeight = FontWeight.Bold)
                                Switch(
                                    checked = settings.aimAssist,
                                    onCheckedChange = onAimAssist,
                                    colors = ffSwitchColors(),
                                    modifier = Modifier.testTag("settings_aim_assist_switch")
                                )
                            }
                        }

                        FfSettingsRowBox {
                            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(strings.cameraSmoothingLabel, style = MaterialTheme.typography.titleSmall, color = Color.White, fontWeight = FontWeight.Bold)
                                    Text("${(settings.cameraSmoothing * 100).toInt()}%", style = MaterialTheme.typography.labelLarge, color = FfGoldBright, fontWeight = FontWeight.ExtraBold)
                                }
                                Slider(
                                    value = settings.cameraSmoothing,
                                    onValueChange = onCameraSmoothing,
                                    valueRange = 0.08f..0.45f,
                                    colors = ffSliderColors(),
                                    modifier = Modifier.testTag("settings_camera_smoothing_slider")
                                )
                            }
                        }
                    }

                    3 -> {
                        FfSettingsSectionHeader(strings.audioTab)
                        FfSettingsRowBox {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(strings.settingsSfx, style = MaterialTheme.typography.titleSmall, color = Color.White, fontWeight = FontWeight.Bold)
                                Switch(
                                    checked = settings.sfxEnabled,
                                    onCheckedChange = onSfx,
                                    colors = ffSwitchColors(),
                                    modifier = Modifier.testTag("settings_sfx_switch")
                                )
                            }
                        }
                        FfSettingsRowBox {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(strings.settingsMusic, style = MaterialTheme.typography.titleSmall, color = Color.White, fontWeight = FontWeight.Bold)
                                Switch(
                                    checked = settings.musicEnabled,
                                    onCheckedChange = onMusic,
                                    colors = ffSwitchColors(),
                                    modifier = Modifier.testTag("settings_music_switch")
                                )
                            }
                        }
                        FfSettingsRowBox {
                            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(strings.voiceVolumeLabel, style = MaterialTheme.typography.titleSmall, color = Color.White, fontWeight = FontWeight.Bold)
                                    Text("${(settings.voiceVolume * 100).toInt()}%", style = MaterialTheme.typography.labelLarge, color = FfGoldBright, fontWeight = FontWeight.ExtraBold)
                                }
                                Slider(
                                    value = settings.voiceVolume,
                                    onValueChange = onVoiceVolume,
                                    valueRange = 0f..1f,
                                    colors = ffSliderColors(),
                                    modifier = Modifier.testTag("settings_voice_volume_slider")
                                )
                            }
                        }
                    }

                    else -> {
                        FfSettingsSectionHeader(strings.settingsLanguage)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AppLanguage.entries.forEach { lang ->
                                FfOptionPill(
                                    label = lang.label,
                                    selected = settings.language == lang,
                                    tag = "settings_lang_${lang.code}",
                                    onClick = { onLanguage(lang) }
                                )
                            }
                        }

                        FfSettingsRowBox {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(
                                        if (isNetworkConnected) Icons.Default.Wifi else Icons.Default.WifiOff,
                                        contentDescription = null,
                                        tint = if (isNetworkConnected) SquadEmerald else CrimsonAlert
                                    )
                                    Column {
                                        Text(strings.networkPingLabel, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                        Text(
                                            if (isNetworkConnected) strings.connectedStatusLabel else strings.disconnectedStatusLabel,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (isNetworkConnected) SquadEmerald else CrimsonAlert,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Default.AccountCircle, contentDescription = null, tint = FfGoldBright)
                                    Column {
                                        Text(strings.accountLabel, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                        Text(profile.callsign, style = MaterialTheme.typography.titleSmall, color = Color.White, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(strings.designedBy, style = MaterialTheme.typography.labelMedium, color = FfGoldBright, fontWeight = FontWeight.Bold)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(CrimsonAlert.copy(alpha = 0.16f))
                                    .border(1.dp, CrimsonAlert.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
                                    .clickable(onClick = onSignOut)
                                    .padding(horizontal = 14.dp)
                                    .testTag("settings_sign_out_btn")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = CrimsonAlert, modifier = Modifier.size(16.dp))
                                Text(strings.signOut, color = CrimsonAlert, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.End
            ) {
                FfGoldActionButton(
                    text = strings.applyLabel,
                    height = 46.dp,
                    onClick = onApplyNotify,
                    modifier = Modifier.widthIn(min = 154.dp).testTag("settings_apply_btn")
                )
            }
        }
    }
}

@Composable
private fun FfSettingsSectionHeader(title: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = FfGoldBright,
            fontWeight = FontWeight.ExtraBold
        )
        Box(
            modifier = Modifier
                .width(44.dp)
                .height(2.5.dp)
                .background(FfGoldPrimary)
        )
    }
}

@Composable
private fun FfSettingsRowBox(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0x9E101522))
            .border(0.8.dp, FfGlassBorder, RoundedCornerShape(4.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        content()
    }
}

@Composable
private fun FfOptionPill(
    label: String,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .height(44.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(if (selected) FfGoldPrimary else Color(0x99121622))
            .border(
                width = if (selected) 1.2.dp else 0.8.dp,
                color = if (selected) FfGoldBright else FfGlassBorder,
                shape = RoundedCornerShape(4.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp)
            .testTag(tag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) ObsidianNight else Color.White,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1
        )
    }
}

@Composable
private fun ffSliderColors() = SliderDefaults.colors(
    thumbColor = FfGoldBright,
    activeTrackColor = FfGoldPrimary,
    inactiveTrackColor = Color.White.copy(alpha = 0.16f)
)

@Composable
private fun ffSwitchColors() = SwitchDefaults.colors(
    checkedThumbColor = ObsidianNight,
    checkedTrackColor = FfGoldPrimary,
    uncheckedThumbColor = Color.White,
    uncheckedTrackColor = Color(0xFF232B3D)
)
