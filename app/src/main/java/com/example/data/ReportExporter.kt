package com.example.data

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

enum class ReportCategory(val title: String, val subtitle: String) {
    INDIVIDUAL_BENEFICIARY(
        "Individual Beneficiary Baseline Report",
        "Complete household profile, responses & mussel records for one beneficiary"
    ),
    DEMOGRAPHICS(
        "Household Demographic Report",
        "Section 01 gender, social category, age composition, education & housing"
    ),
    INCOME_LIVELIHOOD(
        "Income and Livelihood Report",
        "Section 02 income, credit, schemes, SHG membership & landholdings"
    ),
    ENERGY_WATERBODY(
        "Energy and Waterbody Resource Report",
        "Section 03 electricity, fuel, pond depth, water sources & floating solar"
    ),
    INTERVENTION_ADOPTION(
        "Intervention Awareness and Adoption Report",
        "Section 04 awareness, current usage, interest, benefits & barriers"
    ),
    MUSSEL_STAGE_WISE(
        "Stage-wise Mussel Monitoring Report",
        "Section 05 all 8 culture stages, morphometrics & mortality metrics"
    ),
    MUSSEL_YEAR_WISE(
        "Year-wise Mussel Culture Report",
        "Chronological year-wise freshwater pearl mussel growth & health log"
    ),
    OVERALL_BASELINE(
        "Overall Project Baseline Analysis Report",
        "Complete SART IIT Guwahati project summary, village comparison & cross-tabs"
    )
}

enum class ExportFormat(val extension: String, val mimeType: String, val label: String) {
    XLSX("xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "Excel (.xlsx)"),
    CSV("csv", "text/csv", "CSV (.csv)"),
    PDF("pdf", "application/pdf", "PDF (.pdf)")
}

object ReportExporter {

    fun generateAndShareReport(
        context: Context,
        category: ReportCategory,
        format: ExportFormat,
        beneficiaries: List<Beneficiary>,
        surveys: List<BaselineSurvey>,
        musselObs: List<MusselObservation>,
        analytics: AnalyticsSummary,
        selectedBeneficiary: Beneficiary? = null
    ): Result<File> {
        return try {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
            val slug = category.name.lowercase(Locale.US)
            val file = File(exportDir, "databloom_${slug}_$stamp.${format.extension}")

            val table = buildReportTable(category, beneficiaries, surveys, musselObs, analytics, selectedBeneficiary)

            when (format) {
                ExportFormat.CSV -> writeCsv(file, table)
                ExportFormat.XLSX -> writeXlsx(file, category.title, table)
                ExportFormat.PDF -> writePdf(file, category, table, analytics, surveys.size)
            }

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = format.mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "DataBloom SART IIT Guwahati — ${category.title}")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Export ${category.title}").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            Result.success(file)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private data class ReportTable(
        val headers: List<String>,
        val rows: List<List<String>>,
        val summaryBullets: List<String>,
        val chartBars: List<Pair<String, Double>>
    )

