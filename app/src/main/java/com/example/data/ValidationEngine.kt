package com.example.data

import java.text.SimpleDateFormat
import java.util.Locale

data class ValidationIssue(
    val section: String,
    val field: String,
    val message: String,
    val blocking: Boolean = true
)

object ValidationEngine {

    private val aadhaarRegex = Regex("^[0-9]{12}$")
    private val panRegex = Regex("^[A-Z]{5}[0-9]{4}[A-Z]$")
    private val isoDateRegex = Regex("^\\d{4}-\\d{2}-\\d{2}$")

    fun parseNonNegativeInt(raw: String): Int? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        val parsed = trimmed.toIntOrNull() ?: return -1
        return parsed
    }

    fun parseNonNegativeDouble(raw: String): Double? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        val parsed = trimmed.toDoubleOrNull() ?: return -1.0
        return parsed
    }

    fun maskAadhaar(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        if (trimmed.startsWith("XXXX-XXXX-")) return trimmed
        val digits = trimmed.filter { it.isDigit() }
        if (digits.length < 4) return "XXXX-XXXX-XXXX"
        return "XXXX-XXXX-${digits.takeLast(4)}"
    }

    fun maskPan(raw: String): String {
        val trimmed = raw.trim().uppercase()
        if (trimmed.isEmpty()) return ""
        if (trimmed.startsWith("XXXXX")) return trimmed
        if (trimmed.length < 4) return "XXXXXXXXXX"
        return "XXXXX${trimmed.takeLast(5)}"
    }

    fun isValidIsoDate(raw: String): Boolean {
        val trimmed = raw.trim()
        if (!isoDateRegex.matches(trimmed)) return false
        return try {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
            fmt.parse(trimmed) != null
        } catch (_: Exception) {
            false
        }
    }

    fun validateSection1(s1: Section1Demographics): List<ValidationIssue> {
        val issues = mutableListOf<ValidationIssue>()
        if (s1.headName.isBlank()) {
            issues += ValidationIssue("Section 01", "Head Name", "Name of Head of Household is required.")
        }
        if (s1.gender.isBlank()) {
            issues += ValidationIssue("Section 01", "Gender", "Please select Gender (M/F/O).")
        }
        val age = parseNonNegativeInt(s1.ageOfHead)
        if (age == null) {
            issues += ValidationIssue("Section 01", "Age", "Age of Head is required.")
        } else if (age < 15 || age > 120) {
            issues += ValidationIssue("Section 01", "Age", "Age of Head must be between 15 and 120 years.")
        }

        val total = parseNonNegativeInt(s1.totalFamilyMembers)
        if (total == null) {
            issues += ValidationIssue("Section 01", "Total Family Members", "Total Family Members is required.")
        } else if (total <= 0 || total > 50) {
            issues += ValidationIssue("Section 01", "Total Family Members", "Total Family Members must be between 1 and 50.")
        }

        val male = parseNonNegativeInt(s1.maleMembers)
        val female = parseNonNegativeInt(s1.femaleMembers)
        val children = parseNonNegativeInt(s1.children0To14)
        val adults = parseNonNegativeInt(s1.adults15To59)
        val elderly = parseNonNegativeInt(s1.elderly60Plus)
        val earning = parseNonNegativeInt(s1.earningMembers)

        listOf(
            "Male Members" to male,
            "Female Members" to female,
            "Children (0–14)" to children,
            "Adults (15–59)" to adults,
            "Elderly (60+)" to elderly,
            "Earning Members" to earning
        ).forEach { (label, value) ->
            if (value != null && value < 0) {
                issues += ValidationIssue("Section 01", label, "$label must be a valid non-negative number.")
            }
        }

        if (total != null && total > 0) {
            if (male != null && female != null && male >= 0 && female >= 0 && (male + female) > total) {
                issues += ValidationIssue(
                    "Section 01",
                    "Family Composition",
                    "Male ($male) + Female ($female) exceeds Total Family Members ($total)."
                )
            }
            if (children != null && adults != null && elderly != null &&
                children >= 0 && adults >= 0 && elderly >= 0 &&
                (children + adults + elderly) != total
            ) {
                issues += ValidationIssue(
                    "Section 01",
                    "Age Composition",
                    "Children ($children) + Adults ($adults) + Elderly ($elderly) must equal Total Family Members ($total)."
                )
            }
            if (earning != null && earning > total) {
                issues += ValidationIssue(
                    "Section 01",
                    "Earning Members",
                    "Earning Members ($earning) cannot exceed Total Family Members ($total)."
                )
            }
        }

        if (s1.socialCategory.isBlank()) {
            issues += ValidationIssue("Section 01", "Social Category", "Select Social Category (SC/ST/OBC/General).")
        }
        if (s1.educationLevel.isBlank()) {
            issues += ValidationIssue("Section 01", "Education Level", "Select Education Level of Members.")
        }

        val rawAadhaar = s1.aadhaarNumber.trim()
        if (rawAadhaar.isNotEmpty() && !rawAadhaar.startsWith("XXXX-XXXX-")) {
            val digits = rawAadhaar.filter { it.isDigit() }
            if (!aadhaarRegex.matches(digits)) {
                issues += ValidationIssue("Section 01", "Aadhaar Number", "Aadhaar must be exactly 12 digits (stored masked).")
            }
        }
        val rawPan = s1.panNumber.trim().uppercase()
        if (rawPan.isNotEmpty() && !rawPan.startsWith("XXXXX")) {
            if (!panRegex.matches(rawPan)) {
                issues += ValidationIssue("Section 01", "PAN Number", "PAN must follow 10-character format (e.g., ABCDE1234F).")
            }
        }
        return issues
    }

    fun validateSection2(s2: Section2IncomeLivelihood): List<ValidationIssue> {
        val issues = mutableListOf<ValidationIssue>()
        if (s2.primaryIncomeSource.isBlank()) {
            issues += ValidationIssue("Section 02", "Primary Income", "Primary Source of Income is required.")
        }
        val income = parseNonNegativeDouble(s2.annualHouseholdIncomeInr)
        if (income != null && income < 0.0) {
            issues += ValidationIssue("Section 02", "Annual Income", "Annual Household Income cannot be negative.")
        }
        listOf(
            "Cultivated Land" to parseNonNegativeDouble(s2.cultivatedLandAcres),
            "Aquaculture Land" to parseNonNegativeDouble(s2.aquacultureLandAcres),
            "Non-Irrigated Land" to parseNonNegativeDouble(s2.nonIrrigatedLandAcres)
        ).forEach { (label, v) ->
            if (v != null && v < 0.0) {
                issues += ValidationIssue("Section 02", label, "$label must be a non-negative number (acres).")
            }
        }
        return issues
    }

    fun validateSection3(s3: Section3EnergyWater): List<ValidationIssue> {
        val issues = mutableListOf<ValidationIssue>()
        if (s3.electricitySource.isBlank()) {
            issues += ValidationIssue("Section 03", "Electricity Source", "Select Electricity Source.")
        }
        val bill = parseNonNegativeDouble(s3.monthlyElectricityBillInr)
        if (bill != null && bill < 0.0) {
            issues += ValidationIssue("Section 03", "Electricity Bill", "Monthly Electricity Bill cannot be negative.")
        }
        val hrs = parseNonNegativeDouble(s3.hoursPowerSupplyPerDay)
        if (hrs != null && (hrs < 0.0 || hrs > 24.0)) {
            issues += ValidationIssue("Section 03", "Power Supply Hours", "Hours of Power Supply must be between 0 and 24.")
        }
        val depth = parseNonNegativeDouble(s3.averagePondDepthFt)
        if (depth != null && (depth < 0.0 || depth > 100.0)) {
            issues += ValidationIssue("Section 03", "Pond Depth", "Average Pond Depth must be between 0 and 100 ft.")
        }
        if (s3.floatingSolarWillingness.isBlank()) {
            issues += ValidationIssue(
                "Section 03",
                "Floating Solar Willingness",
                "Record willingness to provide pond space for Floating Solar Installation."
            )
        }
        return issues
    }

    fun validateSection4(interventions: List<InterventionResponse>): List<ValidationIssue> {
        val issues = mutableListOf<ValidationIssue>()
        interventions.forEach { item ->
            if (item.aware.isBlank() || item.currentlyUsing.isBlank() || item.interestedInAdopting.isBlank()) {
                issues += ValidationIssue(
                    "Section 04",
                    item.title,
                    "Complete Aware, Currently Using, and Interested fields for ${item.title}."
                )
            }
        }
        return issues
    }

    fun validateMusselObservation(obs: MusselObservation): List<ValidationIssue> {
        val issues = mutableListOf<ValidationIssue>()
        if (!isValidIsoDate(obs.observationDate)) {
            issues += ValidationIssue("Section 05", "Date", "Observation Date must be valid YYYY-MM-DD.")
        }
        if (obs.year < 2000L || obs.year > 2100L) {
            issues += ValidationIssue("Section 05", "Year", "Observation Year must be between 2000 and 2100.")
        }
        if (obs.stockingDensity < 0.0) {
            issues += ValidationIssue("Section 05", "Stocking Density", "Stocking Density cannot be negative.")
        }
        if (obs.numberAvailable < 0L) {
            issues += ValidationIssue("Section 05", "Number Available", "Number Available cannot be negative.")
        }
        if (obs.mortalityCount < 0L) {
            issues += ValidationIssue("Section 05", "Mortality", "Mortality cannot be negative.")
        }
        if (obs.averageLengthMm < 0.0 || obs.averageWeightG < 0.0) {
            issues += ValidationIssue("Section 05", "Morphometrics", "Average Length and Weight must be non-negative.")
        }
        if (obs.initialCohortCount > 0L && (obs.numberAvailable + obs.mortalityCount) > obs.initialCohortCount) {
            issues += ValidationIssue(
                "Section 05",
                "Cohort Consistency",
                "Available (${obs.numberAvailable}) + Mortality (${obs.mortalityCount}) exceeds Initial Cohort (${obs.initialCohortCount})."
            )
        }
        return issues
    }

    fun validateFullSubmission(
        consentObtained: Boolean,
        s1: Section1Demographics,
        s2: Section2IncomeLivelihood,
        s3: Section3EnergyWater,
        s4: List<InterventionResponse>,
        s7: Section7Signatures,
        customQuestions: List<CustomQuestionDef>,
        customResponses: Map<String, String>
    ): List<ValidationIssue> {
        val issues = mutableListOf<ValidationIssue>()
        if (!consentObtained) {
            issues += ValidationIssue("Consent", "Respondent Consent", "Informed respondent consent must be confirmed before submission.")
        }
        issues += validateSection1(s1)
        issues += validateSection2(s2)
        issues += validateSection3(s3)
        issues += validateSection4(s4)
        if (s7.respondentName.isBlank()) {
            issues += ValidationIssue("Section 07", "Respondent Name", "Name of Respondent is required.")
        }
        if (s7.enumeratorName.isBlank()) {
            issues += ValidationIssue("Section 07", "Enumerator Name", "Enumerator Name is required.")
        }
        customQuestions.filter { it.active && it.required }.forEach { q ->
            if (customResponses[q.id].isNullOrBlank()) {
                issues += ValidationIssue(q.sectionLabel, q.prompt, "Mandatory custom question '${q.prompt}' requires a response.")
            }
        }
        return issues
    }
}

