package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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
import com.example.R
import com.example.data.model.HealthyKitchenData
import com.example.data.model.HealthyRecipe
import com.example.data.model.MealItem
import com.example.data.model.MealPlan
import com.example.data.repository.NourishRepository
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.style.TextDecoration
import com.example.ui.components.EditorialHeroFrame
import com.example.ui.components.HairlineDivider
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
import com.example.ui.theme.NourishMotionSection
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.ui.theme.rememberAnimatedProgress
import com.example.ui.theme.bouncyClickable
import com.example.ui.theme.pressScale
import com.example.ui.theme.rememberReducedMotionEnabled
import com.example.util.FoodImageHelper
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun RecipesScreen(
    initialCategory: String = "All",
    repository: NourishRepository? = null,
    onNavigate: (String) -> Unit
) {
    val categories = listOf(
        "All",
        "Blood Sugar Friendly",
        "Heart & BP Friendly",
        "Kidney Care",
        "Gut & GERD",
        "Liver Health",
        "Thyroid & PCOS",
        "Low Purine / Gout",
        "Weight Management",
        "High Protein"
    )

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember(initialCategory) {
        mutableStateOf(
            categories.firstOrNull { it.equals(initialCategory, ignoreCase = true) } ?: "All"
        )
    }
    var selectedRecipe by remember { mutableStateOf<HealthyRecipe?>(null) }

    val filteredRecipes = HealthyKitchenData.recipes.filter { recipe ->
        val matchesCategory = selectedCategory == "All" || recipe.category.equals(selectedCategory, ignoreCase = true)
        val matchesSearch = recipe.title.contains(searchQuery, ignoreCase = true) ||
            recipe.description.contains(searchQuery, ignoreCase = true) ||
            recipe.targetDisorder.contains(searchQuery, ignoreCase = true) ||
            recipe.ingredients.any { it.contains(searchQuery, ignoreCase = true) }
        matchesCategory && matchesSearch
    }

    val reducedMotion = rememberReducedMotionEnabled()

    AnimatedContent(
        targetState = selectedRecipe,
        transitionSpec = {
            NourishMotion.run {
                screenTransition(
                    isNavigatingBack = targetState == null,
                    reducedMotion = reducedMotion
                )
            }
        },
        label = "recipes_detail_transition"
    ) { activeRecipe ->
        if (activeRecipe != null) {
            RecipeDetailView(
                recipe = activeRecipe,
                repository = repository,
                onBack = { selectedRecipe = null },
                onNavigate = onNavigate
            )
        } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "recipes_header") {
                Column {
                    Text(
                        text = "CLINICAL HEALTH KITCHEN",
                        color = NourishSaffron,
                        style = NourishEditorialEyebrow
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Condition-Specific Meals",
                        color = NourishOat,
                        style = MaterialTheme.typography.headlineLarge
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Editorial collection of 25+ clinician-reviewed recipes calibrated for glycemic stability, blood pressure, renal care, and metabolic recovery.",
                        color = NourishMuted,
                        style = MaterialTheme.typography.bodySmall,
                        lineHeight = 19.sp
                    )
                }
            }

            item(key = "recipes_hero") {
                NourishMotionSection(delayMillis = 30) {
                    EditorialHeroFrame(
                        imageRes = R.drawable.img_kitchen_cover,
                        contentDescription = "Clinical Health Kitchen seasonal whole-food table",
                        height = 172.dp,
                        cornerRadius = 22.dp,
                        onClick = {
                            filteredRecipes.firstOrNull()?.let { selectedRecipe = it }
                        }
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(14.dp)
                                .clip(CircleShape)
                                .background(NourishDeep.copy(alpha = 0.78f))
                                .border(0.75.dp, NourishLine, CircleShape)
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                LiveMotionBeacon(color = NourishSaffron, size = 5.dp)
                                Icon(imageVector = Icons.Default.Restaurant, contentDescription = null, tint = NourishSaffron, modifier = Modifier.size(12.dp))
                                Text(
                                    text = "SEASONAL CULINARY PROTOCOLS",
                                    color = NourishOat,
                                    style = NourishEditorialEyebrow.copy(fontSize = 9.sp)
                                )
                            }
                        }

                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            Text(
                                text = filteredRecipes.firstOrNull()?.title ?: "Whole-Food Metabolic Bowls",
                                color = NourishOat,
                                fontFamily = PlayfairDisplayFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 20.sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Tap to explore preparation steps & macro breakdown",
                                color = NourishMint,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }

            item(key = "recipes_search_and_chips") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text(
                                "Search 25+ recipes, ingredients, disorders...",
                                color = NourishMuted,
                                fontSize = 13.sp
                            )
                        },
                        leadingIcon = {
                            Icon(imageVector = Icons.Default.Search, contentDescription = null, tint = NourishMint)
                        },
                        trailingIcon = if (searchQuery.isNotEmpty()) {
                            {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(imageVector = Icons.Default.Close, contentDescription = "Clear recipe search", tint = NourishMuted)
                                }
                            }
                        } else null,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = NourishOat,
                            unfocusedTextColor = NourishOat,
                            focusedBorderColor = NourishNeonMint,
                            unfocusedBorderColor = NourishLine,
                            focusedContainerColor = NourishDeep2,
                            unfocusedContainerColor = NourishDeep2
                        ),
                        shape = RoundedCornerShape(16.dp),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("recipe_search_input")
                    )

                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(categories, key = { it }) { cat ->
                            val isSelected = selectedCategory == cat
                            val catBg by animateColorAsState(
                                targetValue = if (isSelected) NourishMint else NourishDeep2,
                                animationSpec = NourishMotion.standardTween(NourishMotion.FastMs),
                                label = "recipe_cat_$cat"
                            )
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(CircleShape)
                                    .background(catBg)
                                    .border(
                                        0.75.dp,
                                        if (isSelected) NourishMint else NourishLine,
                                        CircleShape
                                    )
                                    .bouncyClickable { selectedCategory = cat }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = cat,
                                    color = if (isSelected) NourishDarkText else NourishOat,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "CURATED DISHES",
                            color = NourishMuted,
                            style = NourishEditorialEyebrow
                        )
                        Text(
                            text = "SHOWING ${filteredRecipes.size} HEALTHY RECIPES",
                            color = NourishMint,
                            style = NourishMonoMetric.copy(fontSize = 11.sp)
                        )
                    }
                }
            }

            if (filteredRecipes.isEmpty()) {
                item(key = "recipes_empty") {
                    TonalBentoTile(
                        surfaceColor = NourishDeep2,
                        borderColor = NourishLine,
                        cornerRadius = 20.dp,
                        contentPadding = PaddingValues(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "No matching recipes found",
                                color = NourishOat,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Try clearing your search terms or switching back to all clinical categories.",
                                color = NourishMuted,
                                style = MaterialTheme.typography.bodySmall
                            )
                            Button(
                                onClick = {
                                    searchQuery = ""
                                    selectedCategory = "All"
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = NourishNeonMint, contentColor = NourishDarkText),
                                shape = CircleShape,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Reset Recipe Filters", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else {
                itemsIndexed(filteredRecipes, key = { _, recipe -> recipe.id }) { idx, recipe ->
                    RecipeCardItem(
                        recipe = recipe,
                        featured = idx == 0,
                        onClick = { selectedRecipe = recipe }
                    )
                }
            }
        }
        }
    }
}

