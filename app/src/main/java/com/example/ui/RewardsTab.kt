package com.example.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.SpriteAtlas
import com.example.i18n.AppLanguage
import com.example.i18n.SenoLocalizedStrings
import com.example.model.GameCatalog
import com.example.model.UserProfile
import com.example.ui.theme.ArmoredSurface
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CommandGold
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.ElevatedPanel
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.SquadEmerald
import com.example.ui.theme.TacticalSlate
import com.example.ui.theme.TextSecondary

/**
 * Panel 5 — PUBG-inspired Daily Rewards & Season Milestones Screen backed by real Firestore dailyStreak & profile progress.
 */
@Composable
fun RewardsTab(
    profile: UserProfile,
    atlas: SpriteAtlas,
    language: AppLanguage,
    strings: SenoLocalizedStrings,
    onClaimDaily: () -> Unit,
    onGoMissions: () -> Unit
) {
    var subTab by remember { mutableIntStateOf(0) } // 0 = Daily Rewards, 1 = Season Milestones
    val today = remember {
        java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
    }
    val alreadyClaimedToday = profile.lastDailyClaimDay == today
    val currentDay = ((profile.dailyStreak % 7L) + 1L).toInt()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp)
            .clip(RoundedCornerShape(18.dp))
            .border(1.dp, CommandGold.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
    ) {
        Image(
            painter = painterResource(arenaDrawableRes("desert_battlefield")),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alpha = 0.20f,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(ObsidianNight.copy(alpha = 0.85f), ArmoredSurface.copy(alpha = 0.94f))
                    )
                )
        )

        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Sub-Tabs
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = subTab == 0,
                        onClick = { subTab = 0 },
                        label = { Text(strings.dailyRewards) },
                        leadingIcon = { Icon(Icons.Default.CardGiftcard, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.height(48.dp).testTag("rewards_tab_daily")
                    )
                    FilterChip(
                        selected = subTab == 1,
                        onClick = { subTab = 1 },
                        label = { Text(strings.seasonRewardsTab) },
                        leadingIcon = { Icon(Icons.Default.EmojiEvents, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.height(48.dp).testTag("rewards_tab_season")
                    )
                }
                Text(
                    "${strings.levelLabel} ${profile.level} • ${profile.rankTier}",
                    style = MaterialTheme.typography.titleSmall,
                    color = CyberCyan,
                    fontWeight = FontWeight.Bold
                )
            }

            if (subTab == 0) {
                // Fiery Login Streak Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.horizontalGradient(listOf(Color(0xFF2B1A0D), TacticalSlate)))
                        .border(1.dp, CommandGold.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Default.LocalFireDepartment, contentDescription = null, tint = CommandGold, modifier = Modifier.size(38.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(strings.loginStreakLabel, style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text(
                                "${profile.dailyStreak} ${strings.daysUnit}",
                                style = MaterialTheme.typography.headlineSmall,
                                color = CommandGold,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Text(strings.streakPrompt, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }

                // 7 Glowing Daily Reward Cards
                LazyRow(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    items(GameCatalog.dailyRewards, key = { it.day }) { reward ->
                        val claimedPast = reward.day <= (profile.dailyStreak % 7L).toInt() ||
                            (alreadyClaimedToday && reward.day == currentDay)
                        val isNext = reward.day == currentDay && !alreadyClaimedToday
                        val isJackpot = reward.day == 7

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .width(128.dp)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    Brush.verticalGradient(
                                        when {
                                            isNext -> listOf(Color(0xFF3A2A0E), ElevatedPanel)
                                            isJackpot -> listOf(Color(0xFF36181A), TacticalSlate)
                                            else -> listOf(TacticalSlate, ObsidianNight)
                                        }
                                    )
                                )
                                .border(
                                    width = if (isNext || isJackpot) 2.dp else 1.dp,
                                    color = when {
                                        isNext -> CommandGold
                                        claimedPast -> SquadEmerald
                                        isJackpot -> Color(0xFFFF6B35)
                                        else -> BorderSubtle
                                    },
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .padding(10.dp)
                                .testTag("daily_reward_day_${reward.day}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "${strings.dayLabel} ${reward.day}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isNext) CommandGold else CyberCyan,
                                    fontWeight = FontWeight.Bold
                                )
                                if (claimedPast) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = strings.claimedLabel, tint = SquadEmerald, modifier = Modifier.size(16.dp))
                                }
                            }

                            Image(
                                bitmap = if (isJackpot) atlas.uiStar.bitmap else atlas.coin.bitmap,
                                contentDescription = null,
                                modifier = Modifier.size(44.dp)
                            )

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = if (language == AppLanguage.AR) reward.labelAr else reward.labelEn,
                                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp),
                                    color = CommandGold,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "+${reward.xp} ${strings.xpLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyberCyan
                                )
                            }
                        }
                    }
                }

                // Giant Claim CTA
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onClaimDaily,
                        enabled = !alreadyClaimedToday,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (alreadyClaimedToday) SquadEmerald else CommandGold,
                            contentColor = ObsidianNight
                        ),
                        modifier = Modifier.weight(1f).height(52.dp).testTag("claim_daily_reward_button")
                    ) {
                        Icon(Icons.Default.CardGiftcard, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (alreadyClaimedToday) strings.claimedLabel else strings.claimDailyCta,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            } else {
                // Season Milestones backed by real profile data
                val milestones = remember(profile) {
                    listOf(
                        Triple(
                            if (language == AppLanguage.AR) "الرتبة التكتيكية (50 قتل)" else "Combat Eliminations (50 Kills)",
                            profile.kills.toInt(),
                            50
                        ),
                        Triple(
                            if (language == AppLanguage.AR) "انتصارات الساحة (10 فوز)" else "Arena Victories (10 Wins)",
                            profile.wins.toInt(),
                            10
                        ),
                        Triple(
                            if (language == AppLanguage.AR) "تقدم الدنجن (10 مراحل)" else "Dungeon Conquest (10 Stages)",
                            profile.dungeonStageUnlocked.toInt(),
                            10
                        ),
                        Triple(
                            if (language == AppLanguage.AR) "معدل المستوى (LVL 10)" else "Operative Prestige (Level 10)",
                            profile.level.toInt(),
                            10
                        )
                    )
                }
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(milestones) { (title, cur, target) ->
                        val ratio = (cur.toFloat() / target.toFloat()).coerceIn(0f, 1f)
                        Card(
                            colors = CardDefaults.cardColors(containerColor = TacticalSlate),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().border(1.dp, BorderSubtle, RoundedCornerShape(12.dp))
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Text(title, style = MaterialTheme.typography.titleSmall, color = Color.White)
                                    LinearProgressIndicator(
                                        progress = { ratio },
                                        color = if (cur >= target) SquadEmerald else CommandGold,
                                        modifier = Modifier.fillMaxWidth(0.92f)
                                    )
                                }
                                Text(
                                    "$cur / $target",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (cur >= target) SquadEmerald else CommandGold,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
                Button(
                    onClick = onGoMissions,
                    colors = ButtonDefaults.buttonColors(containerColor = CommandGold, contentColor = ObsidianNight),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(strings.missionsTitle, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
