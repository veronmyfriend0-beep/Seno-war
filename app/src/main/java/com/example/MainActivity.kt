package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.GameSettings
import com.example.data.SenoRepository
import com.example.data.SettingsRepository
import com.example.data.authStateFlow
import com.example.engine.SenoAudioEngine
import com.example.engine.SpriteAtlas
import com.example.i18n.SenoStrings
import com.example.ui.AuthScreen
import com.example.ui.CombatScreen
import com.example.ui.MainShellScreen
import com.example.ui.SenoViewModel
import com.example.ui.UiState
import com.example.ui.theme.CommandGold
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.SenoTheme
import com.example.ui.theme.TacticalSlate
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.statusBars())
        }

        val appContext = applicationContext
        setContent {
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

            val layoutDir = if (settings.language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
            val currentUser by Firebase.auth.authStateFlow()
                .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

            SenoTheme {
                CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
                    val atlas = atlasState
                    val strings = SenoStrings.forLang(settings.language)
                    if (atlas == null) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Brush.verticalGradient(listOf(ObsidianNight, TacticalSlate))),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.padding(24.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_seno_icon),
                                    contentDescription = strings.appTitle,
                                    modifier = Modifier
                                        .size(116.dp)
                                        .clip(RoundedCornerShape(24.dp))
                                        .border(2.dp, CommandGold, RoundedCornerShape(24.dp))
                                )
                                Text(
                                    text = "SENO",
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = CommandGold,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = strings.loadingAssets,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = CyberCyan
                                )
                                Spacer(Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    color = CommandGold,
                                    trackColor = Color(0xFF1E293B),
                                    modifier = Modifier
                                        .width(240.dp)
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
                                language = settings.language,
                                onSelectLanguage = { lang ->
                                    scope.launch { settingsRepo.setLanguage(lang) }
                                },
                                onAuthSuccess = {}
                            )
                        } else {
                        androidx.compose.runtime.key(user.uid) {
                            val vm: SenoViewModel = viewModel(
                                key = user.uid,
                                factory = viewModelFactory {
                                    initializer {
                                        SenoViewModel(
                                            repository = SenoRepository(appContext),
                                            settingsRepo = settingsRepo,
                                            currentUserId = user.uid,
                                            displayName = user.displayName
                                        )
                                    }
                                }
                            )

                            val activeMatch by vm.activeMatch.collectAsStateWithLifecycle()
                            val profileState by vm.profileState.collectAsStateWithLifecycle()
                            val loadedProfile = (profileState as? UiState.Success)?.data
                            val currentRoom by vm.currentRoom.collectAsStateWithLifecycle()
                            val roomPlayers by vm.roomPlayers.collectAsStateWithLifecycle()
                            val roomEvents by vm.roomEvents.collectAsStateWithLifecycle()

                            val matchConfig = activeMatch
                            if (matchConfig != null) {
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
                                    onSyncPlayer = { x, y, vx, vy, aim, anim, right, hp, armor, wId, k, d, alive ->
                                        matchConfig.roomId?.let { rid ->
                                            vm.syncPlayerState(rid, x, y, vx, vy, aim, anim, right, hp, armor, wId, k, d, alive)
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
                                    onExitToLobby = {
                                        vm.exitActiveMatch()
                                        if (matchConfig.isOnlineRoom) {
                                            currentRoom?.let { vm.leaveCurrentRoom(it) }
                                        }
                                    }
                                )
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