    private fun buildReportTable(
        category: ReportCategory,
        beneficiaries: List<Beneficiary>,
        surveys: List<BaselineSurvey>,
        musselObs: List<MusselObservation>,
        analytics: AnalyticsSummary,
        selectedBeneficiary: Beneficiary?
    ): ReportTable {
        return when (category) {
            ReportCategory.INDIVIDUAL_BENEFICIARY -> {
                val ben = selectedBeneficiary ?: beneficiaries.firstOrNull()
                val survey = surveys.firstOrNull { it.beneficiaryId == ben?.id }
                val s1 = survey?.parsedSection1() ?: Section1Demographics()
                val s2 = survey?.parsedSection2() ?: Section2IncomeLivelihood()
                val s3 = survey?.parsedSection3() ?: Section3EnergyWater()
                val s4 = survey?.parsedSection4() ?: InterventionResponse.defaultInterventions
                val rows = mutableListOf(
                    listOf("Beneficiary ID", ben?.beneficiaryCode ?: "N/A"),
                    listOf("Head of Household", ben?.headName ?: "N/A"),
                    listOf("Village / District", "${ben?.village ?: ""}, ${ben?.district ?: ""}"),
                    listOf("Survey Code / Status", "${survey?.surveyCode ?: "Pending"} (${survey?.status ?: "PENDING"})"),
                    listOf("Gender / Age", "${s1.gender} / ${s1.ageOfHead} yrs"),
                    listOf("Total Family Members", "${s1.totalFamilyMembers} (Earning: ${s1.earningMembers})"),
                    listOf("Social Category / Education", "${s1.socialCategory} / ${s1.educationLevel}"),
                    listOf("House Ownership / Type", "${s1.houseOwnership} / ${s1.houseType}"),
                    listOf("Aadhaar (Masked) / PAN (Masked)", "${s1.aadhaarNumber} / ${s1.panNumber}"),
                    listOf("Primary / Secondary Income", "${s2.primaryIncomeSource} / ${s2.secondaryIncomeSource}"),
                    listOf("Annual Household Income (INR)", s2.annualHouseholdIncomeInr),
                    listOf("Cultivated / Aquaculture Land (ac)", "${s2.cultivatedLandAcres} / ${s2.aquacultureLandAcres}"),
                    listOf("Electricity Source / Monthly Bill", "${s3.electricitySource} / ₹${s3.monthlyElectricityBillInr}"),
                    listOf("Pond Depth (ft) / Solar Willingness", "${s3.averagePondDepthFt} ft / ${s3.floatingSolarWillingness}")
                )
                s4.forEach { inv ->
                    rows += listOf("Intervention: ${inv.title}", "Aware: ${inv.aware}, Using: ${inv.currentlyUsing}, Interested: ${inv.interestedInAdopting}")
                }
                ReportTable(
                    headers = listOf("Indicator", "Recorded Value"),
                    rows = rows,
                    summaryBullets = listOf(
                        "Beneficiary: ${ben?.headName ?: "None"} (${ben?.beneficiaryCode ?: "—"})",
                        "Mussel monitoring observations linked: ${musselObs.count { it.beneficiaryId == ben?.id }}"
                    ),
                    chartBars = emptyList()
                )
            }

            ReportCategory.DEMOGRAPHICS -> ReportTable(
                headers = listOf("Beneficiary ID", "Head Name", "Village", "Gender", "Age", "Family Size", "Category", "Education", "Earning", "House Type", "Mobile"),
                rows = surveys.map { s ->
                    val s1 = s.parsedSection1()
                    listOf(s.beneficiaryCode, s1.headName, s.village, s1.gender, s1.ageOfHead, s1.totalFamilyMembers, s1.socialCategory, s1.educationLevel, s1.earningMembers, s1.houseType, s1.mobilePhoneOwnership)
                },
                summaryBullets = listOf(
                    "Sample size: n = ${surveys.size} surveys",
                    "Avg household size: ${"%.1f".format(analytics.householdSizeStats.mean)} (median ${"%.1f".format(analytics.householdSizeStats.median)})",
                    "Mobile ownership: ${analytics.mobileOwnershipCount}/${analytics.mobileOwnershipDenominator}"
                ),
                chartBars = analytics.socialCategoryDist.map { it.label to it.percentage }
            )

            ReportCategory.INCOME_LIVELIHOOD -> ReportTable(
                headers = listOf("Beneficiary ID", "Head Name", "Primary Income", "Secondary Income", "Annual Income (INR)", "Schemes", "Credit", "SHG Member", "Cultivated (ac)", "Aquaculture (ac)", "Tenure"),
                rows = surveys.map { s ->
                    val s2 = s.parsedSection2()
                    listOf(s.beneficiaryCode, s.headName, s2.primaryIncomeSource, s2.secondaryIncomeSource, s2.annualHouseholdIncomeInr, s2.governmentSchemes.joinToString("; "), s2.accessToCredit, s2.shgCooperativeMembership, s2.cultivatedLandAcres, s2.aquacultureLandAcres, s2.landTenureType)
                },
                summaryBullets = listOf(
                    "Mean annual income: ${AnalyticsEngine.formatInr(analytics.annualIncomeStats.mean)} (n=${analytics.annualIncomeStats.sampleSize})",
                    "SHG/Cooperative membership: ${analytics.shgMembershipCount}/${analytics.shgMembershipDenominator}",
                    "Avg aquaculture land: ${"%.2f".format(analytics.aquacultureLandStats.mean)} acres"
                ),
                chartBars = analytics.primaryIncomeDist.map { it.label to it.percentage }
            )

            ReportCategory.ENERGY_WATERBODY -> ReportTable(
                headers = listOf("Beneficiary ID", "Head Name", "Electricity", "Monthly Bill (INR)", "Power Hrs/Day", "Cooking Fuel", "Water Source", "Irrigation Avail.", "Pond Depth (ft)", "Floating Solar Willing"),
                rows = surveys.map { s ->
                    val s3 = s.parsedSection3()
                    listOf(s.beneficiaryCode, s.headName, s3.electricitySource, s3.monthlyElectricityBillInr, s3.hoursPowerSupplyPerDay, s3.cookingFuelUsed, s3.waterSourceType, s3.irrigationWaterAvailability, s3.averagePondDepthFt, s3.floatingSolarWillingness)
                },
                summaryBullets = listOf(
                    "Avg electricity bill: ${AnalyticsEngine.formatInr(analytics.electricityBillStats.mean)}",
                    "Avg daily power supply: ${"%.1f".format(analytics.powerHoursStats.mean)} hrs",
                    "Avg pond depth: ${"%.1f".format(analytics.pondDepthStats.mean)} ft"
                ),
                chartBars = analytics.floatingSolarWillingnessDist.map { it.label to it.percentage }
            )

            ReportCategory.INTERVENTION_ADOPTION -> ReportTable(
                headers = listOf("Intervention", "Sample (n)", "Aware (%)", "Currently Using (%)", "Interested (%)", "Key Expected Benefits", "Non-Adoption Reasons"),
                rows = analytics.interventionMetrics.map { m ->
                    listOf(
                        m.title,
                        m.sampleSize.toString(),
                        "${m.awareCount} (${"%.1f".format(m.awarePct)}%)",
                        "${m.usingCount} (${"%.1f".format(m.usingPct)}%)",
                        "${m.interestedCount} (${"%.1f".format(m.interestedPct)}%)",
                        m.topBenefits.joinToString("; "),
                        m.topReasons.joinToString("; ")
                    )
                },
                summaryBullets = listOf(
                    "Evaluated across 5 Aquavoltaics & Pearl Farming interventions",
                    "Sample size based on actual submitted/recorded household responses"
                ),
                chartBars = analytics.interventionMetrics.map { it.title.take(22) to it.interestedPct }
            )

            ReportCategory.MUSSEL_STAGE_WISE -> ReportTable(
                headers = listOf("Stage", "Culture Activity", "Observations", "Total Available", "Avg Density", "Avg Length (mm)", "Avg Weight (g)", "Total Mortality", "Validated Survival %"),
                rows = analytics.stageMetrics.map { m ->
                    listOf(
                        m.stage.displayName,
                        m.stage.defaultActivity,
                        m.observationCount.toString(),
                        m.totalAvailable.toString(),
                        "%.1f".format(m.avgStockingDensity),
                        "%.1f".format(m.avgLengthMm),
                        "%.1f".format(m.avgWeightG),
                        m.totalMortality.toString(),
                        m.validatedSurvivalPct?.let { "${"%.1f".format(it)}% (n=${m.validatedCohortCount})" } ?: "Cohort Not Recorded"
                    )
                },
                summaryBullets = listOf(
                    "Total observations: ${analytics.totalMusselObservations}",
                    "Total available: ${analytics.totalMusselsAvailable} | Mortality: ${analytics.totalMusselMortality}",
                    "Survival % computed strictly when validated initial cohort count > 0"
                ),
                chartBars = analytics.stageMetrics.map { it.stage.displayName to it.observationCount.toDouble() }
            )

            ReportCategory.MUSSEL_YEAR_WISE -> ReportTable(
                headers = listOf("Year", "Date", "Cycle", "Beneficiary", "Village", "Stage", "Available", "Length (mm)", "Weight (g)", "Mortality", "Health Status"),
                rows = analytics.chronologicalMusselObs.map { o ->
                    listOf(
                        o.year.toString(), o.observationDate, o.cultureCycle, o.beneficiaryName, o.village,
                        o.stageEnum().displayName, o.numberAvailable.toString(), "%.1f".format(o.averageLengthMm),
                        "%.1f".format(o.averageWeightG), o.mortalityCount.toString(), o.healthStatus
                    )
                },
                summaryBullets = listOf(
                    "Chronological records across ${analytics.yearWiseMusselCounts.size} culture year(s)",
                    "Total monitoring entries: ${analytics.chronologicalMusselObs.size}"
                ),
                chartBars = analytics.yearWiseMusselCounts.map { it.label to it.count.toDouble() }
            )

            ReportCategory.OVERALL_BASELINE -> ReportTable(
                headers = listOf("Village", "Beneficiaries", "Submitted Surveys", "Avg Annual Income (INR)", "Floating Solar Yes", "Mussel Observations"),
                rows = analytics.villageComparisons.map { r ->
                    listOf(
                        r.village, r.beneficiaryCount.toString(), r.submittedCount.toString(),
                        AnalyticsEngine.formatInr(r.avgIncomeInr), r.floatingSolarInterestedCount.toString(), r.musselObsCount.toString()
                    )
                },
                summaryBullets = listOf(
                    "Registered Beneficiaries: ${analytics.totalBeneficiaries} | Submitted Surveys: ${analytics.submittedSurveys} (${"%.1f".format(analytics.completionPercentage)}%)",
                    "Missing-data rate across core indicators: ${"%.1f".format(analytics.missingDataPercentage)}%",
                    "Mean household size: ${"%.1f".format(analytics.householdSizeStats.mean)} | Mean annual income: ${AnalyticsEngine.formatInr(analytics.annualIncomeStats.mean)}"
                ),
                chartBars = analytics.interventionMetrics.map { it.title.take(20) to it.interestedPct }
            )
        }
    }

