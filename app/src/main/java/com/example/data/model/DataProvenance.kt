package com.example.data.model

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.NourishGold
import com.example.ui.theme.NourishMint
import com.example.ui.theme.NourishMuted
import com.example.ui.theme.NourishNeonMint
import com.example.ui.theme.NourishPapaya

/**
 * Explicit data provenance taxonomy required across all health measurements,
 * Health Connect imports, estimates, and missing-data states (Part 3.3 & Part 17).
 */
enum class MetricProvenance(val label: String, val description: String) {
    MEASURED("MEASURED", "Obtained directly from an on-device sensor or camera PPG/respiration scan"),
    IMPORTED("IMPORTED", "Retrieved from Android Health Connect or a connected app/wearable"),
    ESTIMATED("ESTIMATED", "Calculated from logged inputs using documented assumptions"),
    MANUAL("MANUAL", "Entered directly by the user"),
    UNAVAILABLE("UNAVAILABLE", "No valid sensor or imported record exists yet")
}

@Composable
fun ProvenanceBadge(
    provenance: MetricProvenance,
    sourceDetail: String? = null,
    modifier: Modifier = Modifier
) {
    val accent = when (provenance) {
        MetricProvenance.MEASURED -> NourishNeonMint
        MetricProvenance.IMPORTED -> Color(0xFF60A5FA)
        MetricProvenance.ESTIMATED -> NourishGold
        MetricProvenance.MANUAL -> NourishMint
        MetricProvenance.UNAVAILABLE -> NourishMuted
    }
    val text = if (!sourceDetail.isNullOrBlank()) {
        "${provenance.label} · $sourceDetail"
    } else {
        provenance.label
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(99.dp))
            .background(accent.copy(alpha = 0.14f))
            .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(99.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            color = accent,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}
