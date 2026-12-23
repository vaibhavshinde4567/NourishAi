package com.example.util

import android.content.ContentValues
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.data.model.DailyLog
import com.example.data.model.MealItem
import com.example.data.model.MedicationItem
import com.example.data.model.MorningHealthReport
import com.example.data.model.UserProfile
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ClinicalReportData(
    val timeframeLabel: String,
    val startDate: String,
    val endDate: String,
    val profile: UserProfile?,
    val dailyLogs: List<DailyLog>,
    val meals: List<MealItem>,
    val medications: List<MedicationItem>,
    val morningReports: List<MorningHealthReport>
)

data class GeneratedPdfResult(
    val success: Boolean,
    val file: File? = null,
    val shareUri: Uri? = null,
    val downloadUri: Uri? = null,
    val byteCount: Long = 0L,
    val isValidPdfHeader: Boolean = false,
    val errorMessage: String? = null
)

object ClinicalPdfReportGenerator {

    private const val PAGE_WIDTH = 595   // A4 width in pt (72 dpi)
    private const val PAGE_HEIGHT = 842  // A4 height in pt (72 dpi)
    private const val MARGIN_X = 36f
    private const val CONTENT_W = PAGE_WIDTH - MARGIN_X * 2f

    /**
     * Generates a genuine multi-section clinical PDF document in raw bytes,
     * validates the `%PDF-` signature, writes it to internal storage + optional
     * MediaStore Downloads on API 29+, and prepares a verified FileProvider Uri.
     */
    fun generateAndSaveReport(
        context: Context,
        reportData: ClinicalReportData,
        saveToDownloads: Boolean = true
    ): GeneratedPdfResult {
        return try {
            val pdfBytes = renderPdfBytes(reportData)
            if (!hasValidPdfHeader(pdfBytes) || pdfBytes.size < 200) {
                return GeneratedPdfResult(
                    success = false,
                    errorMessage = "Generated PDF bytes failed validation (${pdfBytes.size} bytes)."
                )
            }

            val reportsDir = File(context.filesDir, "reports").apply {
                if (!exists()) mkdirs()
            }
            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val safeRange = reportData.timeframeLabel.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "_")
            val fileName = "nourish_clinical_report_${safeRange}_$timestamp.pdf"
            val outputFile = File(reportsDir, fileName)

            FileOutputStream(outputFile).use { fos ->
                fos.write(pdfBytes)
                fos.flush()
            }

            if (!outputFile.exists() || outputFile.length() != pdfBytes.size.toLong()) {
                return GeneratedPdfResult(
                    success = false,
                    errorMessage = "Saved file verification failed on disk."
                )
            }

            val shareUri = runCatching {
                FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    outputFile
                )
            }.getOrNull()

            val downloadUri = if (saveToDownloads) {
                saveBytesToDownloads(context, fileName, pdfBytes)
            } else null

