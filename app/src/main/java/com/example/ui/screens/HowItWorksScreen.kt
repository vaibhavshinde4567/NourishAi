package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.LocalDining
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.EditorialSectionHeader
import com.example.ui.components.HairlineDivider
import com.example.ui.components.HairlineLedgerContainer
import com.example.ui.components.HolographicAiBadgeOrb
import com.example.ui.components.LiveMotionBeacon
import com.example.ui.components.NourishAmbientBackdrop
import com.example.ui.components.TonalBentoTile
import com.example.ui.theme.NourishCard
import com.example.ui.theme.NourishDarkText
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
import com.example.ui.theme.NourishSaffron
import com.example.ui.theme.NourishMotionSection
import com.example.ui.theme.pressScale

@Composable
fun HowItWorksScreen(
    onNavigate: (String) -> Unit
) {
    var showDemoModal by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 112.dp)
        ) {
            // Top Editorial Utility Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { onNavigate("home") },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(NourishCard)
                        .border(0.75.dp, NourishLine, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = NourishOat,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LiveMotionBeacon(color = NourishSaffron, size = 5.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "NOURISH AI GUIDE",
                            color = NourishSaffron,
                            style = NourishEditorialEyebrow
                        )
                    }
                    Text(
                        text = "How It Works",
                        color = NourishOat,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                HolographicAiBadgeOrb(size = 24.dp, isAnimated = true)
            }

            // Editorial Hero
            NourishMotionSection(delayMillis = 20) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                EditorialSectionHeader(
                    eyebrow = "YOUR JOURNEY TO BETTER HEALTH",
                    title = "How It Works?",
                    subtitle = "A simple, intelligent and personalised way to eat healthier, live better and reach your wellness goals.",
                    eyebrowColor = NourishNeonMint
                )

                Spacer(modifier = Modifier.height(18.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    val startInteraction = remember { MutableInteractionSource() }
                    Button(
                        onClick = { onNavigate("onboarding") },
                        interactionSource = startInteraction,
                        shape = RoundedCornerShape(99.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NourishNeonMint, contentColor = NourishDarkText),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .pressScale(startInteraction)
                    ) {
                        Text("Start Your Journey", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(14.dp))
                    }

                    val demoInteraction = remember { MutableInteractionSource() }
                    Button(
                        onClick = { showDemoModal = true },
                        interactionSource = demoInteraction,
                        shape = RoundedCornerShape(99.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NourishCard, contentColor = NourishOat),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .pressScale(demoInteraction)
                            .border(0.75.dp, NourishLine, RoundedCornerShape(99.dp))
                    ) {
                        Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp), tint = NourishMint)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Watch Demo", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // 5 Simple Steps inside HairlineLedgerContainer
            NourishMotionSection(delayMillis = 60) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                Text(
                    text = "YOUR WELLNESS JOURNEY IN 5 STEPS",
                    color = NourishMint,
                    style = NourishEditorialEyebrow
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Everything connects seamlessly from profile to progress",
                    color = NourishMuted,
                    fontSize = 12.sp
                )

                Spacer(modifier = Modifier.height(14.dp))

                HairlineLedgerContainer(cornerRadius = 20.dp) {
                    StepLedgerRow(
                        number = "01",
                        icon = Icons.Default.Person,
                        title = "Create Your Profile",
                        description = "Tell us about yourself — your goals, diet, lifestyle, and preferences.",
                        highlightColor = NourishMint
                    )
                    HairlineDivider()
                    StepLedgerRow(
                        number = "02",
                        icon = Icons.Default.Restaurant,
                        title = "Track Your Food",
                        description = "Log meals manually, scan your plate using AI vision, or speak your meal.",
                        highlightColor = NourishPapaya
                    )
                    HairlineDivider()
                    StepLedgerRow(
                        number = "03",
                        icon = Icons.Default.Lightbulb,
                        title = "Get Smart Insights",
                        description = "Discover personalised recommendations, macro balance, and clinical notes.",
                        highlightColor = NourishNeonMint
                    )
                    HairlineDivider()
                    StepLedgerRow(
                        number = "04",
                        icon = Icons.Default.DirectionsWalk,
                        title = "Improve Your Lifestyle",
                        description = "Track activity, Health Connect steps, hydration, and sleep in one place.",
                        highlightColor = NourishElectricTeal
                    )
                    HairlineDivider()
                    StepLedgerRow(
                        number = "05",
                        icon = Icons.Default.EmojiEvents,
                        title = "Achieve Your Goals",
                        description = "See real progress over time and reach sustainable health milestones.",
                        highlightColor = NourishGold
                    )
                }
            }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // The Power Behind Nourish AI
            NourishMotionSection(delayMillis = 100) {
            TonalBentoTile(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                surfaceColor = NourishForestSlab,
                borderColor = NourishElectricTeal.copy(alpha = 0.28f),
                cornerRadius = 24.dp,
                contentPadding = PaddingValues(20.dp)
            ) {
                Column {
                    Text("THE POWER BEHIND NOURISH AI", color = NourishNeonMint, style = NourishEditorialEyebrow)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "A Smarter, Healthier You",
                        color = NourishOat,
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "An all-in-one ecosystem to support your health journey with clinical AI precision.",
                        color = NourishMuted,
                        fontSize = 13.sp,
                        lineHeight = 19.sp
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    FeatureItemRow(icon = Icons.Default.ChatBubble, title = "Nutri AI", desc = "Your personal nutrition assistant available 24/7", color = NourishNeonMint)
                    FeatureItemRow(icon = Icons.Default.LocalDining, title = "Health Dashboard", desc = "Track calories, macros and biomarkers in real-time", color = NourishElectricTeal)
                    FeatureItemRow(icon = Icons.Default.CameraAlt, title = "Food Scanner", desc = "Know what you eat instantly with camera AI", color = NourishMint)
                    FeatureItemRow(icon = Icons.Default.Spa, title = "Meal Planner", desc = "Plan nutritious, personalized meals with ease", color = NourishPapaya)

                    Spacer(modifier = Modifier.height(16.dp))

                    val exploreInteraction = remember { MutableInteractionSource() }
                    Button(
                        onClick = { onNavigate("dashboard") },
                        interactionSource = exploreInteraction,
                        shape = RoundedCornerShape(99.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NourishNeonMint, contentColor = NourishDarkText),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .pressScale(exploreInteraction)
                    ) {
                        Text("Explore Features", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // A Smarter Way to Live Healthy (4 Pillars)
            NourishMotionSection(delayMillis = 130) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                Text(
                    text = "A Smarter Way to Live Healthy",
                    color = NourishOat,
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = "Everything you need for a balanced and nutritious life",
                    color = NourishMuted,
                    fontSize = 12.sp
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    PillarCard(title = "Better Nutrition", desc = "Make healthier choices with AI guidance", icon = "🥗", modifier = Modifier.weight(1f)) { onNavigate("tracker") }
                    PillarCard(title = "Stay Active", desc = "Track workouts and hit fitness goals", icon = "🏃", modifier = Modifier.weight(1f)) { onNavigate("health") }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    PillarCard(title = "Sleep Better", desc = "Understand rest and routine", icon = "🌙", modifier = Modifier.weight(1f)) { onNavigate("trends") }
                    PillarCard(title = "Live Healthier", desc = "Achieve lasting balance with Nourish AI", icon = "🌱", modifier = Modifier.weight(1f)) { onNavigate("care") }
                }
            }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Bottom CTA Slab
            TonalBentoTile(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                surfaceColor = NourishForestSlab,
                borderColor = NourishNeonMint.copy(alpha = 0.28f),
                cornerRadius = 22.dp,
                contentPadding = PaddingValues(20.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Ready to take control of your health?",
                        color = NourishOat,
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Join thousands who are already living healthier with Nourish AI.",
                        color = NourishMuted,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    val getStartedInteraction = remember { MutableInteractionSource() }
                    Button(
                        onClick = { onNavigate("onboarding") },
                        interactionSource = getStartedInteraction,
                        shape = RoundedCornerShape(99.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NourishNeonMint, contentColor = NourishDarkText),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .pressScale(getStartedInteraction)
                    ) {
                        Text("Get Started Free", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }
    }

    if (showDemoModal) {
        AlertDialog(
            onDismissRequest = { showDemoModal = false },
            containerColor = NourishDeep2,
            title = { Text("Nourish AI Interactive Demo", color = NourishOat, style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Here's how your daily rhythm works:", color = NourishMuted, fontSize = 12.sp)
                    Text("1. Morning check-in records your fasting blood sugar & BP.", color = NourishOat, fontSize = 12.sp)
                    Text("2. The AI Diet Planner drafts your meals respecting your condition.", color = NourishOat, fontSize = 12.sp)
                    Text("3. Snap your plate with AI Food Scanner for instant calorie breakdown.", color = NourishOat, fontSize = 12.sp)
                    Text("4. Steps & hydration sync in real-time with Health Connect.", color = NourishOat, fontSize = 12.sp)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDemoModal = false
                        onNavigate("dashboard")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NourishNeonMint, contentColor = NourishDarkText),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Try it on Dashboard", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDemoModal = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Close", color = NourishMuted)
                }
            }
        )
    }
}

@Composable
private fun StepLedgerRow(
    number: String,
    icon: ImageVector,
    title: String,
    description: String,
    highlightColor: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(highlightColor.copy(alpha = 0.14f))
                .border(0.75.dp, highlightColor.copy(alpha = 0.35f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = highlightColor, modifier = Modifier.size(18.dp))
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "$number • ",
                    color = highlightColor,
                    style = NourishMonoMetric.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold)
                )
                Text(title, color = NourishOat, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(description, color = NourishMuted, fontSize = 11.sp, lineHeight = 16.sp)
        }
    }
}

@Composable
fun FeatureItemRow(
    icon: ImageVector,
    title: String,
    desc: String,
    color: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(color.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(title, color = NourishOat, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Text(desc, color = NourishMuted, fontSize = 11.sp)
        }
    }
}

@Composable
fun PillarCard(
    title: String,
    desc: String,
    icon: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    TonalBentoTile(
        modifier = modifier,
        surfaceColor = NourishCard,
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(14.dp),
        onClick = onClick
    ) {
        Column {
            Text(icon, fontSize = 24.sp)
            Spacer(modifier = Modifier.height(6.dp))
            Text(title, color = NourishOat, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(2.dp))
            Text(desc, color = NourishMuted, fontSize = 10.sp, lineHeight = 14.sp)
        }
    }
}
