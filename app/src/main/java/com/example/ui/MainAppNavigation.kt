package com.example.ui

import android.Manifest
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.LocalNavAnimatedVisibilityScope
import com.example.ui.theme.LocalSharedTransitionScope
import com.example.ui.theme.NourishMotion
import com.example.ui.theme.bouncyClickable
import com.example.ui.theme.nourishSharedBounds
import com.example.ui.theme.pressScale
import com.example.ui.theme.rememberReducedMotionEnabled

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Help
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.LocalDining
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.repository.AiCoachRepository
import com.example.data.repository.NourishRepository
import com.example.ui.components.EmergencyAssistOverlay
import com.example.ui.components.HolographicAiBadgeOrb
import com.example.ui.components.NourishAmbientBackdrop
import com.example.util.AnalyticsLogger
import com.example.util.EmergencyShakeDetector
import com.example.ui.screens.ActivityScreen
import com.example.ui.screens.ApproachScreen
import com.example.ui.screens.CareScreen
import com.example.ui.screens.CoachScreen
import com.example.ui.screens.CommunityScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DisordersScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.HealthScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.HowItWorksScreen
import com.example.ui.screens.InsightsScreen
import com.example.ui.screens.MedicationsScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PlannerScreen
import com.example.ui.screens.RecipesScreen
import com.example.ui.screens.ScannerScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SleepScreen
import com.example.ui.screens.TrackerScreen
import com.example.ui.screens.TrendsScreen
import com.example.ui.screens.VoiceCoachScreen
import com.example.ui.theme.NourishCard
import com.example.ui.theme.NourishDarkText
import com.example.ui.theme.NourishDeep
import com.example.ui.theme.NourishDeep2
import com.example.ui.theme.NourishElectricTeal
import com.example.ui.theme.NourishEmerald
import com.example.ui.theme.NourishForest
import com.example.ui.theme.NourishLine
import com.example.ui.theme.NourishMint
import com.example.ui.theme.NourishMuted
import com.example.ui.theme.NourishNeonMint
import com.example.ui.theme.NourishOat
import com.example.ui.theme.NourishPapaya
import com.example.ui.theme.NourishViolet
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

sealed class Screen(val route: String, val title: String, val icon: ImageVector) {
    // 16 Blueprint Pages
    data object Home : Screen("home", "01. Home", Icons.Default.Home)
    data object HowItWorks : Screen("how_it_works", "02. How It Works", Icons.Default.Info)
    data object OurApproach : Screen("our_approach", "03. Our Approach", Icons.Default.Shield)
    data object Onboarding : Screen("onboarding", "05. Health Setup", Icons.Default.Person)
    data object Dashboard : Screen("dashboard", "06. Dashboard", Icons.Default.Dashboard)
    data object Coach : Screen("coach", "07. Nutri AI", Icons.Default.ChatBubble)
    data object VoiceCoach : Screen("voice-coach", "AI Voice Coach", Icons.Default.RecordVoiceOver)
    data object Scanner : Screen("scanner", "08. Food Scanner", Icons.Default.QrCodeScanner)
    data object Tracker : Screen("tracker", "09. Food Diary", Icons.Default.LocalDining)
    data object Planner : Screen("planner", "10. Meal Planner", Icons.Default.CalendarMonth)
    data object Explore : Screen("explore", "11. Food Explorer", Icons.Default.Search)
    data object Activity : Screen("activity", "12. Activity & Steps", Icons.Default.DirectionsRun)
    data object Sleep : Screen("sleep", "13. Sleep & Rest", Icons.Default.Bedtime)
    data object Insights : Screen("insights", "14. Insights & Reports", Icons.Default.Insights)
    data object Community : Screen("community", "15. Community & Grocery", Icons.Default.Group)
    data object Settings : Screen("settings", "16. Settings & Profile", Icons.Default.Settings)

