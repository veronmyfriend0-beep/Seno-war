package com.example.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.GppGood
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ControlHandedness
import com.example.data.GameSettings
import com.example.data.GraphicsQuality
import com.example.engine.SpriteAtlas
import com.example.i18n.AppLanguage
import com.example.i18n.SenoLocalizedStrings
import com.example.model.GameCatalog
import com.example.model.GameModeId
import com.example.ui.theme.ArmoredSurface
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CommandGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.ElevatedPanel
import com.example.ui.theme.FfGlassBorder
import com.example.ui.theme.FfGlassDark
import com.example.ui.theme.FfGlassDeep
import com.example.ui.theme.FfGoldPrimary
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.SquadEmerald
import com.example.ui.theme.TacticalSlate
import com.example.ui.theme.TextSecondary

enum class AuthModalType {
    CALLSIGN,
    MODE_MAP,
    SETTINGS,
    EVENTS,
    STORE,
    MISSIONS,
    RANK,
    DISPATCHES,
    SUPPORT,
    BRIEFING,
    TERMS,
    PRIVACY,
    STUDIO_CREDITS
}

@Composable
fun AuthActiveModal(
    modal: AuthModalType,
    atlas: SpriteAtlas,
    settings: GameSettings,
    strings: SenoLocalizedStrings,
    isNetworkConnected: Boolean,
    onDismiss: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSaveCallsign: (String) -> Unit,
    onSelectModeAndMap: (GameModeId, String) -> Unit,
    onSelectGraphics: (GraphicsQuality) -> Unit,
    onSelectHandedness: (ControlHandedness) -> Unit,
    onToggleSfx: (Boolean) -> Unit,
    onToggleMusic: (Boolean) -> Unit,
    onRefreshNetwork: () -> Unit,
    onTriggerGoogleSignIn: () -> Unit
) {
    val isAr = settings.language == AppLanguage.AR

    when (modal) {
        AuthModalType.CALLSIGN -> {
            var draft by remember(settings.pendingCallsign) { mutableStateOf(settings.pendingCallsign) }
            AlertDialog(
                onDismissRequest = onDismiss,
                containerColor = FfGlassDeep,
                shape = RoundedCornerShape(6.dp),
                title = {
                    Text(strings.editCallsignTitle, color = CommandGold, fontWeight = FontWeight.ExtraBold)
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            if (isAr) "اختر اسمك القتالي الذي سيظهر عند تسجيل الدخول."
                            else "Set your preferred tactical callsign before deploying.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        OutlinedTextField(
                            value = draft,
                            onValueChange = { if (it.length <= 20) draft = it },
                            singleLine = true,
                            placeholder = { Text(strings.callsignHint) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_callsign_input")
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            onSaveCallsign(draft.trim())
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = FfGoldPrimary, contentColor = ObsidianNight),
                        modifier = Modifier.height(48.dp).testTag("auth_callsign_save")
                    ) {
                        Text(strings.saveLabel, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) {
                        Text(strings.cancel, color = TextSecondary)
                    }
                }
            )
        }

        AuthModalType.MODE_MAP -> {
            var tempMode by remember(settings.preferredMode) {
                mutableStateOf(
                    enumValues<GameModeId>().firstOrNull { it.wireKey == settings.preferredMode }
                        ?: GameModeId.BATTLE_ROYALE
                )
            }
            var tempMapId by remember(settings.preferredMapId) {
                mutableStateOf(
                    GameCatalog.maps.firstOrNull { it.id == settings.preferredMapId }?.id
                        ?: GameCatalog.maps.first().id
                )
            }
            AlertDialog(
                onDismissRequest = onDismiss,
                containerColor = FfGlassDeep,
                shape = RoundedCornerShape(6.dp),
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Explore, contentDescription = null, tint = CommandGold)
                        Text(strings.selectModeAndMap, color = CommandGold, fontWeight = FontWeight.ExtraBold)
                    }
                },
                text = {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Text(strings.selectMode, style = MaterialTheme.typography.labelLarge, color = CyberCyan)
                        GameModeId.entries.forEach { mode ->
                            val selected = mode == tempMode
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) CommandGold.copy(alpha = 0.16f) else ArmoredSurface)
                                    .border(1.dp, if (selected) CommandGold else BorderSubtle, RoundedCornerShape(10.dp))
                                    .clickable { tempMode = mode }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        if (isAr) mode.ar else mode.en,
                                        color = if (selected) CommandGold else Color.White,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Text(
                                        if (isAr) mode.descAr else mode.descEn,
                                        color = TextSecondary,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                                Text(
                                    "${mode.defaultMaxPlayers}P",
                                    color = CyberCyan,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }

                        HorizontalDivider(color = BorderSubtle)
                        Text(strings.selectMap, style = MaterialTheme.typography.labelLarge, color = CyberCyan)
                        GameCatalog.maps.forEach { map ->
                            val selected = map.id == tempMapId
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) SquadEmerald.copy(alpha = 0.15f) else ArmoredSurface)
                                    .border(1.dp, if (selected) SquadEmerald else BorderSubtle, RoundedCornerShape(10.dp))
                                    .clickable { tempMapId = map.id }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    map.displayName(settings.language),
                                    color = if (selected) SquadEmerald else Color.White,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                if (selected) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = SquadEmerald, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            onSelectModeAndMap(tempMode, tempMapId)
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = FfGoldPrimary, contentColor = ObsidianNight),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text(strings.confirm, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) {
                        Text(strings.cancel, color = TextSecondary)
                    }
                }
            )
        }

        AuthModalType.SETTINGS -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                containerColor = FfGlassDeep,
                shape = RoundedCornerShape(6.dp),
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Settings, contentDescription = null, tint = CommandGold)
                        Text(strings.navSettings, color = CommandGold, fontWeight = FontWeight.ExtraBold)
                    }
                },
                text = {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Text(strings.settingsLanguage, style = MaterialTheme.typography.labelMedium, color = CyberCyan)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AppLanguage.entries.forEach { lang ->
                                FilterChip(
                                    selected = settings.language == lang,
                                    onClick = { onSelectLanguage(lang) },
                                    label = { Text(lang.label) }
                                )
                            }
                        }

                        Text(strings.settingsGraphics, style = MaterialTheme.typography.labelMedium, color = CyberCyan)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(
                                listOf(
                                    GraphicsQuality.LOW to strings.qualityLow,
                                    GraphicsQuality.MEDIUM to strings.qualityMedium,
                                    GraphicsQuality.HIGH to strings.qualityHigh,
                                    GraphicsQuality.ULTRA to strings.qualityUltra
                                )
                            ) { (q, lbl) ->
                                FilterChip(
                                    selected = settings.graphicsQuality == q,
                                    onClick = { onSelectGraphics(q) },
                                    label = { Text(lbl) }
                                )
                            }
                        }

                        Text(strings.settingsControls, style = MaterialTheme.typography.labelMedium, color = CyberCyan)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = settings.controlHandedness == ControlHandedness.RIGHT_HANDED,
                                onClick = { onSelectHandedness(ControlHandedness.RIGHT_HANDED) },
                                label = { Text(strings.rightHanded) }
                            )
                            FilterChip(
                                selected = settings.controlHandedness == ControlHandedness.LEFT_HANDED,
                                onClick = { onSelectHandedness(ControlHandedness.LEFT_HANDED) },
                                label = { Text(strings.leftHanded) }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(strings.settingsSfx, color = Color.White)
                            Switch(checked = settings.sfxEnabled, onCheckedChange = onToggleSfx)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(strings.settingsMusic, color = Color.White)
                            Switch(checked = settings.musicEnabled, onCheckedChange = onToggleMusic)
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = FfGoldPrimary, contentColor = ObsidianNight),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text(strings.confirm, fontWeight = FontWeight.Bold)
                    }
                }
            )
        }

        AuthModalType.EVENTS,
        AuthModalType.STORE,
        AuthModalType.MISSIONS,
        AuthModalType.RANK,
        AuthModalType.DISPATCHES -> {
            val (icon, title, bodyItems) = when (modal) {
                AuthModalType.EVENTS -> Triple(
                    Icons.Default.LocalOffer,
                    strings.eventsLabel,
                    GameCatalog.dailyRewards.map { reward ->
                        val label = if (isAr) reward.labelAr else reward.labelEn
                        "${strings.dayLabel} ${reward.day}: $label (+${reward.coins} ${strings.coinsLabel})"
                    }
                )
                AuthModalType.STORE -> Triple(
                    Icons.Default.ShoppingBag,
                    strings.storeLabel,
                    GameCatalog.weapons.take(6).map { w ->
                        "${w.displayName(settings.language)} — ${w.ammoType} (${w.priceCoins} ${strings.coinsLabel})"
                    }
                )
                AuthModalType.MISSIONS -> Triple(
                    Icons.Default.TrackChanges,
                    strings.missionsNavLabel,
                    if (isAr) listOf(
                        "• مهام يومية وأسبوعية لجمع العملات والخبرة",
                        "• مراحل الدنجن التعاونية (10 مراحل وزعماء)",
                        "• سجل إنجازات وإحصائيات قتال دقيقة"
                    ) else listOf(
                        "• Daily & Weekly tactical combat objectives",
                        "• 10 Co-op Dungeon stages with hidden rooms & bosses",
                        "• Live battle telemetry, accuracy & win-rate tracking"
                    )
                )
                AuthModalType.RANK -> Triple(
                    Icons.Default.EmojiEvents,
                    strings.rankLabel,
                    if (isAr) listOf(
                        "• رتب التصنيف: برونزي ← فضي ← ذهبي ← بلاتيني ← ماسي ← قائد",
                        "• لوحة متصدرين حية متزامنة عبر السحابة",
                        "• مباريات مصنّفة 1v1 و 2v2 و 4v4 وباتل رويال"
                    ) else listOf(
                        "• Competitive Tiers: Bronze → Silver → Gold → Platinum → Diamond → Commander",
                        "• Live cloud-synced Global Leaderboard",
                        "• Ranked 1v1, 2v2, 4v4, and Battle Royale ladders"
                    )
                )
                else -> Triple(
                    Icons.Default.GppGood,
                    if (isAr) "نشرات القيادة" else "Command Dispatches",
                    if (isAr) listOf(
                        "• تحديث الأسلحة الشامل: 19 سلاحاً مع صناديق ذخيرة مخصصة",
                        "• خوذات وحقائب وقنابل تكتيكية واستشفاء سريع",
                        "• ميزة الطيران بالنفاث و4 أنفاق سرية تحت الأرض"
                    ) else listOf(
                        "• Full Armory Overhaul: 19 weapons with dedicated caliber ammo boxes",
                        "• Tactical helmets, backpacks, grenades & boost healing",
                        "• Jetpack flight & 4 underground tactical tunnels"
                    )
                )
            }

            AlertDialog(
                onDismissRequest = onDismiss,
                containerColor = FfGlassDeep,
                shape = RoundedCornerShape(6.dp),
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(icon, contentDescription = null, tint = CommandGold)
                        Text(title, color = CommandGold, fontWeight = FontWeight.ExtraBold)
                    }
                },
                text = {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 240.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        bodyItems.forEach { line ->
                            Text(
                                line,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(ArmoredSurface, RoundedCornerShape(8.dp))
                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            onDismiss()
                            onTriggerGoogleSignIn()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = FfGoldPrimary, contentColor = ObsidianNight),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text(strings.signInToUnlock, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) {
                        Text(strings.cancel, color = TextSecondary)
                    }
                }
            )
        }

        AuthModalType.SUPPORT -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                containerColor = FfGlassDeep,
                shape = RoundedCornerShape(6.dp),
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.HelpOutline, contentDescription = null, tint = CyberCyan)
                        Text(strings.supportLabel, color = CommandGold, fontWeight = FontWeight.ExtraBold)
                    }
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(ArmoredSurface, RoundedCornerShape(10.dp))
                                .border(
                                    1.dp,
                                    if (isNetworkConnected) SquadEmerald else CrimsonAlert,
                                    RoundedCornerShape(10.dp)
                                )
                                .padding(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(
                                    if (isNetworkConnected) Icons.Default.Wifi else Icons.Default.WifiOff,
                                    contentDescription = null,
                                    tint = if (isNetworkConnected) SquadEmerald else CrimsonAlert
                                )
                                Text(
                                    if (isNetworkConnected) strings.onlineLabel else strings.offlineLabel,
                                    color = if (isNetworkConnected) SquadEmerald else CrimsonAlert,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            IconButton(onClick = onRefreshNetwork) {
                                Icon(Icons.Default.Refresh, contentDescription = strings.retryLabel, tint = CyberCyan)
                            }
                        }
                        Text(
                            if (isAr)
                                "لحل أي مشكلة في الدخول:\n1. تأكد من اتصالك بالإنترنت.\n2. تأكد من وجود حساب Google مفعّل على الهاتف.\n3. وافق على شروط الخدمة وسياسة الخصوصية أسفل زر الدخول."
                            else
                                "Sign-In Troubleshooting:\n1. Ensure Wi-Fi or mobile data is active.\n2. Confirm a Google account is signed into Android Settings.\n3. Check the Terms & Privacy consent box below the Sign-In button.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = FfGoldPrimary, contentColor = ObsidianNight),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text(strings.confirm, fontWeight = FontWeight.Bold)
                    }
                }
            )
        }

        AuthModalType.BRIEFING -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                containerColor = FfGlassDeep,
                shape = RoundedCornerShape(6.dp),
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.SportsEsports, contentDescription = null, tint = CommandGold)
                        Text(strings.briefingLabel, color = CommandGold, fontWeight = FontWeight.ExtraBold)
                    }
                },
                text = {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 240.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            listOf(
                                Triple(atlas.sedoBig.bitmap, strings.sedoName, strings.sedoRole),
                                Triple(atlas.mnoBig.bitmap, strings.mnoName, strings.mnoRole)
                            ).forEach { (bmp, name, role) ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .background(ArmoredSurface, RoundedCornerShape(10.dp))
                                        .padding(8.dp)
                                ) {
                                    Image(
                                        bitmap = bmp,
                                        contentDescription = name,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.size(44.dp)
                                    )
                                    Column {
                                        Text(name, color = CommandGold, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                                        Text(role, color = TextSecondary, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(ElevatedPanel, RoundedCornerShape(10.dp))
                                .padding(10.dp)
                        ) {
                            Icon(Icons.Default.FlightTakeoff, contentDescription = null, tint = CyberCyan)
                            Text(
                                if (isAr)
                                    "تحكم بعصا الجويستك كاملة الاتجاهات، حلّق بالنفاث الجوي، واستكشف 4 أنفاق سرية مع تبديل فوري بين الأسلحة بالضغط على خانة السلاح."
                                else
                                    "Full 360° dual-stick movement & aiming, Jetpack aerial boost, 4 underground tunnels, and instant tap-to-swap weapon slots with live ammo.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = FfGoldPrimary, contentColor = ObsidianNight),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text(strings.confirm, fontWeight = FontWeight.Bold)
                    }
                }
            )
        }

        AuthModalType.TERMS, AuthModalType.PRIVACY, AuthModalType.STUDIO_CREDITS -> {
            val (title, body) = when (modal) {
                AuthModalType.TERMS -> strings.termsOfService to if (isAr) {
                    "تُستخدم منصة SENO للعب الفردي والجماعي عبر الإنترنت بروح رياضية عادلة. جميع الأزياء والأسلحة التجميلية تحافظ على توازن اللعب التنافسي."
                } else {
                    "SENO provides competitive solo and multiplayer tactical combat. All cosmetic outfits and skins remain balanced for fair play. Respect teammates and opponents in rooms and global chat."
                }
                AuthModalType.PRIVACY -> strings.privacyPolicy to if (isAr) {
                    "تُستخدم مصادقة Google لحفظ ملفك القتالي، وإحصائيات المباريات، والمشتريات، وقائمة الأصدقاء بأمان عبر Firebase Auth وCloud Firestore دون مشاركة بياناتك مع أطراف خارجية."
                } else {
                    "Google Sign-In is used exclusively to authenticate your SENO operative profile and securely sync stats, inventory, and multiplayer rooms via Firebase Auth & Cloud Firestore."
                }
                else -> strings.studioLabel to if (isAr) {
                    "لعبة SENO Battle Royale — تصميم وتطوير: سيد جاد (SAYED GAD). جميع الأنظمة والأسلحة والخرائط مدمجة ومتزامنة بالكامل."
                } else {
                    "SENO Battle Royale — Designed by SAYED GAD. Built with Jetpack Compose, custom 2D tactical combat simulation, and real-time Firebase multiplayer."
                }
            }
            AlertDialog(
                onDismissRequest = onDismiss,
                containerColor = FfGlassDeep,
                shape = RoundedCornerShape(6.dp),
                title = { Text(title, color = CommandGold, fontWeight = FontWeight.ExtraBold) },
                text = { Text(body, style = MaterialTheme.typography.bodySmall, color = Color.White) },
                confirmButton = {
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = FfGoldPrimary, contentColor = ObsidianNight),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text(strings.confirm, fontWeight = FontWeight.Bold)
                    }
                }
            )
        }
    }
}
