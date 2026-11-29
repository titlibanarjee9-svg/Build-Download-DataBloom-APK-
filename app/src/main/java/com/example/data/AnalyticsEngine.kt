package com.example.data

import kotlin.math.roundToInt

data class NumericStats(
    val sampleSize: Int = 0,
    val mean: Double = 0.0,
    val median: Double = 0.0,
    val min: Double = 0.0,
    val max: Double = 0.0
)

data class CategoryCount(
    val label: String,
    val count: Int,
    val denominator: Int
) {
    val percentage: Double
        get() = if (denominator > 0) (count * 100.0) / denominator else 0.0
}

data class InterventionMetric(
    val key: String,
    val title: String,
    val sampleSize: Int,
    val awareCount: Int,
    val usingCount: Int,
    val interestedCount: Int,
    val topBenefits: List<String>,
    val topReasons: List<String>
) {
    val awarePct: Double get() = if (sampleSize > 0) awareCount * 100.0 / sampleSize else 0.0
    val usingPct: Double get() = if (sampleSize > 0) usingCount * 100.0 / sampleSize else 0.0
    val interestedPct: Double get() = if (sampleSize > 0) interestedCount * 100.0 / sampleSize else 0.0
}

data class StageMusselMetric(
    val stage: MusselStage,
    val observationCount: Int,
    val totalAvailable: Long,
    val totalMortality: Long,
    val avgStockingDensity: Double,
    val avgLengthMm: Double,
    val avgWeightG: Double,
    val validatedCohortCount: Int,
    val validatedSurvivalPct: Double? // Strictly null unless validated initialCohortCount > 0 exists
)

data class VillageComparisonRow(
    val village: String,
    val beneficiaryCount: Int,
    val submittedCount: Int,
    val avgIncomeInr: Double,
    val floatingSolarInterestedCount: Int,
    val musselObsCount: Int
)

data class CrossTabRow(
    val livelihoodCategory: String,
    val sampleSize: Int,
    val solarInterestedCount: Int,
    val pearlInterestedCount: Int
)

data class AnalyticsSummary(
    // Overall KPIs
    val totalBeneficiaries: Int = 0,
    val submittedSurveys: Int = 0,
    val draftSurveys: Int = 0,
    val pendingBeneficiaries: Int = 0,
    val completionPercentage: Double = 0.0,
    val missingDataPercentage: Double = 0.0,

    // A. Demographic Analysis
    val genderDist: List<CategoryCount> = emptyList(),
    val socialCategoryDist: List<CategoryCount> = emptyList(),
    val householdSizeStats: NumericStats = NumericStats(),
    val ageGroupComposition: List<CategoryCount> = emptyList(),
    val educationDist: List<CategoryCount> = emptyList(),
    val earningMembersStats: NumericStats = NumericStats(),
    val houseTypeDist: List<CategoryCount> = emptyList(),
    val houseOwnershipDist: List<CategoryCount> = emptyList(),
    val mobileOwnershipCount: Int = 0,
    val mobileOwnershipDenominator: Int = 0,

    // B. Income & Livelihood Analysis
    val primaryIncomeDist: List<CategoryCount> = emptyList(),
    val secondaryIncomeTop: List<CategoryCount> = emptyList(),
    val annualIncomeStats: NumericStats = NumericStats(),
    val incomeBracketDist: List<CategoryCount> = emptyList(),
    val creditAccessDist: List<CategoryCount> = emptyList(),
    val govtSchemesDist: List<CategoryCount> = emptyList(),
    val shgMembershipCount: Int = 0,
    val shgMembershipDenominator: Int = 0,
    val cultivatedLandStats: NumericStats = NumericStats(),
    val aquacultureLandStats: NumericStats = NumericStats(),
    val landTenureDist: List<CategoryCount> = emptyList(),

    // C. Energy & Waterbody Analysis
    val electricitySourceDist: List<CategoryCount> = emptyList(),
    val electricityBillStats: NumericStats = NumericStats(),
    val powerHoursStats: NumericStats = NumericStats(),
    val cookingFuelDist: List<CategoryCount> = emptyList(),
    val waterSourceDist: List<CategoryCount> = emptyList(),
    val irrigationAvailabilityDist: List<CategoryCount> = emptyList(),
    val groundwaterQualityRecords: List<String> = emptyList(),
    val pondDepthStats: NumericStats = NumericStats(),
    val floatingSolarWillingnessDist: List<CategoryCount> = emptyList(),
    val fishFarmingElectricityDist: List<CategoryCount> = emptyList(),
    val appliancesDist: List<CategoryCount> = emptyList(),
    val transportDist: List<CategoryCount> = emptyList(),

    // D. Intervention Awareness & Adoption Analysis
    val interventionMetrics: List<InterventionMetric> = emptyList(),

    // E. Stage-wise Mussel Analysis
    val totalMusselObservations: Int = 0,
    val totalMusselsAvailable: Long = 0L,
    val totalMusselMortality: Long = 0L,
    val stageMetrics: List<StageMusselMetric> = emptyList(),
    val healthStatusDist: List<CategoryCount> = emptyList(),
    val yearWiseMusselCounts: List<CategoryCount> = emptyList(),
    val chronologicalMusselObs: List<MusselObservation> = emptyList(),

    // F. Overall Comparisons & Cross-tabulation
    val villageComparisons: List<VillageComparisonRow> = emptyList(),
    val livelihoodAdoptionCrossTab: List<CrossTabRow> = emptyList()
)