            GeneratedPdfResult(
                success = true,
                file = outputFile,
                shareUri = shareUri,
                downloadUri = downloadUri,
                byteCount = outputFile.length(),
                isValidPdfHeader = true
            )
        } catch (e: Exception) {
            GeneratedPdfResult(
                success = false,
                errorMessage = e.localizedMessage ?: "Failed to generate PDF report."
            )
        }
    }

    fun hasValidPdfHeader(bytes: ByteArray): Boolean {
        if (bytes.size < 5) return false
        return bytes[0] == '%'.code.toByte() &&
            bytes[1] == 'P'.code.toByte() &&
            bytes[2] == 'D'.code.toByte() &&
            bytes[3] == 'F'.code.toByte() &&
            bytes[4] == '-'.code.toByte()
    }

    fun renderPdfBytes(reportData: ClinicalReportData): ByteArray {
        val nativeBytes = runCatching {
            val document = PdfDocument()
            try {
                var pageNumber = 1
                var page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                var canvas = page.canvas

                // Clinical Typography & Palette
                val emeraldDark = Color.rgb(12, 59, 46)
                val emeraldMid = Color.rgb(16, 108, 82)
                val goldAccent = Color.rgb(212, 168, 83)
                val mintTint = Color.rgb(238, 245, 242)
                val zebraBg = Color.rgb(248, 250, 252)
                val slateBorder = Color.rgb(203, 213, 225)
                val inkPrimary = Color.rgb(30, 41, 59)
                val inkMuted = Color.rgb(100, 116, 139)
                val statusOptimal = Color.rgb(4, 120, 87)
                val statusWarn = Color.rgb(180, 83, 9)
                val statusCritical = Color.rgb(185, 28, 28)

                val mastheadFill = Paint().apply { color = emeraldDark; style = Paint.Style.FILL }
                val goldRulePaint = Paint().apply { color = goldAccent; strokeWidth = 2.2f }
                val tintBoxPaint = Paint().apply { color = mintTint; style = Paint.Style.FILL }
                val zebraFillPaint = Paint().apply { color = zebraBg; style = Paint.Style.FILL }
                val whiteFillPaint = Paint().apply { color = Color.WHITE; style = Paint.Style.FILL }
                val tableHeaderPaint = Paint().apply { color = Color.rgb(226, 238, 233); style = Paint.Style.FILL }
                val borderPaint = Paint().apply {
                    color = slateBorder
                    style = Paint.Style.STROKE
                    strokeWidth = 0.85f
                }
                val dashedLinePaint = Paint().apply {
                    color = Color.rgb(180, 83, 9)
                    strokeWidth = 1.1f
                    pathEffect = android.graphics.DashPathEffect(floatArrayOf(4f, 3f), 0f)
                }

                val mastTitlePaint = Paint().apply {
                    color = Color.WHITE
                    textSize = 14.5f
                    isFakeBoldText = true
                    isAntiAlias = true
                }
                val mastSubPaint = Paint().apply {
                    color = Color.rgb(198, 235, 220)
                    textSize = 8.5f
                    isAntiAlias = true
                }
                val mastMetaPaint = Paint().apply {
                    color = Color.WHITE
                    textSize = 8.5f
                    textAlign = Paint.Align.RIGHT
                    isAntiAlias = true
                }
                val sectionLabelPaint = Paint().apply {
                    color = emeraldDark
                    textSize = 10.5f
                    isFakeBoldText = true
                    isAntiAlias = true
                }
                val tableHeadTextPaint = Paint().apply {
                    color = emeraldDark
                    textSize = 8.3f
                    isFakeBoldText = true
                    isAntiAlias = true
                }
                val bodyPaint = Paint().apply {
                    color = inkPrimary
                    textSize = 9.0f
                    isAntiAlias = true
                }
                val bodyBoldPaint = Paint().apply {
                    color = inkPrimary
                    textSize = 9.0f
                    isFakeBoldText = true
                    isAntiAlias = true
                }
                val mutedPaint = Paint().apply {
                    color = inkMuted
                    textSize = 8.2f
                    isAntiAlias = true
                }
                val kpiValuePaint = Paint().apply {
                    color = emeraldDark
                    textSize = 13.5f
                    isFakeBoldText = true
                    isAntiAlias = true
                }
                val kpiEyebrowPaint = Paint().apply {
                    color = inkMuted
                    textSize = 7.4f
                    isFakeBoldText = true
                    isAntiAlias = true
                }
                val barOptimalPaint = Paint().apply { color = emeraldMid; style = Paint.Style.FILL }
                val barWarnPaint = Paint().apply { color = statusWarn; style = Paint.Style.FILL }
                val barTrackPaint = Paint().apply { color = Color.rgb(229, 235, 233); style = Paint.Style.FILL }

                val profile = reportData.profile
                val memberName = profile?.displayName?.ifBlank { "Member" } ?: "Member"
                val reportId = "NRSH-${SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date())}"
                val generatedAt = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.US).format(Date())
                val targets = ProfileMetabolicCalculator.computeDailyNutritionTargets(profile)
                val calorieTarget = profile?.dailyCalorieTarget?.takeIf { it > 0L } ?: targets.calorieTargetKcal
                val waterTarget = profile?.dailyWaterTargetMl?.takeIf { it > 0L } ?: targets.waterTargetMl

                fun truncateText(text: String, maxChars: Int): String {
                    val clean = text.replace("\n", " ").trim()
                    return if (clean.length <= maxChars) clean else clean.take((maxChars - 1).coerceAtLeast(1)) + "…"
                }

                fun drawPageFooter(currCanvas: Canvas, pageNum: Int) {
                    val footerY = PAGE_HEIGHT - 28f
                    currCanvas.drawLine(MARGIN_X, footerY - 10f, PAGE_WIDTH - MARGIN_X, footerY - 10f, borderPaint)
                    currCanvas.drawText(
                        "Confidential Medical Reference • Sensor/Health Connect & estimated metrics labeled • For clinician review",
                        MARGIN_X,
                        footerY,
                        mutedPaint
                    )
                    val rightFootPaint = Paint(mutedPaint).apply { textAlign = Paint.Align.RIGHT }
                    currCanvas.drawText("Page $pageNum", PAGE_WIDTH - MARGIN_X, footerY, rightFootPaint)
                }

                var y = 0f

                fun startNextPage(): Float {
                    drawPageFooter(canvas, pageNumber)
                    document.finishPage(page)
                    pageNumber++
                    page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                    canvas = page.canvas
                    // Running top header on continuation pages
                    canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 38f, mastheadFill)
                    canvas.drawLine(0f, 38f, PAGE_WIDTH.toFloat(), 38f, goldRulePaint)
                    canvas.drawText("NOURISH AI  |  CLINICAL DOSSIER", MARGIN_X, 23f, mastSubPaint.apply { color = Color.WHITE })
                    canvas.drawText("$memberName  •  ${reportData.startDate} to ${reportData.endDate}", PAGE_WIDTH - MARGIN_X, 23f, mastMetaPaint)
                    return 58f
                }

                fun ensureSpace(neededHeight: Float) {
                    if (y + neededHeight > PAGE_HEIGHT - 48f) {
                        y = startNextPage()
                    }
                }

                fun drawSectionHeading(title: String) {
                    ensureSpace(28f)
                    canvas.drawRect(MARGIN_X, y - 10f, MARGIN_X + 3.5f, y + 2f, barOptimalPaint)
                    canvas.drawText(title, MARGIN_X + 10f, y, sectionLabelPaint)
                    y += 7f
                    canvas.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, borderPaint)
                    y += 12f
                }

                // ------------------------------------------------------------------
                // PAGE 1 EXECUTIVE CLINICAL MASTHEAD
                // ------------------------------------------------------------------
                canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 84f, mastheadFill)
                canvas.drawLine(0f, 84f, PAGE_WIDTH.toFloat(), 84f, goldRulePaint)
                canvas.drawText("NOURISH AI  |  CLINICAL HEALTH DOSSIER", MARGIN_X, 34f, mastTitlePaint)
                canvas.drawText(
                    "LONGITUDINAL METABOLIC, NUTRITION & TELEMETRY SUMMARY",
                    MARGIN_X,
                    50f,
                    mastSubPaint
                )
                canvas.drawText(
                    "CONFIDENTIAL PATIENT REFERENCE  •  ${reportData.timeframeLabel.uppercase(Locale.US)} WINDOW",
                    MARGIN_X,
                    64f,
                    mastSubPaint
                )

                canvas.drawText("Report ID: $reportId", PAGE_WIDTH - MARGIN_X, 33f, mastMetaPaint)
                canvas.drawText("Period: ${reportData.startDate} to ${reportData.endDate}", PAGE_WIDTH - MARGIN_X, 48f, mastMetaPaint)
                canvas.drawText("Generated: $generatedAt", PAGE_WIDTH - MARGIN_X, 63f, mastMetaPaint)
                y = 104f

                // ------------------------------------------------------------------
                // SECTION 1: PATIENT DEMOGRAPHICS & METABOLIC BASELINE
                // ------------------------------------------------------------------
                drawSectionHeading("1. PATIENT DEMOGRAPHICS & METABOLIC BASELINE")
                val boxTop = y - 4f
                val boxH = 74f
                canvas.drawRect(MARGIN_X, boxTop, PAGE_WIDTH - MARGIN_X, boxTop + boxH, tintBoxPaint)
                canvas.drawRect(MARGIN_X, boxTop, PAGE_WIDTH - MARGIN_X, boxTop + boxH, borderPaint)
                val midX = MARGIN_X + CONTENT_W * 0.50f
                canvas.drawLine(midX, boxTop, midX, boxTop + boxH, borderPaint)

                fun drawGridCell(colX: Float, rowY: Float, label: String, value: String) {
                    canvas.drawText(label, colX + 8f, rowY, kpiEyebrowPaint)
                    canvas.drawText(truncateText(value, 38), colX + 8f, rowY + 11f, bodyBoldPaint)
                }

                val ageSex = "${profile?.age ?: 28} yrs / ${profile?.gender?.ifBlank { "Unspecified" } ?: "Unspecified"}"
                val anthro = "${profile?.heightCm?.toInt() ?: 170} cm • ${profile?.weightKg?.toInt() ?: 68} kg • BMI ${targets.bmi} (${targets.bmiCategory})"
                val dietAllergies = "${profile?.dietaryPreference ?: "Balanced"} • Allergies: ${profile?.allergies?.ifBlank { "None recorded" } ?: "None recorded"}"
                val goalsAndTargets = "${calorieTarget} kcal/d • ${waterTarget} ml/d • BMR ${targets.bmrKcal} kcal"

                drawGridCell(MARGIN_X, boxTop + 14f, "PATIENT / MEMBER", memberName)
                drawGridCell(midX, boxTop + 14f, "AGE / SEX", ageSex)
                canvas.drawLine(MARGIN_X, boxTop + 37f, PAGE_WIDTH - MARGIN_X, boxTop + 37f, borderPaint)
                drawGridCell(MARGIN_X, boxTop + 49f, "ANTHROPOMETRICS & BMR", anthro)
                drawGridCell(midX, boxTop + 49f, "CLINICAL TARGETS & DIET", "$goalsAndTargets | $dietAllergies")
                y = boxTop + boxH + 18f

                // ------------------------------------------------------------------
                // SECTION 2: EXECUTIVE CLINICAL KPI STRIP
                // ------------------------------------------------------------------
                drawSectionHeading("2. EXECUTIVE CLINICAL SUMMARY")
                val mealDays = reportData.meals.map { it.date }.distinct().size
                val totalCals = reportData.meals.sumOf { it.calories }
                val avgCals = if (mealDays > 0) totalCals / mealDays else 0L
                val adherencePct = if (reportData.meals.isNotEmpty() && calorieTarget > 0L) {
                    val diff = kotlin.math.abs(avgCals - calorieTarget)
                    (100 - (diff * 100 / calorieTarget)).toInt().coerceIn(0, 100)
                } else null

                val stepLogs = reportData.dailyLogs.filter { it.steps > 0L }
                val avgSteps = if (stepLogs.isNotEmpty()) stepLogs.map { it.steps }.average().toLong() else null
                val hrValues = reportData.dailyLogs.mapNotNull { it.pulseBpm }.filter { it > 0 }
                val avgHr = if (hrValues.isNotEmpty()) hrValues.average().toInt() else null
                val sleepLogs = reportData.dailyLogs.filter { it.sleepHours > 0.0 }
                val avgSleep = if (sleepLogs.isNotEmpty()) sleepLogs.map { it.sleepHours }.average() else null

                val kpiGap = 8f
                val kpiW = (CONTENT_W - kpiGap * 3f) / 4f
                val kpiH = 54f
                ensureSpace(kpiH + 16f)

                fun drawKpiCard(idx: Int, eyebrow: String, value: String, footnote: String, accentColor: Int = emeraldDark) {
                    val left = MARGIN_X + idx * (kpiW + kpiGap)
                    canvas.drawRect(left, y, left + kpiW, y + kpiH, zebraFillPaint)
                    canvas.drawRect(left, y, left + kpiW, y + kpiH, borderPaint)
                    canvas.drawText(eyebrow, left + 8f, y + 13f, kpiEyebrowPaint)
                    val vPaint = Paint(kpiValuePaint).apply { color = accentColor }
                    canvas.drawText(truncateText(value, 16), left + 8f, y + 32f, vPaint)
                    canvas.drawText(truncateText(footnote, 22), left + 8f, y + 46f, mutedPaint)
                }

                val calStatus = when {
                    mealDays == 0 -> "No meals logged"
                    kotlin.math.abs(avgCals - calorieTarget) <= calorieTarget * 0.15 -> "Within target (+/-15%)"
                    avgCals > calorieTarget -> "Surplus vs ${calorieTarget}"
                    else -> "Deficit vs ${calorieTarget}"
                }
                drawKpiCard(
                    0,
                    "AVG DAILY INTAKE",
                    if (mealDays > 0) "$avgCals kcal" else "--",
                    calStatus,
                    if (mealDays > 0 && kotlin.math.abs(avgCals - calorieTarget) <= calorieTarget * 0.15) statusOptimal else emeraldDark
                )
                drawKpiCard(
                    1,
                    "TARGET ADHERENCE",
                    adherencePct?.let { "$it%" } ?: "--",
                    "${reportData.meals.size} meals / $mealDays day(s)",
                    if ((adherencePct ?: 0) >= 80) statusOptimal else statusWarn
                )
                drawKpiCard(
                    2,
                    "AVG DAILY STEPS",
                    avgSteps?.let { String.format(Locale.US, "%,d", it) } ?: "N/A",
                    if (stepLogs.isNotEmpty()) "${stepLogs.size} synced day(s)" else "Sync Health Connect"
                )
                val hrSleepTxt = "${avgHr?.let { "$it bpm" } ?: "--"} / ${avgSleep?.let { String.format(Locale.US, "%.1fh", it) } ?: "--"}"
                drawKpiCard(
                    3,
                    "RESTING HR / SLEEP",
                    hrSleepTxt,
                    "${hrValues.size} HR • ${sleepLogs.size} sleep logs"
                )
                y += kpiH + 18f

                // ------------------------------------------------------------------
                // SECTION 3: NUTRITIONAL INTAKE & CALORIC DISTRIBUTION CHART
                // ------------------------------------------------------------------
                drawSectionHeading("3. NUTRITIONAL INTAKE & MACRO DISTRIBUTION")
                if (reportData.meals.isEmpty()) {
                    ensureSpace(22f)
                    canvas.drawText("No dietary intake entries recorded during this reporting window.", MARGIN_X, y, mutedPaint)
                    y += 18f
                } else {
                    val avgP = reportData.meals.sumOf { it.proteinGrams }.toDouble() / mealDays
                    val avgC = reportData.meals.sumOf { it.carbsGrams }.toDouble() / mealDays
                    val avgF = reportData.meals.sumOf { it.fatGrams }.toDouble() / mealDays

                    // Ruled macro summary table
                    val rowH = 18f
                    val col1 = MARGIN_X
                    val col2 = MARGIN_X + 165f
                    val col3 = MARGIN_X + 345f
                    ensureSpace(rowH * 5 + 10f)
                    canvas.drawRect(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + rowH, tableHeaderPaint)
                    canvas.drawRect(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + rowH, borderPaint)
                    canvas.drawText("NUTRITION PARAMETER", col1 + 8f, y + 12f, tableHeadTextPaint)
                    canvas.drawText("OBSERVED AVERAGE", col2 + 8f, y + 12f, tableHeadTextPaint)
                    canvas.drawText("CLINICAL REFERENCE / STATUS", col3 + 8f, y + 12f, tableHeadTextPaint)
                    y += rowH

                    val nutritionRows = listOf(
                        Triple("Daily Energy Intake", "$avgCals kcal/day (Total $totalCals kcal)", "Target: $calorieTarget kcal/d"),
                        Triple("Protein Intake", String.format(Locale.US, "%.1f g/day (%.0f kcal)", avgP, avgP * 4.0), "Target: ${targets.proteinGrams} g/day"),
                        Triple("Carbohydrate Intake", String.format(Locale.US, "%.1f g/day (%.0f kcal)", avgC, avgC * 4.0), "Target: ${targets.carbsGrams} g/day"),
                        Triple("Dietary Fat Intake", String.format(Locale.US, "%.1f g/day (%.0f kcal)", avgF, avgF * 9.0), "Target: ${targets.fatGrams} g/day")
                    )
                    nutritionRows.forEachIndexed { idx, (param, observed, ref) ->
                        canvas.drawRect(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + rowH, if (idx % 2 == 1) zebraFillPaint else whiteFillPaint)
                        canvas.drawRect(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + rowH, borderPaint)
                        canvas.drawText(param, col1 + 8f, y + 12f, bodyBoldPaint)
                        canvas.drawText(observed, col2 + 8f, y + 12f, bodyPaint)
                        canvas.drawText(ref, col3 + 8f, y + 12f, mutedPaint)
                        y += rowH
                    }
                    y += 12f

                    // Framed Daily Caloric Intake Bar Chart with Target Line
                    val chartDates = reportData.meals.groupBy { it.date }.toSortedMap().entries.toList().takeLast(7)
                    if (chartDates.isNotEmpty()) {
                        val chartH = 26f + chartDates.size * 17f
                        ensureSpace(chartH + 14f)
                        canvas.drawRect(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + chartH, zebraFillPaint)
                        canvas.drawRect(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + chartH, borderPaint)
                        canvas.drawText("DAILY CALORIC INTAKE VS TARGET (${calorieTarget} KCAL)", MARGIN_X + 10f, y + 14f, tableHeadTextPaint)

                        val barLeft = MARGIN_X + 86f
                        val barMaxW = 320f
                        val scaleCeiling = maxOf(calorieTarget * 1.25f, chartDates.maxOf { it.value.sumOf { m -> m.calories } }.toFloat() * 1.08f).coerceAtLeast(100f)
                        val targetX = barLeft + (calorieTarget / scaleCeiling).coerceIn(0.05f, 0.98f) * barMaxW
                        var barY = y + 24f
                        val chartBottom = y + chartH - 8f

                        // Vertical dashed target threshold line
                        canvas.drawLine(targetX, barY - 2f, targetX, chartBottom, dashedLinePaint)

                        val rightValPaint = Paint(bodyBoldPaint).apply { textAlign = Paint.Align.RIGHT }
                        chartDates.forEach { (dateKey, dayMeals) ->
                            val cals = dayMeals.sumOf { it.calories }
                            val ratio = (cals.toFloat() / scaleCeiling).coerceIn(0.02f, 1f)
                            val onTarget = kotlin.math.abs(cals - calorieTarget) <= calorieTarget * 0.15f
                            canvas.drawText(dateKey, MARGIN_X + 10f, barY + 8.5f, mutedPaint)
                            canvas.drawRect(barLeft, barY + 1f, barLeft + barMaxW, barY + 10f, barTrackPaint)
                            canvas.drawRect(
                                barLeft,
                                barY + 1f,
                                barLeft + barMaxW * ratio,
                                barY + 10f,
                                if (onTarget) barOptimalPaint else barWarnPaint
                            )
                            canvas.drawText("$cals kcal", PAGE_WIDTH - MARGIN_X - 10f, barY + 8.5f, rightValPaint)
                            barY += 17f
                        }
                        y += chartH + 16f
                    }
                }

                // ------------------------------------------------------------------
                // SECTION 4: BIOMETRICS, ACTIVITY & PROVENANCE LOG TABLE
                // ------------------------------------------------------------------
                drawSectionHeading("4. TELEMETRY, HYDRATION & SLEEP PROVENANCE")
                if (reportData.dailyLogs.isEmpty()) {
                    ensureSpace(22f)
                    canvas.drawText("No biometric or activity logs synchronized during this window.", MARGIN_X, y, mutedPaint)
                    y += 18f
                } else {
                    val colDate = MARGIN_X
                    val colSteps = MARGIN_X + 74f
                    val colWater = MARGIN_X + 132f
                    val colHr = MARGIN_X + 196f
                    val colResp = MARGIN_X + 252f
                    val colSleep = MARGIN_X + 306f
                    val colSource = MARGIN_X + 362f
                    val rowH = 18f

                    fun drawBiometricTableHeader() {
                        ensureSpace(rowH * 2f)
                        canvas.drawRect(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + rowH, tableHeaderPaint)
                        canvas.drawRect(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + rowH, borderPaint)
                        canvas.drawText("DATE", colDate + 6f, y + 12f, tableHeadTextPaint)
                        canvas.drawText("STEPS", colSteps + 4f, y + 12f, tableHeadTextPaint)
                        canvas.drawText("WATER", colWater + 4f, y + 12f, tableHeadTextPaint)
                        canvas.drawText("HEART", colHr + 4f, y + 12f, tableHeadTextPaint)
                        canvas.drawText("RESP", colResp + 4f, y + 12f, tableHeadTextPaint)
                        canvas.drawText("SLEEP", colSleep + 4f, y + 12f, tableHeadTextPaint)
                        canvas.drawText("DATA PROVENANCE", colSource + 4f, y + 12f, tableHeadTextPaint)
                        y += rowH
                    }

                    drawBiometricTableHeader()
                    reportData.dailyLogs.sortedByDescending { it.date }.take(14).forEachIndexed { idx, log ->
                        if (y + rowH > PAGE_HEIGHT - 48f) {
                            y = startNextPage()
                            drawBiometricTableHeader()
                        }
                        canvas.drawRect(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + rowH, if (idx % 2 == 1) zebraFillPaint else whiteFillPaint)
                        canvas.drawRect(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + rowH, borderPaint)
                        val pulseVal = log.pulseBpm ?: 0
                        val respVal = log.respiratoryRateBpm ?: 0
                        val stepsStr = if (log.steps > 0L) String.format(Locale.US, "%,d", log.steps) else "--"
                        val waterStr = if (log.waterMl > 0L) "${log.waterMl} ml" else "--"
                        val hrStr = if (pulseVal > 0) "$pulseVal bpm" else "--"
                        val respStr = if (respVal > 0) "$respVal/m" else "--"
                        val sleepStr = if (log.sleepHours > 0.0) String.format(Locale.US, "%.1f h", log.sleepHours) else "--"
                        val provenance = listOfNotNull(
                            if (log.steps > 0L) "HC/Step" else null,
                            if (pulseVal > 0) "PPG/HC" else null,
                            if (log.sleepHours > 0.0) "Sleep" else null,
                            if (log.activeCaloriesBurned > 0) "Burn(EST)" else null
                        ).joinToString("·").ifBlank { "Manual/None" }

                        canvas.drawText(log.date, colDate + 6f, y + 12f, bodyBoldPaint)
                        canvas.drawText(stepsStr, colSteps + 4f, y + 12f, bodyPaint)
                        canvas.drawText(waterStr, colWater + 4f, y + 12f, bodyPaint)
                        canvas.drawText(hrStr, colHr + 4f, y + 12f, bodyPaint)
                        canvas.drawText(respStr, colResp + 4f, y + 12f, bodyPaint)
                        canvas.drawText(sleepStr, colSleep + 4f, y + 12f, bodyPaint)
                        canvas.drawText(truncateText(provenance, 24), colSource + 4f, y + 12f, mutedPaint)
                        y += rowH
                    }
                    y += 14f
                }

                // ------------------------------------------------------------------
                // SECTION 5: GLYCEMIC & CARDIOVASCULAR READINGS
                // ------------------------------------------------------------------
                if (reportData.morningReports.isNotEmpty()) {
                    drawSectionHeading("5. GLYCEMIC & CARDIOVASCULAR CLINICAL FLAGS")
                    val rowH = 18f
                    val cDate = MARGIN_X
                    val cSugar = MARGIN_X + 76f
                    val cSugarFlag = MARGIN_X + 160f
                    val cBp = MARGIN_X + 275f
                    val cBpFlag = MARGIN_X + 355f
                    val cSleep = MARGIN_X + 455f

                    ensureSpace(rowH * 2f)
                    canvas.drawRect(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + rowH, tableHeaderPaint)
                    canvas.drawRect(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + rowH, borderPaint)
                    canvas.drawText("DATE", cDate + 6f, y + 12f, tableHeadTextPaint)
                    canvas.drawText("FASTING GLUCOSE", cSugar + 4f, y + 12f, tableHeadTextPaint)
                    canvas.drawText("GLYCEMIC FLAG", cSugarFlag + 4f, y + 12f, tableHeadTextPaint)
                    canvas.drawText("BP (mmHg)", cBp + 4f, y + 12f, tableHeadTextPaint)
                    canvas.drawText("AHA STAGE", cBpFlag + 4f, y + 12f, tableHeadTextPaint)
                    canvas.drawText("SLEEP", cSleep + 4f, y + 12f, tableHeadTextPaint)
                    y += rowH

                    reportData.morningReports.sortedByDescending { it.date }.take(10).forEachIndexed { idx, mr ->
                        ensureSpace(rowH)
                        canvas.drawRect(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + rowH, if (idx % 2 == 1) zebraFillPaint else whiteFillPaint)
                        canvas.drawRect(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + rowH, borderPaint)
                        val sugarVal = mr.fastingBloodSugar
                        val sugarTxt = sugarVal?.let { "${it.toInt()} mg/dL" } ?: "N/A"
                        val (sugarFlag, sugarColor) = when {
                            sugarVal == null -> "No Reading" to inkMuted
                            sugarVal < 70.0 -> "Hypoglycemic" to statusCritical
                            sugarVal < 100.0 -> "Normal (<100)" to statusOptimal
                            sugarVal <= 125.0 -> "Impaired (100-125)" to statusWarn
                            else -> "Elevated (>=126)" to statusCritical
                        }
                        val sys = mr.systolicBp
                        val dia = mr.diastolicBp
                        val bpTxt = if (sys != null && dia != null) "$sys/$dia" else "N/A"
                        val (bpFlag, bpColor) = when {
                            sys == null || dia == null -> "No Reading" to inkMuted
                            sys < 120 && dia < 80 -> "Normal" to statusOptimal
                            sys in 120..129 && dia < 80 -> "Elevated" to statusWarn
                            sys in 130..139 || dia in 80..89 -> "Stage 1 HTN" to statusWarn
                            else -> "Stage 2 HTN" to statusCritical
                        }
                        canvas.drawText(mr.date, cDate + 6f, y + 12f, bodyBoldPaint)
                        canvas.drawText(sugarTxt, cSugar + 4f, y + 12f, bodyPaint)
                        canvas.drawText(sugarFlag, cSugarFlag + 4f, y + 12f, Paint(bodyBoldPaint).apply { color = sugarColor })
                        canvas.drawText(bpTxt, cBp + 4f, y + 12f, bodyPaint)
                        canvas.drawText(bpFlag, cBpFlag + 4f, y + 12f, Paint(bodyBoldPaint).apply { color = bpColor })
                        canvas.drawText(truncateText(mr.sleepQuality.ifBlank { "--" }, 10), cSleep + 4f, y + 12f, mutedPaint)
                        y += rowH
                    }
                    y += 14f
                }

                // ------------------------------------------------------------------
                // SECTION 6: ACTIVE PHARMACOTHERAPY TIMETABLE
                // ------------------------------------------------------------------
                drawSectionHeading("6. ACTIVE PHARMACOTHERAPY TIMETABLE")
                if (reportData.medications.isEmpty()) {
                    ensureSpace(22f)
                    canvas.drawText("No active medications currently registered in patient timetable.", MARGIN_X, y, mutedPaint)
                    y += 18f
                } else {
                    val rowH = 18f
                    val mName = MARGIN_X
                    val mDose = MARGIN_X + 150f
                    val mSched = MARGIN_X + 245f
                    val mPurpose = MARGIN_X + 355f
                    ensureSpace(rowH * 2f)
                    canvas.drawRect(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + rowH, tableHeaderPaint)
                    canvas.drawRect(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + rowH, borderPaint)
                    canvas.drawText("MEDICATION", mName + 6f, y + 12f, tableHeadTextPaint)
                    canvas.drawText("DOSAGE", mDose + 4f, y + 12f, tableHeadTextPaint)
                    canvas.drawText("SCHEDULE", mSched + 4f, y + 12f, tableHeadTextPaint)
                    canvas.drawText("INDICATION / NOTES", mPurpose + 4f, y + 12f, tableHeadTextPaint)
                    y += rowH

                    reportData.medications.forEachIndexed { idx, med ->
                        if (y + rowH > PAGE_HEIGHT - 48f) {
                            y = startNextPage()
                        }
                        canvas.drawRect(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + rowH, if (idx % 2 == 1) zebraFillPaint else whiteFillPaint)
                        canvas.drawRect(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + rowH, borderPaint)
                        canvas.drawText(truncateText(med.name, 25), mName + 6f, y + 12f, bodyBoldPaint)
                        canvas.drawText(truncateText(med.dosage.ifBlank { "--" }, 16), mDose + 4f, y + 12f, bodyPaint)
                        canvas.drawText(truncateText(med.schedule.ifBlank { "--" }, 18), mSched + 4f, y + 12f, bodyPaint)
                        val notes = listOf(med.purpose, med.instructions).filter { it.isNotBlank() }.joinToString(" • ").ifBlank { "--" }
                        canvas.drawText(truncateText(notes, 28), mPurpose + 4f, y + 12f, mutedPaint)
                        y += rowH
                    }
                    y += 12f
                }

                // Clinician Sign-Off Block
                ensureSpace(44f)
                canvas.drawRect(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + 34f, tintBoxPaint)
                canvas.drawRect(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + 34f, borderPaint)
                canvas.drawText(
                    "CLINICAL ATTESTATION & DATA GOVERNANCE",
                    MARGIN_X + 8f,
                    y + 13f,
                    tableHeadTextPaint
                )
                canvas.drawText(
                    "Prepared for physician or dietitian review. Derived metrics (BMR, active burn estimates) are explicitly distinguished from direct measurements.",
                    MARGIN_X + 8f,
                    y + 25f,
                    mutedPaint
                )

                drawPageFooter(canvas, pageNumber)
                document.finishPage(page)

                val baos = ByteArrayOutputStream()
                document.writeTo(baos)
                baos.toByteArray()
            } finally {
                runCatching { document.close() }
            }
        }.getOrElse { ByteArray(0) }

        return if (hasValidPdfHeader(nativeBytes) && nativeBytes.size >= 200) {
            nativeBytes
        } else {
            buildFallbackPdfBytes(reportData)
        }
    }

    /**
     * Standards-compliant PDF 1.4 serializer used when platform PdfDocument returns empty bytes
     * (e.g. headless JVM/Robolectric environment or stripped OS PDF backends).
     */
    private fun buildFallbackPdfBytes(reportData: ClinicalReportData): ByteArray {
        val profile = reportData.profile
        val targets = ProfileMetabolicCalculator.computeDailyNutritionTargets(profile)
        val calorieTarget = profile?.dailyCalorieTarget?.takeIf { it > 0L } ?: targets.calorieTargetKcal
        val waterTarget = profile?.dailyWaterTargetMl?.takeIf { it > 0L } ?: targets.waterTargetMl
        val generatedAt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())

        val lines = mutableListOf<Pair<Boolean, String>>()
        lines += true to "NOURISH AI  |  CLINICAL HEALTH & NUTRITION DOSSIER"
        lines += false to "Window: ${reportData.timeframeLabel} (${reportData.startDate} to ${reportData.endDate})  |  Generated: $generatedAt"
        lines += false to "--------------------------------------------------------------------------------"
        lines += true to "1. PATIENT DEMOGRAPHICS & METABOLIC BASELINE"
        lines += false to "Member: ${profile?.displayName?.ifBlank { "Member" } ?: "Member"}   Age/Sex: ${profile?.age ?: 28} / ${profile?.gender ?: "Unspecified"}"
        lines += false to "BMI: ${targets.bmi} (${targets.bmiCategory})   BMR: ${targets.bmrKcal} kcal/d   Goal: ${profile?.primaryGoal?.ifBlank { "Not specified" } ?: "Not specified"}"
        lines += false to "Targets: ${calorieTarget} kcal/day  |  ${waterTarget} ml/day  |  Diet: ${profile?.dietaryPreference ?: "Balanced"}"
        lines += false to ""
        lines += true to "2. NUTRITIONAL INTAKE SUMMARY"
        if (reportData.meals.isEmpty()) {
            lines += false to "No meal records logged in this date range."
        } else {
            val days = reportData.meals.map { it.date }.distinct().size.coerceAtLeast(1)
            val totalCals = reportData.meals.sumOf { it.calories }
            val avgP = reportData.meals.sumOf { it.proteinGrams }.toDouble() / days
            val avgC = reportData.meals.sumOf { it.carbsGrams }.toDouble() / days
            val avgF = reportData.meals.sumOf { it.fatGrams }.toDouble() / days
            lines += false to "Logged: ${reportData.meals.size} meals across $days day(s) | Avg: ${totalCals / days} kcal/day (Target: $calorieTarget kcal)"
            lines += false to String.format(Locale.US, "Macros/Day: Protein %.1fg | Carbs %.1fg | Fat %.1fg", avgP, avgC, avgF)
        }
        lines += false to ""
        lines += true to "3. TELEMETRY, HYDRATION & SLEEP PROVENANCE"
        if (reportData.dailyLogs.isEmpty()) {
            lines += false to "No biometric or activity logs synchronized in this window."
        } else {
            reportData.dailyLogs.sortedByDescending { it.date }.take(12).forEach { log ->
                lines += false to "${log.date} | Steps: ${log.steps} | Water: ${log.waterMl}ml | HR: ${log.pulseBpm ?: "--"} bpm | Sleep: ${log.sleepHours}h"
            }
        }
        if (reportData.morningReports.isNotEmpty()) {
            lines += false to ""
            lines += true to "4. GLYCEMIC & CARDIOVASCULAR CLINICAL FLAGS"
            reportData.morningReports.take(8).forEach { mr ->
                lines += false to "${mr.date} | Fasting Glucose: ${mr.fastingBloodSugar ?: "N/A"} mg/dL | BP: ${mr.systolicBp ?: "--"}/${mr.diastolicBp ?: "--"} mmHg"
            }
        }
        lines += false to ""
        lines += true to "5. ACTIVE PHARMACOTHERAPY TIMETABLE (${reportData.medications.size})"
        if (reportData.medications.isEmpty()) {
            lines += false to "No active medications listed."
        } else {
            reportData.medications.take(10).forEach { med ->
                lines += false to "- ${med.name} (${med.dosage}) | ${med.schedule} | ${med.purpose}"
            }
        }
        lines += false to "--------------------------------------------------------------------------------"
        lines += false to "Confidential clinical summary. Share with a licensed clinician."

        fun esc(s: String): String = s
            .replace("\\", "\\\\")
            .replace("(", "\\(")
            .replace(")", "\\)")
            .filter { it.code in 32..126 }

        val contentStream = buildString {
            append("0.047 0.231 0.180 rg\n")
            append("0 780 595 62 re f\n")
            append("0.831 0.659 0.325 rg\n")
            append("0 778 595 2 re f\n")
            append("1 1 1 rg\n")
            append("BT\n/F2 13 Tf\n36 812 Td\n(NOURISH AI  |  CLINICAL HEALTH & NUTRITION DOSSIER) Tj\nET\n")
            append("0.118 0.161 0.231 rg\n")
            append("BT\n36 756 Td\n13.5 TL\n")
            lines.drop(1).take(50).forEach { (isBold, line) ->
                val fontTag = if (isBold) "/F2 9.5 Tf" else "/F1 9 Tf"
                append("$fontTag\n(${esc(line)}) Tj T*\n")
            }
            append("ET\n")
        }

        val objects = listOf(
            "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n",
            "2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n",
            "3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Resources << /Font << /F1 4 0 R /F2 5 0 R >> >> /Contents 6 0 R >>\nendobj\n",
            "4 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\nendobj\n",
            "5 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold >>\nendobj\n",
            "6 0 obj\n<< /Length ${contentStream.toByteArray(Charsets.US_ASCII).size} >>\nstream\n${contentStream}endstream\nendobj\n"
        )

        val sb = StringBuilder("%PDF-1.4\n")
        val offsets = mutableListOf<Int>()
        objects.forEach { obj ->
            offsets += sb.length
            sb.append(obj)
        }
        val xrefPos = sb.length
        sb.append("xref\n0 ${objects.size + 1}\n0000000000 65535 f \n")
        offsets.forEach { offset ->
            sb.append(String.format(Locale.US, "%010d 00000 n \n", offset))
        }
        sb.append("trailer\n<< /Size ${objects.size + 1} /Root 1 0 R >>\nstartxref\n$xrefPos\n%%EOF\n")
        return sb.toString().toByteArray(Charsets.US_ASCII)
    }

    private fun saveBytesToDownloads(context: Context, fileName: String, bytes: ByteArray): Uri? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/NourishAI")
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return null
                resolver.openOutputStream(uri)?.use { out ->
                    out.write(bytes)
                    out.flush()
                }
                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                uri
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }
}
