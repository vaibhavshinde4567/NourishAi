package com.example.ui.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.ui.theme.NourishCard
import com.example.ui.theme.NourishDarkText
import com.example.ui.theme.NourishDeep
import com.example.ui.theme.NourishDeep2
import com.example.ui.theme.NourishEditorialEyebrow
import com.example.ui.theme.NourishElectricTeal
import com.example.ui.theme.NourishForestSlab
import com.example.ui.theme.NourishGold
import com.example.ui.theme.NourishLine
import com.example.ui.theme.NourishMint
import com.example.ui.theme.NourishMonoMetric
import com.example.ui.theme.NourishMuted
import com.example.ui.theme.NourishNeonMint
import com.example.ui.theme.NourishOat
import com.example.ui.theme.NourishPapaya
import com.example.ui.theme.NourishWarmCoral
import com.example.ui.theme.rememberBreathingScale
import com.example.ui.theme.rememberFloatingOffset
import com.example.ui.theme.rememberGlowingAlpha

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val emblemBreath = rememberBreathingScale(minScale = 0.96f, maxScale = 1.05f, durationMillis = 2800)
    val emblemHaloAlpha = rememberGlowingAlpha(minAlpha = 0.40f, maxAlpha = 0.95f, durationMillis = 2400)
    val vignetteFloat = rememberFloatingOffset(amplitudeDp = 3f, durationMillis = 3600)

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = NourishDeep
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Top atmospheric dark-dining editorial backdrop fading smoothly into obsidian canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(410.dp)
                    .align(Alignment.TopCenter)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_editorial_auth_table),
                    contentDescription = "Artisan plated botanical nutrition spread",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to NourishDeep.copy(alpha = 0.35f),
                                0.45f to NourishDeep.copy(alpha = 0.55f),
                                0.82f to NourishDeep.copy(alpha = 0.94f),
                                1.0f to NourishDeep
                            )
                        )
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.systemBars)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier.widthIn(max = 520.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(modifier = Modifier.height(16.dp))

                    // Minimalist Brand Crest & Culinary Still-Life Framing
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .graphicsLayer {
                                        scaleX = emblemBreath
                                        scaleY = emblemBreath
                                    }
                                    .clip(CircleShape)
                                    .background(NourishForestSlab.copy(alpha = 0.90f))
                                    .border(1.dp, NourishNeonMint.copy(alpha = emblemHaloAlpha), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Spa,
                                    contentDescription = "Nourish emblem",
                                    tint = NourishNeonMint,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "NOURISH AI",
                                    color = NourishOat,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 2.2.sp
                                )
                                Text(
                                    text = "CLINICAL CULINARY STUDIO",
                                    color = NourishGold,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.4.sp
                                )
                            }
                        }

                        // Subtle floating framed culinary dish vignette pill
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .graphicsLayer {
                                    translationY = vignetteFloat.toPx()
                                }
                                .clip(CircleShape)
                                .border(0.75.dp, NourishGold.copy(alpha = emblemHaloAlpha * 0.65f), CircleShape)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_superfood_bowl),
                                contentDescription = "Whole food nourishment",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(132.dp))

                    // Editorial Eyebrow & Large Playfair Display Headline
                    Text(
                        text = "CLINICAL PRECISION · HUMAN-BACKED · PRIVATE",
                        color = NourishGold,
                        style = NourishEditorialEyebrow,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Feel good in\nyour everyday.",
                        color = NourishOat,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 40.sp,
                            lineHeight = 44.sp
                        ),
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "A healthier you isn't a finish line. It's a thousand quiet choices—guided by your encrypted nutrition journal and Nutri AI.",
                        color = NourishMuted,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )

                    Spacer(modifier = Modifier.height(28.dp))

                    // Minimalist Matte Obsidian Sign-In Panel
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(NourishCard.copy(alpha = 0.94f))
                            .border(0.75.dp, NourishLine, RoundedCornerShape(24.dp))
                            .padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "PRIVATE MEMBER ACCESS",
                            color = NourishMint,
                            style = NourishEditorialEyebrow
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = "Sign in to your personal studio",
                            color = NourishOat,
                            style = MaterialTheme.typography.headlineSmall,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = "Meals, hydration, sleep cadence, and clinical conversations sync safely to your Google account.",
                            color = NourishMuted,
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(20.dp))

                        Button(
                            onClick = {
                                isLoading = true
                                errorMessage = null
                                AuthManager.signInWithGoogle(
                                    context = context,
                                    credentialManager = credentialManager,
                                    scope = scope,
                                    onAuthSuccess = {
                                        isLoading = false
                                        onAuthSuccess()
                                    },
                                    onAuthError = { err ->
                                        isLoading = false
                                        errorMessage = err
                                    },
                                    onCancelled = {
                                        isLoading = false
                                    }
                                )
                            },
                            enabled = !isLoading,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.Transparent,
                                contentColor = NourishDarkText,
                                disabledContainerColor = Color.Transparent,
                                disabledContentColor = NourishDarkText
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(NourishMint, NourishNeonMint)
                                    )
                                )
                                .testTag("google_sign_in_button")
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    color = NourishDarkText,
                                    strokeWidth = 2.5.dp
                                )
                            } else {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Security,
                                        contentDescription = null,
                                        tint = NourishDarkText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "Continue with Google",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = NourishDarkText
                                    )
                                }
                            }
                        }

                        if (errorMessage != null) {
                            Spacer(modifier = Modifier.height(14.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(NourishWarmCoral.copy(alpha = 0.12f))
                                    .border(0.75.dp, NourishWarmCoral.copy(alpha = 0.40f), RoundedCornerShape(14.dp))
                                    .padding(12.dp)
                            ) {
                                Text(
                                    text = errorMessage ?: "",
                                    color = NourishWarmCoral,
                                    style = MaterialTheme.typography.bodySmall,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = NourishNeonMint,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Zero-trust privacy. Your health ledger belongs only to you.",
                                color = NourishMuted,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(22.dp))

                    // Hairline Architectural 3-Column Index Bar
                    HorizontalDivider(color = NourishLine, thickness = 0.75.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                            .padding(vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AuthIndexMetric(
                            value = "4 WAYS",
                            label = "TO LOG FOOD",
                            accentColor = NourishNeonMint,
                            modifier = Modifier.weight(1f)
                        )
                        VerticalDivider(
                            color = NourishLine,
                            thickness = 0.75.dp,
                            modifier = Modifier.fillMaxHeight()
                        )
                        AuthIndexMetric(
                            value = "7 DAYS",
                            label = "MEAL PLANNING",
                            accentColor = NourishGold,
                            modifier = Modifier.weight(1f)
                        )
                        VerticalDivider(
                            color = NourishLine,
                            thickness = 0.75.dp,
                            modifier = Modifier.fillMaxHeight()
                        )
                        AuthIndexMetric(
                            value = "24/7",
                            label = "NUTRI AI COACH",
                            accentColor = NourishElectricTeal,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    HorizontalDivider(color = NourishLine, thickness = 0.75.dp)
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun AuthIndexMetric(
    value: String,
    label: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            color = accentColor,
            style = NourishMonoMetric.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold)
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            color = NourishMuted,
            fontSize = 9.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.sp,
            textAlign = TextAlign.Center
        )
    }
}
