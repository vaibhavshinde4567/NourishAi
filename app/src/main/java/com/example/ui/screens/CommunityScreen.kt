package com.example.ui.screens

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.MealPlan
import com.example.data.repository.NourishRepository
import com.example.ui.components.EditorialSectionHeader
import com.example.ui.components.HairlineDivider
import com.example.ui.components.HairlineLedgerContainer
import com.example.ui.components.LiveMotionBeacon
import com.example.ui.components.NourishAmbientBackdrop
import com.example.ui.components.TonalBentoTile
import com.example.ui.theme.NourishCard
import com.example.ui.theme.NourishDarkText
import com.example.ui.theme.NourishDeep
import com.example.ui.theme.NourishDeep2
import com.example.ui.theme.NourishEditorialEyebrow
import com.example.ui.theme.NourishForestSlab
import com.example.ui.theme.NourishGold
import com.example.ui.theme.NourishLine
import com.example.ui.theme.NourishMint
import com.example.ui.theme.NourishMonoMetric
import com.example.ui.theme.NourishMotion
import com.example.ui.theme.NourishMotionSection
import com.example.ui.theme.NourishMuted
import com.example.ui.theme.NourishNeonMint
import com.example.ui.theme.NourishOat
import com.example.ui.theme.NourishPapaya
import com.example.ui.theme.NourishSaffron
import com.example.ui.theme.bouncyClickable
import com.example.ui.theme.pressScale
import com.example.ui.theme.rememberAnimatedProgress
import com.example.ui.theme.rememberReducedMotionEnabled
import com.example.util.DateUtils
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

private const val COMMUNITY_PREFS = "nourish_community_prefs"
private const val KEY_GROCERY_ITEMS = "grocery_items_json"
private const val KEY_WEEKLY_BUDGET = "weekly_budget_inr"
private const val KEY_JOINED_CHALLENGES = "joined_challenge_ids"
private const val KEY_FAMILY_MEMBERS = "family_members_json"

data class GroceryItem(
    val name: String,
    val quantity: String,
    val category: String,
    val isChecked: Boolean,
    val estimatedCostInr: Int = 140
)

data class ChallengeItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val targetRoute: String,
    val progress: Float,
    val joined: Boolean
)

data class FamilyMemberProfile(
    val id: String,
    val name: String,
    val dietPreference: String,
    val calorieGoal: Int,
    val restriction: String
)

