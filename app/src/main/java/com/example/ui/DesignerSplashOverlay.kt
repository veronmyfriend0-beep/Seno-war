package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.i18n.AppLanguage
import com.example.ui.theme.CommandGold
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.RajdhaniFontFamily
import kotlinx.coroutines.delay

/**
 * Animated 5-second non-blocking intro signature for SAYED GAD shown upon entering the Lobby.
 * Fades in with metallic gold shimmer + spring scale, then automatically disappears after 5 seconds.
 */
@Composable
fun DesignerSplashOverlay(
    language: AppLanguage,
    modifier: Modifier = Modifier
) {
    var hasShownOnce by rememberSaveable { mutableStateOf(false) }
    var visible by remember { mutableStateOf(false) }
    var revealed by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (!hasShownOnce) {
            hasShownOnce = true
            visible = true
            delay(80L)
            revealed = true
            delay(4320L)
            visible = false
        }
    }

    val scaleAnim by animateFloatAsState(
        targetValue = if (revealed) 1f else 0.86f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 260f),
        label = "designer_scale"
    )

    val shimmerTransition = rememberInfiniteTransition(label = "designer_shimmer")
    val shimmerOffset by shimmerTransition.animateFloat(
        initialValue = -320f,
        targetValue = 760f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_x"
    )

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(420, easing = FastOutSlowInEasing)) + scaleIn(initialScale = 0.90f, animationSpec = tween(450)),
        exit = fadeOut(tween(600, easing = FastOutSlowInEasing)) + scaleOut(targetScale = 1.06f, animationSpec = tween(600)),
        modifier = modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 60.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            val shimmerBrush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFFB4781A),
                    CommandGold,
                    Color(0xFFFFF7D6),
                    CommandGold,
                    Color(0xFFB4781A)
                ),
                start = Offset(shimmerOffset - 180f, 0f),
                end = Offset(shimmerOffset + 180f, 90f)
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .graphicsLayer {
                        scaleX = scaleAnim
                        scaleY = scaleAnim
                    }
                    .shadow(18.dp, RoundedCornerShape(22.dp), ambientColor = CommandGold, spotColor = CommandGold)
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                ObsidianNight.copy(alpha = 0.94f),
                                Color(0xFF161D2C).copy(alpha = 0.92f),
                                ObsidianNight.copy(alpha = 0.94f)
                            )
                        )
                    )
                    .border(
                        width = 1.6.dp,
                        brush = Brush.horizontalGradient(
                            listOf(
                                CommandGold.copy(alpha = 0.25f),
                                CommandGold,
                                Color(0xFFFFF4C2),
                                CommandGold,
                                CommandGold.copy(alpha = 0.25f)
                            )
                        ),
                        shape = RoundedCornerShape(22.dp)
                    )
                    .padding(horizontal = 24.dp, vertical = 14.dp)
                    .testTag("designer_sayed_gad_overlay")
            ) {
                AsyncDrawableImage(
                    resId = R.drawable.ic_seno_icon,
                    contentDescription = "SENO",
                    contentScale = ContentScale.Crop,
                    sampleSize = 2,
                    modifier = Modifier
                        .size(58.dp)
                        .clip(CircleShape)
                        .border(2.dp, CommandGold, CircleShape)
                )

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(28.dp)
                                .height(2.dp)
                                .background(Brush.horizontalGradient(listOf(Color.Transparent, CommandGold)))
                        )
                        Text(
                            text = if (language == AppLanguage.AR) "إبداع وتصميم" else "DESIGNED BY",
                            style = MaterialTheme.typography.labelMedium.copy(
                                letterSpacing = 3.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = CyberCyan
                        )
                        Box(
                            modifier = Modifier
                                .width(28.dp)
                                .height(2.dp)
                                .background(Brush.horizontalGradient(listOf(CommandGold, Color.Transparent)))
                        )
                    }

                    Spacer(Modifier.height(3.dp))

                    Text(
                        text = "SAYED GAD",
                        style = TextStyle(
                            fontFamily = RajdhaniFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 30.sp,
                            letterSpacing = 4.sp,
                            brush = shimmerBrush,
                            shadow = Shadow(
                                color = CommandGold.copy(alpha = 0.65f),
                                offset = Offset(0f, 2f),
                                blurRadius = 16f
                            )
                        )
                    )
                }
            }
        }
    }
}
