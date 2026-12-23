package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlipCameraAndroid
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.model.MealItem
import com.example.data.model.ScannedPlate
import com.example.data.repository.AiCoachRepository
import com.example.data.repository.NourishRepository
import com.example.data.repository.NutritionAnalysisResult
import com.example.ui.components.ExpandableWidgetChevron
import com.example.ui.components.MacroDistributionBar
import com.example.ui.theme.NourishCard
import com.example.ui.theme.NourishCardLight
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
import com.example.ui.theme.NourishMotionSection
import com.example.ui.theme.NourishMuted
import com.example.ui.theme.NourishNeonMint
import com.example.ui.theme.NourishOat
import com.example.ui.theme.NourishPapaya
import com.example.ui.theme.NourishViolet
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.ui.theme.bouncyClickable
import com.example.ui.theme.pressScale
import com.example.ui.theme.rememberGlowingAlpha
import com.example.ui.theme.rememberReducedMotionEnabled
import com.example.ui.components.HairlineDivider
import com.example.ui.components.HairlineLedgerContainer
import com.example.ui.components.LiveMotionBeacon
import com.example.ui.components.NourishAmbientBackdrop
import com.example.ui.viewmodel.FoodScannerViewModel
import com.example.util.DateUtils
import com.example.util.ImageResizer
import kotlinx.coroutines.launch
import java.io.File

private const val TAG = "ScannerScreen"

