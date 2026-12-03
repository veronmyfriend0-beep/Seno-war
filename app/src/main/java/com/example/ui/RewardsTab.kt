package com.example.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.SpriteAtlas
import com.example.i18n.AppLanguage
import com.example.i18n.SenoLocalizedStrings
import com.example.model.GameCatalog
import com.example.model.UserProfile
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.FfGlassBorder
import com.example.ui.theme.FfGlassDark
import com.example.ui.theme.FfGlassDeep
import com.example.ui.theme.FfGoldBright
import com.example.ui.theme.FfGoldPrimary
import com.example.ui.theme.FfHotOrange
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.SquadEmerald
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class WheelSlice(
    val coins: Int,
    val xp: Int,
    val color: Color
)

private val FORTUNE_WHEEL_SLICES = listOf(
    WheelSlice(75, 25, Color(0xFF1D2842)),
    WheelSlice(150, 40, Color(0xFF3E2212)),
    WheelSlice(100, 30, Color(0xFF163532)),
    WheelSlice(300, 70, Color(0xFF3A1D42)),
    WheelSlice(200, 50, Color(0xFF1E2D4A)),
    WheelSlice(600, 120, Color(0xFF532810)),
    WheelSlice(400, 90, Color(0xFF163D36)),
    WheelSlice(1000, 200, Color(0xFF6B3E09))
)

/**
 * Daily Rewards, Season Milestones, and Daily War Fortune Wheel Screen matching Free Fire translucent glass panels.
 */
