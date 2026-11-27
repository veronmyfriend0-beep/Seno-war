package com.example.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.data.GoogleSignInButton
import com.example.data.attemptAutoSignIn
import com.example.engine.SpriteAtlas
import com.example.i18n.AppLanguage
import com.example.i18n.SenoStrings
import com.example.ui.theme.ArmoredSurface
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CommandGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.TacticalSlate
import com.example.ui.theme.TextSecondary

@Composable
fun AuthScreen(
    atlas: SpriteAtlas,
    language: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = SenoStrings.forLang(language)
    var authError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        val cm = CredentialManager.create(context)
        attemptAutoSignIn(
            context = context,
            credentialManager = cm,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {},
            scope = scope
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianNight)
    ) {
        // Atmospheric uploaded desert sky background
        Image(
            bitmap = atlas.bg.bitmap,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.28f)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            ObsidianNight.copy(alpha = 0.92f),
                            TacticalSlate.copy(alpha = 0.72f),
                            ObsidianNight.copy(alpha = 0.94f)
                        )
                    )
                )
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left Hero Showcase: SEDO
            Box(
                modifier = Modifier
                    .weight(0.26f)
                    .fillMaxHeight(),
                contentAlignment = Alignment.BottomCenter
            ) {
                Image(
                    bitmap = atlas.sedoBig.bitmap,
                    contentDescription = strings.sedoName,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxHeight(0.88f)
                )
            }

            // Center Command Card
            Card(
                colors = CardDefaults.cardColors(containerColor = ArmoredSurface.copy(alpha = 0.94f)),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .weight(0.48f)
                    .border(1.5.dp, CommandGold.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Security,
                                contentDescription = null,
                                tint = CommandGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                strings.designedBy,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            AppLanguage.entries.forEach { lang ->
                                FilterChip(
                                    selected = language == lang,
                                    onClick = { onSelectLanguage(lang) },
                                    label = { Text(lang.label, style = MaterialTheme.typography.labelSmall) },
                                    leadingIcon = if (language == lang) {
                                        { Icon(Icons.Default.Language, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                    } else null,
                                    modifier = Modifier.testTag("auth_lang_${lang.code}")
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = strings.appTitle,
                        style = MaterialTheme.typography.displayLarge,
                        color = CommandGold,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = strings.tagline,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Spacer(Modifier.height(18.dp))

                    GoogleSignInButton(
                        label = strings.signInWithGoogle,
                        loadingLabel = strings.signingIn,
                        onAuthSuccess = {
                            authError = null
                            onAuthSuccess()
                        },
                        onAuthError = { msg -> authError = msg },
                        modifier = Modifier.fillMaxWidth()
                    )

                    authError?.let { err ->
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodyMedium,
                            color = CrimsonAlert
                        )
                    }

                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = strings.balancedNote,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }

            // Right Hero Showcase: MNO
            Box(
                modifier = Modifier
                    .weight(0.26f)
                    .fillMaxHeight(),
                contentAlignment = Alignment.BottomCenter
            ) {
                Image(
                    bitmap = atlas.mnoBig.bitmap,
                    contentDescription = strings.mnoName,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxHeight(0.88f)
                )
            }
        }
    }
}
