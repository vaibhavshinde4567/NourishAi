package com.example.ui.components

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.model.TrustedContact
import com.example.ui.theme.NourishCard
import com.example.ui.theme.NourishDarkText
import com.example.ui.theme.NourishDeep2
import com.example.ui.theme.NourishEditorialEyebrow
import com.example.ui.theme.NourishGold
import com.example.ui.theme.NourishLine
import com.example.ui.theme.NourishMint
import com.example.ui.theme.NourishMonoMetric
import com.example.ui.theme.NourishMuted
import com.example.ui.theme.NourishNeonMint
import com.example.ui.theme.NourishOat
import com.example.ui.theme.NourishPapaya
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.Locale

@Composable
fun EmergencyAssistOverlay(
    trustedContacts: List<TrustedContact>,
    triggeredByShake: Boolean,
    onDismiss: () -> Unit,
    onManageContacts: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var countdownSec by remember { mutableIntStateOf(if (triggeredByShake) 5 else 0) }
    var includeLocationInSms by remember { mutableStateOf(false) }
    var locationString by remember { mutableStateOf<String?>(null) }

    @SuppressLint("MissingPermission")
    fun fetchCurrentLocationForSms() {
        scope.launch {
            try {
                val loc = LocationServices.getFusedLocationProviderClient(context).lastLocation.await()
                if (loc != null) {
                    locationString = "https://maps.google.com/?q=${String.format(Locale.US, "%.5f,%.5f", loc.latitude, loc.longitude)}"
                }
            } catch (_: Exception) {}
        }
    }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants.values.any { it }) {
            includeLocationInSms = true
            fetchCurrentLocationForSms()
        } else {
            includeLocationInSms = false
        }
    }

    LaunchedEffect(triggeredByShake) {
        if (triggeredByShake) {
            for (s in 5 downTo 0) {
                countdownSec = s
                if (s > 0) delay(1000L)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NourishDeep2,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(NourishPapaya.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(imageVector = Icons.Default.Emergency, contentDescription = null, tint = NourishPapaya, modifier = Modifier.size(20.dp))
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text("Emergency Assistance", color = NourishOat, style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = if (countdownSec > 0) "Shake detected — review window (${countdownSec}s)" else "Explicit user confirmation required",
                        color = NourishPapaya,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "For safety, Nourish AI never places silent calls or dispatches emergency services automatically. Tap any contact below to open your phone dialer or prepared SMS.",
                    color = NourishMuted,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )

                Text("INDIA EMERGENCY HELPLINES", color = NourishGold, style = NourishEditorialEyebrow)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("112 SOS" to "112", "108 Ambulance" to "108", "102 Medical" to "102").forEach { (label, num) ->
                        Button(
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$num")))
                                }.onFailure {
                                    Toast.makeText(context, "Dial $num on your phone dialer.", Toast.LENGTH_SHORT).show()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = NourishPapaya, contentColor = NourishDarkText),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Location share consent checkbox for SMS
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(NourishCard)
                        .border(0.75.dp, NourishLine, RoundedCornerShape(12.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = includeLocationInSms,
                        onCheckedChange = { want ->
                            if (!want) {
                                includeLocationInSms = false
                            } else {
                                val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                                    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                                if (hasPerm) {
                                    includeLocationInSms = true
                                    fetchCurrentLocationForSms()
                                } else {
                                    permLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                                }
                            }
                        },
                        colors = CheckboxDefaults.colors(checkedColor = NourishNeonMint)
                    )
                    Icon(imageVector = Icons.Default.MyLocation, contentDescription = null, tint = NourishMint, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (includeLocationInSms && locationString != null) "GPS link ready to attach in SMS" else "Include GPS location in prepared SMS",
                        color = NourishOat,
                        fontSize = 11.sp
                    )
                }

                Text("TRUSTED CONTACTS (${trustedContacts.size})", color = NourishMint, style = NourishEditorialEyebrow)
                if (trustedContacts.isEmpty()) {
                    Text(
                        text = "No trusted contacts added yet. Configure them in Settings for 1-tap calling or SOS texting.",
                        color = NourishMuted,
                        fontSize = 11.sp
                    )
                } else {
                    HairlineLedgerContainer(cornerRadius = 14.dp) {
                        trustedContacts.take(3).forEachIndexed { idx, contact ->
                            if (idx > 0) HairlineDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(contact.name, color = NourishOat, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "${contact.relationship} • ${contact.phoneNumber}",
                                        color = NourishMuted,
                                        style = NourishMonoMetric.copy(fontSize = 10.sp)
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Button(
                                        onClick = {
                                            runCatching {
                                                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${contact.phoneNumber}")))
                                            }.onFailure {
                                                Toast.makeText(context, "Phone dialer app unavailable on this device.", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = NourishNeonMint, contentColor = NourishDarkText),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(imageVector = Icons.Default.Call, contentDescription = "Call ${contact.name}", modifier = Modifier.size(14.dp))
                                    }
                                    Button(
                                        onClick = {
                                            val smsBody = buildString {
                                                append("Emergency SOS from Nourish AI: I need assistance.")
                                                if (includeLocationInSms && !locationString.isNullOrBlank()) {
                                                    append(" My approximate location: $locationString")
                                                }
                                            }
                                            val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${contact.phoneNumber}")).apply {
                                                putExtra("sms_body", smsBody)
                                            }
                                            runCatching {
                                                context.startActivity(intent)
                                            }.onFailure {
                                                Toast.makeText(context, "SMS app unavailable on this device.", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = NourishCard, contentColor = NourishMint),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(imageVector = Icons.AutoMirrored.Filled.Send, contentDescription = "SMS ${contact.name}", modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = NourishCard, contentColor = NourishNeonMint),
                modifier = Modifier.heightIn(min = 48.dp).testTag("emergency_cancel_button")
            ) {
                Text("Cancel — I'm Safe", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    onDismiss()
                    onManageContacts()
                },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Manage Contacts", color = NourishMuted)
            }
        }
    )
}