@Composable
fun RewardsTab(
    profile: UserProfile,
    atlas: SpriteAtlas,
    language: AppLanguage,
    strings: SenoLocalizedStrings,
    onClaimDaily: () -> Unit,
    onGoMissions: () -> Unit,
    onSpinWheel: (Int, Int) -> Unit = { _, _ -> }
) {
    var subTab by remember { mutableIntStateOf(0) } // 0 = Daily Rewards, 1 = Season Milestones, 2 = Fortune Wheel
    val today = remember {
        java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
    }
    val alreadyClaimedToday = profile.lastDailyClaimDay == today
    val alreadySpunToday = profile.lastWheelSpinDay == today
    val currentDay = ((profile.dailyStreak % 7L) + 1L).toInt()

    val wheelRotation = remember { Animatable(0f) }
    var isSpinning by remember { mutableStateOf(false) }
    var lastWonSlice by remember { mutableStateOf<WheelSlice?>(null) }
    val wheelScope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(FfGlassDeep)
            .border(0.8.dp, FfGlassBorder, RoundedCornerShape(4.dp))
    ) {
        AsyncDrawableImage(
            resId = arenaDrawableRes("desert_battlefield"),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alpha = 0.16f,
            rgb565 = true,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xD80A0D16), Color(0xEC06080E))
                    )
                )
        )

        Column(
            modifier = Modifier.fillMaxSize().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top Free Fire Underline Sub-Tabs + Rank Summary
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(
                        Triple(0, strings.dailyRewards, Icons.Default.CardGiftcard) to "rewards_tab_daily",
                        Triple(1, strings.seasonRewardsTab, Icons.Default.EmojiEvents) to "rewards_tab_season",
                        Triple(2, strings.fortuneWheelTitle, Icons.Default.TrackChanges) to "rewards_tab_wheel"
                    ).forEach { (tabTriple, tag) ->
                        val (idx, label, icon) = tabTriple
                        val sel = subTab == idx
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .height(42.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (sel) FfGoldPrimary else Color(0x99121622))
                                .border(0.8.dp, if (sel) FfGoldBright else FfGlassBorder, RoundedCornerShape(4.dp))
                                .clickable { subTab = idx }
                                .padding(horizontal = 11.dp)
                                .testTag(tag)
                        ) {
                            Icon(icon, contentDescription = null, tint = if (sel) ObsidianNight else FfGoldBright, modifier = Modifier.size(16.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (sel) ObsidianNight else Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Text(
                    "${strings.levelLabel} ${profile.level} • ${profile.rankTier}",
                    style = MaterialTheme.typography.titleSmall,
                    color = FfGoldBright,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            when (subTab) {
                0 -> {
                    // Login Streak Glass Banner
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp))
                            .background(Brush.horizontalGradient(listOf(Color(0xD8291A0C), FfGlassDark)))
                            .border(1.dp, FfGoldPrimary.copy(alpha = 0.55f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 14.dp, vertical = 9.dp)
                    ) {
                        Icon(Icons.Default.LocalFireDepartment, contentDescription = null, tint = FfGoldBright, modifier = Modifier.size(34.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(strings.loginStreakLabel, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                                Text(
                                    "${profile.dailyStreak} ${strings.daysUnit}",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = FfGoldBright,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Text(strings.streakPrompt, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }

                    // 7 Daily Reward Glass Cards
                    LazyRow(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 2.dp)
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
                                    .width(126.dp)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(
                                        Brush.verticalGradient(
                                            when {
                                                isNext -> listOf(Color(0xDE3A290D), Color(0xEB141824))
                                                isJackpot -> listOf(Color(0xDE331618), Color(0xEB101420))
                                                else -> listOf(Color(0xBF131826), Color(0xDC0A0D15))
                                            }
                                        )
                                    )
                                    .border(
                                        width = if (isNext || isJackpot) 1.8.dp else 0.8.dp,
                                        color = when {
                                            isNext -> FfGoldBright
                                            claimedPast -> SquadEmerald
                                            isJackpot -> FfHotOrange
                                            else -> FfGlassBorder
                                        },
                                        shape = RoundedCornerShape(4.dp)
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
                                        color = if (isNext) FfGoldBright else CyberCyan,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    if (claimedPast) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = strings.claimedLabel, tint = SquadEmerald, modifier = Modifier.size(16.dp))
                                    }
                                }

                                Image(
                                    bitmap = if (isJackpot) atlas.uiStar.bitmap else atlas.coin.bitmap,
                                    contentDescription = null,
                                    modifier = Modifier.size(42.dp)
                                )

                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = if (language == AppLanguage.AR) reward.labelAr else reward.labelEn,
                                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp),
                                        color = FfGoldBright,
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

                    // Radiant Amber-Gold Claim CTA (or Steel if already claimed)
                    if (alreadyClaimedToday) {
                        FfSteelSecondaryButton(
                            text = strings.claimedLabel,
                            icon = Icons.Default.CheckCircle,
                            enabled = false,
                            height = 48.dp,
                            onClick = {},
                            modifier = Modifier.fillMaxWidth().testTag("claim_daily_reward_button")
                        )
                    } else {
                        FfGoldActionButton(
                            text = strings.claimDailyCta,
                            icon = Icons.Default.CardGiftcard,
                            height = 50.dp,
                            onClick = onClaimDaily,
                            modifier = Modifier.fillMaxWidth().testTag("claim_daily_reward_button")
                        )
                    }
                }

                1 -> {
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
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(FfGlassDark)
                                    .border(0.8.dp, FfGlassBorder, RoundedCornerShape(4.dp))
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Text(title, style = MaterialTheme.typography.titleSmall, color = Color.White, fontWeight = FontWeight.Bold)
                                    LinearProgressIndicator(
                                        progress = { ratio },
                                        color = if (cur >= target) SquadEmerald else FfGoldPrimary,
                                        trackColor = Color.White.copy(alpha = 0.14f),
                                        modifier = Modifier.fillMaxWidth(0.92f).height(5.dp)
                                    )
                                }
                                Text(
                                    "$cur / $target",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (cur >= target) SquadEmerald else FfGoldBright,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                    FfGoldActionButton(
                        text = strings.missionsTitle,
                        height = 46.dp,
                        onClick = onGoMissions,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                else -> {
                    // War Fortune Wheel Tab
                    BoxWithConstraints(
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    ) {
                        val wheelDiam = minOf(maxHeight * 0.88f, maxWidth * 0.48f, 236.dp).coerceAtLeast(150.dp)
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Left: Interactive Canvas Wheel + Pointer Triangle
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            ) {
                                Box(
                                    contentAlignment = Alignment.TopCenter,
                                    modifier = Modifier.size(wheelDiam)
                                ) {
                                    WarFortuneWheelCanvas(
                                        slices = FORTUNE_WHEEL_SLICES,
                                        rotationDeg = wheelRotation.value,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(top = 12.dp)
                                            .testTag("fortune_wheel_canvas")
                                    )
                                    // Gold pointer triangle at 12 o'clock (-90 deg)
                                    Canvas(modifier = Modifier.size(22.dp)) {
                                        val p = Path().apply {
                                            moveTo(size.width / 2f, size.height)
                                            lineTo(0f, 0f)
                                            lineTo(size.width, 0f)
                                            close()
                                        }
                                        drawPath(p, color = FfGoldBright)
                                        drawPath(p, color = Color(0xFF14110B), style = Stroke(width = 2.2f))
                                    }
                                }
                            }

                            // Right: Spin Status Card + Tiers + Spin CTA
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(FfGlassDark)
                                    .border(0.8.dp, FfGlassBorder, RoundedCornerShape(6.dp))
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = strings.fortuneWheelTitle,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = FfGoldBright,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = if (language == AppLanguage.AR)
                                            "تدوير مجاني مرة واحدة يومياً لربح عملات ذهبية ونقاط خبرة إضافية."
                                        else
                                            "One free daily tactical spin for Gold Coins & bonus XP.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )

                                    lastWonSlice?.let { won ->
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(SquadEmerald.copy(alpha = 0.18f))
                                                .border(1.dp, SquadEmerald, RoundedCornerShape(4.dp))
                                                .padding(horizontal = 10.dp, vertical = 7.dp)
                                                .testTag("wheel_result_banner")
                                        ) {
                                            Image(bitmap = atlas.coin.bitmap, contentDescription = null, modifier = Modifier.size(22.dp))
                                            Text(
                                                text = "${strings.wheelWonPrefix} +${won.coins} ${strings.coinsLabel} • +${won.xp} ${strings.xpLabel}",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = FfGoldBright,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }
                                }

                                // Prize summary pills
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(75, 200, 600, 1000).forEach { prize ->
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(Color(0x99121622))
                                                .border(0.6.dp, if (prize >= 600) FfGoldPrimary else FfGlassBorder, RoundedCornerShape(4.dp))
                                                .padding(vertical = 5.dp)
                                        ) {
                                            Text(
                                                text = "$prize",
                                                fontSize = 11.sp,
                                                color = if (prize >= 600) FfGoldBright else Color.White,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }
                                }

                                if (alreadySpunToday && lastWonSlice == null) {
                                    FfSteelSecondaryButton(
                                        text = strings.wheelSpunToday,
                                        icon = Icons.Default.CheckCircle,
                                        enabled = false,
                                        height = 48.dp,
                                        onClick = {},
                                        modifier = Modifier.fillMaxWidth().testTag("spin_wheel_button")
                                    )
                                } else {
                                    val canSpin = !alreadySpunToday && !isSpinning
                                    if (canSpin) {
                                        FfGoldActionButton(
                                            text = strings.spinWheelBtn,
                                            icon = Icons.Default.TrackChanges,
                                            height = 50.dp,
                                            onClick = {
                                                if (!isSpinning && !alreadySpunToday) {
                                                    isSpinning = true
                                                    wheelScope.launch {
                                                        val sliceIndex = pickWeightedSliceIndex()
                                                        val sliceCount = FORTUNE_WHEEL_SLICES.size
                                                        val sliceAngle = 360f / sliceCount
                                                        // Pointer is at -90 deg (12 o'clock). Target slice center = sliceIndex * sliceAngle + sliceAngle/2
                                                        val targetMod = (360f - (sliceIndex * sliceAngle + sliceAngle * 0.5f) - 90f) % 360f
                                                        val normalizedTarget = if (targetMod < 0f) targetMod + 360f else targetMod
                                                        val curMod = ((wheelRotation.value % 360f) + 360f) % 360f
                                                        val delta = ((normalizedTarget - curMod) + 360f) % 360f
                                                        val targetRot = wheelRotation.value + 360f * 5f + delta
                                                        wheelRotation.animateTo(
                                                            targetValue = targetRot,
                                                            animationSpec = tween(
                                                                durationMillis = 3200,
                                                                easing = CubicBezierEasing(0.14f, 0.85f, 0.22f, 1f)
                                                            )
                                                        )
                                                        val chosen = FORTUNE_WHEEL_SLICES[sliceIndex]
                                                        lastWonSlice = chosen
                                                        onSpinWheel(chosen.coins, chosen.xp)
                                                        isSpinning = false
                                                    }
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth().testTag("spin_wheel_button")
                                        )
                                    } else {
                                        FfSteelSecondaryButton(
                                            text = if (isSpinning) "..." else strings.wheelSpunToday,
                                            icon = Icons.Default.CheckCircle,
                                            enabled = false,
                                            height = 48.dp,
                                            onClick = {},
                                            modifier = Modifier.fillMaxWidth().testTag("spin_wheel_button")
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
}

private fun pickWeightedSliceIndex(): Int {
    val weights = intArrayOf(22, 18, 20, 12, 14, 7, 5, 2)
    val total = weights.sum()
    var r = Random.nextInt(total)
    for (i in weights.indices) {
        r -= weights[i]
        if (r < 0) return i
    }
    return 0
}

@Composable
private fun WarFortuneWheelCanvas(
    slices: List<WheelSlice>,
    rotationDeg: Float,
    modifier: Modifier = Modifier
) {
    val labelPaint = remember {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = android.graphics.Paint.Align.CENTER
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }
    }
    Canvas(modifier = modifier) {
        val diam = size.minDimension
        val radius = diam / 2f
        val center = Offset(size.width / 2f, size.height / 2f)
        val topLeft = Offset(center.x - radius, center.y - radius)
        val wheelSize = Size(diam, diam)
        val sweep = 360f / slices.size

        // Outer metallic ring
        drawCircle(color = FfGoldPrimary, radius = radius, center = center)

        val innerR = radius - 6.dp.toPx()
        val innerTopLeft = Offset(center.x - innerR, center.y - innerR)
        val innerSize = Size(innerR * 2f, innerR * 2f)

        rotate(degrees = rotationDeg, pivot = center) {
            slices.forEachIndexed { idx, slice ->
                val startAngle = idx * sweep
                drawArc(
                    color = slice.color,
                    startAngle = startAngle,
                    sweepAngle = sweep,
                    useCenter = true,
                    topLeft = innerTopLeft,
                    size = innerSize
                )
                drawArc(
                    color = FfGoldPrimary.copy(alpha = 0.6f),
                    startAngle = startAngle,
                    sweepAngle = sweep,
                    useCenter = true,
                    topLeft = innerTopLeft,
                    size = innerSize,
                    style = Stroke(width = 2.2f)
                )

                val midRad = ((startAngle + sweep * 0.5f) * PI / 180.0).toFloat()
                val tx = center.x + cos(midRad) * (innerR * 0.64f)
                val ty = center.y + sin(midRad) * (innerR * 0.64f)
                labelPaint.color = if (slice.coins >= 600) android.graphics.Color.rgb(255, 222, 92) else android.graphics.Color.WHITE
                labelPaint.textSize = (diam * 0.082f).coerceIn(18f, 34f)
                drawContext.canvas.nativeCanvas.drawText("${slice.coins}", tx, ty + labelPaint.textSize * 0.35f, labelPaint)
            }
        }

        // Rim studs
        for (i in 0 until slices.size) {
            val a = ((i * sweep + rotationDeg) * PI / 180.0).toFloat()
            val sx = center.x + cos(a) * (radius - 3.dp.toPx())
            val sy = center.y + sin(a) * (radius - 3.dp.toPx())
            drawCircle(color = Color.White, radius = 2.6.dp.toPx(), center = Offset(sx, sy))
        }

        // Center hub
        drawCircle(color = ObsidianNight, radius = radius * 0.22f, center = center)
        drawCircle(color = FfGoldBright, radius = radius * 0.22f, center = center, style = Stroke(width = 3.dp.toPx()))
        drawCircle(color = FfGoldPrimary, radius = radius * 0.09f, center = center)
    }
}