@Composable
fun CommunityScreen(
    repository: NourishRepository,
    onNavigate: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences(COMMUNITY_PREFS, Context.MODE_PRIVATE) }
    val currentUserName = remember {
        Firebase.auth.currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "Member"
    }

    val recentLogs by repository.observeRecentDailyLogs(14).collectAsState(initial = emptyList())
    val recentMeals by repository.observeRecentMeals(30).collectAsState(initial = emptyList())
    val userProfile by repository.observeUserProfile().collectAsState(initial = null)
    val savedMealPlans by repository.observeMealPlans().collectAsState(initial = emptyList())

    var selectedTab by remember { mutableStateOf("Challenges") }

    // Real personal wellness telemetry derived from Firestore history
    val waterTargetMl = userProfile?.dailyWaterTargetMl ?: 2500L
    val stepTarget = 8000L
    val activeStreakDays = remember(recentLogs) {
        recentLogs.count { it.steps >= 3000L || it.waterMl >= 1000L || it.sleepHours >= 6.0 }
    }
    val hydrationHitDays = remember(recentLogs, waterTargetMl) {
        recentLogs.count { it.waterMl >= waterTargetMl }
    }
    val stepHitDays = remember(recentLogs) {
        recentLogs.count { it.steps >= stepTarget }
    }
    val averageSteps = remember(recentLogs) {
        if (recentLogs.isEmpty()) 0L else recentLogs.sumOf { it.steps } / recentLogs.size
    }
    val wellnessPoints = remember(recentMeals, recentLogs, hydrationHitDays, stepHitDays) {
        (recentMeals.size * 25) + (hydrationHitDays * 60) + (stepHitDays * 80) + (recentLogs.count { it.sleepHours >= 7.0 } * 50)
    }

    var joinedChallengeIds by remember {
        mutableStateOf(
            prefs.getStringSet(KEY_JOINED_CHALLENGES, setOf("whole_food_reset", "hydration_master"))
                ?.toSet() ?: setOf("whole_food_reset", "hydration_master")
        )
    }

    val challengeCards = remember(joinedChallengeIds, recentMeals.size, hydrationHitDays, stepHitDays, activeStreakDays) {
        listOf(
            ChallengeItem(
                id = "whole_food_reset",
                title = "14-Day Nourish Streak",
                subtitle = "$activeStreakDays / 14 active wellness days logged",
                targetRoute = "tracker",
                progress = (activeStreakDays / 14f).coerceIn(0f, 1f),
                joined = joinedChallengeIds.contains("whole_food_reset")
            ),
            ChallengeItem(
                id = "hydration_master",
                title = "Hydration Consistency (${waterTargetMl} ml/day)",
                subtitle = "$hydrationHitDays / 7 target days hit",
                targetRoute = "dashboard",
                progress = (hydrationHitDays / 7f).coerceIn(0f, 1f),
                joined = joinedChallengeIds.contains("hydration_master")
            ),
            ChallengeItem(
                id = "step_sprint",
                title = "8,000+ Daily Steps Sprint",
                subtitle = "$stepHitDays / 7 days hit • Avg ${averageSteps} steps",
                targetRoute = "activity",
                progress = (stepHitDays / 7f).coerceIn(0f, 1f),
                joined = joinedChallengeIds.contains("step_sprint")
            ),
            ChallengeItem(
                id = "meal_logging",
                title = "Mindful Meal Logging (21 Meals)",
                subtitle = "${recentMeals.size} meals tracked in your diary",
                targetRoute = "tracker",
                progress = (recentMeals.size / 21f).coerceIn(0f, 1f),
                joined = joinedChallengeIds.contains("meal_logging")
            )
        )
    }

    // Grocery List State (Persisted)
    val groceryItems = remember {
        mutableStateListOf<GroceryItem>().apply {
            addAll(loadGroceryItems(prefs))
        }
    }
    var weeklyBudget by remember { mutableIntStateOf(prefs.getInt(KEY_WEEKLY_BUDGET, 2400).coerceAtLeast(100)) }
    var showEditBudgetDialog by remember { mutableStateOf(false) }

    var newGroceryName by remember { mutableStateOf("") }
    var newGroceryQty by remember { mutableStateOf("") }
    var newGroceryCost by remember { mutableStateOf("") }
    var groceryStatusMessage by remember { mutableStateOf<String?>(null) }

    val spentAmount = groceryItems.filter { it.isChecked }.sumOf { it.estimatedCostInr }
    val remainingBudget = weeklyBudget - spentAmount

    // Family Profiles (Persisted)
    val familyMembers = remember {
        mutableStateListOf<FamilyMemberProfile>().apply {
            addAll(loadFamilyMembers(prefs))
        }
    }
    var showAddFamilyDialog by remember { mutableStateOf(false) }
    var familyStatusMessage by remember { mutableStateOf<String?>(null) }
    var familyErrorMessage by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
                .padding(bottom = 112.dp)
        ) {
            EditorialSectionHeader(
                eyebrow = "CONSISTENCY, GROCERY & HOUSEHOLD",
                title = "Community & Grocery Hub",
                subtitle = "Track personal milestones from your real logs, manage pantry budgets, and coordinate household nutrition.",
                eyebrowColor = NourishSaffron
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Navigation Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(NourishDeep2)
                    .border(0.75.dp, NourishLine, RoundedCornerShape(16.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("Challenges", "Grocery & Budget", "Family Hub").forEach { tab ->
                    val isSelected = selectedTab == tab
                    val tabBg by animateColorAsState(
                        targetValue = if (isSelected) NourishNeonMint else Color.Transparent,
                        animationSpec = NourishMotion.standardTween(NourishMotion.FastMs),
                        label = "community_tab_$tab"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(tabBg)
                            .bouncyClickable { selectedTab = tab }
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tab,
                            color = if (isSelected) NourishDarkText else NourishOat,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            val reducedMotion = rememberReducedMotionEnabled()
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    NourishMotion.run {
                        screenTransition(isNavigatingBack = false, reducedMotion = reducedMotion)
                    }
                },
                label = "community_tab_transition"
            ) { activeTab ->
            Column(modifier = Modifier.fillMaxWidth()) {
            when (activeTab) {
                "Challenges" -> {
                    val primaryChallenge = challengeCards.first()
                    NourishMotionSection {
                    TonalBentoTile(
                        modifier = Modifier.fillMaxWidth(),
                        surfaceColor = NourishForestSlab,
                        borderColor = NourishNeonMint.copy(alpha = 0.28f),
                        cornerRadius = 22.dp,
                        contentPadding = PaddingValues(20.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    LiveMotionBeacon(color = NourishNeonMint, size = 6.dp)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "LIVE HABIT MOMENTUM",
                                        color = NourishNeonMint,
                                        style = NourishEditorialEyebrow
                                    )
                                }
                                Text(
                                    text = "$wellnessPoints PTS",
                                    color = NourishGold,
                                    style = NourishMonoMetric.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = primaryChallenge.title,
                                color = NourishOat,
                                style = MaterialTheme.typography.titleLarge
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = primaryChallenge.subtitle,
                                color = NourishMuted,
                                fontSize = 12.sp
                            )

                            Spacer(modifier = Modifier.height(14.dp))
                            val featuredProgress = rememberAnimatedProgress(target = primaryChallenge.progress)
                            LinearProgressIndicator(
                                progress = { featuredProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(99.dp)),
                                color = NourishNeonMint,
                                trackColor = NourishDeep,
                                strokeCap = StrokeCap.Round
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${(primaryChallenge.progress * 100).toInt()}% of 14-day block",
                                    color = NourishMint,
                                    style = NourishMonoMetric.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                )
                                Text(
                                    text = "${recentMeals.size} Meals Tracked",
                                    color = NourishGold,
                                    style = NourishMonoMetric.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Text(
                        text = "YOUR REAL WELLNESS CONSISTENCY",
                        color = NourishMint,
                        style = NourishEditorialEyebrow
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    val summaryRows = listOf(
                        Triple(
                            "$currentUserName (Your Profile)",
                            "$wellnessPoints pts",
                            "${userProfile?.primaryGoal ?: "Metabolic Health"} • $activeStreakDays active days in last 14"
                        ),
                        Triple(
                            "Hydration Target Hits",
                            "$hydrationHitDays / 7 days",
                            "Target: ${waterTargetMl} ml/day in your daily log"
                        ),
                        Triple(
                            "Movement Goal Days",
                            "$stepHitDays / 7 days",
                            "Average ${averageSteps} steps/day across synced days"
                        )
                    )

                    HairlineLedgerContainer(cornerRadius = 18.dp) {
                        summaryRows.forEachIndexed { index, (title, metric, detail) ->
                            if (index > 0) HairlineDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(if (index == 0) NourishNeonMint.copy(alpha = 0.08f) else Color.Transparent)
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(
                                        imageVector = if (index == 0) Icons.Default.Star else Icons.Default.EmojiEvents,
                                        contentDescription = null,
                                        tint = if (index == 0) NourishNeonMint else NourishGold,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(text = title, color = NourishOat, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        Text(text = detail, color = NourishMuted, fontSize = 10.sp)
                                    }
                                }
                                Text(
                                    text = metric,
                                    color = NourishNeonMint,
                                    style = NourishMonoMetric.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Text(
                        text = "PERSONAL MILESTONE GOALS",
                        color = NourishMint,
                        style = NourishEditorialEyebrow
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    HairlineLedgerContainer(cornerRadius = 18.dp) {
                        challengeCards.forEachIndexed { idx, ch ->
                            if (idx > 0) HairlineDivider()
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(text = ch.title, color = NourishOat, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        Text(
                                            text = ch.subtitle,
                                            color = NourishMuted,
                                            style = NourishMonoMetric.copy(fontSize = 10.sp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    val joinInteraction = remember { MutableInteractionSource() }
                                    val joinBtnContainer by animateColorAsState(
                                        targetValue = if (ch.joined) NourishCard else NourishNeonMint,
                                        animationSpec = NourishMotion.standardTween(NourishMotion.FastMs),
                                        label = "challenge_join_bg_${ch.id}"
                                    )
                                    val joinBtnContent by animateColorAsState(
                                        targetValue = if (ch.joined) NourishNeonMint else NourishDarkText,
                                        animationSpec = NourishMotion.standardTween(NourishMotion.FastMs),
                                        label = "challenge_join_fg_${ch.id}"
                                    )
                                    Button(
                                        onClick = {
                                            val updated = joinedChallengeIds.toMutableSet()
                                            if (updated.contains(ch.id)) updated.remove(ch.id) else updated.add(ch.id)
                                            joinedChallengeIds = updated
                                            prefs.edit().putStringSet(KEY_JOINED_CHALLENGES, updated).apply()
                                        },
                                        interactionSource = joinInteraction,
                                        shape = RoundedCornerShape(99.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = joinBtnContainer,
                                            contentColor = joinBtnContent
                                        ),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .pressScale(joinInteraction)
                                    ) {
                                        Text(text = if (ch.joined) "Active" else "Track", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    LinearProgressIndicator(
                                        progress = { ch.progress },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(5.dp)
                                            .clip(RoundedCornerShape(99.dp)),
                                        color = NourishMint,
                                        trackColor = NourishDeep,
                                        strokeCap = StrokeCap.Round
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = "Log Now →",
                                        color = NourishGold,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .bouncyClickable { onNavigate(ch.targetRoute) }
                                            .padding(horizontal = 6.dp, vertical = 14.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                "Grocery & Budget" -> {
                    TonalBentoTile(
                        modifier = Modifier.fillMaxWidth(),
                        surfaceColor = NourishForestSlab,
                        borderColor = NourishGold.copy(alpha = 0.25f),
                        cornerRadius = 20.dp,
                        contentPadding = PaddingValues(18.dp)
                    ) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        LiveMotionBeacon(color = NourishGold, size = 5.dp)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "WEEKLY GROCERY BUDGET",
                                            color = NourishMint,
                                            style = NourishEditorialEyebrow
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "₹$spentAmount / ₹$weeklyBudget",
                                        color = NourishOat,
                                        style = NourishMonoMetric.copy(fontSize = 22.sp, fontWeight = FontWeight.Bold)
                                    )
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(99.dp))
                                            .background((if (remainingBudget >= 0) NourishNeonMint else NourishPapaya).copy(alpha = 0.16f))
                                            .padding(horizontal = 10.dp, vertical = 5.dp)
                                    ) {
                                        Text(
                                            text = if (remainingBudget >= 0) "₹$remainingBudget Left" else "Over by ₹${-remainingBudget}",
                                            color = if (remainingBudget >= 0) NourishNeonMint else NourishPapaya,
                                            style = NourishMonoMetric.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        )
                                    }
                                    IconButton(
                                        onClick = { showEditBudgetDialog = true },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(imageVector = Icons.Default.Edit, contentDescription = "Edit weekly budget", tint = NourishGold, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            val ratio = (spentAmount.toFloat() / weeklyBudget.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                            val budgetProgress = rememberAnimatedProgress(target = ratio)
                            LinearProgressIndicator(
                                progress = { budgetProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(99.dp)),
                                color = if (remainingBudget >= 0) NourishNeonMint else NourishPapaya,
                                trackColor = NourishDeep,
                                strokeCap = StrokeCap.Round
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedButton(
                        onClick = {
                            val existingNames = groceryItems.map { it.name.lowercase() }.toMutableSet()
                            var addedCount = 0
                            savedMealPlans.forEach { plan ->
                                plan.ingredients.split(",").forEach { token ->
                                    val cleaned = token.trim()
                                        .replace(Regex("\\([^)]*\\)"), "")
                                        .trim()
                                    val lower = cleaned.lowercase()
                                    val looksLikeMacroMeta = lower.startsWith("protein:") ||
                                        lower.startsWith("carbs:") ||
                                        lower.startsWith("fat:") ||
                                        lower == "user-custom entry"
                                    if (cleaned.length >= 3 && !looksLikeMacroMeta && existingNames.add(lower)) {
                                        groceryItems.add(
                                            GroceryItem(
                                                name = cleaned,
                                                quantity = "From ${plan.mealType} plan",
                                                category = "Meal Plan",
                                                isChecked = false,
                                                estimatedCostInr = 120
                                            )
                                        )
                                        addedCount++
                                    }
                                }
                            }
                            if (addedCount > 0) {
                                saveGroceryItems(prefs, groceryItems)
                                groceryStatusMessage = "Imported $addedCount ingredient(s) from your Meal Planner."
                            } else if (savedMealPlans.isEmpty()) {
                                groceryStatusMessage = "No meal plans saved yet. Generate or pin meals in Planner first."
                            } else {
                                groceryStatusMessage = "All Meal Planner ingredients are already in your pantry list."
                            }
                        },
                        shape = RoundedCornerShape(99.dp),
                        border = androidx.compose.foundation.BorderStroke(0.75.dp, NourishMint.copy(alpha = 0.45f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NourishMint),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("import_planner_groceries_button")
                    ) {
                        Icon(imageVector = Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Import Ingredients from Meal Planner", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    AnimatedVisibility(
                        visible = !groceryStatusMessage.isNullOrBlank(),
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Column {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(text = groceryStatusMessage.orEmpty(), color = NourishNeonMint, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Grocery Checklist
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "PANTRY & GROCERY LIST",
                            color = NourishMint,
                            style = NourishEditorialEyebrow
                        )
                        Text(
                            text = "${groceryItems.count { it.isChecked }} / ${groceryItems.size} Bought",
                            color = NourishMuted,
                            style = NourishMonoMetric.copy(fontSize = 11.sp)
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    HairlineLedgerContainer(cornerRadius = 18.dp) {
                        groceryItems.forEachIndexed { idx, item ->
                            if (idx > 0) HairlineDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .bouncyClickable {
                                        groceryItems[idx] = item.copy(isChecked = !item.isChecked)
                                        saveGroceryItems(prefs, groceryItems)
                                    }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val checkBoxBg by animateColorAsState(
                                    targetValue = if (item.isChecked) NourishNeonMint else NourishDeep,
                                    animationSpec = NourishMotion.standardTween(NourishMotion.FastMs),
                                    label = "grocery_check_bg_$idx"
                                )
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(checkBoxBg)
                                        .border(0.75.dp, if (item.isChecked) NourishNeonMint else NourishLine, RoundedCornerShape(6.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    androidx.compose.animation.AnimatedVisibility(visible = item.isChecked) {
                                        Icon(imageVector = Icons.Default.Check, contentDescription = null, tint = NourishDarkText, modifier = Modifier.size(14.dp))
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.name,
                                        color = if (item.isChecked) NourishMuted else NourishOat,
                                        fontSize = 13.sp,
                                        fontWeight = if (item.isChecked) FontWeight.Normal else FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "${item.quantity} • ${item.category} • Est. ₹${item.estimatedCostInr}",
                                        color = NourishMuted,
                                        fontSize = 10.sp
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        groceryItems.removeAt(idx)
                                        saveGroceryItems(prefs, groceryItems)
                                    },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(imageVector = Icons.Default.Delete, contentDescription = "Remove ${item.name}", tint = NourishMuted, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Quick Add Item with Qty & Est Cost
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = newGroceryName,
                            onValueChange = { newGroceryName = it },
                            label = { Text("Item Name (e.g. Chia seeds)", color = NourishMuted, fontSize = 12.sp) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = NourishOat,
                                unfocusedTextColor = NourishOat,
                                focusedBorderColor = NourishNeonMint,
                                unfocusedBorderColor = NourishLine
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = newGroceryQty,
                                onValueChange = { newGroceryQty = it },
                                label = { Text("Qty (e.g. 500g)", color = NourishMuted, fontSize = 12.sp) },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = NourishOat,
                                    unfocusedTextColor = NourishOat,
                                    focusedBorderColor = NourishNeonMint,
                                    unfocusedBorderColor = NourishLine
                                ),
                                modifier = Modifier.weight(1.3f)
                            )
                            OutlinedTextField(
                                value = newGroceryCost,
                                onValueChange = { input -> newGroceryCost = input.filter { it.isDigit() }.take(5) },
                                label = { Text("Est ₹", color = NourishMuted, fontSize = 12.sp) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = NourishOat,
                                    unfocusedTextColor = NourishOat,
                                    focusedBorderColor = NourishNeonMint,
                                    unfocusedBorderColor = NourishLine
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            val addGroceryInteraction = remember { MutableInteractionSource() }
                            Button(
                                onClick = {
                                    if (newGroceryName.isNotBlank()) {
                                        groceryItems.add(
                                            GroceryItem(
                                                name = newGroceryName.trim(),
                                                quantity = if (newGroceryQty.isBlank()) "1 pack" else newGroceryQty.trim(),
                                                category = "Pantry",
                                                isChecked = false,
                                                estimatedCostInr = (newGroceryCost.toIntOrNull() ?: 120).coerceAtLeast(1)
                                            )
                                        )
                                        saveGroceryItems(prefs, groceryItems)
                                        newGroceryName = ""
                                        newGroceryQty = ""
                                        newGroceryCost = ""
                                    }
                                },
                                interactionSource = addGroceryInteraction,
                                enabled = newGroceryName.isNotBlank(),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NourishNeonMint,
                                    contentColor = NourishDarkText
                                ),
                                modifier = Modifier
                                    .heightIn(min = 56.dp)
                                    .pressScale(addGroceryInteraction)
                            ) {
                                Icon(imageVector = Icons.Default.Add, contentDescription = "Add grocery item")
                            }
                        }
                    }
                }

                "Family Hub" -> {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                LiveMotionBeacon(color = NourishMint, size = 5.dp)
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(imageVector = Icons.Default.Group, contentDescription = null, tint = NourishMint, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = "HOUSEHOLD HEALTH PROFILES", color = NourishMint, style = NourishEditorialEyebrow)
                            }
                            Button(
                                onClick = { showAddFamilyDialog = true },
                                shape = RoundedCornerShape(99.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = NourishDeep2, contentColor = NourishNeonMint),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .border(0.75.dp, NourishNeonMint.copy(alpha = 0.45f), RoundedCornerShape(99.dp))
                                    .testTag("add_family_member_button")
                            ) {
                                Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Add Member", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        // Primary User Profile (Live from Firestore)
                        HairlineLedgerContainer(cornerRadius = 18.dp) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(NourishNeonMint.copy(alpha = 0.06f))
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(text = "$currentUserName (Primary)", color = NourishOat, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "${userProfile?.dietaryPreference ?: "Balanced"} • ${userProfile?.dailyCalorieTarget ?: 2000} kcal • ${userProfile?.primaryGoal ?: "General Wellness"}",
                                        color = NourishMint,
                                        fontSize = 11.sp
                                    )
                                    Text(
                                        text = "Restrictions: ${userProfile?.allergies?.ifBlank { "None logged" } ?: "None logged"}",
                                        color = NourishMuted,
                                        fontSize = 10.sp
                                    )
                                }
                                Text(
                                    text = "ACTIVE",
                                    color = NourishNeonMint,
                                    style = NourishMonoMetric.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                )
                            }

                            familyMembers.forEach { member ->
                                HairlineDivider()
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(text = member.name, color = NourishOat, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        Text(
                                            text = "${member.dietPreference} • ${member.calorieGoal} kcal/day",
                                            color = NourishMint,
                                            fontSize = 11.sp
                                        )
                                        Text(
                                            text = "Restriction: ${member.restriction.ifBlank { "None" }}",
                                            color = NourishMuted,
                                            fontSize = 10.sp
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            familyMembers.removeAll { it.id == member.id }
                                            saveFamilyMembers(prefs, familyMembers)
                                        },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(imageVector = Icons.Default.Delete, contentDescription = "Remove ${member.name}", tint = NourishMuted, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }

                        if (familyMembers.isEmpty()) {
                            Text(
                                text = "Add family members above to coordinate allergies and dietary restrictions when planning shared dinners.",
                                color = NourishMuted,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }

                        val syncFamilyInteraction = remember { MutableInteractionSource() }
                        Button(
                            onClick = {
                                scope.launch {
                                    familyStatusMessage = null
                                    familyErrorMessage = null
                                    runCatching {
                                        val allRestrictions = buildList {
                                            userProfile?.allergies?.takeIf { it.isNotBlank() }?.let { add(it) }
                                            familyMembers.mapNotNull { it.restriction.takeIf { r -> r.isNotBlank() && !r.equals("None", true) } }.forEach { add(it) }
                                        }.distinct()
                                        val avgCal = ((userProfile?.dailyCalorieTarget?.toInt() ?: 2000) + familyMembers.sumOf { it.calorieGoal }) / (1 + familyMembers.size)
                                        val note = if (allRestrictions.isEmpty()) "Allergen-friendly household bowl" else "Avoids: ${allRestrictions.joinToString(", ")}"
                                        repository.saveMealPlan(
                                            MealPlan(
                                                dayOfWeek = DateUtils.currentDayOfWeekName(),
                                                mealType = "Dinner",
                                                recipeName = "Household Balanced Khichdi & Greens Bowl",
                                                description = "Shared dinner for ${1 + familyMembers.size} member(s) • ~$avgCal kcal daily target avg • $note",
                                                caloriesEstimate = 460L,
                                                ingredients = "Moong dal, quinoa or brown rice, palak, bottle gourd, ginger, turmeric (Protein: 18g, Carbs: 54g, Fat: 11g)"
                                            )
                                        )
                                    }.onSuccess {
                                        familyStatusMessage = "Pinned family-safe shared dinner to today's Meal Planner!"
                                    }.onFailure { err ->
                                        familyErrorMessage = err.localizedMessage ?: "Failed pinning household dinner to planner."
                                    }
                                }
                            },
                            interactionSource = syncFamilyInteraction,
                            shape = RoundedCornerShape(99.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NourishNeonMint,
                                contentColor = NourishDarkText
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .pressScale(syncFamilyInteraction)
                        ) {
                            Text("Pin Household-Safe Dinner to Meal Planner", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }

                        AnimatedVisibility(
                            visible = !familyStatusMessage.isNullOrBlank(),
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text = familyStatusMessage.orEmpty(), color = NourishNeonMint, fontSize = 12.sp, modifier = Modifier.weight(1f))
                                Text(
                                    text = "Open Planner →",
                                    color = NourishGold,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .bouncyClickable { onNavigate("planner") }
                                        .padding(horizontal = 8.dp, vertical = 14.dp)
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = !familyErrorMessage.isNullOrBlank(),
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically()
                        ) {
                            Text(text = familyErrorMessage.orEmpty(), color = NourishPapaya, fontSize = 12.sp)
                        }
                    }
                }
            }
            }
            }
        }
    }

    if (showEditBudgetDialog) {
        var budgetText by remember { mutableStateOf(weeklyBudget.toString()) }
        AlertDialog(
            onDismissRequest = { showEditBudgetDialog = false },
            containerColor = NourishDeep2,
            title = { Text("Weekly Grocery Budget (₹)", color = NourishOat) },
            text = {
                OutlinedTextField(
                    value = budgetText,
                    onValueChange = { input -> budgetText = input.filter { it.isDigit() }.take(6) },
                    label = { Text("Budget Amount (INR)", color = NourishMuted) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = NourishOat,
                        unfocusedTextColor = NourishOat,
                        focusedBorderColor = NourishNeonMint,
                        unfocusedBorderColor = NourishLine
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = budgetText.toIntOrNull()
                        if (parsed != null && parsed >= 100) {
                            weeklyBudget = parsed
                            prefs.edit().putInt(KEY_WEEKLY_BUDGET, parsed).apply()
                            showEditBudgetDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NourishNeonMint, contentColor = NourishDarkText),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Save Budget", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showEditBudgetDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel", color = NourishMuted)
                }
            }
        )
    }

    if (showAddFamilyDialog) {
        var memberName by remember { mutableStateOf("") }
        var memberDiet by remember { mutableStateOf("Vegetarian") }
        var memberCal by remember { mutableStateOf("1800") }
        var memberRestriction by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddFamilyDialog = false },
            containerColor = NourishDeep2,
            title = { Text("Add Household Member", color = NourishOat) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = memberName,
                        onValueChange = { memberName = it },
                        label = { Text("Name / Relation", color = NourishMuted) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = NourishOat, unfocusedTextColor = NourishOat, focusedBorderColor = NourishMint, unfocusedBorderColor = NourishLine)
                    )
                    OutlinedTextField(
                        value = memberDiet,
                        onValueChange = { memberDiet = it },
                        label = { Text("Diet Preference", color = NourishMuted) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = NourishOat, unfocusedTextColor = NourishOat, focusedBorderColor = NourishMint, unfocusedBorderColor = NourishLine)
                    )
                    OutlinedTextField(
                        value = memberCal,
                        onValueChange = { input -> memberCal = input.filter { it.isDigit() }.take(4) },
                        label = { Text("Daily Calorie Target", color = NourishMuted) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = NourishOat, unfocusedTextColor = NourishOat, focusedBorderColor = NourishMint, unfocusedBorderColor = NourishLine)
                    )
                    OutlinedTextField(
                        value = memberRestriction,
                        onValueChange = { memberRestriction = it },
                        label = { Text("Allergies / Dietary Restrictions", color = NourishMuted) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = NourishOat, unfocusedTextColor = NourishOat, focusedBorderColor = NourishMint, unfocusedBorderColor = NourishLine)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (memberName.isNotBlank()) {
                            familyMembers.add(
                                FamilyMemberProfile(
                                    id = System.currentTimeMillis().toString(),
                                    name = memberName.trim(),
                                    dietPreference = memberDiet.trim().ifBlank { "Balanced" },
                                    calorieGoal = (memberCal.toIntOrNull() ?: 1800).coerceIn(800, 5000),
                                    restriction = memberRestriction.trim().ifBlank { "None" }
                                )
                            )
                            saveFamilyMembers(prefs, familyMembers)
                            showAddFamilyDialog = false
                        }
                    },
                    enabled = memberName.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = NourishNeonMint, contentColor = NourishDarkText),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Save Member", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showAddFamilyDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel", color = NourishMuted)
                }
            }
        )
    }
}

private fun defaultGroceryItems(): List<GroceryItem> = listOf(
    GroceryItem("Organic Low-Fat Cow Milk", "1 Liter", "Dairy", true, 90),
    GroceryItem("Fresh Spinach (Palak)", "500 grams", "Vegetables", true, 45),
    GroceryItem("Sprouted Green Moong", "400 grams", "Grains & Pulses", false, 85),
    GroceryItem("Rolled Steel Cut Oats", "1 kg", "Whole Grains", false, 240),
    GroceryItem("Cold-Pressed Mustard Oil", "500 ml", "Oils & Fats", false, 165),
    GroceryItem("Raw Almonds & Walnuts", "250 grams", "Nuts & Seeds", false, 360),
    GroceryItem("Firm Low-Fat Paneer / Tofu", "300 grams", "Proteins", false, 150)
)

private fun loadGroceryItems(prefs: SharedPreferences): List<GroceryItem> {
    val raw = prefs.getString(KEY_GROCERY_ITEMS, null) ?: return defaultGroceryItems()
    return runCatching {
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                add(
                    GroceryItem(
                        name = obj.optString("name"),
                        quantity = obj.optString("quantity", "1 pack"),
                        category = obj.optString("category", "Pantry"),
                        isChecked = obj.optBoolean("isChecked", false),
                        estimatedCostInr = obj.optInt("cost", 120)
                    )
                )
            }
        }.ifEmpty { defaultGroceryItems() }
    }.getOrElse { defaultGroceryItems() }
}

private fun saveGroceryItems(prefs: SharedPreferences, items: List<GroceryItem>) {
    val arr = JSONArray()
    items.forEach { item ->
        arr.put(
            JSONObject().apply {
                put("name", item.name)
                put("quantity", item.quantity)
                put("category", item.category)
                put("isChecked", item.isChecked)
                put("cost", item.estimatedCostInr)
            }
        )
    }
    prefs.edit().putString(KEY_GROCERY_ITEMS, arr.toString()).apply()
}

private fun loadFamilyMembers(prefs: SharedPreferences): List<FamilyMemberProfile> {
    val raw = prefs.getString(KEY_FAMILY_MEMBERS, null) ?: return emptyList()
    return runCatching {
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                add(
                    FamilyMemberProfile(
                        id = obj.optString("id", i.toString()),
                        name = obj.optString("name"),
                        dietPreference = obj.optString("diet", "Balanced"),
                        calorieGoal = obj.optInt("cal", 1800),
                        restriction = obj.optString("restriction", "None")
                    )
                )
            }
        }
    }.getOrElse { emptyList() }
}

private fun saveFamilyMembers(prefs: SharedPreferences, members: List<FamilyMemberProfile>) {
    val arr = JSONArray()
    members.forEach { m ->
        arr.put(
            JSONObject().apply {
                put("id", m.id)
                put("name", m.name)
                put("diet", m.dietPreference)
                put("cal", m.calorieGoal)
                put("restriction", m.restriction)
            }
        )
    }
    prefs.edit().putString(KEY_FAMILY_MEMBERS, arr.toString()).apply()
}
