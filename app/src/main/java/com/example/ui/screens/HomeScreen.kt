package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalDining
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.HealthyRecipe
import com.example.data.model.HealthyRecipesData
import com.example.ui.components.AnimatedGradientBarChart
import com.example.ui.components.EditorialHeroFrame
import com.example.ui.components.EditorialSectionHeader
import com.example.ui.components.HairlineDivider
import com.example.ui.components.HairlineLedgerContainer
import com.example.ui.components.HolographicAiBadgeOrb
import com.example.ui.components.LiveMotionBeacon
import com.example.ui.components.NourishAmbientBackdrop
import com.example.ui.components.TonalBentoTile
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
import com.example.ui.theme.NourishViolet
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.ui.theme.NourishMotion
import com.example.ui.theme.NourishMotionSection
import com.example.ui.theme.aiGlowCard
import com.example.ui.theme.bouncyClickable
import com.example.ui.theme.rememberAnimatedInt
import com.example.ui.theme.rememberBreathingScale
import com.example.ui.theme.rememberReducedMotionEnabled
import com.example.util.FoodImageHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

@Composable
fun HomeScreen(
    onNavigate: (String) -> Unit
) {
    val scrollState = rememberScrollState()

    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .verticalScroll(scrollState)
                .padding(bottom = 114.dp)
        ) {
            // 1. Magazine Cover Hero Band (Full-Width Photographic Framing + Overlapping Typography)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(352.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_kitchen_cover),
                    contentDescription = "Whole food culinary nourishment spread",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to NourishDeep.copy(alpha = 0.40f),
                                0.35f to NourishDeep.copy(alpha = 0.52f),
                                0.78f to NourishDeep.copy(alpha = 0.92f),
                                1.0f to NourishDeep
                            )
                        )
                )

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp)
                ) {
                    Text(
                        text = "VOL. I · PERSONAL NUTRITION JOURNAL",
                        color = NourishGold,
                        style = NourishEditorialEyebrow
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Feel good in\nyour everyday.",
                        color = NourishOat,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 40.sp,
                            lineHeight = 44.sp
                        )
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "A healthier you isn't a finish line. It's a thousand small choices—with a plan that finally fits your life.",
                        color = NourishOat.copy(alpha = 0.84f),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(18.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = { onNavigate("planner") },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.Transparent,
                                contentColor = NourishDarkText
                            ),
                            contentPadding = PaddingValues(horizontal = 18.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .clip(CircleShape)
                                .background(Brush.horizontalGradient(listOf(NourishMint, NourishNeonMint)))
                                .testTag("hero_build_plan_button")
                        ) {
                            Text("Build my plan", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        Button(
                            onClick = { onNavigate("coach") },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NourishDeep2.copy(alpha = 0.90f),
                                contentColor = NourishMint
                            ),
                            contentPadding = PaddingValues(horizontal = 18.dp),
                            modifier = Modifier
                                .height(50.dp)
                                .border(0.75.dp, NourishMint.copy(alpha = 0.42f), CircleShape)
                                .testTag("hero_ask_nutri_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ChatBubble,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Ask Nutri", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 2. Continuous Editorial Healthy Kitchen Runway
            NourishMotionSection(delayMillis = 20) {
                ContinuousHealthyKitchenCarousel(onNavigate = onNavigate)
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                Spacer(modifier = Modifier.height(24.dp))

                // 3. Studio AI Companion Band (Only AI card uses restrained cyan-violet rim light)
                NourishMotionSection(delayMillis = 50) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aiGlowCard(shape = RoundedCornerShape(22.dp))
                            .bouncyClickable { onNavigate("coach") }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                    Box(contentAlignment = Alignment.BottomEnd) {
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .border(0.75.dp, NourishElectricTeal.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_nutri_robot_chef),
                                contentDescription = "Nutri Robot",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        }
                        HolographicAiBadgeOrb(size = 20.dp)
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Meet Nutri AI",
                                color = NourishOat,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(NourishViolet.copy(alpha = 0.18f))
                                    .border(0.75.dp, NourishElectricTeal.copy(alpha = 0.42f), CircleShape)
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "STUDIO AI",
                                    color = NourishElectricTeal,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "24/7 nutrition companion. Ask questions, ground claims with clinical sources, or talk live.",
                            color = NourishMuted,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = null,
                        tint = NourishElectricTeal
                    )
                }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // 4. Matte Forest Slab: Weekly Rhythm Telemetry Band
                TonalBentoTile(
                    modifier = Modifier.fillMaxWidth(),
                    surfaceColor = NourishForestSlab,
                    borderColor = NourishNeonMint.copy(alpha = 0.22f),
                    contentPadding = PaddingValues(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                LiveMotionBeacon(color = NourishNeonMint, size = 5.dp)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "WEEKLY RHYTHM",
                                    color = NourishMint,
                                    style = NourishEditorialEyebrow
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = "+18",
                                    color = NourishOat,
                                    style = NourishMonoMetric.copy(fontSize = 36.sp, fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = "%",
                                    color = NourishNeonMint,
                                    style = NourishMonoMetric.copy(fontSize = 18.sp),
                                    modifier = Modifier.padding(bottom = 5.dp, start = 2.dp)
                                )
                            }
                            Text(
                                text = "Habit consistency delta",
                                color = NourishMuted,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Box(modifier = Modifier.width(154.dp)) {
                            AnimatedGradientBarChart(
                                values = listOf(0.35f, 0.60f, 0.45f, 0.85f, 0.65f, 1.0f, 0.78f),
                                labels = listOf("M", "T", "W", "T", "F", "S", "S"),
                                activeIndex = 5,
                                primaryColor = NourishNeonMint,
                                secondaryColor = NourishElectricTeal,
                                barHeight = 56.dp
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // 5. Crisp Hairline Philosophy Strip (Zero bulky cards)
            HorizontalDivider(color = NourishLine, thickness = 0.75.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(NourishDeep2.copy(alpha = 0.55f))
                    .padding(vertical = 13.dp, horizontal = 14.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "PERSONALISED", color = NourishMint, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Text(text = "·", color = NourishGold, fontSize = 12.sp)
                Text(text = "GENTLE HABITS", color = NourishMint, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Text(text = "·", color = NourishElectricTeal, fontSize = 12.sp)
                Text(text = "AI COACHING", color = NourishMint, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Text(text = "·", color = NourishNeonMint, fontSize = 12.sp)
                Text(text = "ZERO PRESSURE", color = NourishMint, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            }
            HorizontalDivider(color = NourishLine, thickness = 0.75.dp)

            Spacer(modifier = Modifier.height(26.dp))

            // 6. Asymmetric Workspace Bento (Varied Grid Sizes — No Identical Card Rows)
            NourishMotionSection(delayMillis = 80) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                ) {
                    EditorialSectionHeader(
                        eyebrow = "YOUR NOURISH WORKSPACE",
                        title = "Everything in one quiet place",
                        eyebrowColor = NourishGold
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                // Lead Editorial Photography Card for Food Scanner + Diary
                EditorialHeroFrame(
                    imageRes = R.drawable.img_plate_salmon_grain,
                    contentDescription = "Photo Plate Scanner and Food Diary",
                    height = 148.dp,
                    cornerRadius = 22.dp,
                    onClick = { onNavigate("scanner") }
                ) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "OPTICAL NUTRITION LENS",
                                color = NourishElectricTeal,
                                style = NourishEditorialEyebrow
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Photo Scanner",
                                color = NourishOat,
                                style = MaterialTheme.typography.headlineSmall
                            )
                            Text(
                                text = "Snap your meal for instant macro analysis",
                                color = NourishOat.copy(alpha = 0.78f),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        val scannerPulse = rememberBreathingScale(minScale = 0.95f, maxScale = 1.06f, durationMillis = 2200)
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .scale(scannerPulse)
                                .clip(CircleShape)
                                .background(NourishNeonMint),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.QrCodeScanner,
                                contentDescription = null,
                                tint = NourishDarkText,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Asymmetric 62% / 38% split row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DestinationCard(
                        modifier = Modifier.weight(1.35f),
                        icon = Icons.Default.LocalDining,
                        title = "Food Diary",
                        desc = "Daily intake & macro balance",
                        accentColor = NourishNeonMint,
                        surfaceColor = NourishForestSlab,
                        onClick = { onNavigate("tracker") }
                    )
                    DestinationCard(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Default.CalendarMonth,
                        title = "Meal Planner",
                        desc = "7-day flow",
                        accentColor = NourishGold,
                        surfaceColor = NourishCard,
                        onClick = { onNavigate("planner") }
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Asymmetric 42% / 58% split row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DestinationCard(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Default.ChatBubble,
                        title = "Ask Nutri",
                        desc = "Live guidance",
                        accentColor = NourishElectricTeal,
                        surfaceColor = NourishCard,
                        onClick = { onNavigate("coach") }
                    )
                    DestinationCard(
                        modifier = Modifier.weight(1.35f),
                        icon = Icons.Default.Favorite,
                        title = "Health Monitor",
                        desc = "Hydration, steps & biometrics",
                        accentColor = NourishPapaya,
                        surfaceColor = NourishCard,
                        onClick = { onNavigate("health") }
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Compact Full-Width Ledger Bar for Food Explorer
                TonalBentoTile(
                    modifier = Modifier.fillMaxWidth(),
                    surfaceColor = NourishDeep2,
                    borderColor = NourishLine,
                    cornerRadius = 18.dp,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    onClick = { onNavigate("explore") }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Spa,
                                contentDescription = null,
                                tint = NourishMint,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Food Explorer",
                                    color = NourishOat,
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Search clinical nutrients, low-GI ingredients & minerals",
                                    color = NourishMuted,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = null,
                            tint = NourishMuted
                        )
                    }
                }
            }
            }

            Spacer(modifier = Modifier.height(32.dp))

            // 7. Editorial Numbered Timeline: The Nourish Method (Zero nested cards!)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                EditorialSectionHeader(
                    eyebrow = "THE NOURISH METHOD",
                    title = "Your body has a rhythm.\nYour plan should, too.",
                    eyebrowColor = NourishGold
                )

                Spacer(modifier = Modifier.height(16.dp))

                HairlineLedgerContainer(backgroundColor = NourishCard) {
                    MethodStepRow(
                        number = "01",
                        eyebrow = "UNDERSTAND",
                        title = "Start with your real life",
                        desc = "Your food preferences, culture, schedule, budget and goals shape the starting point."
                    )
                    HairlineDivider()
                    MethodStepRow(
                        number = "02",
                        eyebrow = "NOURISH",
                        title = "Make the next choice easier",
                        desc = "Build flexible meals and track them in seconds by text, photo estimate, or search."
                    )
                    HairlineDivider()
                    MethodStepRow(
                        number = "03",
                        eyebrow = "LEARN",
                        title = "Notice what helps you thrive",
                        desc = "See trends across food, water, sleep and mood without turning a day into a verdict."
                    )
                    HairlineDivider()
                    MethodStepRow(
                        number = "04",
                        eyebrow = "CONNECT",
                        title = "Get guidance when it matters",
                        desc = "Ask Nutri for science-backed diet clarity, or prepare questions for human professionals."
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            // 8. Editorial Hairline FAQ Accordion
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                EditorialSectionHeader(
                    eyebrow = "COMMON QUESTIONS",
                    title = "Everything you need to know",
                    eyebrowColor = NourishGold
                )

                Spacer(modifier = Modifier.height(14.dp))

                HorizontalDivider(color = NourishLine, thickness = 0.75.dp)
                FaqItem(
                    question = "Is Nourish AI a strict diet app?",
                    answer = "No. It is designed around flexible habits, satisfying meals and progress over time—not punishment or perfect streaks."
                )
                HorizontalDivider(color = NourishLine, thickness = 0.75.dp)
                FaqItem(
                    question = "Can I speak to a real dietitian?",
                    answer = "The product is designed to support clinician discovery and booking. Consultations will be offered when verified professionals and availability are connected."
                )
                HorizontalDivider(color = NourishLine, thickness = 0.75.dp)
                FaqItem(
                    question = "Are food photo estimates exact?",
                    answer = "No. Photo-based nutrition estimates are approximate. You review the food and portions before anything is saved into your personal diary."
                )
                HorizontalDivider(color = NourishLine, thickness = 0.75.dp)
                FaqItem(
                    question = "Can I use it with a medical condition?",
                    answer = "Nourish AI is educational and is not a substitute for medical care. Medication, pregnancy, diabetes treatment and complex dietary needs should be discussed with a qualified clinician."
                )
                HorizontalDivider(color = NourishLine, thickness = 0.75.dp)
            }
        }
    }
}

@Composable
private fun ContinuousHealthyKitchenCarousel(
    onNavigate: (String) -> Unit
) {
    val recipes = remember { HealthyRecipesData.recipes.take(12) }
    if (recipes.isEmpty()) return

    val reducedMotion = rememberReducedMotionEnabled()
    val loopMultiplier = 20
    val startIndex = remember(recipes.size) { recipes.size * (loopMultiplier / 2) }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = startIndex)
    val isDragged by listState.interactionSource.collectIsDraggedAsState()

    LaunchedEffect(reducedMotion, isDragged) {
        if (!reducedMotion && !isDragged) {
            while (isActive) {
                if (!listState.isScrollInProgress) {
                    val scrolled = listState.scrollBy(1.35f)
                    if (scrolled == 0f || listState.firstVisibleItemIndex >= recipes.size * (loopMultiplier - 2)) {
                        listState.scrollToItem(startIndex)
                    }
                }
                delay(24L)
            }
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column {
                Text(
                    text = "HEALTHY KITCHEN SHOWCASE",
                    color = NourishNeonMint,
                    style = NourishEditorialEyebrow
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "Therapeutic Culinary Library",
                    color = NourishOat,
                    style = MaterialTheme.typography.headlineMedium
                )
            }
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(NourishCard)
                    .border(0.75.dp, NourishLine, CircleShape)
                    .bouncyClickable { onNavigate("recipes") }
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Restaurant,
                    contentDescription = null,
                    tint = NourishMint,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "Explore All",
                    color = NourishMint,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        LazyRow(
            state = listState,
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(count = Int.MAX_VALUE) { index ->
                val recipe = recipes[index % recipes.size]
                HealthyCarouselTile(
                    recipe = recipe,
                    index = index,
                    onClick = { onNavigate("recipes") }
                )
            }
        }
    }
}

@Composable
private fun HealthyCarouselTile(
    recipe: HealthyRecipe,
    index: Int,
    onClick: () -> Unit
) {
    // Varied editorial proportions between portrait cards and wider cards
    val isPortrait = index % 2 == 0
    val cardWidth = if (isPortrait) 168.dp else 212.dp
    val accent = when (index % 3) {
        0 -> NourishNeonMint
        1 -> NourishGold
        else -> NourishPapaya
    }

    Box(
        modifier = Modifier
            .width(cardWidth)
            .height(204.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(NourishCard)
            .border(0.75.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(20.dp))
            .bouncyClickable(onClick = onClick)
    ) {
        val context = androidx.compose.ui.platform.LocalContext.current
        val fallbackRes = FoodImageHelper.resolveFoodFallbackDrawable(recipe.title, recipe.imageResId)
        val imageUrl = FoodImageHelper.resolveFoodImageUrl(recipe.title, recipe.imageUrl)
        coil.compose.AsyncImage(
            model = coil.request.ImageRequest.Builder(context)
                .data(imageUrl)
                .size(380, 420)
                .crossfade(false)
                .build(),
            placeholder = painterResource(id = fallbackRes),
            error = painterResource(id = fallbackRes),
            contentDescription = recipe.title,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.42f to NourishDeep.copy(alpha = 0.25f),
                        1.0f to NourishDeep.copy(alpha = 0.94f)
                    )
                )
        )
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp)
                .clip(CircleShape)
                .background(NourishDeep.copy(alpha = 0.80f))
                .border(0.75.dp, accent.copy(alpha = 0.45f), CircleShape)
                .padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
            Text(
                text = "${recipe.calories} kcal",
                color = accent,
                style = NourishMonoMetric.copy(fontSize = 10.sp)
            )
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Text(
                text = recipe.targetDisorder.uppercase(),
                color = accent,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = recipe.title,
                color = NourishOat,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun DestinationRow(
    icon1: ImageVector,
    title1: String,
    desc1: String,
    route1: String,
    accent1: Color = NourishNeonMint,
    icon2: ImageVector,
    title2: String,
    desc2: String,
    route2: String,
    accent2: Color = NourishMint,
    onNavigate: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        DestinationCard(
            modifier = Modifier.weight(1f),
            icon = icon1,
            title = title1,
            desc = desc1,
            accentColor = accent1,
            onClick = { onNavigate(route1) }
        )
        DestinationCard(
            modifier = Modifier.weight(1f),
            icon = icon2,
            title = title2,
            desc = desc2,
            accentColor = accent2,
            onClick = { onNavigate(route2) }
        )
    }
}

@Composable
fun DestinationCard(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    title: String,
    desc: String,
    accentColor: Color = NourishMint,
    surfaceColor: Color = NourishCard,
    onClick: () -> Unit
) {
    TonalBentoTile(
        modifier = modifier,
        surfaceColor = surfaceColor,
        borderColor = NourishLine,
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(16.dp),
        onClick = onClick
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(17.dp)
                    )
                }
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = NourishMuted,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = title,
                color = NourishOat,
                style = MaterialTheme.typography.titleSmall
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = desc,
                color = NourishMuted,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun MethodStepRow(
    number: String,
    eyebrow: String,
    title: String,
    desc: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = number,
            color = NourishGold,
            fontFamily = PlayfairDisplayFamily,
            fontSize = 24.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.width(38.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = eyebrow,
                color = NourishNeonMint,
                style = NourishEditorialEyebrow
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = title,
                color = NourishOat,
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = desc,
                color = NourishMuted,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
fun MethodStep(step: String, title: String, desc: String) {
    val parts = step.split("/").map { it.trim() }
    MethodStepRow(
        number = parts.getOrNull(0) ?: step,
        eyebrow = parts.getOrNull(1) ?: "",
        title = title,
        desc = desc
    )
}

@Composable
fun FaqItem(question: String, answer: String) {
    var expanded by remember { mutableStateOf(false) }
    val chevronColor by animateColorAsState(
        targetValue = if (expanded) NourishNeonMint else NourishMuted,
        animationSpec = tween(NourishMotion.StandardMs),
        label = "faq_chevron_color"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded }
            .padding(vertical = 15.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = question,
                color = NourishOat,
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = if (expanded) "Collapse answer" else "Expand answer",
                tint = chevronColor
            )
        }
        AnimatedVisibility(visible = expanded) {
            Column {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = answer,
                    color = NourishMuted,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}
