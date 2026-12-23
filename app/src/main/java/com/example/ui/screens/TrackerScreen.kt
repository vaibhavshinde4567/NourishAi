package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocalDining
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.model.MealItem
import com.example.data.repository.FoodRepository
import com.example.data.repository.NourishRepository
import androidx.compose.ui.graphics.StrokeCap
import com.example.ui.components.AnimatedCircularProgressRing
import com.example.ui.components.ExpandableWidgetChevron
import com.example.ui.components.HairlineLedgerContainer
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
import com.example.ui.theme.rememberAnimatedInt
import com.example.ui.theme.rememberAnimatedProgress
import com.example.util.FoodImageHelper
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun TrackerScreen(
    repository: NourishRepository,
    onNavigate: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var selectedCalendar by remember { mutableStateOf(Calendar.getInstance()) }
    val dateFormat = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()) }
    val displayFormat = remember { SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()) }

    val currentDateStr = remember(selectedCalendar) { dateFormat.format(selectedCalendar.time) }
    val currentDisplayDate = remember(selectedCalendar) { displayFormat.format(selectedCalendar.time) }
    val isReadOnlyPastDate = com.example.util.DateUtils.isPastDate(currentDateStr)

    val meals by repository.observeMeals(currentDateStr).collectAsState(initial = emptyList())
    val userProfile by repository.observeUserProfile().collectAsState(initial = null)
    val nutritionTargets = remember(userProfile) {
        com.example.util.ProfileMetabolicCalculator.computeDailyNutritionTargets(userProfile)
    }
    val calorieTarget = userProfile?.dailyCalorieTarget?.takeIf { it > 0L } ?: nutritionTargets.calorieTargetKcal

    var selectedCategory by remember { mutableStateOf("All") }
    val categories = listOf("All", "Breakfast", "Lunch", "Dinner", "Snack")

    var showAddDialog by remember { mutableStateOf(false) }
    var diaryError by remember { mutableStateOf<String?>(null) }

    val filteredMeals = if (selectedCategory == "All") {
        meals
    } else {
        meals.filter { it.mealType.equals(selectedCategory, ignoreCase = true) }
    }

    val totalCalories = meals.sumOf { it.calories }
    val totalProtein = meals.sumOf { it.proteinGrams }
    val totalCarbs = meals.sumOf { it.carbsGrams }
    val totalFat = meals.sumOf { it.fatGrams }

    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            floatingActionButton = {
                if (!isReadOnlyPastDate) {
                    FloatingActionButton(
                        onClick = { showAddDialog = true },
                        containerColor = NourishNeonMint,
                        contentColor = NourishDarkText,
                        shape = CircleShape,
                        modifier = Modifier
                            .navigationBarsPadding()
                            .padding(bottom = 86.dp)
                            .testTag("add_meal_fab")
                    ) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = "Add meal", modifier = Modifier.size(26.dp))
                    }
                }
            }
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding()
                    .navigationBarsPadding()
                    .padding(paddingValues)
                    .padding(horizontal = 20.dp, vertical = 18.dp)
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
                            LiveMotionBeacon(color = NourishNeonMint, size = 6.dp)
                            Text(
                                text = "YOUR FOOD JOURNAL",
                                color = NourishSaffron,
                                style = NourishEditorialEyebrow
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Food Diary",
                            color = NourishOat,
                            style = MaterialTheme.typography.headlineLarge
                        )
                    }

                    val plateScanInteraction = remember { MutableInteractionSource() }
                    Button(
                        onClick = { onNavigate("scanner") },
                        interactionSource = plateScanInteraction,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NourishDeep2,
                            contentColor = NourishMint
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .pressScale(plateScanInteraction)
                            .border(0.75.dp, NourishMint.copy(alpha = 0.4f), CircleShape)
                    ) {
                        Text("AI Plate Scan", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Date Navigator
                TonalBentoTile(
                    surfaceColor = NourishDeep2,
                    borderColor = NourishLine,
                    cornerRadius = 18.dp,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = {
                            val newCal = selectedCalendar.clone() as Calendar
                            newCal.add(Calendar.DAY_OF_YEAR, -1)
                            selectedCalendar = newCal
                        }) {
                            Icon(imageVector = Icons.Default.ChevronLeft, contentDescription = "Previous Day", tint = NourishMint)
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.CalendarToday, contentDescription = null, tint = NourishMint, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = currentDisplayDate,
                                color = NourishOat,
                                style = MaterialTheme.typography.titleSmall
                            )
                        }

                        IconButton(onClick = {
                            val newCal = selectedCalendar.clone() as Calendar
                            newCal.add(Calendar.DAY_OF_YEAR, 1)
                            selectedCalendar = newCal
                        }) {
                            Icon(imageVector = Icons.Default.ChevronRight, contentDescription = "Next Day", tint = NourishMint)
                        }
                    }
                }

                AnimatedVisibility(
                    visible = isReadOnlyPastDate,
                    enter = fadeIn(NourishMotion.standardTween()) + expandVertically(NourishMotion.standardTween()),
                    exit = fadeOut(NourishMotion.standardTween(NourishMotion.FastMs)) + shrinkVertically(NourishMotion.standardTween(NourishMotion.FastMs))
                ) {
                    Column {
                        Spacer(modifier = Modifier.height(10.dp))
                        TonalBentoTile(
                            surfaceColor = NourishGold.copy(alpha = 0.12f),
                            borderColor = NourishGold.copy(alpha = 0.45f),
                            cornerRadius = 14.dp,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("tracker_history_locked_banner")
                        ) {
                            Text(
                                text = "History Locked (Read-Only) — Past days ($currentDateStr) are permanently preserved and cannot be edited or deleted.",
                                color = NourishGold,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Total Nutrition Snapshot Band (Matte Forest Ledger with Animated Ring & Expandable Macros)
                val calorieRatio = (totalCalories.toFloat() / calorieTarget.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
                val animatedCalories = rememberAnimatedInt(target = totalCalories.toInt())
                val animatedProtein = rememberAnimatedInt(target = totalProtein.toInt())
                val animatedCarbs = rememberAnimatedInt(target = totalCarbs.toInt())
                val animatedFat = rememberAnimatedInt(target = totalFat.toInt())
                val remainingCal = (calorieTarget - totalCalories).coerceAtLeast(0L)
                var expandMacroBreakdown by remember { mutableStateOf(false) }

                NourishMotionSection(delayMillis = 30) {
                    HairlineLedgerContainer(
                        backgroundColor = NourishForestSlab,
                        cornerRadius = 20.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { expandMacroBreakdown = !expandMacroBreakdown }
                                .padding(vertical = 14.dp, horizontal = 14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                AnimatedCircularProgressRing(
                                    progress = calorieRatio,
                                    size = 86.dp,
                                    strokeWidth = 7.dp,
                                    trackColor = NourishDeep,
                                    gradientColors = listOf(NourishNeonMint, NourishElectricTeal)
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = "$animatedCalories",
                                            color = NourishOat,
                                            style = NourishMonoMetric.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                        )
                                        Text(
                                            text = "${(calorieRatio * 100).toInt()}%",
                                            color = NourishNeonMint,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                text = "DAILY ENERGY",
                                                color = NourishNeonMint,
                                                style = NourishEditorialEyebrow.copy(fontSize = 8.sp)
                                            )
                                            Text(
                                                text = "$remainingCal kcal left of $calorieTarget",
                                                color = NourishOat,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                        ExpandableWidgetChevron(expanded = expandMacroBreakdown, tint = NourishMint)
                                    }

                                    MacroDistributionBar(
                                        proteinGrams = totalProtein.toInt(),
                                        carbsGrams = totalCarbs.toInt(),
                                        fatGrams = totalFat.toInt(),
                                        height = 6.dp
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        TrackerCompactMacroStat("P", "$animatedProtein/${nutritionTargets.proteinGrams}g", NourishNeonMint)
                                        TrackerCompactMacroStat("C", "$animatedCarbs/${nutritionTargets.carbsGrams}g", NourishElectricTeal)
                                        TrackerCompactMacroStat("F", "$animatedFat/${nutritionTargets.fatGrams}g", NourishGold)
                                    }
                                }
                            }

                            AnimatedVisibility(
                                visible = expandMacroBreakdown,
                                enter = fadeIn(NourishMotion.standardTween()) + expandVertically(NourishMotion.standardTween()),
                                exit = fadeOut(NourishMotion.standardTween(NourishMotion.FastMs)) + shrinkVertically(NourishMotion.standardTween(NourishMotion.FastMs))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    TrackerMacroDetailBar(
                                        label = "Protein",
                                        current = totalProtein,
                                        target = nutritionTargets.proteinGrams.toLong(),
                                        accent = NourishNeonMint
                                    )
                                    TrackerMacroDetailBar(
                                        label = "Carbohydrates",
                                        current = totalCarbs,
                                        target = nutritionTargets.carbsGrams.toLong(),
                                        accent = NourishElectricTeal
                                    )
                                    TrackerMacroDetailBar(
                                        label = "Healthy Fats",
                                        current = totalFat,
                                        target = nutritionTargets.fatGrams.toLong(),
                                        accent = NourishGold
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Category Chips
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(categories) { cat ->
                        val isSelected = selectedCategory == cat
                        val chipBg by animateColorAsState(
                            targetValue = if (isSelected) NourishMint else NourishDeep2,
                            animationSpec = NourishMotion.standardTween(NourishMotion.FastMs),
                            label = "tracker_cat_$cat"
                        )
                        val chipTextColor by animateColorAsState(
                            targetValue = if (isSelected) NourishDarkText else NourishOat,
                            animationSpec = NourishMotion.standardTween(NourishMotion.FastMs),
                            label = "tracker_cat_text_$cat"
                        )
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(CircleShape)
                                .background(chipBg)
                                .border(0.75.dp, if (isSelected) NourishMint else NourishLine, CircleShape)
                                .bouncyClickable { selectedCategory = cat }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = cat,
                                color = chipTextColor,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }

                AnimatedVisibility(
                    visible = !diaryError.isNullOrBlank(),
                    enter = fadeIn(NourishMotion.standardTween()) + expandVertically(NourishMotion.standardTween()),
                    exit = fadeOut(NourishMotion.standardTween(NourishMotion.FastMs)) + shrinkVertically(NourishMotion.standardTween(NourishMotion.FastMs))
                ) {
                    Column {
                        Spacer(modifier = Modifier.height(10.dp))
                        TonalBentoTile(
                            surfaceColor = NourishPapaya.copy(alpha = 0.14f),
                            borderColor = NourishPapaya.copy(alpha = 0.45f),
                            cornerRadius = 12.dp,
                            contentPadding = PaddingValues(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(text = diaryError ?: "", color = NourishOat, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (filteredMeals.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .size(60.dp)
                                    .clip(CircleShape)
                                    .background(NourishDeep2)
                                    .border(0.75.dp, NourishLine, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(imageVector = Icons.Default.LocalDining, contentDescription = null, tint = NourishMint, modifier = Modifier.size(28.dp))
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "No meals recorded for this day",
                                color = NourishOat,
                                fontFamily = PlayfairDisplayFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 18.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (!isReadOnlyPastDate) {
                                    "Tap the + button below or scan your plate with AI to log breakfast, lunch, dinner, or snacks."
                                } else {
                                    "No meals were logged on $currentDateStr."
                                },
                                color = NourishMuted,
                                style = MaterialTheme.typography.bodySmall,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(18.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = { onNavigate("scanner") },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(containerColor = NourishDeep2, contentColor = NourishMint),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .border(0.75.dp, NourishMint.copy(alpha = 0.4f), CircleShape)
                                ) {
                                    Text("Scan Plate with AI", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                if (!isReadOnlyPastDate) {
                                    Button(
                                        onClick = { showAddDialog = true },
                                        shape = CircleShape,
                                        colors = ButtonDefaults.buttonColors(containerColor = NourishNeonMint, contentColor = NourishDarkText),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text("Log First Meal", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 112.dp)
                    ) {
                        itemsIndexed(filteredMeals, key = { _, meal -> meal.id }) { _, meal ->
                            MealItemCard(
                                meal = meal,
                                canDelete = !isReadOnlyPastDate,
                                onDelete = {
                                    if (!isReadOnlyPastDate) {
                                        scope.launch {
                                            diaryError = null
                                            try {
                                                repository.deleteMeal(meal.id)
                                            } catch (e: Exception) {
                                                diaryError = e.localizedMessage ?: "Failed to delete meal from Firestore."
                                            }
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddMealDialog(
            defaultDate = currentDateStr,
            onDismiss = { showAddDialog = false },
            onAddMeal = { meal ->
                scope.launch {
                    diaryError = null
                    try {
                        repository.addMeal(meal)
                        showAddDialog = false
                    } catch (e: Exception) {
                        diaryError = e.localizedMessage ?: "Failed to save meal to Firestore."
                        showAddDialog = false
                    }
                }
            }
        )
    }
}

@Composable
fun MacroBox(label: String, value: String, unit: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label.uppercase(),
            color = NourishMuted,
            style = NourishEditorialEyebrow.copy(fontSize = 8.sp, letterSpacing = 1.1.sp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = value,
                color = color,
                style = NourishMonoMetric.copy(fontSize = 20.sp)
            )
            Text(
                text = unit,
                color = NourishMuted,
                style = NourishMonoMetric.copy(fontSize = 10.sp, fontWeight = FontWeight.Normal),
                modifier = Modifier.padding(start = 2.dp, bottom = 3.dp)
            )
        }
    }
}

@Composable
private fun TrackerCompactMacroStat(label: String, value: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(color))
        Text(text = "$label ", color = NourishMuted, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
        Text(text = value, color = NourishOat, style = NourishMonoMetric.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold), maxLines = 1)
    }
}

@Composable
private fun TrackerMacroDetailBar(label: String, current: Long, target: Long, accent: Color) {
    val safeTarget = target.coerceAtLeast(1L)
    val ratio = (current.toFloat() / safeTarget.toFloat()).coerceIn(0f, 1f)
    val animRatio = rememberAnimatedProgress(ratio)
    val remaining = (safeTarget - current).coerceAtLeast(0L)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(text = label, color = NourishOat, fontSize = 11.sp, fontWeight = FontWeight.Medium)
            Text(
                text = if (current >= safeTarget) "${current}g · Goal met" else "${current}g / ${safeTarget}g (${remaining}g left)",
                color = accent,
                style = NourishMonoMetric.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
            )
        }
        LinearProgressIndicator(
            progress = { animRatio },
            modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
            color = accent,
            trackColor = NourishDeep,
            strokeCap = StrokeCap.Round
        )
    }
}

@Composable
fun MealItemCard(
    meal: MealItem,
    canDelete: Boolean = true,
    modifier: Modifier = Modifier,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    val imageUrl = remember(meal.name) { FoodImageHelper.resolveFoodImageUrl(meal.name) }
    val fallbackDrawable = remember(meal.name) { FoodImageHelper.resolveFoodFallbackDrawable(meal.name) }
    var expanded by remember { mutableStateOf(false) }

    TonalBentoTile(
        surfaceColor = NourishDeep2,
        borderColor = if (expanded) NourishNeonMint.copy(alpha = 0.35f) else NourishLine,
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded }
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(NourishDeep)
                        .border(0.75.dp, NourishLine, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(imageUrl)
                            .size(200, 200)
                            .crossfade(false)
                            .build(),
                        placeholder = painterResource(id = fallbackDrawable),
                        error = painterResource(id = fallbackDrawable),
                        contentDescription = meal.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = meal.mealType.uppercase(),
                        color = NourishPapaya,
                        style = NourishEditorialEyebrow.copy(fontSize = 9.sp)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = meal.name,
                        color = NourishOat,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = if (expanded) 2 else 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(text = "${meal.proteinGrams}g P", color = NourishNeonMint, style = NourishMonoMetric.copy(fontSize = 11.sp))
                        Text(text = "${meal.carbsGrams}g C", color = NourishElectricTeal, style = NourishMonoMetric.copy(fontSize = 11.sp))
                        Text(text = "${meal.fatGrams}g F", color = NourishGold, style = NourishMonoMetric.copy(fontSize = 11.sp))
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${meal.calories} kcal",
                        color = NourishNeonMint,
                        style = NourishMonoMetric.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ExpandableWidgetChevron(expanded = expanded, tint = NourishMuted)
                        if (canDelete) {
                            IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete meal",
                                    tint = NourishMuted.copy(alpha = 0.65f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MacroDistributionBar(
                        proteinGrams = meal.proteinGrams.toInt(),
                        carbsGrams = meal.carbsGrams.toInt(),
                        fatGrams = meal.fatGrams.toInt(),
                        height = 5.dp,
                        showLegend = true
                    )
                    if (meal.notes.isNotBlank()) {
                        Text(
                            text = meal.notes,
                            color = NourishMuted,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AddMealDialog(
    defaultDate: String,
    onDismiss: () -> Unit,
    onAddMeal: (MealItem) -> Unit
) {
    val context = LocalContext.current
    var mealName by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf("Lunch") }
    var calories by remember { mutableStateOf("450") }
    var protein by remember { mutableStateOf("25") }
    var carbs by remember { mutableStateOf("45") }
    var fat by remember { mutableStateOf("14") }
    var notes by remember { mutableStateOf("") }

    var catalogQuery by remember { mutableStateOf("") }
    var dialogError by remember { mutableStateOf<String?>(null) }
    val catalogResults = remember(catalogQuery) {
        if (catalogQuery.isBlank()) {
            FoodRepository.allFoods.take(8)
        } else {
            FoodRepository.searchFoods(catalogQuery).take(8)
        }
    }

    val types = listOf("Breakfast", "Lunch", "Dinner", "Snack")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NourishDeep2,
        title = {
            Text(
                text = "Log Meal to Food Diary",
                color = NourishOat,
                fontFamily = PlayfairDisplayFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 20.sp
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "SEARCH EXPANDED HEALTHY CATALOG",
                    color = NourishSaffron,
                    style = NourishEditorialEyebrow.copy(fontSize = 9.sp)
                )
                Spacer(modifier = Modifier.height(6.dp))

                OutlinedTextField(
                    value = catalogQuery,
                    onValueChange = { catalogQuery = it },
                    placeholder = { Text("Search 100+ foods, fruits, grains...", color = NourishMuted, fontSize = 12.sp) },
                    leadingIcon = {
                        Icon(imageVector = Icons.Default.Search, contentDescription = null, tint = NourishMint, modifier = Modifier.size(18.dp))
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = NourishOat,
                        unfocusedTextColor = NourishOat,
                        focusedBorderColor = NourishNeonMint,
                        unfocusedBorderColor = NourishLine,
                        focusedContainerColor = NourishDeep,
                        unfocusedContainerColor = NourishDeep
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(catalogResults) { item ->
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(NourishDeep)
                                .border(0.75.dp, NourishMint.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                .bouncyClickable {
                                    mealName = item.name
                                    calories = item.calories.toString()
                                    protein = item.proteinGrams.toString()
                                    carbs = item.carbsGrams.toString()
                                    fat = item.fatGrams.toString()
                                    notes = "From Healthy Catalog · ${item.servingSize}"
                                    dialogError = null
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(RoundedCornerShape(6.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    AsyncImage(
                                        model = ImageRequest.Builder(context)
                                            .data(item.imageUrl ?: FoodImageHelper.resolveFoodImageUrl(item.name))
                                            .size(96, 96)
                                            .crossfade(false)
                                            .build(),
                                        placeholder = painterResource(id = FoodImageHelper.resolveFoodFallbackDrawable(item.name)),
                                        error = painterResource(id = FoodImageHelper.resolveFoodFallbackDrawable(item.name)),
                                        contentDescription = item.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Column {
                                    Text(text = item.name, color = NourishOat, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                    Text(text = "${item.calories} kcal · ${item.proteinGrams}g P", color = NourishMint, style = NourishMonoMetric.copy(fontSize = 9.sp))
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    types.forEach { t ->
                        val isSelected = selectedType == t
                        val typeBg by animateColorAsState(
                            targetValue = if (isSelected) NourishMint else NourishDeep,
                            animationSpec = NourishMotion.standardTween(NourishMotion.FastMs),
                            label = "tracker_dialog_type_$t"
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(CircleShape)
                                .background(typeBg)
                                .border(0.75.dp, if (isSelected) NourishMint else NourishLine, CircleShape)
                                .bouncyClickable { selectedType = t }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = t,
                                color = if (isSelected) NourishDarkText else NourishOat,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = mealName,
                    onValueChange = {
                        mealName = it
                        if (dialogError != null) dialogError = null
                    },
                    label = { Text("Food / Meal Name", color = NourishMuted) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = NourishOat,
                        unfocusedTextColor = NourishOat,
                        focusedBorderColor = NourishMint,
                        unfocusedBorderColor = NourishLine
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("meal_name_input")
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = calories,
                        onValueChange = { calories = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Calories", color = NourishMuted) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = NourishOat,
                            unfocusedTextColor = NourishOat,
                            focusedBorderColor = NourishMint,
                            unfocusedBorderColor = NourishLine
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("meal_cal_input")
                    )
                    OutlinedTextField(
                        value = protein,
                        onValueChange = { protein = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Protein (g)", color = NourishMuted) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = NourishOat,
                            unfocusedTextColor = NourishOat,
                            focusedBorderColor = NourishMint,
                            unfocusedBorderColor = NourishLine
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = carbs,
                        onValueChange = { carbs = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Carbs (g)", color = NourishMuted) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = NourishOat,
                            unfocusedTextColor = NourishOat,
                            focusedBorderColor = NourishMint,
                            unfocusedBorderColor = NourishLine
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = fat,
                        onValueChange = { fat = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Fat (g)", color = NourishMuted) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = NourishOat,
                            unfocusedTextColor = NourishOat,
                            focusedBorderColor = NourishMint,
                            unfocusedBorderColor = NourishLine
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)", color = NourishMuted) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = NourishOat,
                        unfocusedTextColor = NourishOat,
                        focusedBorderColor = NourishMint,
                        unfocusedBorderColor = NourishLine
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                dialogError?.let { err ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = err, color = NourishPapaya, fontSize = 11.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val calVal = calories.toLongOrNull() ?: 0L
                    if (mealName.isBlank()) {
                        dialogError = "Please enter a food or meal name."
                    } else if (calVal <= 0L) {
                        dialogError = "Please enter calories greater than 0."
                    } else {
                        onAddMeal(
                            MealItem(
                                mealType = selectedType,
                                name = mealName.trim(),
                                calories = calVal,
                                proteinGrams = protein.toLongOrNull() ?: 0L,
                                carbsGrams = carbs.toLongOrNull() ?: 0L,
                                fatGrams = fat.toLongOrNull() ?: 0L,
                                date = defaultDate,
                                notes = notes.trim()
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = NourishMint,
                    contentColor = NourishDarkText
                ),
                shape = CircleShape,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("save_meal_button")
            ) {
                Text("Save Meal", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Cancel", color = NourishMuted)
            }
        }
    )
}

/**
 * Clean alias for FoodDiaryScreen to support both nomenclatures.
 */
@Composable
fun FoodDiaryScreen(
    repository: NourishRepository,
    onNavigate: (String) -> Unit
) {
    TrackerScreen(repository = repository, onNavigate = onNavigate)
}