fun resolveRecipeImage(recipe: HealthyRecipe): Int {
    return FoodImageHelper.resolveFoodFallbackDrawable(recipe.title, recipe.imageResId)
}

@Composable
fun RecipeCardItem(
    recipe: HealthyRecipe,
    featured: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val fallbackRes = FoodImageHelper.resolveFoodFallbackDrawable(recipe.title, recipe.imageResId)
    val imageUrl = FoodImageHelper.resolveFoodImageUrl(recipe.title, recipe.imageUrl)
    val shape = RoundedCornerShape(22.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (featured) NourishForestSlab else NourishDeep2)
            .border(0.75.dp, NourishLine, shape)
            .bouncyClickable { onClick() }
    ) {
        // Photographic Banner with Chiaroscuro Overlay
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (featured) 172.dp else 148.dp)
        ) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(imageUrl)
                    .size(640, 360)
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
                            0.0f to NourishDeep.copy(alpha = 0.25f),
                            0.55f to Color.Transparent,
                            1.0f to if (featured) NourishForestSlab else NourishDeep2
                        )
                    )
            )

            // Target Disorder Tag
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp)
                    .clip(CircleShape)
                    .background(NourishDeep.copy(alpha = 0.84f))
                    .border(0.75.dp, NourishNeonMint.copy(alpha = 0.4f), CircleShape)
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = recipe.targetDisorder.uppercase(),
                    color = NourishNeonMint,
                    style = NourishEditorialEyebrow.copy(fontSize = 9.sp)
                )
            }

            // Monospace Prep Time Pill
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
                    .clip(CircleShape)
                    .background(NourishDeep.copy(alpha = 0.84f))
                    .border(0.75.dp, NourishLine, CircleShape)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.AccessTime,
                    contentDescription = null,
                    tint = NourishSaffron,
                    modifier = Modifier.size(12.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "${recipe.prepTimeMinutes + recipe.cookTimeMinutes}m",
                    color = NourishOat,
                    style = NourishMonoMetric.copy(fontSize = 11.sp)
                )
            }
        }

        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Text(
                text = recipe.title,
                color = NourishOat,
                fontFamily = PlayfairDisplayFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 20.sp,
                lineHeight = 25.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = recipe.description,
                color = NourishMuted,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 2
            )

            Spacer(modifier = Modifier.height(14.dp))
            HairlineDivider()
            Spacer(modifier = Modifier.height(12.dp))

            // Open 4-column Monospace Macro Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MacroBadge(label = "Calories", value = "${recipe.calories} kcal", color = NourishNeonMint)
                MacroBadge(label = "Protein", value = "${recipe.proteinGrams}g", color = NourishMint)
                MacroBadge(label = "Carbs", value = "${recipe.carbsGrams}g", color = NourishGold)
                MacroBadge(label = "Fiber", value = "${recipe.fiberGrams}g", color = NourishPapaya)
            }

            Spacer(modifier = Modifier.height(10.dp))
            MacroDistributionBar(
                proteinGrams = recipe.proteinGrams,
                carbsGrams = recipe.carbsGrams,
                fatGrams = recipe.fatGrams,
                height = 5.dp,
                showLegend = true
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${recipe.ingredients.size} ingredients · ${recipe.instructions.size} steps",
                    color = NourishMuted,
                    style = NourishMonoMetric.copy(fontSize = 11.sp, fontWeight = FontWeight.Normal)
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "View Recipe",
                        color = NourishNeonMint,
                        style = MaterialTheme.typography.labelLarge
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = null,
                        tint = NourishNeonMint,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun RecipeDetailView(
    recipe: HealthyRecipe,
    repository: NourishRepository? = null,
    onBack: () -> Unit,
    onNavigate: (String) -> Unit = {}
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val checkedIngredients = remember(recipe.id) { mutableStateMapOf<Int, Boolean>() }
    val completedSteps = remember(recipe.id) { mutableStateMapOf<Int, Boolean>() }
    var selectedMealSlot by remember { mutableStateOf("Lunch") }
    var isActionBusy by remember { mutableStateOf(false) }
    var actionFeedback by remember { mutableStateOf<String?>(null) }
    var actionIsError by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp)
                .padding(bottom = 110.dp)
        ) {
            // Back Button
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .bouncyClickable { onBack() }
                    .padding(end = 12.dp)
            ) {
                Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = NourishNeonMint)
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Back to Recipes",
                    color = NourishNeonMint,
                    style = MaterialTheme.typography.labelLarge
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Hero Image Banner with Dynamic Internet Photography + Fallback
            val fallbackRes = FoodImageHelper.resolveFoodFallbackDrawable(recipe.title, recipe.imageResId)
            val imageUrl = FoodImageHelper.resolveFoodImageUrl(recipe.title, recipe.imageUrl)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(228.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .border(0.75.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(24.dp))
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(imageUrl)
                        .crossfade(true)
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
                                0.55f to NourishDeep.copy(alpha = 0.45f),
                                1.0f to NourishDeep.copy(alpha = 0.94f)
                            )
                        )
                )

                // Disorder Badge inside hero
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(14.dp)
                        .clip(CircleShape)
                        .background(NourishDeep.copy(alpha = 0.84f))
                        .border(0.75.dp, NourishNeonMint.copy(alpha = 0.45f), CircleShape)
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = recipe.targetDisorder.uppercase(),
                        color = NourishNeonMint,
                        style = NourishEditorialEyebrow.copy(fontSize = 9.sp)
                    )
                }

                // YouTube Video Button Overlay
                if (recipe.youtubeVideoUrl != null) {
                    val videoInteraction = remember { MutableInteractionSource() }
                    Button(
                        onClick = {
                            runCatching {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(recipe.youtubeVideoUrl))
                                context.startActivity(intent)
                            }.onFailure {
                                Toast.makeText(context, "Unable to open preparation video player.", Toast.LENGTH_SHORT).show()
                            }
                        },
                        interactionSource = videoInteraction,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = NourishPapaya, contentColor = NourishDarkText),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(14.dp)
                            .heightIn(min = 48.dp)
                            .pressScale(videoInteraction)
                    ) {
                        Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = "Watch Prep Video", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = recipe.title,
                color = NourishOat,
                style = MaterialTheme.typography.headlineLarge
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = recipe.description,
                color = NourishMuted,
                style = MaterialTheme.typography.bodyMedium
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Clinical Rationale Matte Forest Slab
            TonalBentoTile(
                surfaceColor = NourishForestSlab,
                borderColor = NourishNeonMint.copy(alpha = 0.28f),
                cornerRadius = 20.dp,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.Top) {
                    Icon(imageVector = Icons.Default.Spa, contentDescription = null, tint = NourishMint, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "CLINICAL RATIONALE",
                            color = NourishMint,
                            style = NourishEditorialEyebrow
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = recipe.clinicalWhy,
                            color = NourishOat,
                            style = MaterialTheme.typography.bodySmall,
                            lineHeight = 19.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Open 5-column Monospace Macro Band
            HairlineLedgerContainer(
                backgroundColor = NourishDeep2,
                cornerRadius = 18.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    MacroBadge(label = "Calories", value = "${recipe.calories} kcal", color = NourishNeonMint)
                    MacroBadge(label = "Protein", value = "${recipe.proteinGrams}g", color = NourishMint)
                    MacroBadge(label = "Carbs", value = "${recipe.carbsGrams}g", color = NourishGold)
                    MacroBadge(label = "Fat", value = "${recipe.fatGrams}g", color = NourishPapaya)
                    MacroBadge(label = "Fiber", value = "${recipe.fiberGrams}g", color = NourishNeonMint)
                }
            }

            if (repository != null) {
                Spacer(modifier = Modifier.height(18.dp))

                TonalBentoTile(
                    surfaceColor = NourishDeep2,
                    borderColor = NourishNeonMint.copy(alpha = 0.25f),
                    cornerRadius = 20.dp,
                    contentPadding = PaddingValues(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "ADD TO YOUR DAILY PLAN",
                            color = NourishNeonMint,
                            style = NourishEditorialEyebrow
                        )

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(listOf("Breakfast", "Lunch", "Dinner", "Snack")) { slot ->
                                val active = selectedMealSlot == slot
                                val slotBg by animateColorAsState(
                                    targetValue = if (active) NourishNeonMint else NourishDeep,
                                    animationSpec = NourishMotion.standardTween(NourishMotion.FastMs),
                                    label = "recipe_detail_slot_$slot"
                                )
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(CircleShape)
                                        .background(slotBg)
                                        .border(0.75.dp, if (active) NourishNeonMint else NourishLine, CircleShape)
                                        .bouncyClickable { selectedMealSlot = slot }
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = slot,
                                        color = if (active) NourishDarkText else NourishOat,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    scope.launch {
                                        isActionBusy = true
                                        actionFeedback = null
                                        runCatching {
                                            val today = LocalDate.now().toString()
                                            repository.addMeal(
                                                MealItem(
                                                    mealType = selectedMealSlot,
                                                    name = recipe.title,
                                                    calories = recipe.calories.toLong(),
                                                    proteinGrams = recipe.proteinGrams.toLong(),
                                                    carbsGrams = recipe.carbsGrams.toLong(),
                                                    fatGrams = recipe.fatGrams.toLong(),
                                                    date = today,
                                                    notes = "From Healthy Kitchen (${recipe.category})"
                                                )
                                            )
                                        }.onSuccess {
                                            actionIsError = false
                                            actionFeedback = "Logged to today's $selectedMealSlot diary."
                                        }.onFailure { err ->
                                            actionIsError = true
                                            actionFeedback = err.localizedMessage ?: "Failed logging recipe to diary."
                                        }
                                        isActionBusy = false
                                    }
                                },
                                enabled = !isActionBusy,
                                colors = ButtonDefaults.buttonColors(containerColor = NourishNeonMint, contentColor = NourishDarkText),
                                shape = CircleShape,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("recipe_log_to_diary_button")
                            ) {
                                if (isActionBusy) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), color = NourishDarkText, strokeWidth = 2.dp)
                                } else {
                                    Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Log to Diary", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }

                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        isActionBusy = true
                                        actionFeedback = null
                                        runCatching {
                                            val todayDay = LocalDate.now().dayOfWeek.getDisplayName(TextStyle.FULL, Locale.ENGLISH)
                                            repository.saveMealPlan(
                                                MealPlan(
                                                    dayOfWeek = todayDay,
                                                    mealType = selectedMealSlot,
                                                    recipeName = recipe.title,
                                                    description = recipe.description,
                                                    caloriesEstimate = recipe.calories.toLong(),
                                                    ingredients = recipe.ingredients.joinToString(", ") +
                                                        " (Protein: ${recipe.proteinGrams}g, Carbs: ${recipe.carbsGrams}g, Fat: ${recipe.fatGrams}g)"
                                                )
                                            )
                                        }.onSuccess {
                                            actionIsError = false
                                            actionFeedback = "Pinned to $selectedMealSlot in Meal Planner."
                                        }.onFailure { err ->
                                            actionIsError = true
                                            actionFeedback = err.localizedMessage ?: "Failed pinning recipe to planner."
                                        }
                                        isActionBusy = false
                                    }
                                },
                                enabled = !isActionBusy,
                                shape = CircleShape,
                                border = androidx.compose.foundation.BorderStroke(0.75.dp, NourishMint.copy(alpha = 0.5f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = NourishMint),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("recipe_pin_to_planner_button")
                            ) {
                                Icon(imageVector = Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Pin to Planner", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }

                        AnimatedVisibility(
                            visible = actionFeedback != null,
                            enter = fadeIn(NourishMotion.standardTween()) + expandVertically(NourishMotion.standardTween()),
                            exit = fadeOut(NourishMotion.standardTween(NourishMotion.FastMs)) + shrinkVertically(NourishMotion.standardTween(NourishMotion.FastMs))
                        ) {
                            val msg = actionFeedback ?: ""
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = if (actionIsError) NourishPapaya else NourishNeonMint,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = msg,
                                        color = if (actionIsError) NourishPapaya else NourishNeonMint,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                if (!actionIsError && msg.isNotEmpty()) {
                                    val dest = if (msg.contains("Planner")) "planner" else "tracker"
                                    val label = if (msg.contains("Planner")) "Open Planner →" else "Open Diary →"
                                    Text(
                                        text = label,
                                        color = NourishGold,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .bouncyClickable { onNavigate(dest) }
                                            .padding(horizontal = 8.dp, vertical = 14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            val preppedCount = checkedIngredients.count { it.value }
            val prepRatio = if (recipe.ingredients.isNotEmpty()) preppedCount.toFloat() / recipe.ingredients.size else 0f
            val animPrepRatio = rememberAnimatedProgress(prepRatio)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "INGREDIENTS CHECKLIST",
                    color = NourishSaffron,
                    style = NourishEditorialEyebrow
                )
                Text(
                    text = "$preppedCount/${recipe.ingredients.size} PREPPED",
                    color = if (preppedCount == recipe.ingredients.size && recipe.ingredients.isNotEmpty()) NourishNeonMint else NourishMint,
                    style = NourishMonoMetric.copy(fontSize = 11.sp)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { animPrepRatio },
                modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
                color = NourishNeonMint,
                trackColor = NourishDeep2,
                strokeCap = StrokeCap.Round
            )
            Spacer(modifier = Modifier.height(10.dp))

            HairlineLedgerContainer(backgroundColor = NourishDeep2) {
                recipe.ingredients.forEachIndexed { index, ingredient ->
                    val isChecked = checkedIngredients[index] == true
                    if (index > 0) HairlineDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .bouncyClickable { checkedIngredients[index] = !isChecked }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = isChecked,
                            onCheckedChange = { checkedIngredients[index] = it },
                            colors = CheckboxDefaults.colors(
                                checkedColor = NourishMint,
                                checkmarkColor = NourishDarkText,
                                uncheckedColor = NourishMuted
                            )
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = ingredient,
                            color = if (isChecked) NourishMuted else NourishOat,
                            textDecoration = if (isChecked) TextDecoration.LineThrough else TextDecoration.None,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Interactive Step-by-Step Cooking Preparation Ledger
            val stepsDoneCount = completedSteps.count { it.value }
            val stepRatio = if (recipe.instructions.isNotEmpty()) stepsDoneCount.toFloat() / recipe.instructions.size else 0f
            val animStepRatio = rememberAnimatedProgress(stepRatio)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "STEP-BY-STEP PREPARATION",
                    color = NourishSaffron,
                    style = NourishEditorialEyebrow
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "$stepsDoneCount/${recipe.instructions.size} DONE",
                        color = if (stepsDoneCount == recipe.instructions.size && recipe.instructions.isNotEmpty()) NourishNeonMint else NourishElectricTeal,
                        style = NourishMonoMetric.copy(fontSize = 11.sp)
                    )
                    if (stepsDoneCount > 0) {
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .bouncyClickable { completedSteps.clear() }
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Reset", color = NourishMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { animStepRatio },
                modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
                color = NourishElectricTeal,
                trackColor = NourishDeep2,
                strokeCap = StrokeCap.Round
            )
            Spacer(modifier = Modifier.height(10.dp))

            HairlineLedgerContainer(backgroundColor = NourishDeep2) {
                recipe.instructions.forEachIndexed { index, step ->
                    val done = completedSteps[index] == true
                    if (index > 0) HairlineDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .bouncyClickable { completedSteps[index] = !done }
                            .padding(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        if (done) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Step completed",
                                tint = NourishNeonMint,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(18.dp))
                        } else {
                            Text(
                                text = String.format("%02d", index + 1),
                                color = NourishMint,
                                style = NourishMonoMetric.copy(fontSize = 14.sp),
                                modifier = Modifier.width(28.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                        }
                        Text(
                            text = step,
                            color = if (done) NourishMuted else NourishOat,
                            textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MacroBadge(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label.uppercase(),
            color = NourishMuted,
            style = NourishEditorialEyebrow.copy(fontSize = 8.sp, letterSpacing = 1.sp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            color = color,
            style = NourishMonoMetric.copy(fontSize = 13.sp)
        )
    }
}

/**
 * Direct alias for HealthyKitchenScreen
 */
@Composable
fun HealthyKitchenScreen(onNavigate: (String) -> Unit) {
    RecipesScreen(onNavigate = onNavigate)
}
