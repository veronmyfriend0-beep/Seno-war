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
import com.example.ui.theme.FfGlassBorder
import com.example.ui.theme.FfGlassDark
import com.example.ui.theme.FfGlassDeep
import com.example.ui.theme.FfGoldBright
import com.example.ui.theme.FfGoldDeep
import com.example.ui.theme.FfGoldPrimary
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
        // Adaptive Hero Artwork Layer (decoded off main thread; single layer avoids double texture decode)
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val aspect = if (maxHeight > 0.dp) maxWidth.value / maxHeight.value else 1.77f
            AsyncDrawableImage(
                resId = R.drawable.bg_login_hero,
                contentDescription = strings.appTitle,
                contentScale = if (aspect >= 1.77f) ContentScale.FillHeight else ContentScale.Crop,
                alignment = Alignment.Center,
                rgb565 = true,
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
            // 1. TOP TACTICAL BAR (Clean minimalist top-right utilities keeping hero artwork unobstructed)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Genuine Network Telemetry Badge
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(FfGlassDeep)
                            .border(
                                1.dp,
                                if (isNetworkConnected) SquadEmerald.copy(alpha = 0.7f) else CrimsonAlert.copy(alpha = 0.8f),
                                RoundedCornerShape(4.dp)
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

                    // Quick Language Pill
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .height(36.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(FfGlassDeep)
                            .border(0.8.dp, FfGlassBorder, RoundedCornerShape(4.dp))
                            .clickable {
                                val next = if (settings.language == AppLanguage.AR) AppLanguage.EN else AppLanguage.AR
                                onSelectLanguage(next)
                            }
                            .padding(horizontal = 9.dp)
                            .testTag("auth_top_language_btn")
                    ) {
                        Icon(Icons.Default.Language, contentDescription = settings.language.label, tint = CommandGold, modifier = Modifier.size(15.dp))
                        Text(
                            text = settings.language.label,
                            color = Color.White,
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
                        icon = Icons.Default.Settings,
                        contentDescription = strings.navSettings,
                        tint = Color.White,
                        tag = "auth_top_settings_btn",
                        onClick = { activeModal = AuthModalType.SETTINGS }
                    )
                }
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
                    .padding(bottom = 16.dp, start = 16.dp, end = 16.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .widthIn(min = 300.dp, max = 410.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    FfGlassDark.copy(alpha = 0.92f),
                                    FfGlassDeep.copy(alpha = 0.96f)
                                )
                            )
                        )
                        .border(
                            width = 1.2.dp,
                            brush = Brush.horizontalGradient(
                                listOf(
                                    FfGlassBorder,
                                    FfGoldPrimary,
                                    FfGlassBorder
                                )
                            ),
                            shape = RoundedCornerShape(6.dp)
                        )
                        .padding(horizontal = 12.dp, vertical = 9.dp)
                ) {
                    // Row A: Language Dropdown
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(34.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xCC111622))
                                .border(0.8.dp, FfGlassBorder, RoundedCornerShape(4.dp))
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
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xCC111622))
                            .border(0.8.dp, FfGlassBorder, RoundedCornerShape(4.dp))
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
            .size(36.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(FfGlassDeep)
            .border(0.8.dp, FfGlassBorder, RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(18.dp))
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
            .clip(ffChamferShape(10f))
            .background(
                Brush.verticalGradient(
                    listOf(
                        FfGoldBright,
                        FfGoldPrimary,
                        FfGoldDeep
                    )
                )
            )
            .border(1.5.dp, Color(0xFFFFF3B0), ffChamferShape(10f))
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
