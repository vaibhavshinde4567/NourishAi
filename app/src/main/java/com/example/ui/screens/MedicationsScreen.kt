package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.bouncyClickable
import androidx.core.content.ContextCompat
import com.example.data.model.MedicationItem
import com.example.data.model.PrescriptionScanResult
import com.example.data.repository.AiCoachRepository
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
import com.example.ui.theme.pressScale
import com.example.ui.theme.rememberReducedMotionEnabled
import com.example.util.ImageResizer
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun MedicationsScreen(
    repository: NourishRepository,
    aiRepository: AiCoachRepository,
    onNavigate: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val medications by repository.observeMedications().collectAsState(initial = emptyList())

    // Prescription OCR Scanner State
    var prescriptionBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isScanningPrescription by remember { mutableStateOf(false) }
    var prescriptionResult by remember { mutableStateOf<PrescriptionScanResult?>(null) }
    val addedFromScanMap = remember { mutableStateMapOf<Int, Boolean>() }

    // Manual Add Dialog
    var showAddDialog by remember { mutableStateOf(false) }

    // Doctor Consultation State
    var symptomQuery by remember { mutableStateOf("") }
    var userAge by remember { mutableStateOf("") }
    var currentBloodSugar by remember { mutableStateOf("") }
    var currentBloodPressure by remember { mutableStateOf("") }
    var isConsulting by remember { mutableStateOf(false) }
    var consultationResult by remember { mutableStateOf<String?>(null) }

    // Error / Permission State
    var medicationError by remember { mutableStateOf<String?>(null) }
    var pendingCameraLaunch by remember { mutableStateOf(false) }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            prescriptionBitmap = ImageResizer.downscaleBitmap(bitmap, 1024)
            prescriptionResult = null
            addedFromScanMap.clear()
            medicationError = null
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted && pendingCameraLaunch) {
            pendingCameraLaunch = false
            cameraLauncher.launch(null)
        } else if (!isGranted) {
            pendingCameraLaunch = false
            medicationError = "Camera permission is required to photograph a prescription sheet. You can also upload an image from your gallery."
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val source = ImageDecoder.createSource(context.contentResolver, uri)
                    ImageDecoder.decodeBitmap(source)
                } else {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                }
                prescriptionBitmap = ImageResizer.downscaleBitmap(bitmap, 1024)
                prescriptionResult = null
                addedFromScanMap.clear()
                medicationError = null
            } catch (e: Exception) {
                medicationError = e.localizedMessage ?: "Unable to decode the selected prescription image. Try another photo."
            }
        }
    }

    val reducedMotion = rememberReducedMotionEnabled()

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
                eyebrow = "HEALTH & PHARMACEUTICAL CARE",
                title = "Prescriptions & Doctor AI",
                subtitle = "Scan hospital prescription sheets, manage your personalized medicine timetable, and consult clinical AI on medications and symptoms.",
                eyebrowColor = NourishElectricTeal
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Clinical Safety Notice Banner
            TonalBentoTile(
                modifier = Modifier.fillMaxWidth(),
                surfaceColor = NourishDeep2,
                borderColor = NourishPapaya.copy(alpha = 0.4f),
                cornerRadius = 16.dp,
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(verticalAlignment = Alignment.Top) {
                    Icon(imageVector = Icons.Default.Warning, contentDescription = null, tint = NourishPapaya, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(text = "CLINICAL SAFETY NOTICE", color = NourishPapaya, style = NourishEditorialEyebrow)
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "This AI tool extracts doctor prescription sheets and references contemporary pharmacological guidance. Always verify dosages, allergy contraindications, or prescription changes with your licensed physician.",
                            color = NourishOat,
                            fontSize = 11.sp,
                            lineHeight = 16.sp
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = !medicationError.isNullOrBlank(),
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column {
                    Spacer(modifier = Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(NourishPapaya.copy(alpha = 0.14f))
                            .border(0.75.dp, NourishPapaya.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                            .padding(12.dp)
                    ) {
                        Text(
                            text = medicationError.orEmpty(),
                            color = NourishOat,
                            fontSize = 12.sp,
                            lineHeight = 17.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // 1. Hospital Prescription Sheet Scanner
            NourishMotionSection(delayMillis = 40) {
            TonalBentoTile(
                modifier = Modifier.fillMaxWidth(),
                surfaceColor = NourishForestSlab,
                borderColor = NourishElectricTeal.copy(alpha = 0.35f),
                cornerRadius = 22.dp,
                contentPadding = PaddingValues(18.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.MedicalServices, contentDescription = null, tint = NourishElectricTeal, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "SCAN PRESCRIPTION SHEET",
                                color = NourishElectricTeal,
                                style = NourishEditorialEyebrow
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(NourishNeonMint.copy(alpha = 0.16f))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(text = "Camera OCR", color = NourishNeonMint, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Snap a photo of the prescription sheet given by your hospital or doctor. Nutri Clinical Vision extracts the medicine names, dosages, timings, indications, and timetable automatically.",
                        color = NourishMuted,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    val currentBitmap = prescriptionBitmap
                    if (currentBitmap != null) {
                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .border(0.75.dp, NourishElectricTeal, RoundedCornerShape(16.dp))
                        ) {
                            Image(
                                bitmap = currentBitmap.asImageBitmap(),
                                contentDescription = "Prescription sheet",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                            if (isScanningPrescription && !reducedMotion) {
                                val scanTransition = rememberInfiniteTransition(label = "ocr_laser")
                                val laserFraction by scanTransition.animateFloat(
                                    initialValue = 0f,
                                    targetValue = 1f,
                                    animationSpec = infiniteRepeatable(
                                        animation = tween(1400, easing = FastOutSlowInEasing),
                                        repeatMode = RepeatMode.Reverse
                                    ),
                                    label = "laser_fraction"
                                )
                                val travelPx = with(androidx.compose.ui.platform.LocalDensity.current) {
                                    (maxHeight - 4.dp).toPx()
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(3.dp)
                                        .offset { IntOffset(0, (travelPx * laserFraction).roundToInt()) }
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(Color.Transparent, NourishElectricTeal, NourishNeonMint, Color.Transparent)
                                            )
                                        )
                                )
                            }
                            IconButton(
                                onClick = {
                                    prescriptionBitmap = null
                                    prescriptionResult = null
                                },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(NourishDeep.copy(alpha = 0.85f))
                            ) {
                                Icon(imageVector = Icons.Default.Close, contentDescription = "Clear", tint = NourishOat, modifier = Modifier.size(18.dp))
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            TonalBentoTile(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp),
                                surfaceColor = NourishDeep,
                                borderColor = NourishElectricTeal.copy(alpha = 0.45f),
                                cornerRadius = 16.dp,
                                contentPadding = PaddingValues(14.dp),
                                onClick = {
                                    medicationError = null
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.CAMERA
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) {
                                        cameraLauncher.launch(null)
                                    } else {
                                        pendingCameraLaunch = true
                                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                    }
                                }
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(imageVector = Icons.Default.CameraAlt, contentDescription = "Take prescription photo", tint = NourishNeonMint, modifier = Modifier.size(26.dp))
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text("Snap Script", color = NourishOat, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    Text("Take photo with camera", color = NourishMuted, fontSize = 9.sp)
                                }
                            }

                            TonalBentoTile(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp),
                                surfaceColor = NourishDeep,
                                borderColor = NourishMint.copy(alpha = 0.45f),
                                cornerRadius = 16.dp,
                                contentPadding = PaddingValues(14.dp),
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(imageVector = Icons.Default.PhotoLibrary, contentDescription = null, tint = NourishMint, modifier = Modifier.size(26.dp))
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text("Upload Image", color = NourishOat, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    Text("From hospital records", color = NourishMuted, fontSize = 9.sp)
                                }
                            }
                        }
                    }

                    if (prescriptionBitmap != null) {
                        Spacer(modifier = Modifier.height(14.dp))

                        val scanRxInteraction = remember { MutableInteractionSource() }
                        Button(
                            onClick = {
                                scope.launch {
                                    isScanningPrescription = true
                                    medicationError = null
                                    try {
                                        val scanResult = aiRepository.analyzePrescriptionSheet(prescriptionBitmap!!)
                                        if (scanResult.medicines.isEmpty() &&
                                            (scanResult.detectedHospitalOrClinic == "Scan Unavailable" ||
                                                scanResult.detectedHospitalOrClinic == "Scan Timed Out")
                                        ) {
                                            prescriptionResult = null
                                            medicationError = scanResult.clinicalSummary
                                        } else {
                                            prescriptionResult = scanResult
                                        }
                                    } catch (e: Exception) {
                                        medicationError = e.localizedMessage ?: AiCoachRepository.AI_UNAVAILABLE_MESSAGE
                                    } finally {
                                        isScanningPrescription = false
                                    }
                                }
                            },
                            interactionSource = scanRxInteraction,
                            enabled = !isScanningPrescription,
                            shape = RoundedCornerShape(99.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NourishNeonMint, contentColor = NourishDarkText),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .pressScale(scanRxInteraction)
                        ) {
                            if (isScanningPrescription) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = NourishDarkText, strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Analyzing Prescription with AI...", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            } else {
                                Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Scan & Extract All Medicines", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = prescriptionResult != null,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        val scan = prescriptionResult
                        if (scan != null) {
                        Column {
                        Spacer(modifier = Modifier.height(16.dp))

                        HairlineLedgerContainer(
                            backgroundColor = NourishDeep,
                            cornerRadius = 16.dp
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(text = scan.detectedHospitalOrClinic, color = NourishNeonMint, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "${scan.medicines.size} Meds Detected",
                                        color = NourishMuted,
                                        style = NourishMonoMetric.copy(fontSize = 11.sp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(text = scan.clinicalSummary, color = NourishOat, fontSize = 11.sp, lineHeight = 16.sp)
                            }

                            scan.medicines.forEachIndexed { idx, med ->
                                HairlineDivider()
                                val isAdded = addedFromScanMap[idx] == true

                                Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(text = med.medicineName, color = NourishOat, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                            Text(text = "${med.dosage} · ${med.frequency} · ${med.timingRelation}", color = NourishMint, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                                        }

                                        if (isAdded) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(NourishNeonMint.copy(alpha = 0.2f))
                                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(imageVector = Icons.Default.Check, contentDescription = null, tint = NourishNeonMint, modifier = Modifier.size(14.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("In Timetable", color = NourishNeonMint, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        } else {
                                            Button(
                                                onClick = {
                                                    scope.launch {
                                                        medicationError = null
                                                        try {
                                                            repository.saveMedication(
                                                                MedicationItem(
                                                                    name = "${med.medicineName} (${med.dosage})",
                                                                    dosage = med.dosage,
                                                                    schedule = med.frequency,
                                                                    purpose = med.indication,
                                                                    instructions = "${med.timingRelation}. ${med.warningsAndInteractions}"
                                                                )
                                                            )
                                                            addedFromScanMap[idx] = true
                                                        } catch (e: Exception) {
                                                            medicationError = e.localizedMessage ?: "Failed to save medication to timetable."
                                                        }
                                                    }
                                                },
                                                shape = RoundedCornerShape(99.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = NourishNeonMint, contentColor = NourishDarkText),
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Text("+ Add", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(text = "Prescribed For: ${med.indication}", color = NourishMuted, fontSize = 11.sp)
                                    if (med.warningsAndInteractions.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(text = "Warning: ${med.warningsAndInteractions}", color = NourishGold, fontSize = 10.sp)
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

            Spacer(modifier = Modifier.height(24.dp))

            // 2. Active Medications Timetable
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LiveMotionBeacon(color = NourishMint, size = 5.dp)
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(imageVector = Icons.Default.Alarm, contentDescription = null, tint = NourishMint, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "ACTIVE MEDICINES TIMETABLE",
                        color = NourishMint,
                        style = NourishEditorialEyebrow
                    )
                }

                val manualAddInteraction = remember { MutableInteractionSource() }
                Button(
                    onClick = { showAddDialog = true },
                    interactionSource = manualAddInteraction,
                    shape = RoundedCornerShape(99.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NourishCard, contentColor = NourishMint),
                    modifier = Modifier
                        .pressScale(manualAddInteraction)
                        .border(0.75.dp, NourishMint.copy(alpha = 0.45f), RoundedCornerShape(99.dp))
                        .heightIn(min = 48.dp)
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Manual Add", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (medications.isEmpty()) {
                TonalBentoTile(
                    modifier = Modifier.fillMaxWidth(),
                    surfaceColor = NourishCard,
                    cornerRadius = 16.dp,
                    contentPadding = PaddingValues(20.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(imageVector = Icons.Default.Medication, contentDescription = null, tint = NourishMuted, modifier = Modifier.size(34.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = "No active medicines in timetable", color = NourishOat, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = "Scan your hospital prescription sheet above or tap 'Manual Add' to track your doses.", color = NourishMuted, fontSize = 11.sp)
                    }
                }
            } else {
                HairlineLedgerContainer(cornerRadius = 18.dp) {
                    medications.forEachIndexed { index, med ->
                        if (index > 0) HairlineDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                val inlineDosage = med.dosage.isNotBlank() && med.dosage.length <= 12
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = med.name,
                                        color = NourishOat,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (inlineDosage) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(NourishDeep)
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = med.dosage,
                                                color = NourishMint,
                                                maxLines = 1,
                                                softWrap = false,
                                                style = NourishMonoMetric.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                            )
                                        }
                                    }
                                }
                                if (med.dosage.isNotBlank() && !inlineDosage) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(NourishDeep)
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = med.dosage,
                                            color = NourishMint,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            style = NourishMonoMetric.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(text = "Schedule: ${med.schedule}", color = NourishGold, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                                if (med.purpose.isNotBlank()) {
                                    Text(text = "Purpose: ${med.purpose}", color = NourishMuted, fontSize = 11.sp)
                                }
                                if (med.instructions.isNotBlank()) {
                                    Text(text = "Notes: ${med.instructions}", color = NourishMuted, fontSize = 11.sp)
                                }
                            }

                            IconButton(
                                onClick = {
                                    scope.launch {
                                        medicationError = null
                                        try {
                                            repository.deleteMedication(med.id)
                                        } catch (e: Exception) {
                                            medicationError = e.localizedMessage ?: "Failed to delete medication."
                                        }
                                    }
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(imageVector = Icons.Default.Delete, contentDescription = "Delete medication", tint = NourishPapaya.copy(alpha = 0.8f), modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // 3. Clinical Doctor AI Consultation
            NourishMotionSection(delayMillis = 120) {
            TonalBentoTile(
                modifier = Modifier.fillMaxWidth(),
                surfaceColor = NourishCard,
                borderColor = NourishPapaya.copy(alpha = 0.35f),
                cornerRadius = 22.dp,
                contentPadding = PaddingValues(18.dp)
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = null, tint = NourishPapaya, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "CLINICAL DOCTOR AI CONSULTATION",
                            color = NourishPapaya,
                            style = NourishEditorialEyebrow
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Describe any health problems, symptoms, or medication questions. Doctor AI reviews current medical literature and outlines standard therapeutic protocols.",
                        color = NourishMuted,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedTextField(
                        value = symptomQuery,
                        onValueChange = { symptomQuery = it },
                        label = { Text("Chief Problem / Symptoms (e.g. constant fatigue, high sugar after breakfast)", color = NourishMuted, fontSize = 11.sp) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = NourishOat,
                            unfocusedTextColor = NourishOat,
                            focusedBorderColor = NourishPapaya,
                            unfocusedBorderColor = NourishLine,
                            focusedContainerColor = NourishDeep,
                            unfocusedContainerColor = NourishDeep
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("doctor_symptom_input")
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = userAge,
                            onValueChange = { input -> userAge = input.filter { it.isDigit() }.take(3) },
                            label = { Text("Age", color = NourishMuted, fontSize = 11.sp) },
                            placeholder = { Text("e.g. 45", color = NourishMuted) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = NourishOat,
                                unfocusedTextColor = NourishOat,
                                focusedBorderColor = NourishMint,
                                unfocusedBorderColor = NourishLine,
                                focusedContainerColor = NourishDeep,
                                unfocusedContainerColor = NourishDeep
                            ),
                            modifier = Modifier.weight(1f)
                        )

                        OutlinedTextField(
                            value = currentBloodSugar,
                            onValueChange = { input -> currentBloodSugar = input.filter { it.isDigit() || it == '.' }.take(5) },
                            label = { Text("Sugar mg/dL", color = NourishMuted, fontSize = 11.sp) },
                            placeholder = { Text("e.g. 145", color = NourishMuted) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = NourishOat,
                                unfocusedTextColor = NourishOat,
                                focusedBorderColor = NourishMint,
                                unfocusedBorderColor = NourishLine,
                                focusedContainerColor = NourishDeep,
                                unfocusedContainerColor = NourishDeep
                            ),
                            modifier = Modifier.weight(1f)
                        )

                        OutlinedTextField(
                            value = currentBloodPressure,
                            onValueChange = { currentBloodPressure = it },
                            label = { Text("BP mmHg", color = NourishMuted, fontSize = 11.sp) },
                            placeholder = { Text("135/85", color = NourishMuted) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = NourishOat,
                                unfocusedTextColor = NourishOat,
                                focusedBorderColor = NourishMint,
                                unfocusedBorderColor = NourishLine,
                                focusedContainerColor = NourishDeep,
                                unfocusedContainerColor = NourishDeep
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    val consultInteraction = remember { MutableInteractionSource() }
                    Button(
                        onClick = {
                            if (symptomQuery.isNotBlank()) {
                                scope.launch {
                                    isConsulting = true
                                    medicationError = null
                                    try {
                                        val medNames = medications.joinToString { "${it.name} (${it.dosage})" }
                                        consultationResult = aiRepository.consultDoctorAI(
                                            symptoms = symptomQuery.trim(),
                                            age = userAge.trim(),
                                            sugar = currentBloodSugar.trim(),
                                            bp = currentBloodPressure.trim(),
                                            currentMeds = medNames
                                        )
                                    } catch (e: Exception) {
                                        medicationError = e.localizedMessage ?: AiCoachRepository.AI_UNAVAILABLE_MESSAGE
                                    } finally {
                                        isConsulting = false
                                    }
                                }
                            }
                        },
                        interactionSource = consultInteraction,
                        enabled = symptomQuery.isNotBlank() && !isConsulting,
                        shape = RoundedCornerShape(99.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NourishPapaya, contentColor = NourishDarkText),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .pressScale(consultInteraction)
                            .testTag("consult_doctor_button")
                    ) {
                        if (isConsulting) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = NourishDarkText, strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Researching Clinical Protocols...", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        } else {
                            Icon(imageVector = Icons.Default.MedicalServices, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Consult Clinical Doctor AI", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }

                    AnimatedVisibility(
                        visible = consultationResult != null,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        val consult = consultationResult
                        if (consult != null) {
                        Column {
                        Spacer(modifier = Modifier.height(16.dp))

                        TonalBentoTile(
                            modifier = Modifier.fillMaxWidth(),
                            surfaceColor = NourishDeep,
                            borderColor = NourishPapaya.copy(alpha = 0.4f),
                            cornerRadius = 16.dp,
                            contentPadding = PaddingValues(16.dp)
                        ) {
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(imageVector = Icons.Default.Info, contentDescription = null, tint = NourishPapaya, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(text = "CLINICAL DOCTOR BRIEFING", color = NourishPapaya, style = NourishEditorialEyebrow)
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(text = consult, color = NourishOat, fontSize = 12.sp, lineHeight = 19.sp)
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

    if (showAddDialog) {
        var medName by remember { mutableStateOf("") }
        var dosage by remember { mutableStateOf("") }
        var schedule by remember { mutableStateOf("Morning") }
        var purpose by remember { mutableStateOf("") }
        var instructions by remember { mutableStateOf("") }
        var dialogError by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Add Medication to Timetable", color = NourishOat, style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = medName,
                        onValueChange = {
                            medName = it
                            dialogError = null
                        },
                        label = { Text("Medicine Name (e.g. Metformin)", color = NourishMuted, fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = dosage,
                        onValueChange = { dosage = it },
                        label = { Text("Dosage (e.g. 500mg)", color = NourishMuted, fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("SCHEDULE", color = NourishMuted, style = NourishEditorialEyebrow.copy(fontSize = 10.sp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("Morning", "Twice Daily", "Night", "As Needed")) { slot ->
                            val selected = schedule == slot
                            val slotBg by animateColorAsState(
                                targetValue = if (selected) NourishNeonMint else NourishDeep,
                                animationSpec = NourishMotion.standardTween(NourishMotion.FastMs),
                                label = "med_sched_$slot"
                            )
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(CircleShape)
                                    .background(slotBg)
                                    .border(0.75.dp, if (selected) NourishNeonMint else NourishLine, CircleShape)
                                    .bouncyClickable { schedule = slot }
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
                        value = purpose,
                        onValueChange = { purpose = it },
                        label = { Text("Purpose (e.g. Blood Sugar Control)", color = NourishMuted, fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = instructions,
                        onValueChange = { instructions = it },
                        label = { Text("Instructions (e.g. After breakfast with water)", color = NourishMuted, fontSize = 11.sp) },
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
                        if (medName.isBlank()) {
                            dialogError = "Please enter the medicine name."
                        } else {
                            scope.launch {
                                medicationError = null
                                try {
                                    repository.saveMedication(
                                        MedicationItem(
                                            name = medName.trim(),
                                            dosage = dosage.trim(),
                                            schedule = schedule.trim(),
                                            purpose = purpose.trim(),
                                            instructions = instructions.trim()
                                        )
                                    )
                                    showAddDialog = false
                                } catch (e: Exception) {
                                    dialogError = e.localizedMessage ?: "Failed to save medication."
                                }
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NourishNeonMint, contentColor = NourishDarkText),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Save to Timetable", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showAddDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel", color = NourishMuted)
                }
            },
            containerColor = NourishDeep2
        )
    }
}
