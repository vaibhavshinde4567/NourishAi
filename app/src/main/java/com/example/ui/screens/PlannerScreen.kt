package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.MealItem
import com.example.data.model.MealPlan
import com.example.data.repository.AiCoachRepository
import com.example.data.repository.NourishRepository
import androidx.compose.ui.graphics.graphicsLayer
import com.example.ui.components.ExpandableWidgetChevron
import com.example.ui.components.HairlineDivider
import com.example.ui.components.LiveMotionBeacon
import com.example.ui.components.MacroDistributionBar
import com.example.ui.components.NourishAmbientBackdrop
import com.example.ui.components.TonalBentoTile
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
import com.example.ui.theme.NourishMotion
import com.example.ui.theme.NourishMuted
import com.example.ui.theme.NourishNeonMint
import com.example.ui.theme.NourishOat
import com.example.ui.theme.NourishPapaya
import com.example.ui.theme.NourishSaffron
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.ui.theme.NourishMotionSection
import com.example.ui.theme.bouncyClickable
import com.example.ui.theme.pressScale
import com.example.ui.theme.rememberBreathingScale
import com.example.util.DateUtils
import kotlinx.coroutines.launch

@Composable
fun PlannerScreen(
    repository: NourishRepository,
    aiRepository: AiCoachRepository,
    onNavigate: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val todayStr = remember { DateUtils.todayString() }
    val todayLog by repository.observeDailyLog(todayStr).collectAsState(initial = null)
    val morningReport by repository.observeMorningReport(todayStr).collectAsState(initial = null)
    val userProfile by repository.observeUserProfile().collectAsState(initial = null)
    val allPlans by repository.observeMealPlans().collectAsState(initial = emptyList())

    val daysOfWeek = listOf("Today's AI Diet", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")
    var selectedTab by remember { mutableStateOf("Today's AI Diet") }

    var isGeneratingAi by remember { mutableStateOf(false) }
    var actionMessage by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val filteredPlans = if (selectedTab == "Today's AI Diet") {
        allPlans.filter { it.dayOfWeek.startsWith("Today") || it.dayOfWeek.equals("Today", ignoreCase = true) }
    } else {
        allPlans.filter { it.dayOfWeek.equals(selectedTab, ignoreCase = true) }
    }

    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            floatingActionButton = {
                val addPlanInteraction = remember { MutableInteractionSource() }
                Button(
                    onClick = { showAddDialog = true },
                    interactionSource = addPlanInteraction,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NourishNeonMint,
                        contentColor = NourishDarkText
                    ),
                    modifier = Modifier
                        .navigationBarsPadding()
                        .padding(bottom = 86.dp)
                        .heightIn(min = 48.dp)
                        .pressScale(addPlanInteraction)
                        .testTag("add_plan_button")
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Meal Idea", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        ) { paddingValues ->
            val weeklySparkleScale = rememberBreathingScale(minScale = 0.94f, maxScale = 1.08f, durationMillis = 2000)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .imePadding()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 18.dp)
                    .padding(bottom = 112.dp)
            ) {
                // Editorial Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            LiveMotionBeacon(color = NourishElectricTeal, size = 6.dp)
                            Text(
                                text = "AUTOMATED CLINICAL NUTRITION",
                                color = NourishElectricTeal,
                                style = NourishEditorialEyebrow
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "AI Meal Planner",
                            color = NourishOat,
                            style = MaterialTheme.typography.headlineLarge
                        )
                    }

                    // Weekly AI Generation Pill
                    val weeklyAiInteraction = remember { MutableInteractionSource() }
                    Button(
                        onClick = {
                            scope.launch {
                                isGeneratingAi = true
                                actionMessage = null
                                errorMessage = null
                                try {
                                    val goal = userProfile?.primaryGoal ?: "Metabolic Stability"
                                    val diet = userProfile?.dietaryPreference ?: "Balanced"
                                    val allergies = userProfile?.allergies ?: ""
                                    val suggestions = aiRepository.generateWeeklyMealPlan(goal, diet, allergies)
                                    if (suggestions.isEmpty()) {
                                        errorMessage = AiCoachRepository.AI_UNAVAILABLE_MESSAGE
                                    } else {
                                        suggestions.forEach { s ->
                                            val dayKey = s.dayOfWeek.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "day" }
                                            val typeKey = s.mealType.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "meal" }
                                            repository.saveMealPlan(
                                                MealPlan(
                                                    id = "weekly_${dayKey}_$typeKey",
                                                    dayOfWeek = s.dayOfWeek,
                                                    mealType = s.mealType,
                                                    recipeName = s.recipeName,
                                                    description = s.description,
                                                    caloriesEstimate = s.calories.toLong(),
                                                    ingredients = s.ingredients
                                                )
                                            )
                                        }
                                        actionMessage = "7-day personalized plan updated!"
                                    }
                                } catch (e: Exception) {
                                    errorMessage = e.localizedMessage ?: AiCoachRepository.AI_UNAVAILABLE_MESSAGE
                                } finally {
                                    isGeneratingAi = false
                                }
                            }
                        },
                        interactionSource = weeklyAiInteraction,
                        enabled = !isGeneratingAi,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NourishDeep2,
                            contentColor = NourishNeonMint
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .pressScale(weeklyAiInteraction)
                            .border(0.75.dp, NourishNeonMint.copy(alpha = 0.45f), CircleShape)
                    ) {
                        if (isGeneratingAi) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), color = NourishNeonMint, strokeWidth = 2.dp)
                        } else {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier
                                    .size(14.dp)
                                    .graphicsLayer {
                                        scaleX = weeklySparkleScale
                                        scaleY = weeklySparkleScale
                                    }
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Weekly AI", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Morning Check-In & Auto-Diet Feedback Form
                NourishMotionSection(delayMillis = 30) {
                    MorningCheckInCard(
                        dateStr = todayStr,
                        existingReport = morningReport,
                        currentLog = todayLog,
                        userProfile = userProfile,
                        repository = repository,
                        aiRepository = aiRepository,
                        onPlanGenerated = {
                            selectedTab = "Today's AI Diet"
                            errorMessage = null
                            actionMessage = "Today's meals automatically personalized for your sugar & BP levels!"
                        }
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                AnimatedVisibility(
                    visible = errorMessage != null,
                    enter = fadeIn(NourishMotion.standardTween()) + expandVertically(NourishMotion.standardTween()),
                    exit = fadeOut(NourishMotion.standardTween(NourishMotion.FastMs)) + shrinkVertically(NourishMotion.standardTween(NourishMotion.FastMs))
                ) {
                    Column {
                        TonalBentoTile(
                            surfaceColor = NourishPapaya.copy(alpha = 0.12f),
                            borderColor = NourishPapaya.copy(alpha = 0.45f),
                            cornerRadius = 14.dp,
                            contentPadding = PaddingValues(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(text = errorMessage ?: "", color = NourishPapaya, style = MaterialTheme.typography.bodySmall)
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                    }
                }

                AnimatedVisibility(
                    visible = actionMessage != null,
                    enter = fadeIn(NourishMotion.standardTween()) + expandVertically(NourishMotion.standardTween()),
                    exit = fadeOut(NourishMotion.standardTween(NourishMotion.FastMs)) + shrinkVertically(NourishMotion.standardTween(NourishMotion.FastMs))
                ) {
                    Column {
                        TonalBentoTile(
                            surfaceColor = NourishForestSlab,
                            borderColor = NourishNeonMint.copy(alpha = 0.45f),
                            cornerRadius = 14.dp,
                            contentPadding = PaddingValues(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(text = actionMessage ?: "", color = NourishNeonMint, style = MaterialTheme.typography.labelLarge)
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                    }
                }

                // Day Tab Selector
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(daysOfWeek) { tab ->
                        val isSelected = selectedTab == tab
                        val tabBg by animateColorAsState(
                            targetValue = if (isSelected) NourishMint else NourishDeep2,
                            animationSpec = NourishMotion.standardTween(NourishMotion.FastMs),
                            label = "planner_tab_$tab"
                        )
                        val tabTextColor by animateColorAsState(
                            targetValue = if (isSelected) NourishDarkText else NourishOat,
                            animationSpec = NourishMotion.standardTween(NourishMotion.FastMs),
                            label = "planner_tab_text_$tab"
                        )
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(CircleShape)
                                .background(tabBg)
                                .border(0.75.dp, if (isSelected) NourishMint else NourishLine, CircleShape)
                                .bouncyClickable { selectedTab = tab }
                                .padding(horizontal = 15.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tab,
                                color = tabTextColor,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                AnimatedContent(
                    targetState = Pair(selectedTab, filteredPlans),
                    transitionSpec = {
                        fadeIn(NourishMotion.standardTween(NourishMotion.StandardMs)) togetherWith
                            fadeOut(NourishMotion.standardTween(NourishMotion.FastMs))
                    },
                    label = "planner_plans_content"
                ) { (tabLabel, tabPlans) ->
                    Column(modifier = Modifier.fillMaxWidth()) {
                        if (tabPlans.isEmpty()) {
                            TonalBentoTile(
                                surfaceColor = NourishDeep2,
                                borderColor = NourishLine,
                                cornerRadius = 22.dp,
                                contentPadding = PaddingValues(28.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(imageVector = Icons.Default.Restaurant, contentDescription = null, tint = NourishMuted, modifier = Modifier.size(34.dp))
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = if (tabLabel == "Today's AI Diet") "No daily diet generated yet" else "No plans for $tabLabel",
                                        color = NourishOat,
                                        fontFamily = PlayfairDisplayFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 18.sp
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = if (tabLabel == "Today's AI Diet") {
                                            "Fill your morning readings above and tap 'Auto-Plan Meals'!"
                                        } else {
                                            "Tap '+ Add Meal Idea' or 'Weekly AI' to populate this day."
                                        },
                                        color = NourishMuted,
                                        style = MaterialTheme.typography.bodySmall,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        } else {
                            tabPlans.forEach { plan ->
                                MealPlanCard(
                                    plan = plan,
                                    todayDate = todayStr,
                                    onDelete = {
                                        scope.launch {
                                            errorMessage = null
                                            try {
                                                repository.deleteMealPlan(plan.id)
                                            } catch (e: Exception) {
                                                errorMessage = e.localizedMessage ?: "Unable to delete meal plan."
                                            }
                                        }
                                    },
                                    onLogToDiary = {
                                        scope.launch {
                                            errorMessage = null
                                            try {
                                                val kcal = plan.caloriesEstimate.coerceAtLeast(50L)
                                                val defaultProtein = ((kcal * 0.22) / 4.0).toLong().coerceAtLeast(8L)
                                                val defaultCarbs = ((kcal * 0.48) / 4.0).toLong().coerceAtLeast(10L)
                                                val defaultFat = ((kcal * 0.30) / 9.0).toLong().coerceAtLeast(4L)
                                                repository.addMeal(
                                                    MealItem(
                                                        mealType = plan.mealType,
                                                        name = plan.recipeName,
                                                        calories = kcal,
                                                        proteinGrams = parseMacroGrams(plan.ingredients, "Protein", defaultProtein),
                                                        carbsGrams = parseMacroGrams(plan.ingredients, "Carbs", defaultCarbs),
                                                        fatGrams = parseMacroGrams(plan.ingredients, "Fat", defaultFat),
                                                        date = todayStr,
                                                        notes = plan.description
                                                    )
                                                )
                                                actionMessage = "Logged '${plan.recipeName}' to today's food diary!"
                                            } catch (e: Exception) {
                                                errorMessage = e.localizedMessage ?: "Failed to log meal to diary."
                                            }
                                        }
                                    }
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var mealName by remember { mutableStateOf("") }
        var mealType by remember { mutableStateOf("Lunch") }
        var calories by remember { mutableStateOf("450") }
        var desc by remember { mutableStateOf("") }
        var dialogError by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            containerColor = NourishDeep2,
            title = {
                Text(
                    "Add Meal Idea",
                    color = NourishOat,
                    fontFamily = PlayfairDisplayFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 20.sp
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = mealName,
                        onValueChange = {
                            mealName = it
                            dialogError = null
                        },
                        label = { Text("Meal or Dish Name", color = NourishMuted) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = NourishOat, unfocusedTextColor = NourishOat, focusedBorderColor = NourishMint, unfocusedBorderColor = NourishLine),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("MEAL SLOT", color = NourishMuted, style = NourishEditorialEyebrow.copy(fontSize = 10.sp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("Breakfast", "Lunch", "Dinner", "Snack")) { slot ->
                            val selected = mealType == slot
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) NourishNeonMint else NourishDeep)
                                    .border(0.75.dp, if (selected) NourishNeonMint else NourishLine, CircleShape)
                                    .bouncyClickable { mealType = slot }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = slot,
                                    color = if (selected) NourishDarkText else NourishOat,
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = calories,
                        onValueChange = { input -> calories = input.filter { it.isDigit() }.take(4) },
                        label = { Text("Approx Calories (kcal)", color = NourishMuted) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = NourishOat, unfocusedTextColor = NourishOat, focusedBorderColor = NourishMint, unfocusedBorderColor = NourishLine),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text("Notes / Ingredients", color = NourishMuted) },
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = NourishOat, unfocusedTextColor = NourishOat, focusedBorderColor = NourishMint, unfocusedBorderColor = NourishLine),
                        modifier = Modifier.fillMaxWidth()
                    )
                    dialogError?.let { err ->
                        Text(text = err, color = NourishPapaya, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (mealName.isBlank()) {
                            dialogError = "Please enter a meal or dish name."
                        } else {
                            scope.launch {
                                errorMessage = null
                                try {
                                    repository.saveMealPlan(
                                        MealPlan(
                                            dayOfWeek = selectedTab,
                                            mealType = mealType.trim(),
                                            recipeName = mealName.trim(),
                                            description = desc.trim(),
                                            caloriesEstimate = calories.toLongOrNull() ?: 400L,
                                            ingredients = desc.trim().ifBlank { "User-custom entry" }
                                        )
                                    )
                                    showAddDialog = false
                                } catch (e: Exception) {
                                    dialogError = e.localizedMessage ?: "Failed to save meal plan."
                                }
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NourishMint, contentColor = NourishDarkText),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Save to Schedule", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showAddDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel", color = NourishMuted)
                }
            }
        )
    }
}

private fun parseMacroGrams(ingredientsText: String, label: String, fallback: Long): Long {
    val match = Regex("$label:\\s*(\\d+)\\s*g", RegexOption.IGNORE_CASE).find(ingredientsText)
    return match?.groupValues?.getOrNull(1)?.toLongOrNull() ?: fallback
}

@Composable
fun MealPlanCard(
    plan: MealPlan,
    todayDate: String,
    modifier: Modifier = Modifier,
    onDelete: () -> Unit,
    onLogToDiary: () -> Unit
) {
    var expanded by remember(plan.id, plan.recipeName) { mutableStateOf(false) }
    val pGrams = remember(plan.ingredients) { parseMacroGrams(plan.ingredients, "Protein", 0L).toInt() }
    val cGrams = remember(plan.ingredients) { parseMacroGrams(plan.ingredients, "Carbs", 0L).toInt() }
    val fGrams = remember(plan.ingredients) { parseMacroGrams(plan.ingredients, "Fat", 0L).toInt() }
    val hasMacros = pGrams > 0 || cGrams > 0 || fGrams > 0

    TonalBentoTile(
        surfaceColor = NourishDeep2,
        borderColor = if (expanded) NourishNeonMint.copy(alpha = 0.38f) else NourishLine,
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded }
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = plan.mealType.uppercase(),
                    color = NourishSaffron,
                    style = NourishEditorialEyebrow
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${plan.caloriesEstimate} kcal",
                        color = NourishNeonMint,
                        style = NourishMonoMetric.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    ExpandableWidgetChevron(expanded = expanded, tint = NourishMuted)
                    IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete",
                            tint = NourishMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Text(
                text = plan.recipeName,
                color = NourishOat,
                fontFamily = PlayfairDisplayFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 18.sp,
                lineHeight = 23.sp
            )

            if (hasMacros) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("${pGrams}g P", color = NourishNeonMint, style = NourishMonoMetric.copy(fontSize = 11.sp))
                    Text("${cGrams}g C", color = NourishElectricTeal, style = NourishMonoMetric.copy(fontSize = 11.sp))
                    Text("${fGrams}g F", color = NourishGold, style = NourishMonoMetric.copy(fontSize = 11.sp))
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn(NourishMotion.standardTween()) + expandVertically(NourishMotion.standardTween()),
                exit = fadeOut(NourishMotion.standardTween(NourishMotion.FastMs)) + shrinkVertically(NourishMotion.standardTween(NourishMotion.FastMs))
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (hasMacros) {
                        Spacer(modifier = Modifier.height(8.dp))
                        MacroDistributionBar(
                            proteinGrams = pGrams,
                            carbsGrams = cGrams,
                            fatGrams = fGrams,
                            height = 5.dp,
                            showLegend = true
                        )
                    }
                    if (plan.description.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = plan.description,
                            color = NourishMuted,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    if (plan.ingredients.isNotBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        HairlineDivider()
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Ingredients · ${plan.ingredients}",
                            color = NourishMint,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            val logDiaryInteraction = remember { MutableInteractionSource() }
            Button(
                onClick = onLogToDiary,
                interactionSource = logDiaryInteraction,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = NourishForestSlab, contentColor = NourishMint),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .pressScale(logDiaryInteraction)
                    .border(0.75.dp, NourishMint.copy(alpha = 0.4f), CircleShape)
            ) {
                Icon(imageVector = Icons.Default.Check, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Log to Today's Diary", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
