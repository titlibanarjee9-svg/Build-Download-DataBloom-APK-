package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.*

private val AnalyticsTabs = listOf(
    "Overview",
    "Demographics",
    "Income",
    "Energy & Water",
    "Interventions",
    "Mussels",
    "Reports"
)

@Composable
fun AnalyticsScreen(
    analytics: AnalyticsSummary,
    beneficiaries: List<Beneficiary>,
    onExportReport: (ReportCategory, ExportFormat, Beneficiary?) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedExportBeneficiary by remember(beneficiaries) { mutableStateOf(beneficiaries.firstOrNull()) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Analytics & Reports", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = "Live database statistics • n=${analytics.submittedSurveys} submitted (${analytics.totalBeneficiaries} beneficiaries)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FilledTonalButton(
                    onClick = { selectedTab = 6 },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("jump_to_reports_button")
                ) {
                    Icon(Icons.Outlined.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Export")
                }
            }
        }

        // Analytics Category Sub-tabs
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(AnalyticsTabs) { idx, label ->
                    FilterChip(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        label = { Text(label) },
                        modifier = Modifier.testTag("analytics_tab_$idx")
                    )
                }
            }
        }

        when (selectedTab) {
            0 -> {
                // F. OVERALL BASELINE ANALYTICS
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        KpiTile(
                            title = "Completion Status",
                            value = "${"%.1f".format(analytics.completionPercentage)}%",
                            subtitle = "${analytics.submittedSurveys}/${analytics.totalBeneficiaries}",
                            icon = Icons.Outlined.TaskAlt,
                            accentColor = EmeraldAccent,
                            accentBg = EmeraldContainer,
                            modifier = Modifier.weight(1f)
                        )
                        KpiTile(
                            title = "Missing-Data Rate",
                            value = "${"%.1f".format(analytics.missingDataPercentage)}%",
                            subtitle = "28 core fields",
                            icon = Icons.Outlined.FactCheck,
                            accentColor = SolarAmber,
                            accentBg = SolarAmberContainer,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                item {
                    SummaryStatsCard(
                        title = "Key Project Summary Statistics",
                        rows = listOf(
                            StatDisplayRow("Household Size", analytics.householdSizeStats, "members"),
                            StatDisplayRow("Annual Income", analytics.annualIncomeStats, "INR", isCurrency = true),
                            StatDisplayRow("Aquaculture Land", analytics.aquacultureLandStats, "acres"),
                            StatDisplayRow("Pond Depth", analytics.pondDepthStats, "ft")
                        )
                    )
                }
                item {
                    VillageComparisonCard(analytics.villageComparisons)
                }
                item {
                    CrossTabCard(analytics.livelihoodAdoptionCrossTab)
                }
            }

            1 -> {
                // A. DEMOGRAPHIC ANALYSIS
                item {
                    SummaryStatsCard(
                        title = "Household & Earning Composition",
                        rows = listOf(
                            StatDisplayRow("Household Size", analytics.householdSizeStats, "members"),
                            StatDisplayRow("Earning Members", analytics.earningMembersStats, "earners")
                        ),
                        extraNote = "Mobile Phone Ownership: ${analytics.mobileOwnershipCount}/${analytics.mobileOwnershipDenominator} (${pctStr(analytics.mobileOwnershipCount, analytics.mobileOwnershipDenominator)})"
                    )
                }
                item {
                    DonutChartCard("Gender Distribution", "Head of household gender breakdown", analytics.genderDist)
                }
                item {
                    HorizontalBarChartCard("Social Category Distribution", "SC / ST / OBC / General with sample denominators", analytics.socialCategoryDist, ForestTeal)
                }
                item {
                    DonutChartCard("Household Age-Group Composition", "Children (0–14), Adults (15–59), Elderly (60+)", analytics.ageGroupComposition)
                }
                item {
                    HorizontalBarChartCard("Education Level Distribution", "Highest / member education level", analytics.educationDist, PearlBlue)
                }
                item {
                    HorizontalBarChartCard("Housing Type", "Kutcha / Semi-Pucca / Pucca", analytics.houseTypeDist, EmeraldAccent)
                }
                item {
                    HorizontalBarChartCard("House Ownership", "Own / Rented / Other", analytics.houseOwnershipDist, SolarAmber)
                }
            }

            2 -> {
                // B. INCOME & LIVELIHOOD ANALYSIS
                item {
                    SummaryStatsCard(
                        title = "Income & Landholding Statistics",
                        rows = listOf(
                            StatDisplayRow("Annual Household Income", analytics.annualIncomeStats, "INR", isCurrency = true),
                            StatDisplayRow("Cultivated Land", analytics.cultivatedLandStats, "acres"),
                            StatDisplayRow("Aquaculture Land", analytics.aquacultureLandStats, "acres")
                        ),
                        extraNote = "SHG / Cooperative Membership: ${analytics.shgMembershipCount}/${analytics.shgMembershipDenominator} (${pctStr(analytics.shgMembershipCount, analytics.shgMembershipDenominator)})"
                    )
                }
                item {
                    DonutChartCard("Primary Income Sources", "Farming, Labour, Business & Other", analytics.primaryIncomeDist)
                }
                item {
                    HorizontalBarChartCard("Annual Income Distribution", "Household income brackets (₹)", analytics.incomeBracketDist, ForestTeal)
                }
                item {
                    HorizontalBarChartCard("Government Scheme Participation", "PM-KISAN, MGNREGA, Ujjwala & Other", analytics.govtSchemesDist, EmeraldAccent)
                }
                item {
                    HorizontalBarChartCard("Access to Credit", "Bank, SHG, MFI & None", analytics.creditAccessDist, PearlBlue)
                }
                item {
                    HorizontalBarChartCard("Land Tenure Distribution", "Owned / Leased / Sharecropped", analytics.landTenureDist, SolarAmber)
                }
                if (analytics.secondaryIncomeTop.isNotEmpty()) {
                    item {
                        HorizontalBarChartCard("Top Secondary Income Sources", "Reported supplementary livelihoods", analytics.secondaryIncomeTop, ForestTealLight)
                    }
                }
            }

            3 -> {
                // C. ENERGY & WATERBODY ANALYSIS
                item {
                    SummaryStatsCard(
                        title = "Electricity & Pond Resource Metrics",
                        rows = listOf(
                            StatDisplayRow("Monthly Electricity Bill", analytics.electricityBillStats, "INR", isCurrency = true),
                            StatDisplayRow("Daily Power Supply", analytics.powerHoursStats, "hrs/day"),
                            StatDisplayRow("Average Pond Depth", analytics.pondDepthStats, "ft")
                        )
                    )
                }
                item {
                    DonutChartCard("Willingness for Floating Solar PV", "Pond space readiness for aquavoltaics", analytics.floatingSolarWillingnessDist)
                }
                item {
                    HorizontalBarChartCard("Electricity Source Distribution", "Grid / Solar / None", analytics.electricitySourceDist, ForestTeal)
                }
                item {
                    HorizontalBarChartCard("Cooking Fuel Distribution", "LPG / Wood / Biofuel / Others", analytics.cookingFuelDist, SolarAmber)
                }
                item {
                    HorizontalBarChartCard("Water Source & Irrigation", "Primary waterbody sources", analytics.waterSourceDist, PearlBlue)
                }
                item {
                    HorizontalBarChartCard("Irrigation Water Availability", "Adequate vs Inadequate", analytics.irrigationAvailabilityDist, EmeraldAccent)
                }
                item {
                    HorizontalBarChartCard("Electricity Used in Fish Farming", "Pump, Aerator, Lighting & Other", analytics.fishFarmingElectricityDist, ForestTealLight)
                }
                item {
                    HorizontalBarChartCard("Household Appliances Owned", "Multi-select ownership across surveyed homes", analytics.appliancesDist, PearlBlue)
                }
                item {
                    HorizontalBarChartCard("Transportation Ownership", "Bicycle, Bike, Tractor, Car & None", analytics.transportDist, ForestTeal)
                }
                if (analytics.groundwaterQualityRecords.isNotEmpty()) {
                    item {
                        DataBloomCard {
                            Text("Underground Water Quality Records", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(6.dp))
                            analytics.groundwaterQualityRecords.forEach { rec ->
                                Text("• $rec", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }

            4 -> {
                // D. INTERVENTION AWARENESS & ADOPTION ANALYSIS
                item {
                    InterventionGroupedChartCard(analytics.interventionMetrics)
                }
                analytics.interventionMetrics.forEach { metric ->
                    item {
                        DataBloomCard {
                            Text(metric.title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Sample n=${metric.sampleSize} • Aware ${"%.1f".format(metric.awarePct)}% • Using ${"%.1f".format(metric.usingPct)}% • Interested ${"%.1f".format(metric.interestedPct)}%",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (metric.topBenefits.isNotEmpty()) {
                                Spacer(Modifier.height(8.dp))
                                Text("Expected Benefits:", style = MaterialTheme.typography.labelMedium)
                                metric.topBenefits.forEach { b -> Text("• $b", style = MaterialTheme.typography.bodySmall) }
                            }
                            if (metric.topReasons.isNotEmpty()) {
                                Spacer(Modifier.height(8.dp))
                                Text("Reasons for Non-Adoption:", style = MaterialTheme.typography.labelMedium)
                                metric.topReasons.forEach { r -> Text("• $r", style = MaterialTheme.typography.bodySmall) }
                            }
                        }
                    }
                }
            }

            5 -> {
                // E. STAGE-WISE MUSSEL ANALYSIS
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        KpiTile(
                            title = "Total Observations",
                            value = analytics.totalMusselObservations.toString(),
                            subtitle = "${analytics.yearWiseMusselCounts.size} year(s)",
                            icon = Icons.Outlined.Science,
                            accentColor = ForestTeal,
                            accentBg = ForestTealContainer,
                            modifier = Modifier.weight(1f)
                        )
                        KpiTile(
                            title = "Mussels Available",
                            value = analytics.totalMusselsAvailable.toString(),
                            subtitle = "Mortality: ${analytics.totalMusselMortality}",
                            icon = Icons.Outlined.Water,
                            accentColor = PearlBlue,
                            accentBg = PearlBlueContainer,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                item {
                    MusselGrowthTrendCard(analytics.chronologicalMusselObs)
                }
                item {
                    DataBloomCard {
                        Text("8-Stage Freshwater Mussel Breakdown", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Survival % is calculated ONLY when a validated initial cohort count is explicitly recorded.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        analytics.stageMetrics.forEach { sm ->
                            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("${sm.stage.order}. ${sm.stage.displayName}", style = MaterialTheme.typography.labelLarge)
                                    Text(
                                        text = "${sm.observationCount} obs",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Text(
                                    text = "Avail: ${sm.totalAvailable} | Mort: ${sm.totalMortality} | Density: ${"%.1f".format(sm.avgStockingDensity)} | L: ${"%.1f".format(sm.avgLengthMm)}mm | W: ${"%.1f".format(sm.avgWeightG)}g",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = sm.validatedSurvivalPct?.let {
                                        "Validated Survival: ${"%.1f".format(it)}% (n=${sm.validatedCohortCount} cohorts)"
                                    } ?: "Validated Survival: Cohort Not Recorded",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (sm.validatedSurvivalPct != null) EmeraldAccent else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                HorizontalDivider(modifier = Modifier.padding(top = 6.dp), color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
                    }
                }
                if (analytics.healthStatusDist.isNotEmpty()) {
                    item {
                        DonutChartCard("Mussel Health Status", "Across recorded field observations", analytics.healthStatusDist)
                    }
                }
                if (analytics.yearWiseMusselCounts.isNotEmpty()) {
                    item {
                        HorizontalBarChartCard("Year-Wise Culture Observations", "Longitudinal monitoring records by year", analytics.yearWiseMusselCounts, EmeraldAccent)
                    }
                }
            }

            else -> {
                // REPORT GENERATION & EXPORT (ALL 8 CATEGORIES × XLSX, CSV, PDF)
                item {
                    DataBloomCard {
                        Text("Download & Share Analytical Reports", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "Generate SART, IIT Guwahati formatted reports in Excel (.xlsx), CSV (.csv), and PDF (.pdf) with project metadata, sample sizes & visual charts.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (beneficiaries.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "Selected beneficiary for Individual Report: ${selectedExportBeneficiary?.headName ?: "None"} (${selectedExportBeneficiary?.beneficiaryCode ?: "—"})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
                ReportCategory.entries.forEach { category ->
                    item {
                        DataBloomCard(contentPadding = PaddingValues(14.dp)) {
                            Text(category.title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = category.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ExportFormat.entries.forEach { fmt ->
                                    OutlinedButton(
                                        onClick = { onExportReport(category, fmt, selectedExportBeneficiary) },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("export_${category.name.lowercase()}_${fmt.extension}")
                                    ) {
                                        Text(fmt.extension.uppercase(), style = MaterialTheme.typography.labelMedium)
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

private data class StatDisplayRow(
    val label: String,
    val stats: NumericStats,
    val unit: String,
    val isCurrency: Boolean = false
)

@Composable
private fun SummaryStatsCard(
    title: String,
    rows: List<StatDisplayRow>,
    extraNote: String? = null
) {
    DataBloomCard {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(
            "Mean, Median, Min & Max with explicit sample sizes (n)",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(10.dp))
        rows.forEach { r ->
            val fmtVal: (Double) -> String = { v ->
                if (r.isCurrency) AnalyticsEngine.formatInr(v) else "${"%.1f".format(v)}"
            }
            Column(modifier = Modifier.padding(vertical = 5.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(r.label, style = MaterialTheme.typography.labelLarge)
                    Text("n=${r.stats.sampleSize}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily), color = MaterialTheme.colorScheme.primary)
                }
                if (r.stats.sampleSize == 0) {
                    Text("No numeric responses recorded", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    Text(
                        text = "Mean: ${fmtVal(r.stats.mean)} | Med: ${fmtVal(r.stats.median)} | Min: ${fmtVal(r.stats.min)} | Max: ${fmtVal(r.stats.max)} ${if (r.isCurrency) "" else r.unit}",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                HorizontalDivider(modifier = Modifier.padding(top = 6.dp), color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
        if (extraNote != null) {
            Spacer(Modifier.height(4.dp))
            Text(extraNote, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
        }
    }
}

@Composable
private fun VillageComparisonCard(rows: List<VillageComparisonRow>) {
    DataBloomCard {
        Text("Village-Wise Baseline Comparison", style = MaterialTheme.typography.titleMedium)
        Text("Beneficiaries, submitted surveys, mean income & floating solar interest", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(10.dp))
        if (rows.isEmpty()) {
            Text("Register beneficiaries to compare village statistics.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            rows.forEach { row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(row.village, style = MaterialTheme.typography.labelLarge)
                        Text(
                            text = "Sub: ${row.submittedCount}/${row.beneficiaryCount} • Solar Yes: ${row.floatingSolarInterestedCount} • Mussel Logs: ${row.musselObsCount}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = AnalyticsEngine.formatInr(row.avgIncomeInr),
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
    }
}

@Composable
private fun CrossTabCard(rows: List<CrossTabRow>) {
    DataBloomCard {
        Text("Cross-Tabulation: Livelihood × Intervention Adoption", style = MaterialTheme.typography.titleMedium)
        Text("Interest in Floating Solar PV & Pearl Farming by primary livelihood", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(10.dp))
        if (rows.isEmpty()) {
            Text("Submit baseline surveys to compute cross-tabulations.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            rows.forEach { r ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("${r.livelihoodCategory} (n=${r.sampleSize})", style = MaterialTheme.typography.labelLarge)
                    Text(
                        text = "Solar: ${r.solarInterestedCount}/${r.sampleSize} | Pearl: ${r.pearlInterestedCount}/${r.sampleSize}",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
    }
}

private fun pctStr(num: Int, denom: Int): String =
    if (denom > 0) "${"%.1f".format((num * 100.0) / denom)}%" else "0.0%"
