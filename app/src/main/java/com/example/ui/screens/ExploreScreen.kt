package com.example.ui.screens

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.model.FoodItem
import com.example.data.model.MealItem
import com.example.data.model.MealPlan
import com.example.data.repository.FoodRepository
import com.example.data.repository.NourishRepository
import com.example.ui.components.EditorialSectionHeader
import com.example.ui.components.LiveMotionBeacon
import com.example.ui.components.NourishAmbientBackdrop
import com.example.ui.components.TonalBentoTile
import com.example.ui.theme.NourishCard
import com.example.ui.theme.NourishDarkText
import com.example.ui.theme.NourishDeep2
import com.example.ui.theme.NourishEditorialEyebrow
import com.example.ui.theme.NourishElectricTeal
import com.example.ui.theme.NourishGold
import com.example.ui.theme.NourishLavender
import com.example.ui.theme.NourishLine
import com.example.ui.theme.NourishMint
import com.example.ui.theme.NourishMonoMetric
import com.example.ui.theme.NourishMotion
import com.example.ui.theme.NourishMuted
import com.example.ui.theme.NourishNeonMint
import com.example.ui.theme.NourishOat
import com.example.ui.theme.NourishPapaya
import com.example.ui.theme.NourishSaffron
import androidx.compose.ui.draw.scale
import com.example.ui.theme.NourishMotionSection
import com.example.ui.theme.bouncyClickable
import com.example.ui.theme.pressScale
import com.example.util.DateUtils
import com.example.util.FoodImageHelper
import kotlinx.coroutines.launch

private const val EXPLORE_PREFS = "nourish_food_favorites"
private const val KEY_FAVORITES = "fav_food_names"

