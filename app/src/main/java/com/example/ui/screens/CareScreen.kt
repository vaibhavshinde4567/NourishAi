package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.repository.HospitalFacility
import com.example.data.repository.HospitalLookupRepository
import com.example.data.repository.HospitalSearchResult
import com.example.ui.components.HairlineDivider
import com.example.ui.components.HairlineLedgerContainer
import com.example.ui.components.LiveMotionBeacon
import com.example.ui.components.NourishAmbientBackdrop
import com.example.ui.components.TonalBentoTile
import com.example.ui.theme.NourishDarkText
import com.example.ui.theme.NourishDeep
import com.example.ui.theme.NourishDeep2
import com.example.ui.theme.NourishEditorialEyebrow
import com.example.ui.theme.NourishForestSlab
import com.example.ui.theme.NourishGold
import com.example.ui.theme.NourishLine
import com.example.ui.theme.NourishMint
import com.example.ui.theme.NourishMonoMetric
import com.example.ui.theme.NourishMuted
import com.example.ui.theme.NourishNeonMint
import com.example.ui.theme.NourishOat
import com.example.ui.theme.NourishPapaya
import com.example.ui.theme.NourishMotionSection
import com.example.ui.theme.bouncyClickable
import com.example.ui.theme.pressScale
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.Locale

