package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.ControlHandedness
import com.example.data.GameSettings
import com.example.data.GraphicsQuality
import com.example.data.NetworkPresenceMonitor
import com.example.data.attemptAutoSignIn
import com.example.data.onGoogleSignInClicked
import com.example.engine.SpriteAtlas
import com.example.i18n.AppLanguage
import com.example.i18n.SenoStrings
import com.example.model.GameCatalog
import com.example.model.GameModeId
import com.example.ui.theme.CommandGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.SquadEmerald
import com.example.ui.theme.TacticalSlate
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarmAmber
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun AuthScreen(
    atlas: SpriteAtlas,
    settings: GameSettings,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSaveCallsign: (String) -> Unit,
    onSelectModeAndMap: (GameModeId, String) -> Unit,
    onSetAcceptedTerms: (Boolean) -> Unit,
    onSelectGraphics: (GraphicsQuality) -> Unit,
    onSelectHandedness: (ControlHandedness) -> Unit,
    onToggleSfx: (Boolean) -> Unit,
    onToggleMusic: (Boolean) -> Unit,
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = SenoStrings.forLang(settings.language)
    val isArabic = settings.language == AppLanguage.AR

    val credentialManager = remember(context) { CredentialManager.create(context) }
    val networkMonitor = remember(context) { NetworkPresenceMonitor(context) }
    DisposableEffect(networkMonitor) {
        onDispose { networkMonitor.release() }
    }
    val isNetworkConnected by networkMonitor.isNetworkConnected.collectAsStateWithLifecycle()

    var isSigningIn by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }
    var highlightTermsError by remember { mutableStateOf(false) }
    var showLanguageMenu by remember { mutableStateOf(false) }
    var showFooterLanguageMenu by remember { mutableStateOf(false) }
    var activeModal by remember { mutableStateOf<AuthModalType?>(null) }
    var entered by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        entered = true
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {},
            scope = scope
        )
    }

    val startGoogleSignIn = {
        authError = null
        highlightTermsError = false
        val onlineNow = networkMonitor.refreshNow()
        when {
            !settings.acceptedTerms -> {
                highlightTermsError = true
                authError = strings.termsRequiredError
            }
            !onlineNow -> {
                authError = strings.offlineAuthError
            }
            !isSigningIn -> {
                isSigningIn = true
                onGoogleSignInClicked(
                    context = context,
                    credentialManager = credentialManager,
                    onAuthSuccess = {
                        isSigningIn = false
                        onAuthSuccess()
                    },
                    onAuthError = { msg ->
                        isSigningIn = false
                        authError = msg
                    },
                    scope = scope,
                    onAuthCancelled = {
                        isSigningIn = false
                    },
                    isArabic = isArabic
                )
            }
        }
    }

    val selectedMode = remember(settings.preferredMode) {
        enumValues<GameModeId>().firstOrNull { it.wireKey == settings.preferredMode }
            ?: GameModeId.BATTLE_ROYALE
    }
    val selectedMap = remember(settings.preferredMapId) {
        GameCatalog.maps.firstOrNull { it.id == settings.preferredMapId }
            ?: GameCatalog.maps.first()
    }
    val mapThumb = remember(selectedMap.id, atlas) {
        when (selectedMap.id) {
            "desert_battlefield" -> atlas.m0.bitmap
            "abandoned_base", "industrial_city" -> atlas.m1.bitmap
            else -> atlas.m2.bitmap
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "login_ambient")
    val particlePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart),
        label = "ember_drift"
    )
    val sheenOffset by infiniteTransition.animateFloat(
        initialValue = -0.3f,
        targetValue = 1.3f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart),
        label = "gold_sheen"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF060910))
    ) {
        // Adaptive Hero Artwork Layer (never chops SEDO's cap, logo crown, or MNO on ultra-wide screens)
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val aspect = if (maxHeight > 0.dp) maxWidth.value / maxHeight.value else 1.77f
            // Soft ambient fill behind side wings for >16:9 screens
            Image(
                painter = painterResource(id = R.drawable.bg_login_hero),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(0.32f)
            )
            Image(
                painter = painterResource(id = R.drawable.bg_login_hero),
                contentDescription = strings.appTitle,
                contentScale = if (aspect >= 1.77f) ContentScale.FillHeight else ContentScale.Crop,
                alignment = Alignment.Center,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Subtle atmospheric gradient scrims so edge HUD panels stay razor sharp with zero visual noise
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color(0xEC060911),
                        0.09f to Color(0x99060911),
                        0.15f to Color.Transparent,
                        0.48f to Color.Transparent,
                        0.82f to Color(0x77060911),
                        1.0f to Color(0xF505080F)
                    )
                )
        )

        // Live drifting tactical golden embers overlay
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            for (i in 0 until 14) {
                val base = (i * 0.073f + particlePhase * (0.4f + (i % 3) * 0.25f)) % 1f
                val x = ((i * 0.141f + sin((particlePhase * 2f * PI + i).toFloat()) * 0.03f) % 1f) * w
                val y = (1f - base) * h
                val alpha = (0.18f + 0.25f * sin((particlePhase * 2f * PI + i).toFloat())).coerceIn(0.05f, 0.45f)
                drawCircle(
                    color = WarmAmber.copy(alpha = alpha),
                    radius = (1.5f + (i % 3) * 1.1f).dp.toPx(),
                    center = Offset(x, y)
                )
            }
        }

        // Main Interactive Tactical Layer
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            // 1. TOP TACTICAL HEADER BAR
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Top-left: Operative Emblem & Pre-Login Callsign Card
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xD90C121D))
                        .border(1.dp, CommandGold.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                        .clickable { activeModal = AuthModalType.CALLSIGN }
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                        .testTag("auth_top_operative_card")
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_seno_icon),
                        contentDescription = strings.appTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .border(1.dp, CommandGold, RoundedCornerShape(6.dp))
                    )
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = settings.pendingCallsign.ifBlank { "SENO" },
                                color = CommandGold,
                                fontWeight = FontWeight.ExtraBold,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(Icons.Default.Edit, contentDescription = null, tint = CommandGold, modifier = Modifier.size(11.dp))
                        }
                        Text(
                            text = if (settings.pendingCallsign.isBlank()) strings.deployReady else strings.guestOperative,
                            color = TextSecondary,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }

                // Top-right: Real Network Status, Audio Toggle, Dispatches, Settings
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Genuine Network Telemetry Badge
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xD90C121D))
                            .border(
                                1.dp,
                                if (isNetworkConnected) SquadEmerald.copy(alpha = 0.7f) else CrimsonAlert.copy(alpha = 0.8f),
                                RoundedCornerShape(8.dp)
                            )
                            .clickable { activeModal = AuthModalType.SUPPORT }
                            .padding(horizontal = 9.dp, vertical = 6.dp)
                            .testTag("auth_network_badge")
                    ) {
                        Icon(
                            if (isNetworkConnected) Icons.Default.Wifi else Icons.Default.WifiOff,
                            contentDescription = if (isNetworkConnected) strings.onlineLabel else strings.offlineLabel,
                            tint = if (isNetworkConnected) SquadEmerald else CrimsonAlert,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = if (isNetworkConnected) strings.onlineLabel else strings.offlineLabel,
                            color = if (isNetworkConnected) SquadEmerald else CrimsonAlert,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    TopIconTile(
                        icon = if (settings.sfxEnabled) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                        contentDescription = strings.settingsSfx,
                        tint = if (settings.sfxEnabled) CommandGold else TextSecondary,
                        tag = "auth_top_audio_btn",
                        onClick = { onToggleSfx(!settings.sfxEnabled) }
                    )
                    TopIconTile(
                        icon = Icons.Default.MailOutline,
                        contentDescription = strings.eventsLabel,
                        tint = Color.White,
                        tag = "auth_top_dispatches_btn",
                        onClick = { activeModal = AuthModalType.DISPATCHES }
                    )
                    TopIconTile(
                        icon = Icons.Default.Settings,
                        contentDescription = strings.navSettings,
                        tint = Color.White,
                        tag = "auth_top_settings_btn",
                        onClick = { activeModal = AuthModalType.SETTINGS }
                    )
                }
            }

            // 2. RIGHT FLOATING TACTICAL SHORTCUT RAIL (Events, Store, Missions, Rank)
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 8.dp, bottom = 30.dp)
            ) {
                RightRailTile(
                    icon = Icons.Default.CardGiftcard,
                    label = strings.eventsLabel,
                    tag = "auth_rail_events",
                    onClick = { activeModal = AuthModalType.EVENTS }
                )
                RightRailTile(
                    icon = Icons.Default.ShoppingBag,
                    label = strings.storeLabel,
                    tag = "auth_rail_store",
                    onClick = { activeModal = AuthModalType.STORE }
                )
                RightRailTile(
                    icon = Icons.Default.TrackChanges,
                    label = strings.missionsNavLabel,
                    tag = "auth_rail_missions",
                    onClick = { activeModal = AuthModalType.MISSIONS }
                )
                RightRailTile(
                    icon = Icons.Default.EmojiEvents,
                    label = strings.rankLabel,
                    tag = "auth_rail_rank",
                    onClick = { activeModal = AuthModalType.RANK }
                )
            }

            // 3. BOTTOM-LEFT MODE & BATTLEGROUND CARD
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 12.dp, bottom = 48.dp)
                    .widthIn(min = 178.dp, max = 228.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xEB0B111C))
                    .border(1.2.dp, CyberCyan.copy(alpha = 0.72f), RoundedCornerShape(10.dp))
                    .clickable { activeModal = AuthModalType.MODE_MAP }
                    .padding(6.dp)
                    .testTag("auth_mode_selector_card")
            ) {
                Image(
                    bitmap = mapThumb,
                    contentDescription = selectedMap.displayName(settings.language),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(width = 62.dp, height = 52.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .border(1.dp, CommandGold.copy(alpha = 0.5f), RoundedCornerShape(7.dp))
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isArabic) selectedMode.ar else selectedMode.en,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = selectedMap.displayName(settings.language),
                        color = CommandGold,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Default.Groups, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(12.dp))
                        Text(
                            text = "${selectedMode.defaultMaxPlayers} ${strings.playersSuffix}",
                            color = TextSecondary,
                            fontSize = 10.sp,
                            maxLines = 1
                        )
                    }
                }
                Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = CommandGold, modifier = Modifier.size(16.dp))
            }

            // 4. CENTER GLASS TACTICAL LOGIN COMMAND PANEL
            AnimatedVisibility(
                visible = entered,
                enter = fadeIn(tween(380)) + slideInVertically(
                    initialOffsetY = { it / 5 },
                    animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy)
                ),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 48.dp, start = 16.dp, end = 16.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .widthIn(min = 300.dp, max = 410.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0xF50E1523),
                                    Color(0xFA090D16)
                                )
                            )
                        )
                        .border(
                            width = 1.4.dp,
                            brush = Brush.horizontalGradient(
                                listOf(
                                    CommandGold.copy(alpha = 0.55f),
                                    WarmAmber,
                                    CommandGold.copy(alpha = 0.55f)
                                )
                            ),
                            shape = RoundedCornerShape(14.dp)
                        )
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    // Row A: Language Dropdown
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF151F31))
                                .border(1.dp, Color(0xFF33445E), RoundedCornerShape(8.dp))
                                .clickable { showLanguageMenu = true }
                                .padding(horizontal = 10.dp)
                                .testTag("auth_language_dropdown")
                        ) {
                            Spacer(Modifier.width(18.dp))
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.Language, contentDescription = null, tint = CommandGold, modifier = Modifier.size(16.dp))
                                Text(
                                    text = settings.language.label,
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(18.dp))
                        }

                        DropdownMenu(
                            expanded = showLanguageMenu,
                            onDismissRequest = { showLanguageMenu = false },
                            modifier = Modifier.background(TacticalSlate)
                        ) {
                            AppLanguage.entries.forEach { lang ->
                                DropdownMenuItem(
                                    text = {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text(
                                                lang.label,
                                                color = if (settings.language == lang) CommandGold else Color.White,
                                                fontWeight = FontWeight.Bold
                                            )
                                            if (settings.language == lang) {
                                                Icon(Icons.Default.Check, contentDescription = null, tint = CommandGold, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    },
                                    onClick = {
                                        onSelectLanguage(lang)
                                        showLanguageMenu = false
                                    },
                                    modifier = Modifier.testTag("auth_lang_${lang.code}")
                                )
                            }
                        }
                    }

                    // Row B: Designed by Sayed Gad + Callsign Edit Pencil
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(32.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF151F31))
                            .border(1.dp, Color(0xFF33445E), RoundedCornerShape(8.dp))
                            .clickable { activeModal = AuthModalType.CALLSIGN }
                            .padding(horizontal = 10.dp)
                            .testTag("auth_callsign_row")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Shield, contentDescription = null, tint = CommandGold, modifier = Modifier.size(15.dp))
                            Text(
                                text = if (settings.pendingCallsign.isNotBlank()) {
                                    "${settings.pendingCallsign} • ${strings.designedBy}"
                                } else {
                                    strings.designedBy
                                },
                                color = Color(0xFFE2E8F0),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = strings.editCallsignTitle,
                            tint = CommandGold,
                            modifier = Modifier.size(15.dp)
                        )
                    }

                    // Row C: Signature Glowing Gold Google Sign-In Pill Button
                    GoldGoogleSignInPill(
                        label = if (isSigningIn) strings.signingIn else strings.signInWithGoogle,
                        isLoading = isSigningIn,
                        sheenProgress = sheenOffset,
                        onClick = startGoogleSignIn,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("google_sign_in_button")
                    )

                    // Row D: Terms of Service & Privacy Policy Consent Checkbox
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .then(
                                if (highlightTermsError) {
                                    Modifier
                                        .background(CrimsonAlert.copy(alpha = 0.16f))
                                        .border(1.dp, CrimsonAlert, RoundedCornerShape(6.dp))
                                } else Modifier
                            )
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(22.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (settings.acceptedTerms) Color(0xFF1F2D45) else Color(0xFF0E1420))
                                .border(
                                    1.2.dp,
                                    if (highlightTermsError) CrimsonAlert else CommandGold,
                                    RoundedCornerShape(4.dp)
                                )
                                .clickable {
                                    highlightTermsError = false
                                    if (authError == strings.termsRequiredError) authError = null
                                    onSetAcceptedTerms(!settings.acceptedTerms)
                                }
                                .testTag("auth_terms_checkbox")
                        ) {
                            if (settings.acceptedTerms) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = WarmAmber, modifier = Modifier.size(15.dp))
                            }
                        }
                        Spacer(Modifier.width(7.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = strings.agreePrefix,
                                color = Color(0xFFD0D8E8),
                                fontSize = 10.sp,
                                maxLines = 1
                            )
                            Text(
                                text = strings.termsOfService,
                                color = CyberCyan,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                textDecoration = TextDecoration.Underline,
                                maxLines = 1,
                                modifier = Modifier
                                    .clickable { activeModal = AuthModalType.TERMS }
                                    .testTag("auth_terms_link")
                            )
                            Text(
                                text = strings.andWord,
                                color = Color(0xFFD0D8E8),
                                fontSize = 10.sp,
                                maxLines = 1
                            )
                            Text(
                                text = strings.privacyPolicy,
                                color = CyberCyan,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                textDecoration = TextDecoration.Underline,
                                maxLines = 1,
                                modifier = Modifier
                                    .clickable { activeModal = AuthModalType.PRIVACY }
                                    .testTag("auth_privacy_link")
                            )
                        }
                    }

                    // Error Notification Banner (only shown if a real validation/network/auth failure occurs)
                    authError?.let { err ->
                        Text(
                            text = err,
                            color = Color(0xFFFFB4B4),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(CrimsonAlert.copy(alpha = 0.24f))
                                .border(1.dp, CrimsonAlert.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                                .clickable { authError = null }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                .testTag("auth_error_banner")
                        )
                    }
                }
            }

            // 5. BOTTOM UTILITY NAVIGATION BAR
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xCC0A0F1A), Color(0xF5060911))
                        )
                    )
                    .windowInsetsPadding(WindowInsets.navigationBars)
            ) {
                HorizontalDivider(
                    color = CommandGold.copy(alpha = 0.35f),
                    thickness = 1.dp,
                    modifier = Modifier.align(Alignment.TopCenter)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box {
                            FooterActionButton(
                                icon = Icons.Default.Language,
                                label = strings.languageShortLabel,
                                showChevron = true,
                                tag = "auth_footer_language",
                                onClick = { showFooterLanguageMenu = true }
                            )
                            DropdownMenu(
                                expanded = showFooterLanguageMenu,
                                onDismissRequest = { showFooterLanguageMenu = false },
                                modifier = Modifier.background(TacticalSlate)
                            ) {
                                AppLanguage.entries.forEach { lang ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                lang.label,
                                                color = if (settings.language == lang) CommandGold else Color.White,
                                                fontWeight = FontWeight.Bold
                                            )
                                        },
                                        onClick = {
                                            onSelectLanguage(lang)
                                            showFooterLanguageMenu = false
                                        }
                                    )
                                }
                            }
                        }
                        FooterDivider()
                        FooterActionButton(
                            icon = Icons.Default.HelpOutline,
                            label = strings.supportLabel,
                            tag = "auth_footer_support",
                            onClick = { activeModal = AuthModalType.SUPPORT }
                        )
                        FooterDivider()
                        FooterActionButton(
                            icon = Icons.Default.PlayCircleOutline,
                            label = strings.briefingLabel,
                            tag = "auth_footer_briefing",
                            onClick = { activeModal = AuthModalType.BRIEFING }
                        )
                        FooterDivider()
                        FooterActionButton(
                            icon = Icons.Default.Settings,
                            label = strings.navSettings,
                            tag = "auth_footer_settings",
                            onClick = { activeModal = AuthModalType.SETTINGS }
                        )
                    }

                    // Studio Brand Emblem (bottom-right)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { activeModal = AuthModalType.STUDIO_CREDITS }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .testTag("auth_footer_studio")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(CommandGold)
                        )
                        Text(
                            text = strings.studioLabel,
                            color = CommandGold,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.sp,
                            letterSpacing = 0.8.sp
                        )
                    }
                }
            }
        }
    }

    activeModal?.let { modal ->
        AuthActiveModal(
            modal = modal,
            atlas = atlas,
            settings = settings,
            strings = strings,
            isNetworkConnected = isNetworkConnected,
            onDismiss = { activeModal = null },
            onSelectLanguage = onSelectLanguage,
            onSaveCallsign = onSaveCallsign,
            onSelectModeAndMap = onSelectModeAndMap,
            onSelectGraphics = onSelectGraphics,
            onSelectHandedness = onSelectHandedness,
            onToggleSfx = onToggleSfx,
            onToggleMusic = onToggleMusic,
            onRefreshNetwork = { networkMonitor.refreshNow() },
            onTriggerGoogleSignIn = startGoogleSignIn
        )
    }
}