object AnalyticsEngine {

    fun compute(
        beneficiaries: List<Beneficiary>,
        surveys: List<BaselineSurvey>,
        musselObservations: List<MusselObservation>
    ): AnalyticsSummary {
        val submitted = surveys.filter { it.status == "SUBMITTED" }
        val drafts = surveys.filter { it.status == "DRAFT" }
        val activeSurveys = if (submitted.isNotEmpty()) submitted else surveys
        val totalBen = beneficiaries.size
        val pendingCount = beneficiaries.count { it.surveyStatus == "PENDING" }
        val completionPct = if (totalBen > 0) (submitted.size * 100.0) / totalBen else 0.0

        val parsedS1 = activeSurveys.map { it.parsedSection1() }
        val parsedS2 = activeSurveys.map { it.parsedSection2() }
        val parsedS3 = activeSurveys.map { it.parsedSection3() }
        val parsedS4 = activeSurveys.map { it.parsedSection4() }

        // Missing-data % across 28 core baseline indicators
        var totalSlots = 0
        var missingSlots = 0
        activeSurveys.indices.forEach { idx ->
            val s1 = parsedS1[idx]
            val s2 = parsedS2[idx]
            val s3 = parsedS3[idx]
            val fields = listOf(
                s1.headName, s1.gender, s1.ageOfHead, s1.totalFamilyMembers,
                s1.socialCategory, s1.educationLevel, s1.earningMembers,
                s1.mobilePhoneOwnership, s1.houseOwnership, s1.houseType,
                s2.primaryIncomeSource, s2.annualHouseholdIncomeInr, s2.accessToCredit,
                s2.shgCooperativeMembership, s2.cultivatedLandAcres, s2.aquacultureLandAcres,
                s2.landTenureType, s3.electricitySource, s3.monthlyElectricityBillInr,
                s3.hoursPowerSupplyPerDay, s3.cookingFuelUsed, s3.waterSourceType,
                s3.irrigationSource, s3.irrigationWaterAvailability, s3.averagePondDepthFt,
                s3.drinkingWaterSource, s3.floatingSolarWillingness, s3.undergroundWaterQuality
            )
            totalSlots += fields.size
            missingSlots += fields.count { it.isBlank() }
        }
        val missingPct = if (totalSlots > 0) (missingSlots * 100.0) / totalSlots else 0.0

        // A. Demographics
        val genderDist = countSingle(parsedS1.map { it.gender }, listOf("M", "F", "O"))
        val socialDist = countSingle(parsedS1.map { it.socialCategory }, listOf("SC", "ST", "OBC", "General"))
        val hhSizes = parsedS1.mapNotNull { it.totalFamilyMembers.toDoubleOrNull() }.filter { it > 0 }
        val totalChildren = parsedS1.sumOf { it.children0To14.toIntOrNull()?.coerceAtLeast(0) ?: 0 }
        val totalAdults = parsedS1.sumOf { it.adults15To59.toIntOrNull()?.coerceAtLeast(0) ?: 0 }
        val totalElderly = parsedS1.sumOf { it.elderly60Plus.toIntOrNull()?.coerceAtLeast(0) ?: 0 }
        val totalAgeSum = totalChildren + totalAdults + totalElderly
        val ageComp = listOf(
            CategoryCount("Children (0–14)", totalChildren, totalAgeSum),
            CategoryCount("Adults (15–59)", totalAdults, totalAgeSum),
            CategoryCount("Elderly (60+)", totalElderly, totalAgeSum)
        )
        val eduDist = countSingle(parsedS1.map { it.educationLevel }, listOf("None", "Primary", "Secondary", "Higher"))
        val earningStats = numericStats(parsedS1.mapNotNull { it.earningMembers.toDoubleOrNull() }.filter { it >= 0 })
        val houseTypeDist = countSingle(parsedS1.map { it.houseType }, listOf("Kutcha", "Semi-Pucca", "Pucca"))
        val houseOwnDist = countSingle(parsedS1.map { it.houseOwnership }, listOf("Own", "Rented", "Other"))
        val mobileAnswered = parsedS1.filter { it.mobilePhoneOwnership.isNotBlank() }
        val mobileYes = mobileAnswered.count { it.mobilePhoneOwnership == "Yes" }

        // B. Income & Livelihood
        val primaryIncomeDist = countSingle(parsedS2.map { it.primaryIncomeSource }, listOf("Farming", "Labour", "Business", "Other"))
        val secondaryIncomeTop = countDynamic(parsedS2.map { it.secondaryIncomeSource }.filter { it.isNotBlank() })
        val incomes = parsedS2.mapNotNull { it.annualHouseholdIncomeInr.toDoubleOrNull() }.filter { it >= 0 }
        val incomeBrackets = listOf(
            CategoryCount("< ₹50k", incomes.count { it < 50_000 }, incomes.size),
            CategoryCount("₹50k–₹1.5L", incomes.count { it in 50_000.0..150_000.0 }, incomes.size),
            CategoryCount("₹1.5L–₹3L", incomes.count { it > 150_000.0 && it <= 300_000.0 }, incomes.size),
            CategoryCount("> ₹3L", incomes.count { it > 300_000.0 }, incomes.size)
        )
        val creditDist = countSingle(parsedS2.map { it.accessToCredit }, listOf("Bank", "SHG", "MFI", "None"))
        val schemeDist = countMulti(parsedS2.map { it.governmentSchemes }, parsedS2.size, listOf("PM-KISAN", "MGNREGA", "Ujjwala", "Other"))
        val shgAnswered = parsedS2.filter { it.shgCooperativeMembership.isNotBlank() }
        val shgYes = shgAnswered.count { it.shgCooperativeMembership == "Yes" }
        val cultLandStats = numericStats(parsedS2.mapNotNull { it.cultivatedLandAcres.toDoubleOrNull() }.filter { it >= 0 })
        val aquaLandStats = numericStats(parsedS2.mapNotNull { it.aquacultureLandAcres.toDoubleOrNull() }.filter { it >= 0 })
        val tenureDist = countSingle(parsedS2.map { it.landTenureType }, listOf("Owned", "Leased", "Sharecropped"))

        // C. Energy & Waterbody
        val elecSourceDist = countSingle(parsedS3.map { it.electricitySource }, listOf("Grid", "Solar", "None"))
        val billStats = numericStats(parsedS3.mapNotNull { it.monthlyElectricityBillInr.toDoubleOrNull() }.filter { it >= 0 })
        val hoursStats = numericStats(parsedS3.mapNotNull { it.hoursPowerSupplyPerDay.toDoubleOrNull() }.filter { it in 0.0..24.0 })
        val fuelDist = countSingle(parsedS3.map { it.cookingFuelUsed }, listOf("LPG", "Wood", "Biofuel", "Others"))
        val waterDist = countSingle(parsedS3.map { it.waterSourceType }, listOf("Well", "Pond", "Bore well", "Canal", "Other"))
        val irrigAvailDist = countSingle(parsedS3.map { it.irrigationWaterAvailability }, listOf("Adequate", "Inadequate"))
        val gwQuality = parsedS3.map { it.undergroundWaterQuality.trim() }.filter { it.isNotBlank() }.distinct()
        val pondStats = numericStats(parsedS3.mapNotNull { it.averagePondDepthFt.toDoubleOrNull() }.filter { it >= 0 })
        val solarWillDist = countSingle(parsedS3.map { it.floatingSolarWillingness }, listOf("Yes", "No", "Need more information"))
        val fishElecDist = countMulti(parsedS3.map { it.electricityForFishFarming }, parsedS3.size, listOf("Pump", "Aerator", "Lighting", "Other", "None"))
        val appliancesDist = countMulti(
            parsedS3.map { it.householdAppliances },
            parsedS3.size,
            listOf("TV", "Fan", "Fridge", "Mobile", "Mixer", "Washing Machine", "Computer", "Others")
        )
        val transportDist = countMulti(parsedS3.map { it.transportationOwned }, parsedS3.size, listOf("Bicycle", "Bike", "Tractor", "Car", "None"))

        // D. Intervention Awareness & Adoption
        val interventionMetrics = InterventionResponse.defaultInterventions.map { template ->
            val rows = parsedS4.mapNotNull { list -> list.firstOrNull { it.key == template.key } }
            val answered = rows.filter { it.aware.isNotBlank() || it.currentlyUsing.isNotBlank() || it.interestedInAdopting.isNotBlank() }
            InterventionMetric(
                key = template.key,
                title = template.title,
                sampleSize = answered.size,
                awareCount = answered.count { it.aware == "Yes" },
                usingCount = answered.count { it.currentlyUsing == "Yes" },
                interestedCount = answered.count { it.interestedInAdopting == "Yes" },
                topBenefits = answered.map { it.expectedBenefit.trim() }.filter { it.isNotBlank() }.distinct().take(5),
                topReasons = answered.map { it.nonAdoptionReason.trim() }.filter { it.isNotBlank() }.distinct().take(5)
            )
        }

        // E. Stage-wise Mussel Monitoring
        val sortedObs = musselObservations.sortedBy { it.observationDate }
        val stageMetrics = MusselStage.entries.map { stage ->
            val stageRows = sortedObs.filter { it.stageEnum() == stage }
            val validatedCohorts = stageRows.filter { it.validatedSurvivalPercentage() != null }
            val survivalAvg = if (validatedCohorts.isNotEmpty()) {
                val sumAvail = validatedCohorts.sumOf { it.numberAvailable }
                val sumInit = validatedCohorts.sumOf { it.initialCohortCount }
                if (sumInit > 0L) (sumAvail * 100.0) / sumInit else null
            } else null
            StageMusselMetric(
                stage = stage,
                observationCount = stageRows.size,
                totalAvailable = stageRows.sumOf { it.numberAvailable },
                totalMortality = stageRows.sumOf { it.mortalityCount },
                avgStockingDensity = if (stageRows.isNotEmpty()) stageRows.map { it.stockingDensity }.average() else 0.0,
                avgLengthMm = if (stageRows.isNotEmpty()) stageRows.map { it.averageLengthMm }.average() else 0.0,
                avgWeightG = if (stageRows.isNotEmpty()) stageRows.map { it.averageWeightG }.average() else 0.0,
                validatedCohortCount = validatedCohorts.size,
                validatedSurvivalPct = survivalAvg
            )
        }
        val healthDist = countDynamic(sortedObs.map { it.healthStatus.ifBlank { "Unspecified" } })
        val yearDist = countDynamic(sortedObs.map { it.year.toString() }).sortedBy { it.label }

        // F. Village-wise Comparison & Cross-Tabulation
        val villages = (beneficiaries.map { it.village } + activeSurveys.map { it.village })
            .map { it.trim() }.filter { it.isNotBlank() }.distinct().sorted()
        val villageRows = villages.map { v ->
            val vBens = beneficiaries.filter { it.village.equals(v, ignoreCase = true) }
            val vSurveys = activeSurveys.filter { it.village.equals(v, ignoreCase = true) }
            val vIncomes = vSurveys.mapNotNull { it.parsedSection2().annualHouseholdIncomeInr.toDoubleOrNull() }
            val vSolarYes = vSurveys.count { it.parsedSection3().floatingSolarWillingness == "Yes" }
            val vObs = sortedObs.count { it.village.equals(v, ignoreCase = true) }
            VillageComparisonRow(
                village = v,
                beneficiaryCount = vBens.size,
                submittedCount = vSurveys.count { it.status == "SUBMITTED" },
                avgIncomeInr = if (vIncomes.isNotEmpty()) vIncomes.average() else 0.0,
                floatingSolarInterestedCount = vSolarYes,
                musselObsCount = vObs
            )
        }

        val livelihoods = listOf("Farming", "Labour", "Business", "Other")
        val crossTab = livelihoods.mapNotNull { livelihood ->
            val matching = activeSurveys.filter { it.parsedSection2().primaryIncomeSource == livelihood }
            if (matching.isEmpty()) return@mapNotNull null
            val solarInt = matching.count { s ->
                s.parsedSection4().firstOrNull { it.key == "floating_solar_pv" }?.interestedInAdopting == "Yes"
            }
            val pearlInt = matching.count { s ->
                s.parsedSection4().firstOrNull { it.key == "freshwater_mussel_pearl" }?.interestedInAdopting == "Yes"
            }
            CrossTabRow(livelihood, matching.size, solarInt, pearlInt)
        }

        return AnalyticsSummary(
            totalBeneficiaries = totalBen,
            submittedSurveys = submitted.size,
            draftSurveys = drafts.size,
            pendingBeneficiaries = pendingCount,
            completionPercentage = completionPct,
            missingDataPercentage = missingPct,
            genderDist = genderDist,
            socialCategoryDist = socialDist,
            householdSizeStats = numericStats(hhSizes),
            ageGroupComposition = ageComp,
            educationDist = eduDist,
            earningMembersStats = earningStats,
            houseTypeDist = houseTypeDist,
            houseOwnershipDist = houseOwnDist,
            mobileOwnershipCount = mobileYes,
            mobileOwnershipDenominator = mobileAnswered.size,
            primaryIncomeDist = primaryIncomeDist,
            secondaryIncomeTop = secondaryIncomeTop.take(6),
            annualIncomeStats = numericStats(incomes),
            incomeBracketDist = incomeBrackets,
            creditAccessDist = creditDist,
            govtSchemesDist = schemeDist,
            shgMembershipCount = shgYes,
            shgMembershipDenominator = shgAnswered.size,
            cultivatedLandStats = cultLandStats,
            aquacultureLandStats = aquaLandStats,
            landTenureDist = tenureDist,
            electricitySourceDist = elecSourceDist,
            electricityBillStats = billStats,
            powerHoursStats = hoursStats,
            cookingFuelDist = fuelDist,
            waterSourceDist = waterDist,
            irrigationAvailabilityDist = irrigAvailDist,
            groundwaterQualityRecords = gwQuality,
            pondDepthStats = pondStats,
            floatingSolarWillingnessDist = solarWillDist,
            fishFarmingElectricityDist = fishElecDist,
            appliancesDist = appliancesDist,
            transportDist = transportDist,
            interventionMetrics = interventionMetrics,
            totalMusselObservations = sortedObs.size,
            totalMusselsAvailable = sortedObs.sumOf { it.numberAvailable },
            totalMusselMortality = sortedObs.sumOf { it.mortalityCount },
            stageMetrics = stageMetrics,
            healthStatusDist = healthDist,
            yearWiseMusselCounts = yearDist,
            chronologicalMusselObs = sortedObs,
            villageComparisons = villageRows,
            livelihoodAdoptionCrossTab = crossTab
        )
    }