@Composable
fun ScannerScreen(
    repository: NourishRepository,
    aiRepository: AiCoachRepository,
    onNavigate: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val userProfile by repository.observeUserProfile().collectAsState(initial = null)

    var mealInput by remember { mutableStateOf("") }
    var capturedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isAnalyzing by remember { mutableStateOf(false) }
    var analysisResult by remember { mutableStateOf<NutritionAnalysisResult?>(null) }
    var loggedSuccess by remember { mutableStateOf(false) }
    var scanErrorMessage by remember { mutableStateOf<String?>(null) }

    // Inline editable review fields populated when analysis returns
    var editFoodName by remember { mutableStateOf("") }
    var editCalories by remember { mutableStateOf("") }
    var editProtein by remember { mutableStateOf("") }
    var editCarbs by remember { mutableStateOf("") }
    var editFat by remember { mutableStateOf("") }
    var selectedMealType by remember { mutableStateOf("Lunch") }

    LaunchedEffect(analysisResult) {
        analysisResult?.let { res ->
            editFoodName = res.foodName
            editCalories = res.estimatedCalories.toString()
            editProtein = res.proteinGrams.toString()
            editCarbs = res.carbsGrams.toString()
            editFat = res.fatGrams.toString()
        }
    }

    val todayStr = remember { DateUtils.todayString() }

    // -------------------------------------------------------------------------
    // 1. Camera Runtime Permission Handling
    // -------------------------------------------------------------------------
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (!granted) {
            scanErrorMessage = "Camera permission was denied. You can still pick a photo from your gallery or type a description below."
        } else {
            scanErrorMessage = null
        }
    }

    // -------------------------------------------------------------------------
    // 2. Photo Picker Launcher (Zero-Permission Fallback)
    // -------------------------------------------------------------------------
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val rawBitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val source = ImageDecoder.createSource(context.contentResolver, uri)
                    ImageDecoder.decodeBitmap(source)
                } else {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                }
                capturedBitmap = ImageResizer.downscaleBitmap(rawBitmap, 1024)
                loggedSuccess = false
                analysisResult = null
                scanErrorMessage = null
            } catch (e: Exception) {
                Log.e(TAG, "Error decoding picked photo", e)
                scanErrorMessage = "Failed to load image from gallery. Please try again."
            }
        }
    }

    // -------------------------------------------------------------------------
    // 3. Fallback Camera Intent Launcher (if live CameraX preview is unavailable)
    // -------------------------------------------------------------------------
    val fallbackCameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            capturedBitmap = ImageResizer.downscaleBitmap(bitmap, 1024)
            loggedSuccess = false
            analysisResult = null
            scanErrorMessage = null
        }
    }

    // -------------------------------------------------------------------------
    // 4. CameraX State & Viewfinder Setup
    // -------------------------------------------------------------------------
    var cameraProvider by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }
    var useFrontCamera by remember { mutableStateOf(false) }
    var isCameraBound by remember { mutableStateOf(false) }
    var cameraInitFailed by remember { mutableStateOf(false) }
    var cameraRebindKey by remember { mutableIntStateOf(0) }

    // Rebind CameraX whenever viewfinder mounts, camera flips, user refreshes, or retakes
    LaunchedEffect(previewViewRef, useFrontCamera, hasCameraPermission, capturedBitmap, cameraInitFailed, cameraRebindKey, lifecycleOwner) {
        val previewView = previewViewRef
        if (previewView == null || !hasCameraPermission || capturedBitmap != null || cameraInitFailed) {
            return@LaunchedEffect
        }
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        cameraProviderFuture.addListener({
            try {
                val provider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                }
                val capture = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .build()

                val selector = when {
                    useFrontCamera && provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) -> CameraSelector.DEFAULT_FRONT_CAMERA
                    !useFrontCamera && provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) -> CameraSelector.DEFAULT_BACK_CAMERA
                    provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) -> CameraSelector.DEFAULT_BACK_CAMERA
                    else -> CameraSelector.DEFAULT_FRONT_CAMERA
                }

                provider.unbindAll()
                provider.bindToLifecycle(lifecycleOwner, selector, preview, capture)

                imageCapture = capture
                cameraProvider = provider
                isCameraBound = true
            } catch (e: Exception) {
                Log.e(TAG, "ProcessCameraProvider bind error", e)
                cameraInitFailed = true
                isCameraBound = false
            }
        }, ContextCompat.getMainExecutor(context))
    }

    // Clean unbind on disposal
    DisposableEffect(Unit) {
        onDispose {
            try {
                cameraProvider?.unbindAll()
            } catch (e: Exception) {
                Log.w(TAG, "Error unbinding camera on dispose", e)
            }
        }
    }

    fun capturePhotoFromCameraX() {
        val capture = imageCapture
        if (capture == null) {
            // Fallback to standard system camera preview
            try {
                fallbackCameraLauncher.launch(null)
            } catch (e: Exception) {
                Log.e(TAG, "Fallback camera launch error", e)
                scanErrorMessage = "Could not open camera on this device. Please choose a photo from the gallery."
            }
            return
        }

        try {
            val photoFile = File.createTempFile("plate_scan_", ".jpg", context.cacheDir)
            val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()

            capture.takePicture(
                outputOptions,
                ContextCompat.getMainExecutor(context),
                object : ImageCapture.OnImageSavedCallback {
                    override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                        try {
                            val rawBitmap = BitmapFactory.decodeFile(photoFile.absolutePath)
                            if (rawBitmap != null) {
                                capturedBitmap = ImageResizer.downscaleBitmap(rawBitmap, 1024)
                                loggedSuccess = false
                                analysisResult = null
                                scanErrorMessage = null
                            } else {
                                scanErrorMessage = "Unable to process camera snapshot. Please try again."
                            }
                        } catch (e: Exception) {
                            Log.e(TAG, "Bitmap decode error", e)
                            scanErrorMessage = "Failed to load captured photo."
                        } finally {
                            try {
                                photoFile.delete()
                            } catch (_: Exception) {}
                        }
                    }

                    override fun onError(exception: ImageCaptureException) {
                        Log.e(TAG, "Image capture error", exception)
                        scanErrorMessage = "Camera capture failed: ${exception.localizedMessage ?: "Unknown error"}. Try gallery upload."
                    }
                }
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error initiating photo capture", e)
            scanErrorMessage = "Failed to initialize camera capture. Please choose a photo from gallery."
        }
    }

    val sampleMeals = listOf(
        "Grilled chicken salad with olive oil & walnuts",
        "Oatmeal bowl with cinnamon, blueberries & chia",
        "Sprouted moong & vegetable stir-fry with brown rice",
        "Steamed salmon with garlic spinach & sweet potato"
    )

    val reducedMotion = rememberReducedMotionEnabled()

    Box(modifier = Modifier.fillMaxSize()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(18.dp)
            .padding(bottom = 112.dp)
    ) {
        // Editorial Section Header
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LiveMotionBeacon(color = NourishElectricTeal, size = 6.dp)
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "MULTIMODAL NUTRITION VISION",
                    color = NourishElectricTeal,
                    style = NourishEditorialEyebrow
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Scan Your Plate",
                color = NourishOat,
                fontFamily = PlayfairDisplayFamily,
                fontSize = 29.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Frame any dish or pick a photo. Nutri Clinical Vision computes calories, macros, and a clinical verdict.",
                color = NourishMuted,
                fontSize = 13.sp,
                lineHeight = 20.sp
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Optional Error Banner
        AnimatedVisibility(
            visible = scanErrorMessage != null,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(NourishDeep2)
                        .border(0.75.dp, NourishPapaya.copy(alpha = 0.50f), RoundedCornerShape(16.dp))
                        .padding(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.Warning, contentDescription = null, tint = NourishPapaya, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = scanErrorMessage ?: "",
                                color = NourishOat,
                                fontSize = 12.sp,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { scanErrorMessage = null }) {
                                Icon(imageVector = Icons.Default.Close, contentDescription = "Dismiss", tint = NourishMuted, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }
        }

        // =========================================================================
        // OPTICAL CAMERA VIEWFINDER / CAPTURED PREVIEW / PERMISSION STAGE
        // =========================================================================
        NourishMotionSection(delayMillis = 40) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(NourishDeep2)
                .border(0.75.dp, NourishLine, RoundedCornerShape(24.dp))
                .padding(16.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                val currentBitmap = capturedBitmap

                when {
                    // State A: Captured or Selected Image Display
                    currentBitmap != null -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(228.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .border(0.75.dp, NourishNeonMint.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
                        ) {
                            Image(
                                bitmap = currentBitmap.asImageBitmap(),
                                contentDescription = "Captured meal plate",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )

                            // Precision Corner Optical Reticles
                            ScannerCornerReticles(
                                color = NourishNeonMint,
                                modifier = Modifier.fillMaxSize().padding(16.dp)
                            )

                            // Animated optical analysis laser sweep — strictly active ONLY while Vision AI request is in flight
                            if (isAnalyzing && !reducedMotion) {
                                val scanTransition = rememberInfiniteTransition(label = "plate_scan_laser")
                                val scanYFraction by scanTransition.animateFloat(
                                    initialValue = 0.08f,
                                    targetValue = 0.92f,
                                    animationSpec = infiniteRepeatable(
                                        animation = tween(1400, easing = LinearEasing),
                                        repeatMode = RepeatMode.Reverse
                                    ),
                                    label = "scan_line_y"
                                )
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val y = size.height * scanYFraction
                                    drawLine(
                                        brush = Brush.horizontalGradient(
                                            listOf(Color.Transparent, NourishElectricTeal, NourishNeonMint, NourishElectricTeal, Color.Transparent)
                                        ),
                                        start = androidx.compose.ui.geometry.Offset(0f, y),
                                        end = androidx.compose.ui.geometry.Offset(size.width, y),
                                        strokeWidth = 3.dp.toPx()
                                    )
                                }
                            }

                            // Clear / Retake button
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(NourishDeep.copy(alpha = 0.85f))
                                    .clickable {
                                        capturedBitmap = null
                                        cameraInitFailed = false
                                        cameraRebindKey++
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Retake",
                                    tint = NourishOat,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    // State B: Camera Permission Not Granted -> Clean Permission UI
                    !hasCameraPermission -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(NourishNeonMint.copy(alpha = 0.16f))
                                    .border(1.dp, NourishNeonMint.copy(alpha = 0.5f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CameraAlt,
                                    contentDescription = "Camera Required",
                                    tint = NourishNeonMint,
                                    modifier = Modifier.size(28.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Camera Access Required",
                                color = NourishOat,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "To scan food plates and analyze nutrients in real-time, please grant camera permission.",
                                color = NourishMuted,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center,
                                lineHeight = 17.sp,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            // Grant Permission Button
                            val permInteraction = remember { MutableInteractionSource() }
                            Button(
                                onClick = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
                                interactionSource = permInteraction,
                                shape = RoundedCornerShape(99.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NourishNeonMint,
                                    contentColor = NourishDarkText
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .pressScale(permInteraction)
                                    .testTag("request_camera_permission_button")
                            ) {
                                Icon(imageVector = Icons.Default.Security, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Enable Camera Access", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Gallery alternative button
                            Button(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                shape = RoundedCornerShape(99.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NourishCard,
                                    contentColor = NourishMint
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(42.dp)
                                    .border(1.dp, NourishMint.copy(alpha = 0.4f), RoundedCornerShape(99.dp))
                            ) {
                                Icon(imageVector = Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Choose Photo from Gallery", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    // State C: Permission Granted -> Live CameraX Viewfinder
                    else -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(260.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .border(1.dp, NourishMint.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                                .background(Color.Black),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!cameraInitFailed) {
                                AndroidView(
                                    factory = { ctx ->
                                        PreviewView(ctx).apply {
                                            scaleType = PreviewView.ScaleType.FILL_CENTER
                                        }.also { previewViewRef = it }
                                    },
                                    update = { view ->
                                        if (previewViewRef !== view) {
                                            previewViewRef = view
                                        }
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                // Fallback UI if camera hardware is unavailable
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(imageVector = Icons.Default.CameraAlt, contentDescription = null, tint = NourishMuted, modifier = Modifier.size(36.dp))
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text("Camera preview unavailable on this device", color = NourishMuted, fontSize = 12.sp)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Button(
                                        onClick = {
                                            try {
                                                fallbackCameraLauncher.launch(null)
                                            } catch (e: Exception) {
                                                scanErrorMessage = "Camera unavailable. Please upload a photo from gallery."
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = NourishMint, contentColor = NourishDarkText),
                                        shape = RoundedCornerShape(99.dp)
                                    ) {
                                        Text("Launch System Camera", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            // Precision Viewfinder Optical Reticles
                            ScannerCornerReticles(
                                color = NourishNeonMint.copy(alpha = 0.85f),
                                modifier = Modifier.size(210.dp, 168.dp)
                            )

                            // Switch Camera Button
                            IconButton(
                                onClick = {
                                    useFrontCamera = !useFrontCamera
                                    isCameraBound = false
                                },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(NourishDeep.copy(alpha = 0.75f))
                            ) {
                                Icon(imageVector = Icons.Default.FlipCameraAndroid, contentDescription = "Flip Camera", tint = NourishOat, modifier = Modifier.size(20.dp))
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Capture & Gallery Action Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Gallery button
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(NourishDeep)
                                    .border(1.dp, NourishMint.copy(alpha = 0.4f), CircleShape)
                                    .clickable {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(imageVector = Icons.Default.PhotoLibrary, contentDescription = "Gallery", tint = NourishMint, modifier = Modifier.size(22.dp))
                            }

                            // Main Shutter Button
                            Box(
                                modifier = Modifier
                                    .size(66.dp)
                                    .clip(CircleShape)
                                    .background(NourishNeonMint)
                                    .border(3.dp, Color.White.copy(alpha = 0.4f), CircleShape)
                                    .bouncyClickable { capturePhotoFromCameraX() }
                                    .testTag("camera_shutter_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(CircleShape)
                                        .background(NourishDarkText),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CameraAlt,
                                        contentDescription = "Capture Photo",
                                        tint = NourishNeonMint,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }

                            // Retake / Refresh Button
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(NourishDeep)
                                    .border(1.dp, NourishLine, CircleShape)
                                    .clickable {
                                        try {
                                            cameraProvider?.unbindAll()
                                        } catch (_: Exception) {}
                                        isCameraBound = false
                                        cameraInitFailed = false
                                        scanErrorMessage = null
                                        cameraRebindKey++
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(imageVector = Icons.Default.Refresh, contentDescription = "Refresh", tint = NourishMuted, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "— OR DESCRIBE YOUR MEAL —",
                    color = NourishMuted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = mealInput,
                    onValueChange = {
                        mealInput = it
                        loggedSuccess = false
                    },
                    label = { Text("Plate / Meal Description (optional if photo attached)", color = NourishMuted, fontSize = 12.sp) },
                    placeholder = { Text("e.g. Scrambled eggs, sourdough toast, sautéed mushrooms", color = NourishMuted) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = NourishOat,
                        unfocusedTextColor = NourishOat,
                        focusedBorderColor = NourishMint,
                        unfocusedBorderColor = NourishLine
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("plate_input_field")
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Suggestion chips
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(sampleMeals) { sample ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .background(NourishDeep)
                                .border(1.dp, NourishLine, RoundedCornerShape(99.dp))
                                .bouncyClickable {
                                    mealInput = sample
                                    loggedSuccess = false
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(text = sample, color = NourishMint, fontSize = 10.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                val canAnalyze = capturedBitmap != null || mealInput.isNotBlank()
                val analyzeInteraction = remember { MutableInteractionSource() }

                Button(
                    onClick = {
                        if (canAnalyze && !isAnalyzing) {
                            scope.launch {
                                val bmp = capturedBitmap
                                if (bmp != null) {
                                    val bmpError = FoodScannerViewModel.validatePlateBitmap(bmp)
                                    if (bmpError != null) {
                                        analysisResult = null
                                        scanErrorMessage = bmpError
                                        return@launch
                                    }
                                }
                                isAnalyzing = true
                                loggedSuccess = false
                                scanErrorMessage = null
                                val healthContext = "Goal: ${userProfile?.primaryGoal ?: "Healthy"}, Diet: ${userProfile?.dietaryPreference ?: "General"}, Allergies: ${userProfile?.allergies ?: "None"}"

                                try {
                                    val analyzed = if (bmp != null) {
                                        aiRepository.analyzeMealPhoto(
                                            bitmap = bmp,
                                            userHealthContext = healthContext,
                                            userDescription = mealInput.trim()
                                        )
                                    } else {
                                        aiRepository.analyzeFoodPlate(
                                            query = mealInput.trim(),
                                            userHealthContext = healthContext
                                        )
                                    }
                                    if (analyzed.isServerError) {
                                        analysisResult = null
                                        scanErrorMessage = analyzed.errorMessage ?: AiCoachRepository.AI_UNAVAILABLE_MESSAGE
                                    } else {
                                        analysisResult = analyzed
                                    }
                                } catch (t: Throwable) {
                                    Log.e(TAG, "Analysis exception", t)
                                    analysisResult = null
                                    scanErrorMessage = t.localizedMessage ?: AiCoachRepository.AI_UNAVAILABLE_MESSAGE
                                } finally {
                                    isAnalyzing = false
                                }
                            }
                        }
                    },
                    enabled = !isAnalyzing && canAnalyze,
                    interactionSource = analyzeInteraction,
                    shape = RoundedCornerShape(99.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NourishMint,
                        contentColor = NourishDarkText
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .pressScale(analyzeInteraction, enabled = !isAnalyzing && canAnalyze)
                        .testTag("analyze_plate_button")
                ) {
                    if (isAnalyzing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = NourishDarkText,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Analyzing meal...", fontWeight = FontWeight.Bold)
                    } else {
                        Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (capturedBitmap != null) "Analyze Photo with Vision AI" else "Analyze Nutrition", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }
            }
        }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // =========================================================================
        // 5. Analysis Results Editorial Ledger Display
        // =========================================================================
        AnimatedVisibility(
            visible = analysisResult != null,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
        val result = analysisResult
        if (result != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(NourishCard)
                    .border(0.75.dp, NourishNeonMint.copy(alpha = 0.35f), RoundedCornerShape(24.dp))
                    .padding(20.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "CLINICAL NUTRITION VERDICT",
                            color = NourishGold,
                            style = NourishEditorialEyebrow,
                            fontSize = 10.sp
                        )
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(NourishForestSlab)
                                .border(0.75.dp, NourishNeonMint.copy(alpha = 0.45f), CircleShape)
                                .padding(horizontal = 10.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "Grade ${result.healthGrade}",
                                color = NourishNeonMint,
                                style = NourishMonoMetric.copy(fontSize = 11.sp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = result.foodName,
                        color = NourishOat,
                        fontFamily = PlayfairDisplayFamily,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.SemiBold
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(NourishGold.copy(alpha = 0.14f))
                                .border(0.75.dp, NourishGold.copy(alpha = 0.35f), CircleShape)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = result.confidenceLabel,
                                color = NourishGold,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.testTag("scanner_confidence_badge")
                            )
                        }
                        if (result.micronutrientsSummary.isNotBlank()) {
                            Text(
                                text = result.micronutrientsSummary,
                                color = NourishMint,
                                fontSize = 11.sp,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    if (result.portionUncertaintyNote.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Note: ${result.portionUncertaintyNote}",
                            color = NourishMuted,
                            fontSize = 11.sp,
                            lineHeight = 16.sp
                        )
                    }

                    if (result.keyIngredients.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(result.keyIngredients) { ing ->
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(NourishDeep2)
                                        .border(0.75.dp, NourishLine, CircleShape)
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(text = ing, color = NourishOat, fontSize = 10.sp)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // "Should I eat this?" Highlight Matte Forest Slab
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(NourishForestSlab)
                            .border(0.75.dp, NourishNeonMint.copy(alpha = 0.38f), RoundedCornerShape(16.dp))
                            .padding(14.dp)
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(imageVector = Icons.Default.ThumbUp, contentDescription = null, tint = NourishMint, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "SHOULD I EAT THIS?",
                                    color = NourishMint,
                                    style = NourishEditorialEyebrow,
                                    fontSize = 10.sp
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = result.shouldIEatThis,
                                color = NourishNeonMint,
                                fontFamily = PlayfairDisplayFamily,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = result.personalizedVerdict,
                                color = NourishOat,
                                fontSize = 12.sp,
                                lineHeight = 18.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    MacroDistributionBar(
                        proteinGrams = result.proteinGrams.toInt(),
                        carbsGrams = result.carbsGrams.toInt(),
                        fatGrams = result.fatGrams.toInt(),
                        height = 6.dp,
                        showLegend = true
                    )

                    if (result.itemizedBreakdown.isNotEmpty()) {
                        var expandBreakdown by remember(result.foodName) { mutableStateOf(true) }
                        Spacer(modifier = Modifier.height(12.dp))
                        HairlineLedgerContainer(backgroundColor = NourishDeep2) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { expandBreakdown = !expandBreakdown }
                                    .padding(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "ITEMIZED BREAKDOWN (${result.itemizedBreakdown.size})",
                                        color = NourishMint,
                                        style = NourishEditorialEyebrow,
                                        fontSize = 9.sp
                                    )
                                    ExpandableWidgetChevron(expanded = expandBreakdown, tint = NourishMint)
                                }
                                AnimatedVisibility(
                                    visible = expandBreakdown,
                                    enter = fadeIn() + expandVertically(),
                                    exit = fadeOut() + shrinkVertically()
                                ) {
                                    Column {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        result.itemizedBreakdown.forEachIndexed { idx, item ->
                                            if (idx > 0) {
                                                Spacer(modifier = Modifier.height(4.dp))
                                                HairlineDivider()
                                                Spacer(modifier = Modifier.height(4.dp))
                                            }
                                            Text(
                                                text = item,
                                                color = NourishOat,
                                                fontSize = 12.sp,
                                                lineHeight = 17.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Editable review before logging to diary
                    Text(
                        text = "REVIEW & EDIT BEFORE LOGGING",
                        color = NourishMint,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.8.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("Breakfast", "Lunch", "Dinner", "Snack").forEach { slot ->
                            val selected = selectedMealType == slot
                            val slotBg by animateColorAsState(
                                targetValue = if (selected) NourishMint else NourishDeep2,
                                animationSpec = NourishMotion.standardTween(NourishMotion.FastMs),
                                label = "scanner_slot_$slot"
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(slotBg)
                                    .border(1.dp, if (selected) NourishMint else NourishLine, RoundedCornerShape(10.dp))
                                    .bouncyClickable { selectedMealType = slot }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = slot,
                                    color = if (selected) NourishDarkText else NourishOat,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = editFoodName,
                        onValueChange = { editFoodName = it },
                        label = { Text("Dish Name", color = NourishMuted, fontSize = 11.sp) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = NourishOat,
                            unfocusedTextColor = NourishOat,
                            focusedBorderColor = NourishMint,
                            unfocusedBorderColor = NourishLine
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("scanner_edit_name")
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = editCalories,
                            onValueChange = { editCalories = it.filter { c -> c.isDigit() } },
                            label = { Text("kcal", color = NourishMuted, fontSize = 10.sp) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = NourishOat, unfocusedTextColor = NourishOat, focusedBorderColor = NourishMint, unfocusedBorderColor = NourishLine),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = editProtein,
                            onValueChange = { editProtein = it.filter { c -> c.isDigit() } },
                            label = { Text("Prot g", color = NourishMuted, fontSize = 10.sp) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = NourishOat, unfocusedTextColor = NourishOat, focusedBorderColor = NourishMint, unfocusedBorderColor = NourishLine),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = editCarbs,
                            onValueChange = { editCarbs = it.filter { c -> c.isDigit() } },
                            label = { Text("Carbs g", color = NourishMuted, fontSize = 10.sp) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = NourishOat, unfocusedTextColor = NourishOat, focusedBorderColor = NourishMint, unfocusedBorderColor = NourishLine),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = editFat,
                            onValueChange = { editFat = it.filter { c -> c.isDigit() } },
                            label = { Text("Fat g", color = NourishMuted, fontSize = 10.sp) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = NourishOat, unfocusedTextColor = NourishOat, focusedBorderColor = NourishMint, unfocusedBorderColor = NourishLine),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (result.pros.isNotEmpty() || result.cons.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            result.pros.forEach { pro ->
                                Text(text = "✓ $pro", color = NourishMint, fontSize = 11.sp)
                            }
                            result.cons.forEach { con ->
                                Text(text = "• $con", color = NourishPapaya, fontSize = 11.sp)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Mindful tip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(NourishDeep.copy(alpha = 0.7f))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(imageVector = Icons.Default.Lightbulb, contentDescription = null, tint = NourishGold, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(text = result.mindfulTip, color = NourishOat, fontSize = 12.sp, lineHeight = 17.sp)
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    AnimatedContent(
                        targetState = loggedSuccess,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "scanner_logged_state"
                    ) { isLogged ->
                    if (isLogged) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(99.dp))
                                .background(NourishNeonMint.copy(alpha = 0.2f))
                                .border(1.dp, NourishNeonMint, RoundedCornerShape(99.dp))
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(imageVector = Icons.Default.Check, contentDescription = null, tint = NourishNeonMint, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Logged to $selectedMealType Diary!", color = NourishNeonMint, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    } else {
                        val logButtonInteraction = remember { MutableInteractionSource() }
                        Button(
                            onClick = {
                                scope.launch {
                                    scanErrorMessage = null
                                    val finalName = editFoodName.trim().ifBlank { result.foodName }
                                    val finalKcal = (editCalories.toLongOrNull() ?: result.estimatedCalories.toLong()).coerceAtLeast(0L)
                                    val finalProt = (editProtein.toLongOrNull() ?: result.proteinGrams.toLong()).coerceAtLeast(0L)
                                    val finalCarbs = (editCarbs.toLongOrNull() ?: result.carbsGrams.toLong()).coerceAtLeast(0L)
                                    val finalFat = (editFat.toLongOrNull() ?: result.fatGrams.toLong()).coerceAtLeast(0L)
                                    try {
                                        repository.addMeal(
                                            MealItem(
                                                mealType = selectedMealType,
                                                name = finalName,
                                                calories = finalKcal,
                                                proteinGrams = finalProt,
                                                carbsGrams = finalCarbs,
                                                fatGrams = finalFat,
                                                date = todayStr,
                                                notes = "AI (${result.confidenceLabel}): ${result.shouldIEatThis}. ${result.personalizedVerdict}"
                                            )
                                        )
                                        val healthScoreValue = when (result.healthGrade.uppercase()) {
                                            "A+", "A" -> 92L
                                            "B" -> 80L
                                            "C" -> 65L
                                            "D" -> 45L
                                            else -> 30L
                                        }
                                        repository.addScannedPlate(
                                            ScannedPlate(
                                                foodName = finalName,
                                                estimatedCalories = finalKcal,
                                                proteinGrams = finalProt,
                                                carbsGrams = finalCarbs,
                                                fatGrams = finalFat,
                                                analysisNotes = "Grade ${result.healthGrade} (${result.confidenceLabel}): ${result.personalizedVerdict}",
                                                healthScore = healthScoreValue,
                                                mealType = selectedMealType,
                                                date = todayStr
                                            )
                                        )
                                        loggedSuccess = true
                                    } catch (e: Exception) {
                                        scanErrorMessage = e.localizedMessage ?: "Failed to save scanned plate to cloud diary."
                                    }
                                }
                            },
                            interactionSource = logButtonInteraction,
                            shape = RoundedCornerShape(99.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NourishNeonMint,
                                contentColor = NourishDarkText
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .pressScale(logButtonInteraction)
                                .testTag("log_analyzed_meal_button")
                        ) {
                            Icon(imageVector = Icons.Default.Restaurant, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Save to $selectedMealType Diary", fontWeight = FontWeight.Bold, fontSize = 13.sp)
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

@Composable
private fun ScannerCornerReticles(
    color: Color,
    modifier: Modifier = Modifier
) {
    val reticleAlpha = rememberGlowingAlpha(minAlpha = 0.55f, maxAlpha = 1.0f, durationMillis = 1800)
    val animatedColor = color.copy(alpha = reticleAlpha)
    Canvas(modifier = modifier) {
        val len = 22.dp.toPx()
        val stroke = 2.5.dp.toPx()
        val w = size.width
        val h = size.height
        // Top-left
        drawLine(animatedColor, androidx.compose.ui.geometry.Offset(0f, 0f), androidx.compose.ui.geometry.Offset(len, 0f), strokeWidth = stroke)
        drawLine(animatedColor, androidx.compose.ui.geometry.Offset(0f, 0f), androidx.compose.ui.geometry.Offset(0f, len), strokeWidth = stroke)
        // Top-right
        drawLine(animatedColor, androidx.compose.ui.geometry.Offset(w - len, 0f), androidx.compose.ui.geometry.Offset(w, 0f), strokeWidth = stroke)
        drawLine(animatedColor, androidx.compose.ui.geometry.Offset(w, 0f), androidx.compose.ui.geometry.Offset(w, len), strokeWidth = stroke)
        // Bottom-left
        drawLine(animatedColor, androidx.compose.ui.geometry.Offset(0f, h - len), androidx.compose.ui.geometry.Offset(0f, h), strokeWidth = stroke)
        drawLine(animatedColor, androidx.compose.ui.geometry.Offset(0f, h), androidx.compose.ui.geometry.Offset(len, h), strokeWidth = stroke)
        // Bottom-right
        drawLine(animatedColor, androidx.compose.ui.geometry.Offset(w - len, h), androidx.compose.ui.geometry.Offset(w, h), strokeWidth = stroke)
        drawLine(animatedColor, androidx.compose.ui.geometry.Offset(w, h - len), androidx.compose.ui.geometry.Offset(w, h), strokeWidth = stroke)
    }
}

/**
 * Standard Composable aliases for ScanPlateScreen & FoodScannerScreen
 */
@Composable
fun ScanPlateScreen(
    repository: NourishRepository,
    aiRepository: AiCoachRepository,
    onNavigate: (String) -> Unit
) {
    ScannerScreen(repository = repository, aiRepository = aiRepository, onNavigate = onNavigate)
}

@Composable
fun FoodScannerScreen(
    repository: NourishRepository,
    aiRepository: AiCoachRepository,
    onNavigate: (String) -> Unit
) {
    ScannerScreen(repository = repository, aiRepository = aiRepository, onNavigate = onNavigate)
}