@Composable
fun CareScreen(
    onNavigate: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val hospitalRepo = remember { HospitalLookupRepository() }

    var cityQuery by remember { mutableStateOf("") }
    var isSearching by remember { mutableStateOf(false) }
    var searchResult by remember { mutableStateOf<HospitalSearchResult?>(null) }

    var hasLocationPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
    }

    @SuppressLint("MissingPermission")
    fun searchByGps() {
        scope.launch {
            isSearching = true
            try {
                val client = LocationServices.getFusedLocationProviderClient(context)
                val loc = client.lastLocation.await()
                    ?: client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null).await()
                if (loc != null) {
                    searchResult = hospitalRepo.findNearbyHospitals(
                        latitude = loc.latitude,
                        longitude = loc.longitude,
                        locationLabel = "Near Your GPS (${String.format(Locale.US, "%.3f, %.3f", loc.latitude, loc.longitude)})"
                    )
                } else {
                    searchResult = HospitalSearchResult(
                        errorMessage = "Device GPS location unavailable right now. Enter your city or locality below.",
                        isSuccess = false
                    )
                }
            } catch (e: Exception) {
                searchResult = HospitalSearchResult(
                    errorMessage = e.localizedMessage ?: "Failed fetching GPS coordinates. Try manual city search.",
                    isSuccess = false
                )
            } finally {
                isSearching = false
            }
        }
    }

    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        hasLocationPerm = grants.values.any { it }
        if (hasLocationPerm) {
            searchByGps()
        } else {
            searchResult = HospitalSearchResult(
                errorMessage = "Location permission denied. Use the city / pincode search below to find hospitals.",
                isSuccess = false
            )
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
                .padding(horizontal = 20.dp, vertical = 18.dp)
                .padding(bottom = 112.dp)
        ) {
            NourishMotionSection(delayMillis = 15) {
            Column {
                Text(
                    text = "REAL-WORLD HEALTHCARE DISCOVERY",
                    color = NourishPapaya,
                    style = NourishEditorialEyebrow
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Hospitals, Clinics & Care",
                    color = NourishOat,
                    style = MaterialTheme.typography.headlineLarge
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Search verified real-world hospitals, clinics, and emergency helplines via OpenStreetMap Overpass. Educational care guides do not replace medical diagnosis.",
                    color = NourishMuted,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Urgent Help & Emergency Banner
            NourishMotionSection(delayMillis = 50) {
            TonalBentoTile(
                surfaceColor = NourishPapaya.copy(alpha = 0.09f),
                borderColor = NourishPapaya.copy(alpha = 0.35f),
                cornerRadius = 18.dp,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.Warning, contentDescription = null, tint = NourishPapaya, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Urgent Warning Signs & India Emergency Numbers", color = NourishPapaya, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                        LiveMotionBeacon(color = NourishPapaya, size = 6.dp)
                    }
                    Text(
                        text = "Seek immediate emergency care for chest pain, severe breathing difficulty, sudden slurred speech/weakness, uncontrolled bleeding, or confusion.",
                        color = NourishOat,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        EmergencyHelplineChip("112 • National") {
                            launchSafeIntent(context, Intent(Intent.ACTION_DIAL, Uri.parse("tel:112")), "Phone dialer unavailable on this device.")
                        }
                        EmergencyHelplineChip("108 • Ambulance") {
                            launchSafeIntent(context, Intent(Intent.ACTION_DIAL, Uri.parse("tel:108")), "Phone dialer unavailable on this device.")
                        }
                        EmergencyHelplineChip("104 • Health Helpline") {
                            launchSafeIntent(context, Intent(Intent.ACTION_DIAL, Uri.parse("tel:104")), "Phone dialer unavailable on this device.")
                        }
                    }
                }
            }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Real Hospital & Clinic Finder (Matte Forest Slab)
            NourishMotionSection(delayMillis = 85) {
            TonalBentoTile(
                surfaceColor = NourishForestSlab,
                borderColor = NourishNeonMint.copy(alpha = 0.28f),
                cornerRadius = 22.dp,
                contentPadding = PaddingValues(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.LocalHospital, contentDescription = null, tint = NourishNeonMint, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Find Nearby Hospitals & Clinics", color = NourishOat, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        LiveMotionBeacon(color = NourishNeonMint, size = 6.dp)
                    }

                    val gpsSearchInteraction = remember { MutableInteractionSource() }
                    Button(
                        onClick = {
                            if (hasLocationPerm) {
                                searchByGps()
                            } else {
                                locationLauncher.launch(
                                    arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                                )
                            }
                        },
                        interactionSource = gpsSearchInteraction,
                        enabled = !isSearching,
                        colors = ButtonDefaults.buttonColors(containerColor = NourishNeonMint, contentColor = NourishDarkText),
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .pressScale(gpsSearchInteraction)
                            .testTag("care_gps_search_button")
                    ) {
                        Icon(imageVector = Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (hasLocationPerm) "Use My Current Location" else "Allow Location & Find Nearby", fontWeight = FontWeight.Bold)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = cityQuery,
                            onValueChange = { cityQuery = it },
                            placeholder = { Text("Or enter city / locality (e.g. Pune, Delhi)", color = NourishMuted, fontSize = 12.sp) },
                            singleLine = true,
                            trailingIcon = if (cityQuery.isNotEmpty()) {
                                {
                                    IconButton(
                                        onClick = { cityQuery = "" },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(imageVector = Icons.Default.Close, contentDescription = "Clear city search", tint = NourishMuted)
                                    }
                                }
                            } else null,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = {
                                    if (!isSearching && cityQuery.trim().length >= 2) {
                                        scope.launch {
                                            isSearching = true
                                            searchResult = hospitalRepo.searchByCityOrArea(cityQuery)
                                            isSearching = false
                                        }
                                    }
                                }
                            ),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = NourishOat,
                                unfocusedTextColor = NourishOat,
                                focusedBorderColor = NourishNeonMint,
                                unfocusedBorderColor = NourishLine,
                                focusedContainerColor = NourishDeep,
                                unfocusedContainerColor = NourishDeep
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("care_city_input")
                        )
                        val citySearchInteraction = remember { MutableInteractionSource() }
                        Button(
                            onClick = {
                                scope.launch {
                                    isSearching = true
                                    searchResult = hospitalRepo.searchByCityOrArea(cityQuery)
                                    isSearching = false
                                }
                            },
                            interactionSource = citySearchInteraction,
                            enabled = !isSearching && cityQuery.trim().length >= 2,
                            colors = ButtonDefaults.buttonColors(containerColor = NourishDeep, contentColor = NourishNeonMint),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .heightIn(min = 52.dp)
                                .pressScale(citySearchInteraction)
                                .border(0.75.dp, NourishNeonMint.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                                .testTag("care_city_search_button")
                        ) {
                            Icon(imageVector = Icons.Default.Search, contentDescription = "Search City")
                        }
                    }

                    AnimatedVisibility(visible = isSearching, enter = fadeIn(), exit = fadeOut()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = NourishNeonMint, strokeWidth = 2.dp)
                            Text("Querying OpenStreetMap Overpass directory...", color = NourishMuted, style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    AnimatedVisibility(visible = searchResult != null, enter = fadeIn(), exit = fadeOut()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            searchResult?.let { res ->
                                if (!res.errorMessage.isNullOrBlank()) {
                                    Text(res.errorMessage, color = NourishPapaya, style = MaterialTheme.typography.bodySmall)
                                } else if (res.isSuccess) {
                                    Text(
                                        text = "${res.facilities.size} verified facilities near ${res.locationLabel}",
                                        color = NourishNeonMint,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                    if (res.facilities.isEmpty()) {
                                        Text(
                                            text = "No mapped hospitals or clinics found within 5–6 km in OpenStreetMap for this query.",
                                            color = NourishMuted,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    } else {
                                        res.facilities.forEach { facility ->
                                            HospitalFacilityCard(facility = facility)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Disorder Hub Link
            TonalBentoTile(
                surfaceColor = NourishDeep2,
                borderColor = NourishLine,
                cornerRadius = 18.dp,
                contentPadding = PaddingValues(16.dp),
                onClick = { onNavigate("disorders") },
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(NourishMint.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(imageVector = Icons.Default.MedicalServices, contentDescription = null, tint = NourishMint)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("Chronic Disorder Educational Hub", color = NourishOat, style = MaterialTheme.typography.titleSmall)
                            Text("Symptoms, prevention, safe targets & warning signs for 15 conditions", color = NourishMuted, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Text("Open →", color = NourishNeonMint, style = MaterialTheme.typography.labelLarge)
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Verified Public Health Reference Ledger
            Text("VERIFIED MEDICAL & NUTRITION REFERENCES", color = NourishMuted, style = NourishEditorialEyebrow)
            Spacer(modifier = Modifier.height(10.dp))

            val references = listOf(
                Triple("ICMR–NIN Dietary Guidelines (India)", "National Institute of Nutrition official guidance", "https://www.nin.res.in/"),
                Triple("World Health Organization (WHO)", "Noncommunicable diseases & healthy diet standards", "https://www.who.int/health-topics"),
                Triple("MoHFW Tele-MANAS & ABDM", "Government of India public telehealth portals", "https://www.mohfw.gov.in/")
            )

            HairlineLedgerContainer(
                backgroundColor = NourishDeep2
            ) {
                references.forEachIndexed { idx, (title, sub, url) ->
                    if (idx > 0) HairlineDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .bouncyClickable {
                                launchSafeIntent(context, Intent(Intent.ACTION_VIEW, Uri.parse(url)), "No browser available to open reference link.")
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(title, color = NourishOat, style = MaterialTheme.typography.titleSmall)
                            Text(sub, color = NourishMuted, style = MaterialTheme.typography.bodySmall)
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Icon(imageVector = Icons.Default.OpenInBrowser, contentDescription = "Open $title", tint = NourishMint, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun HospitalFacilityCard(facility: HospitalFacility) {
    val context = LocalContext.current
    val distLabel = facility.distanceMeters?.let { m ->
        if (m < 1000.0) "${m.toInt()} m" else String.format(Locale.getDefault(), "%.1f km", m / 1000.0)
    }

    TonalBentoTile(
        surfaceColor = NourishDeep2,
        borderColor = NourishLine,
        cornerRadius = 16.dp,
        contentPadding = PaddingValues(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(facility.name, color = NourishOat, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                if (distLabel != null) {
                    Text(distLabel, color = NourishNeonMint, style = NourishMonoMetric.copy(fontSize = 12.sp))
                }
            }
            Text(
                text = buildString {
                    append(facility.facilityType)
                    if (facility.emergencyAvailable) append(" • 24x7 Emergency Tag")
                    if (facility.healthcareSpecialties.isNotBlank()) append(" • ${facility.healthcareSpecialties}")
                },
                color = if (facility.emergencyAvailable) NourishGold else NourishMint,
                style = MaterialTheme.typography.labelSmall
            )
            Text(facility.address, color = NourishMuted, style = MaterialTheme.typography.bodySmall)
            facility.openingHours?.let {
                Text("Hours: $it", color = NourishMuted, style = MaterialTheme.typography.labelSmall)
            }

            Row(modifier = Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val directionsInteraction = remember { MutableInteractionSource() }
                Button(
                    onClick = {
                        val uri = Uri.parse("geo:${facility.latitude},${facility.longitude}?q=${Uri.encode(facility.name)}")
                        launchSafeIntent(context, Intent(Intent.ACTION_VIEW, uri), "No maps application available on this device.")
                    },
                    interactionSource = directionsInteraction,
                    colors = ButtonDefaults.buttonColors(containerColor = NourishDeep, contentColor = NourishNeonMint),
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .pressScale(directionsInteraction)
                        .border(0.75.dp, NourishLine, CircleShape)
                ) {
                    Icon(imageVector = Icons.Default.Directions, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Directions", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                if (!facility.phone.isNullOrBlank()) {
                    val callInteraction = remember { MutableInteractionSource() }
                    Button(
                        onClick = {
                            launchSafeIntent(context, Intent(Intent.ACTION_DIAL, Uri.parse("tel:${facility.phone}")), "Phone dialer unavailable on this device.")
                        },
                        interactionSource = callInteraction,
                        colors = ButtonDefaults.buttonColors(containerColor = NourishMint, contentColor = NourishDarkText),
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .pressScale(callInteraction)
                    ) {
                        Icon(imageVector = Icons.Default.Call, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Call", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                if (!facility.website.isNullOrBlank()) {
                    val webInteraction = remember { MutableInteractionSource() }
                    Button(
                        onClick = {
                            val rawUrl = facility.website.trim()
                            val normalizedUrl = if (rawUrl.startsWith("http://", true) || rawUrl.startsWith("https://", true)) {
                                rawUrl
                            } else {
                                "https://$rawUrl"
                            }
                            launchSafeIntent(context, Intent(Intent.ACTION_VIEW, Uri.parse(normalizedUrl)), "No browser available to open facility website.")
                        },
                        interactionSource = webInteraction,
                        colors = ButtonDefaults.buttonColors(containerColor = NourishDeep, contentColor = NourishOat),
                        shape = CircleShape,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .pressScale(webInteraction)
                            .border(0.75.dp, NourishLine, CircleShape)
                    ) {
                        Icon(imageVector = Icons.Default.OpenInBrowser, contentDescription = "Website", modifier = Modifier.size(14.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun EmergencyHelplineChip(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(CircleShape)
            .background(NourishDeep2)
            .border(0.75.dp, NourishPapaya.copy(alpha = 0.5f), CircleShape)
            .bouncyClickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = NourishOat, style = NourishMonoMetric.copy(fontSize = 10.sp))
    }
}

private fun launchSafeIntent(context: Context, intent: Intent, fallbackMessage: String) {
    runCatching {
        context.startActivity(intent)
    }.onFailure {
        Toast.makeText(context, fallbackMessage, Toast.LENGTH_SHORT).show()
    }
}