    // Specialized Clinical & Culinary Hubs
    data object Disorders : Screen("disorders", "Disorder Care Hub", Icons.Default.MedicalServices)
    data object Recipes : Screen("recipes", "Healthy Kitchen", Icons.Default.Restaurant)
    data object Medications : Screen("medications", "Medications & OCR", Icons.Default.Medication)
    data object Health : Screen("health", "Health & Vitals", Icons.Default.Favorite)
    data object Trends : Screen("trends", "Trends & Rhythm", Icons.Default.TrendingUp)
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalSharedTransitionApi::class)
@Composable
fun MainAppNavigation(
    repository: NourishRepository,
    aiRepository: AiCoachRepository,
    initialRoute: String? = null
) {
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    val reducedMotion = rememberReducedMotionEnabled()
    var isNavigatingBack by remember { mutableStateOf(false) }

    val navStack = remember {
        mutableStateListOf<String>().apply {
            add(initialRoute?.takeIf { it.isNotBlank() } ?: "dashboard")
        }
    }
    val currentRoute = navStack.lastOrNull() ?: "dashboard"

    fun navigateTo(route: String) {
        if (route == currentRoute) return
        isNavigatingBack = false
        val existingIdx = navStack.indexOf(route)
        if (existingIdx > 0) {
            navStack.removeAt(existingIdx)
        }
        navStack.add(route)
    }

    LaunchedEffect(initialRoute) {
        if (!initialRoute.isNullOrBlank()) {
            navigateTo(initialRoute)
        }
    }

    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }

    BackHandler(enabled = !drawerState.isOpen && navStack.size > 1) {
        isNavigatingBack = true
        navStack.removeAt(navStack.lastIndex)
    }

    // Bottom Navigation Bar with 5 primary anchors matching reference screenshot
    val bottomBarScreens = listOf(
        Screen.Home,
        Screen.Dashboard,
        Screen.Coach,
        Screen.Insights,
        Screen.Settings
    )

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val trustedContacts by repository.observeTrustedContacts().collectAsState(initial = emptyList())
    var showEmergencyOverlay by remember { mutableStateOf(false) }
    var emergencyFromShake by remember { mutableStateOf(false) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            runCatching {
                com.example.notifications.NourishNotificationWorker.ensureChannel(context)
                com.example.notifications.NotificationScheduler.scheduleAllEnabled(context)
            }
        }
    }

    LaunchedEffect(Unit) {
        runCatching {
            com.example.widget.WidgetUpdateWorker.schedulePeriodic(context)
            com.example.notifications.NourishNotificationWorker.ensureChannel(context)
            com.example.notifications.NotificationScheduler.scheduleAllEnabled(context)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                !com.example.notifications.NourishNotificationWorker.hasNotificationPermission(context)
            ) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val shakeDetector = remember {
        EmergencyShakeDetector(context) {
            emergencyFromShake = true
            showEmergencyOverlay = true
        }
    }

    DisposableEffect(lifecycleOwner, currentRoute) {
        if (EmergencyShakeDetector.isEnabled(context)) {
            shakeDetector.start()
        } else {
            shakeDetector.stop()
        }
        val obs = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && EmergencyShakeDetector.isEnabled(context)) {
                shakeDetector.start()
            } else if (event == Lifecycle.Event.ON_PAUSE) {
                shakeDetector.stop()
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(obs)
            shakeDetector.stop()
        }
    }

    LaunchedEffect(currentRoute) {
        AnalyticsLogger.logScreenView(
            context = context,
            screenName = currentRoute,
            screenClass = "MainAppNavigation"
        )
    }

    LaunchedEffect(Unit) {
        try {
            repository.ensureUserProfileExists()
        } catch (_: Exception) {
            // Non-fatal: dashboard/settings will retry on next write
        }
    }

    val currentUser = Firebase.auth.currentUser
    val userInitial = currentUser?.displayName?.takeIf { it.isNotBlank() }?.take(1)?.uppercase() ?: "U"

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = NourishDeep,
                drawerContentColor = NourishOat,
                modifier = Modifier
                    .width(316.dp)
                    .background(NourishDeep)
                    .verticalScroll(rememberScrollState())
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp, vertical = 22.dp)
                ) {
                    // Architectural Editorial Drawer Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(com.example.ui.theme.NourishForestSlab)
                                    .border(0.75.dp, NourishNeonMint.copy(alpha = 0.35f), RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Spa,
                                    contentDescription = null,
                                    tint = NourishNeonMint,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Row(verticalAlignment = Alignment.Bottom) {
                                    Text(
                                        text = "nourish ",
                                        color = NourishOat,
                                        fontFamily = com.example.ui.theme.PlayfairDisplayFamily,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "ai",
                                        color = NourishNeonMint,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(bottom = 1.dp)
                                    )
                                }
                                Text(
                                    text = "PERSONAL WELLNESS STUDIO",
                                    color = com.example.ui.theme.NourishGold,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.4.sp
                                )
                            }
                        }

                        IconButton(
                            onClick = { scope.launch { drawerState.close() } },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = NourishMuted)
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))
                    HorizontalDivider(color = NourishLine, thickness = 0.75.dp)
                    Spacer(modifier = Modifier.height(16.dp))

                    // SECTION 1: PUBLIC & INTRO
                    Text(
                        text = "PUBLIC & ONBOARDING",
                        color = com.example.ui.theme.NourishGold,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    DrawerItem(screen = Screen.Home, isSelected = currentRoute == "home") {
                        navigateTo("home")
                        scope.launch { drawerState.close() }
                    }
                    DrawerItem(screen = Screen.HowItWorks, isSelected = currentRoute == "how_it_works") {
                        navigateTo("how_it_works")
                        scope.launch { drawerState.close() }
                    }
                    DrawerItem(screen = Screen.OurApproach, isSelected = currentRoute == "our_approach") {
                        navigateTo("our_approach")
                        scope.launch { drawerState.close() }
                    }
                    DrawerItem(screen = Screen.Onboarding, isSelected = currentRoute == "onboarding") {
                        navigateTo("onboarding")
                        scope.launch { drawerState.close() }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = NourishLine, thickness = 0.75.dp)
                    Spacer(modifier = Modifier.height(14.dp))

                    // SECTION 2: DAILY DIARY & AI
                    Text(
                        text = "CORE DIARY & AI ASSISTANT",
                        color = com.example.ui.theme.NourishGold,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    DrawerItem(screen = Screen.Dashboard, isSelected = currentRoute == "dashboard") {
                        navigateTo("dashboard")
                        scope.launch { drawerState.close() }
                    }
                    DrawerItem(screen = Screen.Coach, isSelected = currentRoute == "coach") {
                        navigateTo("coach")
                        scope.launch { drawerState.close() }
                    }
                    DrawerItem(screen = Screen.VoiceCoach, isSelected = currentRoute == "voice-coach" || currentRoute == "/voice-coach") {
                        navigateTo("voice-coach")
                        scope.launch { drawerState.close() }
                    }
                    DrawerItem(screen = Screen.Scanner, isSelected = currentRoute == "scanner") {
                        navigateTo("scanner")
                        scope.launch { drawerState.close() }
                    }
                    DrawerItem(screen = Screen.Tracker, isSelected = currentRoute == "tracker") {
                        navigateTo("tracker")
                        scope.launch { drawerState.close() }
                    }
                    DrawerItem(screen = Screen.Planner, isSelected = currentRoute == "planner") {
                        navigateTo("planner")
                        scope.launch { drawerState.close() }
                    }
                    DrawerItem(screen = Screen.Explore, isSelected = currentRoute == "explore") {
                        navigateTo("explore")
                        scope.launch { drawerState.close() }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = NourishLine, thickness = 0.75.dp)
                    Spacer(modifier = Modifier.height(14.dp))

                    // SECTION 3: CLINICAL & KITCHEN HUBS
                    Text(
                        text = "CLINICAL & KITCHEN HUBS",
                        color = com.example.ui.theme.NourishGold,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    DrawerItem(screen = Screen.Disorders, isSelected = currentRoute == "disorders") {
                        navigateTo("disorders")
                        scope.launch { drawerState.close() }
                    }
                    DrawerItem(screen = Screen.Recipes, isSelected = currentRoute.startsWith("recipes") || currentRoute == "healthy_kitchen") {
                        navigateTo("recipes")
                        scope.launch { drawerState.close() }
                    }
                    DrawerItem(screen = Screen.Medications, isSelected = currentRoute == "medications") {
                        navigateTo("medications")
                        scope.launch { drawerState.close() }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = NourishLine, thickness = 0.75.dp)
                    Spacer(modifier = Modifier.height(14.dp))

                    // SECTION 4: WELLNESS, INSIGHTS & COMMUNITY
                    Text(
                        text = "WELLBEING & COMMUNITY",
                        color = com.example.ui.theme.NourishGold,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    DrawerItem(screen = Screen.Health, isSelected = currentRoute == "health") {
                        navigateTo("health")
                        scope.launch { drawerState.close() }
                    }
                    DrawerItem(screen = Screen.Activity, isSelected = currentRoute == "activity") {
                        navigateTo("activity")
                        scope.launch { drawerState.close() }
                    }
                    DrawerItem(screen = Screen.Sleep, isSelected = currentRoute == "sleep") {
                        navigateTo("sleep")
                        scope.launch { drawerState.close() }
                    }
                    DrawerItem(screen = Screen.Trends, isSelected = currentRoute == "trends") {
                        navigateTo("trends")
                        scope.launch { drawerState.close() }
                    }
                    DrawerItem(screen = Screen.Insights, isSelected = currentRoute == "insights") {
                        navigateTo("insights")
                        scope.launch { drawerState.close() }
                    }
                    DrawerItem(screen = Screen.Community, isSelected = currentRoute == "community") {
                        navigateTo("community")
                        scope.launch { drawerState.close() }
                    }
                    DrawerItem(screen = Screen.Settings, isSelected = currentRoute == "settings") {
                        navigateTo("settings")
                        scope.launch { drawerState.close() }
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    ) {
        val isDedicatedVoiceRoute = currentRoute == "voice-coach" || currentRoute == "/voice-coach"
        SharedTransitionLayout {
            CompositionLocalProvider(LocalSharedTransitionScope provides this) {
                Scaffold(
                    topBar = {
                        AnimatedVisibility(
                            visible = !isDedicatedVoiceRoute,
                            enter = fadeIn(tween(NourishMotion.StandardMs)) +
                                slideInVertically(tween(NourishMotion.StandardMs)) { -it / 2 },
                            exit = fadeOut(tween(NourishMotion.FastMs)) +
                                slideOutVertically(tween(NourishMotion.FastMs)) { -it / 2 }
                        ) {
                            Column(modifier = Modifier.background(NourishDeep.copy(alpha = 0.96f))) {
                    TopAppBar(
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(com.example.ui.theme.NourishForestSlab)
                                        .border(0.75.dp, NourishNeonMint.copy(alpha = 0.35f), RoundedCornerShape(9.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Spa,
                                        contentDescription = null,
                                        tint = NourishNeonMint,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Row(verticalAlignment = Alignment.Bottom) {
                                    Text(
                                        text = "nourish ",
                                        color = NourishOat,
                                        fontFamily = com.example.ui.theme.PlayfairDisplayFamily,
                                        fontSize = 21.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = (-0.2).sp
                                    )
                                    Text(
                                        text = "ai",
                                        color = NourishNeonMint,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.4.sp,
                                        modifier = Modifier.padding(bottom = 1.dp)
                                    )
                                }
                            }
                        },
                        navigationIcon = {
                            IconButton(
                                onClick = { scope.launch { drawerState.open() } },
                                modifier = Modifier.testTag("open_drawer_button")
                            ) {
                                Icon(imageVector = Icons.Default.Menu, contentDescription = "Menu", tint = NourishOat)
                            }
                        },
                        actions = {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("open_voice_coach_top_button")
                                    .semantics { contentDescription = "Open AI Voice Coach" }
                                    .bouncyClickable { navigateTo("voice-coach") },
                                contentAlignment = Alignment.Center
                            ) {
                                HolographicAiBadgeOrb(
                                    size = 28.dp,
                                    modifier = Modifier.nourishSharedBounds("voice_coach_orb")
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .padding(end = 10.dp)
                                    .size(48.dp)
                                    .testTag("open_settings_top_button")
                                    .semantics { contentDescription = "Open Settings & Profile" }
                                    .bouncyClickable { navigateTo("settings") },
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(com.example.ui.theme.NourishForestSlab)
                                        .border(
                                            width = 1.dp,
                                            color = NourishMint.copy(alpha = 0.45f),
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = userInitial,
                                        color = NourishMint,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = Color.Transparent,
                            titleContentColor = NourishOat
                        )
                    )
                    HorizontalDivider(color = NourishLine, thickness = 0.75.dp)
                            }
                        }
                    },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            containerColor = NourishDeep
        ) { paddingValues ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = paddingValues.calculateTopPadding())
            ) {
                NourishAmbientBackdrop(
                    modifier = Modifier.fillMaxSize(),
                    showParticles = false
                ) {
                    // Crisp sequential screen transition with opaque surface backing to eliminate ghosting/fusion
                    AnimatedContent(
                        targetState = currentRoute,
                        transitionSpec = {
                            with(NourishMotion) {
                                screenTransition(
                                    isNavigatingBack = isNavigatingBack,
                                    reducedMotion = reducedMotion
                                )
                            }
                        },
                        label = "screen_transition",
                        modifier = Modifier.fillMaxSize()
                    ) { targetRoute ->
                        CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(NourishDeep)
                            ) {
                            when {
                        targetRoute == "home" -> HomeScreen(onNavigate = { navigateTo(it) })
                        targetRoute == "how_it_works" -> HowItWorksScreen(onNavigate = { navigateTo(it) })
                        targetRoute == "our_approach" -> ApproachScreen(onNavigate = { navigateTo(it) })
                        targetRoute == "onboarding" -> OnboardingScreen(repository = repository, onNavigate = { navigateTo(it) })
                        targetRoute == "dashboard" -> DashboardScreen(repository = repository, aiRepository = aiRepository, onNavigate = { navigateTo(it) })
                        targetRoute == "coach" -> CoachScreen(repository = repository, aiRepository = aiRepository, onNavigate = { navigateTo(it) })
                        targetRoute == "voice-coach" || targetRoute == "/voice-coach" -> VoiceCoachScreen(
                            onBack = {
                                if (navStack.size > 1) {
                                    isNavigatingBack = true
                                    navStack.removeAt(navStack.lastIndex)
                                } else {
                                    navigateTo("dashboard")
                                }
                            },
                            repository = repository
                        )
                        targetRoute == "scanner" || targetRoute == "scan_plate" || targetRoute == "plate_scanner" || targetRoute == "food_scanner" -> ScannerScreen(repository = repository, aiRepository = aiRepository, onNavigate = { navigateTo(it) })
                        targetRoute == "tracker" || targetRoute == "food_diary" -> TrackerScreen(repository = repository, onNavigate = { navigateTo(it) })
                        targetRoute == "planner" -> PlannerScreen(repository = repository, aiRepository = aiRepository, onNavigate = { navigateTo(it) })
                        targetRoute == "explore" -> ExploreScreen(repository = repository)
                        targetRoute == "activity" -> ActivityScreen(repository = repository, onNavigate = { navigateTo(it) })
                        targetRoute == "sleep" -> SleepScreen(repository = repository, onNavigate = { navigateTo(it) })
                        targetRoute == "insights" -> InsightsScreen(repository = repository, onNavigate = { navigateTo(it) })
                        targetRoute == "community" -> CommunityScreen(repository = repository, onNavigate = { navigateTo(it) })
                        targetRoute == "disorders" -> DisordersScreen(onNavigate = { navigateTo(it) })
                        targetRoute.startsWith("recipes") || targetRoute == "healthy_kitchen" -> {
                            val requestedCategory = runCatching {
                                Uri.parse(targetRoute).getQueryParameter("category")
                            }.getOrNull()?.takeIf { it.isNotBlank() } ?: "All"
                            RecipesScreen(
                                initialCategory = requestedCategory,
                                repository = repository,
                                onNavigate = { navigateTo(it) }
                            )
                        }
                        targetRoute == "medications" -> MedicationsScreen(repository = repository, aiRepository = aiRepository, onNavigate = { navigateTo(it) })
                        targetRoute == "health" -> HealthScreen(repository = repository)
                        targetRoute == "trends" -> TrendsScreen(repository = repository, onNavigate = { navigateTo(it) })
                        targetRoute == "care" -> CareScreen(onNavigate = { navigateTo(it) })
                        targetRoute == "settings" -> SettingsScreen(
                            repository = repository,
                            aiRepository = aiRepository,
                            onNavigate = { navigateTo(it) },
                            onOpenEmergencyAssist = {
                                emergencyFromShake = false
                                showEmergencyOverlay = true
                            }
                        )
                        else -> DashboardScreen(repository = repository, aiRepository = aiRepository, onNavigate = { navigateTo(it) })
                            }
                        }
                        }
                    }
                }

                // True Floating Pill Dock (smoothly animated in/out + animate*AsState tab indicators)
                val navDensity = LocalDensity.current
                val isImeVisible = WindowInsets.ime.getBottom(navDensity) >
                    WindowInsets.navigationBars.getBottom(navDensity) + 24
                AnimatedVisibility(
                    visible = !isDedicatedVoiceRoute && !isImeVisible,
                    modifier = Modifier.align(Alignment.BottomCenter),
                    enter = fadeIn(tween(NourishMotion.StandardMs)) +
                        slideInVertically(tween(NourishMotion.EmphasizedMs)) { it / 2 },
                    exit = fadeOut(tween(NourishMotion.FastMs)) +
                        slideOutVertically(tween(NourishMotion.FastMs)) { it / 2 }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(28.dp))
                                .background(NourishCard.copy(alpha = 0.93f))
                                .border(
                                    width = 0.75.dp,
                                    brush = Brush.verticalGradient(
                                        listOf(
                                            Color.White.copy(alpha = 0.18f),
                                            Color.White.copy(alpha = 0.05f)
                                        )
                                    ),
                                    shape = RoundedCornerShape(28.dp)
                                )
                                .padding(vertical = 5.dp, horizontal = 8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceAround,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                bottomBarScreens.forEach { screen ->
                                    val isSelected = currentRoute == screen.route
                                    val isAiTab = screen == Screen.Coach
                                    val activeColor = if (isAiTab) NourishElectricTeal else NourishNeonMint
                                    val tabBg by animateColorAsState(
                                        targetValue = if (isSelected) activeColor.copy(alpha = 0.12f) else Color.Transparent,
                                        animationSpec = tween(NourishMotion.StandardMs),
                                        label = "tab_bg_${screen.route}"
                                    )
                                    val tabTint by animateColorAsState(
                                        targetValue = if (isSelected) activeColor else NourishMuted.copy(alpha = 0.85f),
                                        animationSpec = tween(NourishMotion.StandardMs),
                                        label = "tab_tint_${screen.route}"
                                    )
                                    val indicatorWidth by animateDpAsState(
                                        targetValue = if (isSelected) 16.dp else 0.dp,
                                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                                        label = "tab_ind_${screen.route}"
                                    )
                                    val iconScale by animateFloatAsState(
                                        targetValue = if (isSelected && !reducedMotion) 1.12f else 1f,
                                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                                        label = "tab_scale_${screen.route}"
                                    )

                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(20.dp))
                                            .background(tabBg)
                                            .bouncyClickable { navigateTo(screen.route) }
                                            .padding(vertical = 7.dp)
                                            .testTag("nav_item_${screen.route}"),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Box(contentAlignment = Alignment.TopEnd) {
                                            Icon(
                                                imageVector = screen.icon,
                                                contentDescription = screen.title,
                                                tint = tabTint,
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .scale(iconScale)
                                            )
                                            if (isAiTab) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(5.dp)
                                                        .clip(CircleShape)
                                                        .background(NourishViolet)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Text(
                                            text = screen.title.substringAfter(". ").substringBefore(" &"),
                                            fontSize = 10.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = tabTint
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Box(
                                            modifier = Modifier
                                                .width(indicatorWidth)
                                                .height(2.dp)
                                                .clip(CircleShape)
                                                .background(if (isSelected) activeColor else Color.Transparent)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
            }
        }
    }

    if (showEmergencyOverlay) {
        EmergencyAssistOverlay(
            trustedContacts = trustedContacts,
            triggeredByShake = emergencyFromShake,
            onDismiss = { showEmergencyOverlay = false },
            onManageContacts = { navigateTo("settings") }
        )
    }
}

@Composable
fun DrawerItem(
    screen: Screen,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val isAiItem = screen == Screen.Coach || screen == Screen.VoiceCoach
    val accent = if (isAiItem) NourishElectricTeal else NourishNeonMint
    val interactionSource = remember { MutableInteractionSource() }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .pressScale(interactionSource)
            .clip(RoundedCornerShape(12.dp))
            .background(if (isSelected) accent.copy(alpha = 0.11f) else Color.Transparent)
            .clickable(interactionSource = interactionSource, indication = null) { onClick() }
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = screen.icon,
                contentDescription = null,
                tint = if (isSelected) accent else NourishMuted,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = screen.title,
                color = if (isSelected) NourishOat else NourishMuted,
                fontSize = 13.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
            )
        }
        if (isAiItem) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(NourishViolet.copy(alpha = 0.20f))
                    .border(0.75.dp, NourishElectricTeal.copy(alpha = 0.40f), CircleShape)
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
                Text(
                    text = if (screen == Screen.VoiceCoach) "LIVE" else "AI",
                    color = NourishElectricTeal,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