@Composable
private fun TopIconTile(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    tag: String,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(34.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xD90C121D))
            .border(1.dp, Color(0xFF33445E), RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(17.dp))
    }
}

@Composable
private fun RightRailTile(
    icon: ImageVector,
    label: String,
    tag: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .width(56.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(Color(0xDF0B111C))
            .border(1.dp, CommandGold.copy(alpha = 0.65f), RoundedCornerShape(9.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 5.dp, horizontal = 4.dp)
            .testTag(tag)
    ) {
        Icon(icon, contentDescription = label, tint = WarmAmber, modifier = Modifier.size(18.dp))
        Spacer(Modifier.height(1.dp))
        Text(
            text = label,
            color = Color.White,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun FooterActionButton(
    icon: ImageVector,
    label: String,
    showChevron: Boolean = false,
    tag: String,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag(tag)
    ) {
        Icon(icon, contentDescription = null, tint = Color(0xFFE2E8F0), modifier = Modifier.size(14.dp))
        Text(
            text = label,
            color = Color(0xFFE2E8F0),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
        if (showChevron) {
            Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(13.dp))
        }
    }
}

@Composable
private fun FooterDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(16.dp)
            .background(Color(0xFF2E3C52))
    )
}

@Composable
private fun GoldGoogleSignInPill(
    label: String,
    isLoading: Boolean,
    sheenProgress: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "pill_scale"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .scale(scale)
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFFFFE57F),
                        Color(0xFFF5B324),
                        Color(0xFFD98208)
                    )
                )
            )
            .border(1.5.dp, Color(0xFFFFF3B0), RoundedCornerShape(24.dp))
            .clickable(
                enabled = !isLoading,
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(color = Color.White),
                onClick = onClick
            )
    ) {
        // Subtle animated specular sheen across the golden pill
        Canvas(modifier = Modifier.fillMaxSize()) {
            val sheenX = sheenProgress * size.width
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.28f), Color.Transparent),
                    startX = sheenX - size.width * 0.18f,
                    endX = sheenX + size.width * 0.18f
                )
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    color = ObsidianNight,
                    strokeWidth = 2.5.dp,
                    modifier = Modifier.size(22.dp)
                )
            } else {
                // Crisp circular white badge with vector 4-color Google "G"
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                ) {
                    GoogleGLogo(modifier = Modifier.size(18.dp))
                }
            }
            Spacer(Modifier.width(10.dp))
            Text(
                text = label,
                color = Color(0xFF14110B),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun GoogleGLogo(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val strokeWidth = size.minDimension * 0.21f
        val pad = strokeWidth / 2f
        val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
        val topLeft = Offset(pad, pad)

        // Red (top)
        drawArc(
            color = Color(0xFFEA4335),
            startAngle = -145f,
            sweepAngle = 100f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        // Yellow (left)
        drawArc(
            color = Color(0xFFFBBC05),
            startAngle = 145f,
            sweepAngle = 72f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        // Green (bottom)
        drawArc(
            color = Color(0xFF34A853),
            startAngle = 45f,
            sweepAngle = 102f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        // Blue (right + crossbar)
        drawArc(
            color = Color(0xFF4285F4),
            startAngle = -5f,
            sweepAngle = 55f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(size.width * 0.50f, size.height * 0.50f),
            end = Offset(size.width * 0.92f, size.height * 0.50f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Butt
        )
    }
}