// Ready for Assamese translation: clean bilingual label registry
object BilingualLabels {
    fun text(en: String, asText: String, lang: String): String =
        if (lang == "as") asText else en

    fun navHome(lang: String) = text("Home", "মুখ্য পৃষ্ঠা", lang)
    fun navBeneficiaries(lang: String) = text("Beneficiaries", "হিতাধিকাৰী", lang)
    fun navAnalytics(lang: String) = text("Analytics", "বিশ্লেষণ", lang)
    fun navAdmin(lang: String) = text("Admin", "প্ৰশাসন", lang)
    fun startSurvey(lang: String) = text("Start New Survey", "নতুন জৰীপ আৰম্ভ কৰক", lang)
    fun registerBeneficiary(lang: String) = text("Register Beneficiary", "নতুন হিতাধিকাৰী পঞ্জীয়ন", lang)
    fun totalBeneficiaries(lang: String) = text("Registered Beneficiaries", "পঞ্জীভুক্ত হিতাধিকাৰী", lang)
    fun submittedSurveys(lang: String) = text("Submitted Surveys", "দাখিল কৰা জৰীপ", lang)
    fun pendingSurveys(lang: String) = text("Pending / Drafts", "বাকী / খচৰা", lang)
    fun completionRate(lang: String) = text("Completion Rate", "সম্পূৰ্ণতাৰ হাৰ", lang)
}