@Composable
fun ExploreScreen(
    repository: NourishRepository
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(EXPLORE_PREFS, Context.MODE_PRIVATE) }

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var selectedRegion by remember { mutableStateOf("All Regions") }
    var selectedDiet by remember { mutableStateOf("All Diets") }
    var selectedNutrition by remember { mutableStateOf("All Nutrition") }
    var favoritesOnly by remember { mutableStateOf(false) }

    var favoriteNames by remember {
        mutableStateOf(prefs.getStringSet(KEY_FAVORITES, emptySet())?.toSet() ?: emptySet())
    }
    var inspectingFood by remember { mutableStateOf<FoodItem?>(null) }

    val loggedMap = remember { mutableStateMapOf<String, Boolean>() }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var logError by remember { mutableStateOf<String?>(null) }

    val todayStr = remember { DateUtils.todayString() }
    val todayMeals by repository.observeMeals(todayStr).collectAsState(initial = emptyList())

    fun toggleFavorite(name: String) {
        val next = favoriteNames.toMutableSet()
        if (next.contains(name)) next.remove(name) else next.add(name)
        favoriteNames = next
        prefs.edit().putStringSet(KEY_FAVORITES, next).apply()
    }

    val filteredList = remember(searchQuery, selectedCategory, selectedRegion, selectedDiet, selectedNutrition, favoritesOnly, favoriteNames) {
        FoodRepository.searchFoods(
            query = searchQuery,
            category = selectedCategory,
            region = selectedRegion,
            dietaryType = selectedDiet,
            nutritionFilter = selectedNutrition
        ).let { list ->
            if (favoritesOnly) list.filter { favoriteNames.contains(it.name) } else list
        }
    }

    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            EditorialSectionHeader(
                eyebrow = "INDIAN & GLOBAL FOOD ATLAS",
                title = "Food & Ingredient Library",
                subtitle = "Explore ${FoodRepository.allFoods.size}+ regional Indian breakfasts, meals, and whole foods. Tap any dish for ingredients & prep.",
                eyebrowColor = NourishSaffron
            )

            Spacer(modifier = Modifier.height(12.dp))

            NourishMotionSection(delayMillis = 30) {
                Column {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search dosa, poha, litti, millet, ingredient...", color = NourishMuted, fontSize = 12.sp) },
                        leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = null, tint = NourishNeonMint) },
                        trailingIcon = if (searchQuery.isNotEmpty()) {
                            {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(imageVector = Icons.Default.Close, contentDescription = "Clear food search", tint = NourishMuted)
                                }
                            }
                        } else null,
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = NourishOat,
                            unfocusedTextColor = NourishOat,
                            focusedBorderColor = NourishNeonMint,
                            unfocusedBorderColor = NourishLine,
                            focusedContainerColor = NourishCard,
                            unfocusedContainerColor = NourishCard
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("food_catalog_search_input")
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Region Filter Chips
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(FoodRepository.regions) { reg ->
                            FilterPill(label = reg, selected = selectedRegion == reg) { selectedRegion = reg }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Category Filter Chips
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(FoodRepository.categories) { cat ->
                            FilterPill(label = cat, selected = selectedCategory == cat, accent = NourishElectricTeal) { selectedCategory = cat }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Dietary, Nutrition & Favorites Row
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        item {
                            FilterPill(
                                label = "Saved (${favoriteNames.size})",
                                selected = favoritesOnly,
                                accent = NourishGold
                            ) { favoritesOnly = !favoritesOnly }
                        }
                        items(FoodRepository.dietaryTypes) { diet ->
                            FilterPill(label = diet, selected = selectedDiet == diet, accent = NourishMint) { selectedDiet = diet }
                        }
                        items(FoodRepository.nutritionFilters) { nut ->
                            FilterPill(label = nut, selected = selectedNutrition == nut, accent = NourishLavender) { selectedNutrition = nut }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    LiveMotionBeacon(color = NourishSaffron, size = 5.dp)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "SHOWING ${filteredList.size} DISHES • VALUES ARE ESTIMATES",
                        color = NourishMuted,
                        style = NourishEditorialEyebrow
                    )
                }
                if (selectedRegion != "All Regions" || selectedCategory != "All" || selectedDiet != "All Diets" || selectedNutrition != "All Nutrition" || favoritesOnly || searchQuery.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clickable {
                                searchQuery = ""
                                selectedRegion = "All Regions"
                                selectedCategory = "All"
                                selectedDiet = "All Diets"
                                selectedNutrition = "All Nutrition"
                                favoritesOnly = false
                            }
                            .padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Reset",
                            color = NourishNeonMint,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = statusMessage != null,
                enter = fadeIn(NourishMotion.standardTween()) + expandVertically(NourishMotion.standardTween()),
                exit = fadeOut(NourishMotion.standardTween(NourishMotion.FastMs)) + shrinkVertically(NourishMotion.standardTween(NourishMotion.FastMs))
            ) {
                Column {
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(NourishNeonMint.copy(alpha = 0.14f))
                            .border(0.75.dp, NourishNeonMint.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                            .padding(8.dp)
                    ) {
                        Text(statusMessage ?: "", color = NourishNeonMint, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            AnimatedVisibility(
                visible = !logError.isNullOrBlank(),
                enter = fadeIn(NourishMotion.standardTween()) + expandVertically(NourishMotion.standardTween()),
                exit = fadeOut(NourishMotion.standardTween(NourishMotion.FastMs)) + shrinkVertically(NourishMotion.standardTween(NourishMotion.FastMs))
            ) {
                Column {
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(NourishPapaya.copy(alpha = 0.14f))
                            .border(0.75.dp, NourishPapaya.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                            .padding(8.dp)
                    ) {
                        Text(logError ?: "", color = NourishPapaya, fontSize = 11.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 110.dp)
            ) {
                if (filteredList.isEmpty()) {
                    item {
                        TonalBentoTile(
                            modifier = Modifier.fillMaxWidth(),
                            surfaceColor = NourishCard,
                            cornerRadius = 18.dp,
                            contentPadding = PaddingValues(20.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("No matching foods found", color = NourishOat, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Adjust your region, diet, or search query to browse all ${FoodRepository.allFoods.size}+ dishes.",
                                    color = NourishMuted,
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Button(
                                    onClick = {
                                        searchQuery = ""
                                        selectedRegion = "All Regions"
                                        selectedCategory = "All"
                                        selectedDiet = "All Diets"
                                        selectedNutrition = "All Nutrition"
                                        favoritesOnly = false
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = NourishNeonMint, contentColor = NourishDarkText),
                                    shape = RoundedCornerShape(99.dp),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Reset All Filters", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
                itemsIndexed(filteredList, key = { _, item -> item.name }) { index, item ->
                    val isLogged = loggedMap[item.name] == true || todayMeals.any { it.name.equals(item.name, ignoreCase = true) }
                    val isFav = favoriteNames.contains(item.name)
                    val fallbackRes = FoodImageHelper.resolveFoodFallbackDrawable(item.name)
                    val imageUrl = FoodImageHelper.resolveFoodImageUrl(item.name, item.imageUrl)

                    TonalBentoTile(
                        modifier = Modifier.fillMaxWidth(),
                        surfaceColor = NourishCard,
                        cornerRadius = 18.dp,
                        contentPadding = PaddingValues(12.dp),
                        onClick = { inspectingFood = item }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(NourishDeep2)
                            ) {
                                AsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(imageUrl)
                                        .size(180, 180)
                                        .crossfade(false)
                                        .build(),
                                    placeholder = painterResource(id = fallbackRes),
                                    error = painterResource(id = fallbackRes),
                                    contentDescription = item.name,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text("${item.emoji} ${item.name}", color = NourishOat, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 2)
                                Text(
                                    text = "${item.region} · ${item.dietaryType} · ${item.servingSize}",
                                    color = NourishMuted,
                                    fontSize = 10.sp
                                )
                                Text(
                                    text = "Est. ${item.calories} kcal · ${item.proteinGrams}g P · ${item.carbsGrams}g C · ${item.fatGrams}g F · ${item.fiberGrams}g fib",
                                    color = NourishNeonMint,
                                    style = NourishMonoMetric.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                                )
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                val favTint by animateColorAsState(
                                    targetValue = if (isFav) NourishGold else NourishMuted,
                                    animationSpec = NourishMotion.standardTween(NourishMotion.FastMs),
                                    label = "explore_fav_tint"
                                )
                                val favScale by animateFloatAsState(
                                    targetValue = if (isFav) 1.15f else 1f,
                                    animationSpec = NourishMotion.standardTween(NourishMotion.FastMs),
                                    label = "explore_fav_scale"
                                )
                                IconButton(
                                    onClick = { toggleFavorite(item.name) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isFav) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                        contentDescription = if (isFav) "Remove Favorite" else "Save Favorite",
                                        tint = favTint,
                                        modifier = Modifier
                                            .size(18.dp)
                                            .scale(favScale)
                                    )
                                }

                                if (isLogged) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(NourishNeonMint.copy(alpha = 0.2f))
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(imageVector = Icons.Default.Check, contentDescription = null, tint = NourishNeonMint, modifier = Modifier.size(12.dp))
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text("Logged", color = NourishNeonMint, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                } else {
                                    val addButtonInteraction = remember { MutableInteractionSource() }
                                    Button(
                                        onClick = {
                                            scope.launch {
                                                logError = null
                                                statusMessage = null
                                                try {
                                                    val mealSlot = when (item.category) {
                                                        "Breakfast Options" -> "Breakfast"
                                                        "Beverages & Hydration", "Healthy Snacks" -> "Snack"
                                                        else -> "Lunch"
                                                    }
                                                    repository.addMeal(
                                                        MealItem(
                                                            mealType = mealSlot,
                                                            name = item.name,
                                                            calories = item.calories.toLong(),
                                                            proteinGrams = item.proteinGrams.toLong(),
                                                            carbsGrams = item.carbsGrams.toLong(),
                                                            fatGrams = item.fatGrams.toLong(),
                                                            date = todayStr,
                                                            notes = "${item.region} • Est. nutrition (${item.servingSize})"
                                                        )
                                                    )
                                                    loggedMap[item.name] = true
                                                } catch (e: Exception) {
                                                    logError = e.localizedMessage ?: "Failed to log food item."
                                                }
                                            }
                                        },
                                        interactionSource = addButtonInteraction,
                                        shape = RoundedCornerShape(99.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = NourishDeep2, contentColor = NourishNeonMint),
                                        modifier = Modifier
                                            .pressScale(addButtonInteraction)
                                            .border(0.75.dp, NourishNeonMint.copy(alpha = 0.45f), RoundedCornerShape(99.dp))
                                            .heightIn(min = 48.dp)
                                    ) {
                                        Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(13.dp))
                                        Spacer(modifier = Modifier.width(2.dp))
                                        Text("Add", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    inspectingFood?.let { food ->
        AlertDialog(
            onDismissRequest = { inspectingFood = null },
            containerColor = NourishDeep2,
            title = {
                Column {
                    Text("${food.emoji} ${food.name}", color = NourishOat, style = MaterialTheme.typography.titleLarge)
                    if (food.alternativeNames.isNotBlank()) {
                        Text("Also known as: ${food.alternativeNames}", color = NourishMint, fontSize = 11.sp)
                    }
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${food.region} • ${food.dietaryType} • ${food.category}", color = NourishGold, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    if (food.description.isNotBlank()) {
                        Text(food.description, color = NourishOat, fontSize = 12.sp)
                    }
                    Text(
                        text = "Estimated per ${food.servingSize}: ${food.calories} kcal | ${food.proteinGrams}g P | ${food.carbsGrams}g C | ${food.fatGrams}g F | ${food.fiberGrams}g fiber",
                        color = NourishNeonMint,
                        style = NourishMonoMetric.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    )
                    if (food.ingredients.isNotBlank()) {
                        Text("Ingredients: ${food.ingredients}", color = NourishMuted, fontSize = 11.sp)
                    }
                    if (food.preparationMethod.isNotBlank()) {
                        Text("Preparation: ${food.preparationMethod}", color = NourishMuted, fontSize = 11.sp)
                    }
                    if (food.micronutrients.isNotBlank()) {
                        Text("Key Micronutrients: ${food.micronutrients}", color = NourishElectricTeal, fontSize = 11.sp)
                    }
                    Text("Allergens: ${food.allergens}", color = NourishPapaya, fontSize = 11.sp)
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val target = food
                            inspectingFood = null
                            scope.launch {
                                logError = null
                                statusMessage = null
                                try {
                                    val mealSlot = when (target.category) {
                                        "Breakfast Options" -> "Breakfast"
                                        "Beverages & Hydration", "Healthy Snacks" -> "Snack"
                                        else -> "Lunch"
                                    }
                                    repository.addMeal(
                                        MealItem(
                                            mealType = mealSlot,
                                            name = target.name,
                                            calories = target.calories.toLong(),
                                            proteinGrams = target.proteinGrams.toLong(),
                                            carbsGrams = target.carbsGrams.toLong(),
                                            fatGrams = target.fatGrams.toLong(),
                                            date = todayStr,
                                            notes = "${target.region} • Est. nutrition (${target.servingSize})"
                                        )
                                    )
                                    loggedMap[target.name] = true
                                    statusMessage = "Logged \"${target.name}\" to today's $mealSlot diary."
                                } catch (e: Exception) {
                                    logError = e.localizedMessage ?: "Failed logging food item."
                                }
                            }
                        },
                        border = androidx.compose.foundation.BorderStroke(0.75.dp, NourishMint.copy(alpha = 0.5f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NourishMint),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Log Today", fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = {
                            val target = food
                            inspectingFood = null
                            scope.launch {
                                logError = null
                                statusMessage = null
                                try {
                                    val slot = when (target.category) {
                                        "Breakfast Options" -> "Breakfast"
                                        "Healthy Snacks", "Beverages & Hydration" -> "Snack"
                                        else -> "Lunch"
                                    }
                                    repository.saveMealPlan(
                                        MealPlan(
                                            dayOfWeek = DateUtils.currentDayOfWeekName(),
                                            mealType = slot,
                                            recipeName = target.name,
                                            description = target.description.ifBlank { "${target.region} • ${target.servingSize}" },
                                            caloriesEstimate = target.calories.toLong(),
                                            ingredients = target.ingredients
                                        )
                                    )
                                    statusMessage = "Pinned \"${target.name}\" to Meal Planner ($slot)."
                                } catch (e: Exception) {
                                    logError = e.localizedMessage ?: "Failed pinning to planner."
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NourishNeonMint, contentColor = NourishDarkText),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Pin to Planner", fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { inspectingFood = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Close", color = NourishMuted)
                }
            }
        )
    }
}

@Composable
private fun FilterPill(
    label: String,
    selected: Boolean,
    accent: Color = NourishNeonMint,
    onClick: () -> Unit
) {
    val bg by animateColorAsState(
        targetValue = if (selected) accent else NourishCard,
        animationSpec = NourishMotion.standardTween(NourishMotion.FastMs),
        label = "explore_pill_bg"
    )
    val border by animateColorAsState(
        targetValue = if (selected) accent else NourishLine,
        animationSpec = NourishMotion.standardTween(NourishMotion.FastMs),
        label = "explore_pill_border"
    )
    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(99.dp))
            .background(bg)
            .border(0.75.dp, border, RoundedCornerShape(99.dp))
            .bouncyClickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) NourishDarkText else NourishOat,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
    }
}
