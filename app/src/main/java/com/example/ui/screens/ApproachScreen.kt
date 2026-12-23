package com.example.ui.screens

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.EditorialSectionHeader
import com.example.ui.components.HairlineLedgerContainer
import com.example.ui.components.HolographicAiBadgeOrb
import com.example.ui.components.LiveMotionBeacon
import com.example.ui.components.NourishAmbientBackdrop
import com.example.ui.components.TonalBentoTile
import com.example.ui.theme.NourishCard
import com.example.ui.theme.NourishDarkText
import com.example.ui.theme.NourishDeep
import com.example.ui.theme.NourishEditorialEyebrow
import com.example.ui.theme.NourishElectricTeal
import com.example.ui.theme.NourishForestSlab
import com.example.ui.theme.NourishLine
import com.example.ui.theme.NourishMint
import com.example.ui.theme.NourishMuted
import com.example.ui.theme.NourishNeonMint
import com.example.ui.theme.NourishOat
import com.example.ui.theme.NourishPapaya
import com.example.ui.theme.NourishSaffron
import com.example.ui.theme.NourishMotionSection
import com.example.ui.theme.pressScale

@Composable
fun ApproachScreen(
    onNavigate: (String) -> Unit
) {
    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 112.dp)
        ) {
            // Top Editorial Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { onNavigate("home") },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(NourishCard)
                        .border(0.75.dp, NourishLine, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = NourishOat,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LiveMotionBeacon(color = NourishSaffron, size = 5.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "SAFETY & STANDARDS",
                            color = NourishSaffron,
                            style = NourishEditorialEyebrow
                        )
                    }
                    Text(
                        text = "Nourish AI Methodology",
                        color = NourishOat,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                HolographicAiBadgeOrb(size = 24.dp, isAnimated = true)
            }

            // Hero Editorial Title
            NourishMotionSection(delayMillis = 20) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                EditorialSectionHeader(
                    eyebrow = "TRUSTED • SCIENCE-BACKED • RESPONSIBLE",
                    title = "Our Approach &\nSafety",
                    subtitle = "Trusted. Science-Backed. Designed for You.",
                    eyebrowColor = NourishNeonMint
                )
            }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // "Our Approach" Forest Slab
            NourishMotionSection(delayMillis = 60) {
            TonalBentoTile(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                surfaceColor = NourishForestSlab,
                borderColor = NourishNeonMint.copy(alpha = 0.28f),
                cornerRadius = 22.dp,
                contentPadding = PaddingValues(20.dp)
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(NourishMint.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, tint = NourishMint, modifier = Modifier.size(20.dp))
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Our Approach", color = NourishOat, style = MaterialTheme.typography.titleMedium)
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Nourish AI combines the power of advanced AI, reliable nutrition science and a user-first design to help you make smarter, healthier choices every day.",
                        color = NourishMuted,
                        fontSize = 13.sp,
                        lineHeight = 20.sp
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ApproachBadge("Verified ICMR-NIN")
                        ApproachBadge("User-Confirmed AI")
                        ApproachBadge("Zero Pressure")
                    }
                }
            }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Safety First Section (2x2 Grid)
            NourishMotionSection(delayMillis = 100) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                Text("SAFETY FIRST", color = NourishNeonMint, style = NourishEditorialEyebrow)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Your health and privacy are our top priority.",
                    color = NourishMuted,
                    fontSize = 12.sp
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SafetyCard(
                        icon = Icons.Default.Lock,
                        title = "Your Data\nIs Secure",
                        desc = "Advanced encryption for complete privacy.",
                        color = NourishMint,
                        modifier = Modifier.weight(1f)
                    )
                    SafetyCard(
                        icon = Icons.Default.Science,
                        title = "Scientifically\nBacked",
                        desc = "Reliable, verified nutrition information.",
                        color = NourishNeonMint,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SafetyCard(
                        icon = Icons.Default.Warning,
                        title = "Not a Medical\nDiagnosis Tool",
                        desc = "For wellness guidance, not medical treatment.",
                        color = NourishPapaya,
                        modifier = Modifier.weight(1f)
                    )
                    SafetyCard(
                        icon = Icons.Default.Verified,
                        title = "Trusted\nSources",
                        desc = "Based on global nutrition standards.",
                        color = NourishElectricTeal,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // "Important Note" Ledger
            NourishMotionSection(delayMillis = 130) {
            HairlineLedgerContainer(
                modifier = Modifier
                    .padding(horizontal = 20.dp),
                cornerRadius = 20.dp
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(NourishMint.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(imageVector = Icons.Default.Info, contentDescription = null, tint = NourishMint, modifier = Modifier.size(20.dp))
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Important Note",
                            color = NourishOat,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Nourish AI provides general wellness and nutrition information. It is not a substitute for professional medical advice. Always consult a qualified healthcare provider for medical concerns.",
                            color = NourishMuted,
                            fontSize = 12.sp,
                            lineHeight = 18.sp
                        )
                    }
                }
            }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Action Buttons Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val disordersInteraction = remember { MutableInteractionSource() }
                Button(
                    onClick = { onNavigate("disorders") },
                    interactionSource = disordersInteraction,
                    shape = RoundedCornerShape(99.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NourishNeonMint, contentColor = NourishDarkText),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .pressScale(disordersInteraction)
                ) {
                    Text("Disorder Protocols", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }

                val privacyInteraction = remember { MutableInteractionSource() }
                Button(
                    onClick = { onNavigate("settings") },
                    interactionSource = privacyInteraction,
                    shape = RoundedCornerShape(99.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NourishCard, contentColor = NourishOat),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .pressScale(privacyInteraction)
                        .border(0.75.dp, NourishLine, RoundedCornerShape(99.dp))
                ) {
                    Text("Privacy Choices", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
fun SafetyCard(
    icon: ImageVector,
    title: String,
    desc: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    TonalBentoTile(
        modifier = modifier,
        surfaceColor = NourishCard,
        borderColor = color.copy(alpha = 0.35f),
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(14.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = title,
                color = NourishOat,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 17.sp
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = desc,
                color = NourishMuted,
                fontSize = 10.sp,
                lineHeight = 14.sp
            )
        }
    }
}

@Composable
fun ApproachBadge(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(99.dp))
            .background(NourishDeep)
            .border(0.75.dp, NourishMint.copy(alpha = 0.25f), RoundedCornerShape(99.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(text, color = NourishMint, fontSize = 9.sp, fontWeight = FontWeight.Bold)
    }
}
