package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.sp
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.GameSettings
import com.example.data.NetworkPresenceMonitor
import com.example.data.SenoRepository
import com.example.data.SettingsRepository
import com.example.data.authStateFlow
import com.example.engine.SenoAudioEngine
import com.example.engine.SpriteAtlas
import com.example.i18n.SenoStrings
import com.example.ui.AsyncDrawableImage
import com.example.ui.AuthScreen
import com.example.ui.CombatScreen
import com.example.ui.MainShellScreen
import com.example.ui.SenoViewModel
import com.example.ui.UiState
import com.example.ui.theme.CommandGold
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.SenoTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val appContext = applicationContext
        setContent {
            // Defer status bar hiding until after initial SurfaceSyncGroup completes first frame
            LaunchedEffect(Unit) {
                delay(120L)
                runCatching {
                    WindowCompat.getInsetsController(window, window.decorView).apply {
                        systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                        hide(WindowInsetsCompat.Type.statusBars())
                    }
                }
            }

            val settingsRepo = remember { SettingsRepository(appContext) }
            val settings by settingsRepo.settingsFlow.collectAsStateWithLifecycle(initialValue = GameSettings())
            val atlasState by produceState<SpriteAtlas?>(initialValue = SpriteAtlas.cachedOrNull()) {
                if (value == null) {
                    value = SpriteAtlas.loadAsync(appContext)
                }
            }
            val audio = remember { SenoAudioEngine() }
            val scope = rememberCoroutineScope()

            DisposableEffect(Unit) {
                onDispose { audio.release() }
            }

            // Initialize FirebaseAuth on IO dispatcher so frame 1 paints without blocking SurfaceSyncGroup
            var authInitialized by remember { mutableStateOf(false) }
            var currentUser by remember { mutableStateOf<FirebaseUser?>(null) }
            LaunchedEffect(Unit) {
                val auth = withContext(Dispatchers.IO) { Firebase.auth }
                currentUser = auth.currentUser
                authInitialized = true
                auth.authStateFlow().collect { currentUser = it }
            }

            val layoutDir = if (settings.language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

            SenoTheme {
                CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
                    val atlas = atlasState
                    val strings = SenoStrings.forLang(settings.language)
                    if (atlas == null || !authInitialized) {
                        val splashTransition = rememberInfiniteTransition(label = "seno_crest_loader")
                        val haloRotation by splashTransition.animateFloat(
                            initialValue = 0f,
                            targetValue = 360f,
                            animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
                            label = "halo_rot"
                        )
                        val pulseAlpha by splashTransition.animateFloat(
                            initialValue = 0.55f,
                            targetValue = 1.0f,
                            animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Reverse),
                            label = "pulse_alpha"
                        )
                        val shimmerX by splashTransition.animateFloat(
                            initialValue = -0.35f,
                            targetValue = 1.35f,
                            animationSpec = infiniteRepeatable(tween(1700, easing = LinearEasing), RepeatMode.Restart),
                            label = "crest_shimmer"
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.radialGradient(
                                        listOf(Color(0xFF1F2B44), Color(0xFF0B101B), Color(0xFF04060B))
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(24.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.size(174.dp)
                                ) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        val r = size.minDimension / 2f - 4.dp.toPx()
                                        rotate(degrees = haloRotation) {
                                            drawArc(
                                                brush = Brush.sweepGradient(
                                                    listOf(
                                                        Color.Transparent,
                                                        CommandGold.copy(alpha = 0.9f),
                                                        CyberCyan.copy(alpha = 0.85f),
                                                        Color.Transparent
                                                    )
                                                ),
                                                startAngle = 0f,
                                                sweepAngle = 310f,
                                                useCenter = false,
                                                style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
                                            )
                                        }
                                        drawCircle(
                                            color = CommandGold.copy(alpha = 0.30f * pulseAlpha),
                                            radius = r - 7.dp.toPx(),
                                            style = Stroke(width = 1.5.dp.toPx())
                                        )
                                    }
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(136.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF070B12))
                                            .border(2.5.dp, CommandGold, CircleShape)
                                            .padding(4.dp)
                                    ) {
                                        AsyncDrawableImage(
                                            resId = R.drawable.ic_seno_icon,
                                            contentDescription = strings.appTitle,
                                            sampleSize = 2,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(CircleShape)
                                        )
                                        Canvas(modifier = Modifier.fillMaxSize().clip(CircleShape)) {
                                            val sx = shimmerX * size.width
                                            drawLine(
                                                brush = Brush.horizontalGradient(
                                                    listOf(Color.Transparent, Color.White.copy(alpha = 0.25f), Color.Transparent),
                                                    startX = sx - 28f,
                                                    endX = sx + 28f
                                                ),
                                                start = Offset(sx - 40f, 0f),
                                                end = Offset(sx + 40f, size.height),
                                                strokeWidth = 34f
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "SENO",
                                    style = MaterialTheme.typography.headlineLarge.copy(letterSpacing = 5.sp),
                                    color = CommandGold,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = strings.designedBy,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = strings.loadingAssets,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CyberCyan.copy(alpha = pulseAlpha)
                                )
                                Spacer(Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    color = CommandGold,
                                    trackColor = Color(0xFF1E293B),
                                    modifier = Modifier
                                        .width(268.dp)
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                )
                            }
                        }
                    } else {
                        val user = currentUser
                        if (user == null) {
                            AuthScreen(
                                atlas = atlas,
                                settings = settings,
                                onSelectLanguage = { lang ->
                                    scope.launch { settingsRepo.setLanguage(lang) }
                                },
                                onSaveCallsign = { callsign ->
                                    scope.launch { settingsRepo.setPendingCallsign(callsign) }
                                },
                                onSelectModeAndMap = { mode, mapId ->
                                    scope.launch { settingsRepo.setPreferredModeAndMap(mode.wireKey, mapId) }
                                },
                                onSetAcceptedTerms = { accepted ->
                                    scope.launch { settingsRepo.setAcceptedTerms(accepted) }
                                },
                                onSelectGraphics = { q ->
                                    scope.launch { settingsRepo.setGraphicsQuality(q) }
                                },
                                onSelectHandedness = { h ->
                                    scope.launch { settingsRepo.setControlHandedness(h) }
                                },
                                onToggleSfx = { b ->
                                    scope.launch { settingsRepo.setSfxEnabled(b) }
                                },
                                onToggleMusic = { b ->
                                    scope.launch { settingsRepo.setMusicEnabled(b) }
                                },
                                onAuthSuccess = {}
                            )
                        } else {
                        androidx.compose.runtime.key(user.uid) {
                            val networkMonitor = remember(appContext) { NetworkPresenceMonitor(appContext) }
                            val effectiveCallsign = settings.pendingCallsign.takeIf { it.length >= 2 } ?: user.displayName
                            val vm: SenoViewModel = viewModel(
                                key = user.uid,
                                factory = viewModelFactory {
                                    initializer {
                                        SenoViewModel(
                                            repository = SenoRepository(appContext),
                                            settingsRepo = settingsRepo,
                                            currentUserId = user.uid,
                                            displayName = effectiveCallsign,
                                            networkMonitor = networkMonitor,
                                            appContext = appContext
                                        )
                                    }
                                }
                            )

                            DisposableEffect(vm) {
                                val observer = LifecycleEventObserver { _, event ->
                                    when (event) {
                                        Lifecycle.Event.ON_START -> vm.onAppForegroundChanged(true)
                                        Lifecycle.Event.ON_STOP -> vm.onAppForegroundChanged(false)
                                        else -> Unit
                                    }
                                }
                                ProcessLifecycleOwner.get().lifecycle.addObserver(observer)
                                onDispose {
                                    ProcessLifecycleOwner.get().lifecycle.removeObserver(observer)
                                }
                            }

                            val activeMatch by vm.activeMatch.collectAsStateWithLifecycle()
                            val profileState by vm.profileState.collectAsStateWithLifecycle()
                            val loadedProfile = (profileState as? UiState.Success)?.data
                            val currentRoom by vm.currentRoom.collectAsStateWithLifecycle()
                            val roomPlayers by vm.roomPlayers.collectAsStateWithLifecycle()
                            val roomEvents by vm.roomEvents.collectAsStateWithLifecycle()
                            val micMuted by vm.micMuted.collectAsStateWithLifecycle()
                            val speakerMuted by vm.speakerMuted.collectAsStateWithLifecycle()
                            val speakingUids by vm.speakingUids.collectAsStateWithLifecycle()
                            val mutedSpeakerUids by vm.mutedSpeakerUids.collectAsStateWithLifecycle()
                            val blockedForListenerUids by vm.blockedForListenerUids.collectAsStateWithLifecycle()
                            val webrtcConnectedPeers by vm.webrtcConnectedPeers.collectAsStateWithLifecycle()

                            val matchConfig = activeMatch
                            if (matchConfig != null) {
                                androidx.compose.runtime.key(matchConfig.replayNonce) {
                                    CombatScreen(
                                        config = matchConfig,
                                        atlas = atlas,
                                        audio = audio,
                                        settings = settings,
                                        localUid = user.uid,
                                        remotePlayers = roomPlayers,
                                        roomEvents = roomEvents,
                                        roomStatus = currentRoom?.status,
                                        roomWinnerId = currentRoom?.winnerId.orEmpty(),
                                        micMuted = micMuted,
                                        speakerMuted = speakerMuted,
                                        speakingUids = speakingUids,
                                        mutedSpeakerUids = mutedSpeakerUids,
                                        blockedForListenerUids = blockedForListenerUids,
                                        webrtcConnectedPeers = webrtcConnectedPeers,
                                        onSetMicEnabled = { enabled -> vm.setMicEnabled(enabled, loadedProfile) },
                                        onToggleSpeakerMute = { vm.toggleSpeakerMute() },
                                        onToggleMuteIncomingPlayer = { targetUid -> vm.toggleMuteIncomingPlayer(targetUid) },
                                        onToggleBlockOutgoingPlayer = { targetUid -> vm.toggleBlockOutgoingToPlayer(targetUid, loadedProfile) },
                                        onShowVoiceNotice = { msg -> vm.showToast(msg) },
                                        onSaveHudOverrides = { map -> vm.setHudOverrides(map) },
                                        onResetHudOverrides = { vm.resetHudOverrides() },
                                        onSyncPlayer = { outfitId, weaponSkinId, x, y, vx, vy, aim, anim, right, hp, armor, wId, k, d, alive ->
                                            matchConfig.roomId?.let { rid ->
                                                vm.syncPlayerState(rid, outfitId, weaponSkinId, x, y, vx, vy, aim, anim, right, hp, armor, wId, k, d, alive)
                                            }
                                        },
                                        onBroadcastShot = { x, y, dx, dy, wId ->
                                            matchConfig.roomId?.let { rid ->
                                                vm.broadcastShot(rid, x, y, dx, dy, wId)
                                            }
                                        },
                                        onBroadcastHit = { targetUid, dmg, wId ->
                                            matchConfig.roomId?.let { rid ->
                                                vm.broadcastHit(rid, targetUid, dmg, wId)
                                            }
                                        },
                                        onBroadcastEliminate = { killerUid ->
                                            matchConfig.roomId?.let { rid ->
                                                vm.broadcastEliminate(rid, killerUid)
                                            }
                                        },
                                        onOnlineMatchVictory = { winnerUid ->
                                            matchConfig.roomId?.let { rid ->
                                                vm.finishOnlineRoom(rid, winnerUid)
                                            }
                                        },
                                        onMatchComplete = { summary ->
                                            vm.onMatchFinished(loadedProfile, matchConfig, summary)
                                        },
                                        onNextStage = if (matchConfig.dungeonStage != null && loadedProfile != null) {
                                            { nextStage ->
                                                vm.selectDungeonStage(nextStage)
                                                vm.launchOfflineMatch(loadedProfile, firingRange = false)
                                            }
                                        } else null,
                                        onPlayAgain = if (!matchConfig.isOnlineRoom) {
                                            { vm.replayMatch(loadedProfile, matchConfig) }
                                        } else null,
                                        onExitToLobby = {
                                            vm.exitActiveMatch()
                                            if (matchConfig.isOnlineRoom) {
                                                currentRoom?.let { vm.leaveCurrentRoom(it) }
                                            }
                                        }
                                    )
                                }
                            } else {
                                MainShellScreen(
                                    vm = vm,
                                    atlas = atlas
                                )
                            }
                        }
                        }
                    }
                }
            }
        }
    }
}