    private fun numericStats(values: List<Double>): NumericStats {
        if (values.isEmpty()) return NumericStats()
        val sorted = values.sorted()
        val median = if (sorted.size % 2 == 1) {
            sorted[sorted.size / 2]
        } else {
            (sorted[sorted.size / 2 - 1] + sorted[sorted.size / 2]) / 2.0
        }
        return NumericStats(
            sampleSize = sorted.size,
            mean = sorted.average(),
            median = median,
            min = sorted.first(),
            max = sorted.last()
        )
    }

    private fun countSingle(values: List<String>, orderedCategories: List<String>): List<CategoryCount> {
        val nonBlank = values.filter { it.isNotBlank() }
        val denom = nonBlank.size
        return orderedCategories.map { cat ->
            CategoryCount(cat, nonBlank.count { it == cat }, denom)
        }
    }

    private fun countMulti(lists: List<List<String>>, denom: Int, orderedCategories: List<String>): List<CategoryCount> {
        return orderedCategories.map { cat ->
            CategoryCount(cat, lists.count { it.contains(cat) }, denom)
        }
    }

    private fun countDynamic(values: List<String>): List<CategoryCount> {
        val denom = values.size
        return values.groupingBy { it }.eachCount()
            .entries.sortedByDescending { it.value }
            .map { CategoryCount(it.key, it.value, denom) }
    }

    fun formatInr(amount: Double): String {
        val rounded = amount.roundToInt()
        return "₹%,d".format(rounded)
    }
}