    private fun writeCsv(file: File, table: ReportTable) {
        val sb = StringBuilder()
        sb.append('\uFEFF') // UTF-8 BOM for Excel INR symbol compatibility
        sb.appendLine(table.headers.joinToString(",") { escapeCsv(it) })
        table.rows.forEach { row ->
            sb.appendLine(row.joinToString(",") { escapeCsv(it) })
        }
        file.writeText(sb.toString(), Charsets.UTF_8)
    }

    private fun escapeCsv(value: String): String {
        val escaped = value.replace("\"", "\"\"")
        return "\"$escaped\""
    }

    private fun xmlEscape(value: String): String = value
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")

    private fun colRef(colIndex: Int): String {
        var idx = colIndex
        val sb = StringBuilder()
        while (idx >= 0) {
            sb.insert(0, ('A' + (idx % 26)))
            idx = (idx / 26) - 1
        }
        return sb.toString()
    }

    // Writes a standards-compliant OOXML .xlsx spreadsheet readable by Excel, Sheets & LibreOffice
    private fun writeXlsx(file: File, sheetTitle: String, table: ReportTable) {
        val dateStr = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
        val allRows = mutableListOf<List<String>>()
        allRows.add(listOf("DATABLOOM — School of Agro and Rural Technology (SART), IIT Guwahati"))
        allRows.add(listOf(sheetTitle, "Generated: $dateStr"))
        allRows.add(emptyList())
        allRows.add(table.headers)
        allRows.addAll(table.rows)

        val sheetXml = buildString {
            append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>""")
            allRows.forEachIndexed { rIdx, row ->
                val rowNum = rIdx + 1
                append("""<row r="$rowNum">""")
                row.forEachIndexed { cIdx, cellVal ->
                    val ref = "${colRef(cIdx)}$rowNum"
                    val style = if (rowNum == 1 || rowNum == 4) """ s="1"""" else ""
                    append("""<c r="$ref" t="inlineStr"$style><is><t>${xmlEscape(cellVal)}</t></is></c>""")
                }
                append("</row>")
            }
            append("</sheetData></worksheet>")
        }

        val contentTypes = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
</Types>"""

        val rels = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""

        val workbook = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets><sheet name="DataBloom Report" sheetId="1" r:id="rId1"/></sheets>
</workbook>"""

        val workbookRels = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""

        val styles = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <fonts count="2">
    <font><sz val="11"/><name val="Calibri"/></font>
    <font><b/><sz val="11"/><color rgb="FF0E4D46"/><name val="Calibri"/></font>
  </fonts>
  <fills count="2"><fill><patternFill patternType="none"/></fill><fill><patternFill patternType="gray125"/></fill></fills>
  <borders count="1"><border/></borders>
  <cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
  <cellXfs count="2">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
    <xf numFmtId="0" fontId="1" fillId="0" borderId="0" xfId="0" applyFont="1"/>
  </cellXfs>
</styleSheet>"""

        ZipOutputStream(FileOutputStream(file)).use { zip ->
            fun addEntry(name: String, content: String) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(content.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
            addEntry("[Content_Types].xml", contentTypes)
            addEntry("_rels/.rels", rels)
            addEntry("xl/workbook.xml", workbook)
            addEntry("xl/_rels/workbook.xml.rels", workbookRels)
            addEntry("xl/styles.xml", styles)
            addEntry("xl/worksheets/sheet1.xml", sheetXml)
        }
    }

    private fun writePdf(
        file: File,
        category: ReportCategory,
        table: ReportTable,
        analytics: AnalyticsSummary,
        surveySampleSize: Int
    ) {
        val doc = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val margin = 36f
        val dateStr = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.US).format(Date())

        val headerBgPaint = Paint().apply { color = Color.parseColor("#0E4D46") }
        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 16f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            isAntiAlias = true
        }
        val subtitlePaint = Paint().apply {
            color = Color.parseColor("#D6EDE8")
            textSize = 9.5f
            isAntiAlias = true
        }
        val sectionPaint = Paint().apply {
            color = Color.parseColor("#0E4D46")
            textSize = 12f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.parseColor("#10211F")
            textSize = 8.5f
            isAntiAlias = true
        }
        val boldBodyPaint = Paint().apply {
            color = Color.parseColor("#10211F")
            textSize = 8.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            isAntiAlias = true
        }
        val barFillPaint = Paint().apply { color = Color.parseColor("#1E8E6A") }
        val barTrackPaint = Paint().apply { color = Color.parseColor("#EDF2F0") }
        val rowBgPaint = Paint().apply { color = Color.parseColor("#F4F7F6") }

        var pageNumber = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas = page.canvas
        var y = 0f

        fun drawHeader() {
            canvas.drawRect(0f, 0f, pageWidth.toFloat(), 84f, headerBgPaint)
            canvas.drawText("DATABLOOM — SART, IIT GUWAHATI", margin, 32f, titlePaint)
            canvas.drawText(category.title, margin, 50f, subtitlePaint)
            canvas.drawText("Generated: $dateStr  |  Sample Size: n=$surveySampleSize  |  Beneficiaries: ${analytics.totalBeneficiaries}", margin, 67f, subtitlePaint)
            y = 104f
        }

        drawHeader()

        // Executive Summary Bullets
        if (table.summaryBullets.isNotEmpty()) {
            canvas.drawText("Executive Summary", margin, y, sectionPaint)
            y += 16f
            table.summaryBullets.forEach { bullet ->
                canvas.drawText("• $bullet", margin + 4f, y, bodyPaint)
                y += 13f
            }
            y += 8f
        }

        // Visual Chart Section
        if (table.chartBars.isNotEmpty()) {
            canvas.drawText("Visual Distribution", margin, y, sectionPaint)
            y += 16f
            val maxVal = (table.chartBars.maxOfOrNull { it.second } ?: 100.0).coerceAtLeast(1.0)
            val barMaxW = 280f
            table.chartBars.take(6).forEach { (label, value) ->
                canvas.drawText(label.take(26), margin, y + 9f, bodyPaint)
                val barX = margin + 150f
                canvas.drawRoundRect(RectF(barX, y, barX + barMaxW, y + 11f), 4f, 4f, barTrackPaint)
                val w = ((value / maxVal) * barMaxW).toFloat().coerceIn(2f, barMaxW)
                canvas.drawRoundRect(RectF(barX, y, barX + w, y + 11f), 4f, 4f, barFillPaint)
                canvas.drawText("%.1f".format(value), barX + barMaxW + 8f, y + 9f, boldBodyPaint)
                y += 18f
            }
            y += 10f
        }

        // Data Table
        canvas.drawText("Detailed Records (${table.rows.size} rows)", margin, y, sectionPaint)
        y += 16f
        val colCount = table.headers.size.coerceAtLeast(1)
        val colWidth = (pageWidth - margin * 2) / colCount

        fun drawTableHeader() {
            canvas.drawRect(margin, y - 10f, pageWidth - margin, y + 6f, rowBgPaint)
            table.headers.forEachIndexed { idx, h ->
                canvas.drawText(h.take(15), margin + idx * colWidth + 2f, y, boldBodyPaint)
            }
            y += 16f
        }
        drawTableHeader()

        table.rows.forEachIndexed { rIdx, row ->
            if (y > pageHeight - 48f) {
                doc.finishPage(page)
                pageNumber++
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                canvas = page.canvas
                y = 44f
                drawTableHeader()
            }
            if (rIdx % 2 == 1) {
                canvas.drawRect(margin, y - 10f, pageWidth - margin, y + 5f, rowBgPaint)
            }
            row.forEachIndexed { idx, cell ->
                canvas.drawText(cell.take(16), margin + idx * colWidth + 2f, y, bodyPaint)
            }
            y += 14f
        }

        doc.finishPage(page)
        FileOutputStream(file).use { out -> doc.writeTo(out) }
        doc.close()
    }
}
