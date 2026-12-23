package com.example.ui.screens

import android.content.Context
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import com.example.data.model.DisorderProtocol
import com.example.data.model.DisorderProtocolsData
import com.example.ui.components.EditorialSectionHeader
import com.example.ui.components.HairlineDivider
import com.example.ui.components.HairlineLedgerContainer
import com.example.ui.components.LiveMotionBeacon
import com.example.ui.components.NourishAmbientBackdrop
import com.example.ui.components.TonalBentoTile
import com.example.ui.theme.NourishCard
import com.example.ui.theme.NourishCardLight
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
import com.example.ui.theme.NourishMuted
import com.example.ui.theme.NourishNeonMint
import com.example.ui.theme.NourishOat
import com.example.ui.theme.NourishPapaya
import com.example.ui.theme.NourishMotionSection
import com.example.ui.theme.bouncyClickable
import com.example.ui.theme.pressScale
import com.example.ui.theme.rememberAnimatedInt

@Composable
fun DisordersScreen(
    onNavigate: (String) -> Unit
) {
    val context = LocalContext.current
    val todayStr = remember { LocalDate.now().toString() }
    val checklistPrefs = remember { context.getSharedPreferences("nourish_disorder_checklist", Context.MODE_PRIVATE) }

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var selectedProtocol by remember { mutableStateOf(DisorderProtocolsData.protocols.first()) }

    val categories = listOf(
        "All", "Metabolic", "Cardiovascular", "Endocrine & Hormonal",
        "Gastrointestinal", "Renal & Hepatic", "Musculoskeletal & Autoimmune", "Respiratory"
    )

    val checklistKeys = remember {
        listOf(
            "check_sugar_morning",
            "check_walk_post_meal",
            "check_hydration",
            "check_medication_timely"
        )
    }

    val checklistState = remember(todayStr) {
        mutableStateMapOf<String, Boolean>().apply {
            checklistKeys.forEach { key ->
                put(key, checklistPrefs.getBoolean("${todayStr}_$key", false))
            }
        }
    }

    val filteredProtocols = DisorderProtocolsData.protocols.filter { proto ->
        val matchesSearch = proto.name.contains(searchQuery, ignoreCase = true) ||
            proto.subtitle.contains(searchQuery, ignoreCase = true) ||
            proto.superfoods.any { it.contains(searchQuery, ignoreCase = true) } ||
            proto.clinicalDos.any { it.contains(searchQuery, ignoreCase = true) }
        val matchesCategory = selectedCategory == "All" || proto.category.equals(selectedCategory, ignoreCase = true)
        matchesSearch && matchesCategory
    }

    LaunchedEffect(filteredProtocols) {
        if (filteredProtocols.isNotEmpty() && filteredProtocols.none { it.id == selectedProtocol.id }) {
            selectedProtocol = filteredProtocols.first()
        }
    }

    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
                .padding(bottom = 110.dp)
        ) {
            EditorialSectionHeader(
                eyebrow = "EVIDENCE-BASED CHRONIC CARE",
                title = "Disorder Care Hub",
                subtitle = "Evidence-aligned educational guides, biomarker targets, symptoms, urgent warning signs, and dietary boundaries. Educational only — does not diagnose disease.",
                eyebrowColor = NourishPapaya
            )

            Spacer(modifier = Modifier.height(14.dp))

            NourishMotionSection(delayMillis = 30) {
                Column {
                    val hospitalsInteraction = remember { MutableInteractionSource() }
                    Button(
                        onClick = { onNavigate("care") },
                        interactionSource = hospitalsInteraction,
                        colors = ButtonDefaults.buttonColors(containerColor = NourishCard, contentColor = NourishNeonMint),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .pressScale(hospitalsInteraction)
                            .border(0.75.dp, NourishNeonMint.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                            .testTag("disorders_find_hospitals_button")
                    ) {
                        LiveMotionBeacon(color = NourishPapaya, size = 5.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(imageVector = Icons.Default.MedicalServices, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Find Real Nearby Hospitals & Emergency Help (112 / 108)", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Search Bar
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search disorders (e.g. Sugar, BP, Cholesterol, Thyroid, GERD, Gout, Kidney)...", color = NourishMuted, fontSize = 12.sp) },
                        leadingIcon = {
                            Icon(imageVector = Icons.Default.Search, contentDescription = null, tint = NourishMint)
                        },
                        trailingIcon = if (searchQuery.isNotEmpty()) {
                            {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(imageVector = Icons.Default.Close, contentDescription = "Clear disorder search", tint = NourishMuted)
                                }
                            }
                        } else null,
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = NourishOat,
                            unfocusedTextColor = NourishOat,
                            focusedBorderColor = NourishMint,
                            unfocusedBorderColor = NourishLine,
                            focusedContainerColor = NourishCard,
                            unfocusedContainerColor = NourishCard
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("disorder_search_input")
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Category Filter Chips
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(categories) { cat ->
                            val isSelected = selectedCategory == cat
                            val chipBg by animateColorAsState(
                                targetValue = if (isSelected) NourishNeonMint else NourishCard,
                                animationSpec = NourishMotion.standardTween(NourishMotion.FastMs),
                                label = "disorder_cat_$cat"
                            )
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(chipBg)
                                    .border(0.75.dp, if (isSelected) NourishNeonMint else NourishLine, RoundedCornerShape(99.dp))
                                    .bouncyClickable { selectedCategory = cat }
                                    .padding(horizontal = 13.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = cat,
                                    color = if (isSelected) NourishDarkText else NourishOat,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "SELECT CONDITION (${filteredProtocols.size} AVAILABLE)",
                color = NourishMuted,
                style = NourishEditorialEyebrow
            )
            Spacer(modifier = Modifier.height(8.dp))

            if (filteredProtocols.isEmpty()) {
                TonalBentoTile(
                    surfaceColor = NourishCard,
                    borderColor = NourishLine,
                    cornerRadius = 18.dp,
                    contentPadding = PaddingValues(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("No matching conditions found", color = NourishOat, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "Clear your search or select 'All' categories to explore all 15 chronic care guides.",
                            color = NourishMuted,
                            fontSize = 12.sp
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
                            Text("Reset Condition Filters", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            } else {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredProtocols) { proto ->
                        val isCurrent = selectedProtocol.id == proto.id
                        TonalBentoTile(
                            surfaceColor = if (isCurrent) NourishCardLight else NourishCard,
                            borderColor = if (isCurrent) NourishNeonMint else NourishLine,
                            cornerRadius = 14.dp,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            onClick = { selectedProtocol = proto },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Column {
                                Text(
                                    text = proto.name,
                                    color = if (isCurrent) NourishNeonMint else NourishOat,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = proto.category,
                                    color = NourishMuted,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                AnimatedContent(
                    targetState = selectedProtocol,
                    transitionSpec = {
                        fadeIn(NourishMotion.standardTween(NourishMotion.StandardMs)) togetherWith
                            fadeOut(NourishMotion.standardTween(NourishMotion.FastMs))
                    },
                    label = "disorder_detail_transition"
                ) { activeProtocol ->
                    DisorderDetailCard(protocol = activeProtocol, onNavigate = onNavigate)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            val completedCount = checklistState.count { it.value }
            val animatedCompleted = rememberAnimatedInt(target = completedCount)
            NourishMotionSection(delayMillis = 120) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "TODAY'S CHRONIC CARE CHECKLIST",
                            color = NourishPapaya,
                            style = NourishEditorialEyebrow
                        )
                        Text(
                            text = "$animatedCompleted / 4 DONE",
                            color = if (completedCount == 4) NourishNeonMint else NourishMint,
                            style = NourishMonoMetric.copy(fontSize = 11.sp)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))

                    val checklistItems = listOf(
                        Triple("check_sugar_morning", "Morning Biomarker Check-In", "Log fasting blood sugar or blood pressure in morning check-in form"),
                        Triple("check_walk_post_meal", "15-Min Post-Meal Brisk Walk", "Activates non-insulin GLUT4 glucose uptake and vascular elasticity"),
                        Triple("check_hydration", "Hydrate Steadily (2.5L - 3.0L)", "Prevents hemoconcentration and supports renal solute excretion"),
                        Triple("check_medication_timely", "Take Timetable Prescriptions", "Never skip prescribed chronic medication doses")
                    )

                    HairlineLedgerContainer(
                        cornerRadius = 18.dp
                    ) {
                        checklistItems.forEachIndexed { index, (key, title, subtitle) ->
                            if (index > 0) HairlineDivider()
                            val checked = checklistState[key] == true
                            val rowBg by animateColorAsState(
                                targetValue = if (checked) NourishNeonMint.copy(alpha = 0.08f) else NourishDeep2,
                                animationSpec = NourishMotion.standardTween(NourishMotion.FastMs),
                                label = "disorder_check_row_$key"
                            )
                            val circleBg by animateColorAsState(
                                targetValue = if (checked) NourishNeonMint else NourishDeep,
                                animationSpec = NourishMotion.standardTween(NourishMotion.FastMs),
                                label = "disorder_check_circle_$key"
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .background(rowBg)
                                    .bouncyClickable {
                                        val next = !checked
                                        checklistState[key] = next
                                        checklistPrefs.edit().putBoolean("${todayStr}_$key", next).apply()
                                    }
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(circleBg)
                                        .border(0.75.dp, NourishNeonMint, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (checked) {
                                        Icon(imageVector = Icons.Default.Check, contentDescription = null, tint = NourishDarkText, modifier = Modifier.size(16.dp))
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(text = title, color = if (checked) NourishMint else NourishOat, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    Text(text = subtitle, color = NourishMuted, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DisorderDetailCard(
    protocol: DisorderProtocol,
    onNavigate: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Emergency Alert Slab
        TonalBentoTile(
            modifier = Modifier.fillMaxWidth(),
            surfaceColor = NourishDeep2,
            borderColor = NourishPapaya.copy(alpha = 0.45f),
            cornerRadius = 20.dp,
            contentPadding = PaddingValues(18.dp)
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Default.Emergency, contentDescription = null, tint = NourishPapaya, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "CRISIS ALERT & EMERGENCY THRESHOLD",
                        color = NourishPapaya,
                        style = NourishEditorialEyebrow
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Critical Cutoff: ${protocol.emergencyThreshold}",
                    color = NourishOat,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Immediate Action Protocol:",
                    color = NourishGold,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                protocol.crisisActionPlan.forEach { action ->
                    Text(
                        text = "• $action",
                        color = NourishMuted,
                        fontSize = 12.sp,
                        lineHeight = 18.sp
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Urgent Medical Warning Signs: ${protocol.urgentWarningSigns}",
                    color = NourishPapaya,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 16.sp
                )
            }
        }

        // Clinical Education & Biomarker Ledger
        HairlineLedgerContainer(cornerRadius = 18.dp) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(text = "CLINICAL EDUCATION OVERVIEW", color = NourishMint, style = NourishEditorialEyebrow)
                Text(text = "Common Symptoms: ${protocol.commonSymptoms}", color = NourishOat, fontSize = 12.sp)
                Text(text = "Possible Causes: ${protocol.possibleCauses}", color = NourishMuted, fontSize = 11.sp)
                Text(text = "Prevention & Control: ${protocol.preventionGuidance}", color = NourishMuted, fontSize = 11.sp)
                Text(text = "Reference: ${protocol.verifiedMedicalReference} • Educational guidance, not a diagnosis.", color = NourishGold, fontSize = 10.sp)
            }
            HairlineDivider()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(NourishForestSlab.copy(alpha = 0.7f))
                    .padding(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Default.MedicalServices, contentDescription = null, tint = NourishMint, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "SAFE BIOMARKER TARGETS",
                        color = NourishMint,
                        style = NourishEditorialEyebrow
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = protocol.safeBiomarkerRange,
                    color = NourishNeonMint,
                    style = NourishMonoMetric.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = "Testing Cadence: ${protocol.monitoringSchedule}", color = NourishMuted, fontSize = 11.sp)
            }
        }

        // Clinical Do's & Prohibited Limits Ledger
        HairlineLedgerContainer(cornerRadius = 18.dp) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(text = "CLINICAL DO'S & DAILY INTERVENTIONS", color = NourishMint, style = NourishEditorialEyebrow)
                Spacer(modifier = Modifier.height(8.dp))
                protocol.clinicalDos.forEach { item ->
                    Text(text = "✓ $item", color = NourishOat, fontSize = 12.sp, lineHeight = 18.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                }
            }
            HairlineDivider()
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Default.Warning, contentDescription = null, tint = NourishPapaya, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = "STRICTLY PROHIBITED (THE LIMITS)", color = NourishPapaya, style = NourishEditorialEyebrow)
                }
                Spacer(modifier = Modifier.height(8.dp))
                protocol.strictlyProhibited.forEach { limit ->
                    Text(text = "× $limit", color = NourishMuted, fontSize = 12.sp, lineHeight = 18.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                }
            }
        }

        // Superfoods & Botanical Therapies
        TonalBentoTile(
            modifier = Modifier.fillMaxWidth(),
            surfaceColor = NourishForestSlab,
            borderColor = NourishNeonMint.copy(alpha = 0.3f),
            cornerRadius = 20.dp,
            contentPadding = PaddingValues(18.dp)
        ) {
            Column {
                Text(text = "SUPERFOODS & NUTRITIONAL THERAPY", color = NourishNeonMint, style = NourishEditorialEyebrow)
                Spacer(modifier = Modifier.height(8.dp))
                protocol.superfoods.forEach { food ->
                    Text(text = "• $food", color = NourishOat, fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(2.dp))
                }

                Spacer(modifier = Modifier.height(14.dp))

                val recipesInteraction = remember { MutableInteractionSource() }
                Button(
                    onClick = { onNavigate("recipes?category=${Uri.encode(protocol.linkedRecipeCategory)}") },
                    interactionSource = recipesInteraction,
                    shape = RoundedCornerShape(99.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NourishNeonMint, contentColor = NourishDarkText),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .pressScale(recipesInteraction)
                ) {
                    Icon(imageVector = Icons.Default.Restaurant, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("View ${protocol.linkedRecipeCategory} Recipes", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }
    }
}
