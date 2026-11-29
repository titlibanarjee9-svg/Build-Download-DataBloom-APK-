package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole(val label: String, val summary: String) {
    ADMINISTRATOR("Administrator", "Complete access, user roles & questionnaire version control"),
    PROJECT_COORDINATOR("Project Coordinator", "Project-wide records, monitoring, edits & reporting"),
    TECHNICAL_EXPERT("Technical Expert", "Technical aquavoltaics & stage-wise mussel monitoring"),
    FIELD_ENUMERATOR("Field Enumerator", "Register beneficiaries & submit baseline surveys"),
    ANALYST("Analyst", "Read-only approved datasets, analytics & report exports");

    fun canCreateSurveys(): Boolean = this != ANALYST
    fun canEditSubmittedSurveys(): Boolean =
        this == ADMINISTRATOR || this == PROJECT_COORDINATOR || this == TECHNICAL_EXPERT || this == FIELD_ENUMERATOR
    fun canRecordMusselData(): Boolean = this != ANALYST
    fun canManageUsers(): Boolean = this == ADMINISTRATOR
    fun canManageQuestionnaire(): Boolean = this == ADMINISTRATOR
    fun canViewSensitiveIds(): Boolean = this == ADMINISTRATOR || this == PROJECT_COORDINATOR
    fun canExportReports(): Boolean = true

    companion object {
        fun fromRaw(raw: String?): UserRole =
            entries.firstOrNull { it.name == raw } ?: FIELD_ENUMERATOR
    }
}

enum class MusselStage(
    val order: Int,
    val displayName: String,
    val defaultActivity: String
) {
    JUVENILE(1, "Juvenile", "Collection and identification"),
    SUB_ADULT(2, "Sub-adult", "Acclimatisation / conditioning"),
    ADULT(3, "Adult", "Conditioning / selection"),
    BROODSTOCK(4, "Broodstock", "Broodstock management"),
    IMPLANTED(5, "Implanted mussels", "Implantation"),
    POST_OPERATIVE(6, "Post-operative mussels", "Post-operative recovery (7 / 15 / 30 days)"),
    GROW_OUT(7, "Grow-out mussels", "Grow-out"),
    HARVEST_READY(8, "Harvest-ready mussels", "Periodic survival / health monitoring and pearl harvest");

    companion object {
        fun fromRaw(raw: String?): MusselStage =
            entries.firstOrNull { it.name == raw } ?: JUVENILE
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val role: String = UserRole.FIELD_ENUMERATOR.name,
    val designation: String = "SART, IIT Guwahati",
    val languagePreference: String = "en",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun roleEnum(): UserRole = UserRole.fromRaw(role)
}

@Keep
@IgnoreExtraProperties
data class Beneficiary(
    @DocumentId val id: String = "",
    val userId: String = "",
    val beneficiaryCode: String = "",
    val headName: String = "",
    val gender: String = "",
    val age: Long = 0L,
    val socialCategory: String = "",
    val village: String = "",
    val block: String = "",
    val district: String = "",
    val phone: String = "",
    val surveyStatus: String = "PENDING",
    val latestSurveyId: String = "",
    val enumeratorName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

// Section 01: All 18 Household Demographic and Socio-Economic Profile fields
data class Section1Demographics(
    val headName: String = "",
    val gender: String = "",
    val ageOfHead: String = "",
    val totalFamilyMembers: String = "",
    val socialCategory: String = "",
    val maleMembers: String = "",
    val children0To14: String = "",
    val femaleMembers: String = "",
    val elderly60Plus: String = "",
    val adults15To59: String = "",
    val educationLevel: String = "",
    val earningMembers: String = "",
    val mobilePhoneOwnership: String = "",
    val languagesSpoken: List<String> = emptyList(),
    val otherLanguage: String = "",
    val houseOwnership: String = "",
    val houseType: String = "",
    val aadhaarNumber: String = "",
    val panNumber: String = ""
) {
    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "headName" to headName.trim(),
        "gender" to gender,
        "ageOfHead" to ageOfHead.trim(),
        "totalFamilyMembers" to totalFamilyMembers.trim(),
        "socialCategory" to socialCategory,
        "maleMembers" to maleMembers.trim(),
        "children0To14" to children0To14.trim(),
        "femaleMembers" to femaleMembers.trim(),
        "elderly60Plus" to elderly60Plus.trim(),
        "adults15To59" to adults15To59.trim(),
        "educationLevel" to educationLevel,
        "earningMembers" to earningMembers.trim(),
        "mobilePhoneOwnership" to mobilePhoneOwnership,
        "languagesSpoken" to languagesSpoken,
        "otherLanguage" to otherLanguage.trim(),
        "houseOwnership" to houseOwnership,
        "houseType" to houseType,
        "aadhaarMasked" to ValidationEngine.maskAadhaar(aadhaarNumber),
        "aadhaarLast4" to aadhaarNumber.filter { it.isDigit() }.takeLast(4),
        "panMasked" to ValidationEngine.maskPan(panNumber),
        "panLast4" to panNumber.trim().uppercase().takeLast(4)
    )

    companion object {
        fun fromMap(map: Map<String, Any?>?): Section1Demographics {
            if (map == null) return Section1Demographics()
            val langs = (map["languagesSpoken"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
            return Section1Demographics(
                headName = map["headName"] as? String ?: "",
                gender = map["gender"] as? String ?: "",
                ageOfHead = map["ageOfHead"]?.toString() ?: "",
                totalFamilyMembers = map["totalFamilyMembers"]?.toString() ?: "",
                socialCategory = map["socialCategory"] as? String ?: "",
                maleMembers = map["maleMembers"]?.toString() ?: "",
                children0To14 = map["children0To14"]?.toString() ?: "",
                femaleMembers = map["femaleMembers"]?.toString() ?: "",
                elderly60Plus = map["elderly60Plus"]?.toString() ?: "",
                adults15To59 = map["adults15To59"]?.toString() ?: "",
                educationLevel = map["educationLevel"] as? String ?: "",
                earningMembers = map["earningMembers"]?.toString() ?: "",
                mobilePhoneOwnership = map["mobilePhoneOwnership"] as? String ?: "",
                languagesSpoken = langs,
                otherLanguage = map["otherLanguage"] as? String ?: "",
                houseOwnership = map["houseOwnership"] as? String ?: "",
                houseType = map["houseType"] as? String ?: "",
                aadhaarNumber = map["aadhaarMasked"] as? String ?: "",
                panNumber = map["panMasked"] as? String ?: ""
            )
        }
    }
}

// Section 02: All 10 Income, Livelihood and Landholding fields
data class Section2IncomeLivelihood(
    val primaryIncomeSource: String = "",
    val primaryIncomeOther: String = "",
    val secondaryIncomeSource: String = "",
    val annualHouseholdIncomeInr: String = "",
    val governmentSchemes: List<String> = emptyList(),
    val governmentSchemeOther: String = "",
    val accessToCredit: String = "",
    val shgCooperativeMembership: String = "",
    val cultivatedLandAcres: String = "",
    val aquacultureLandAcres: String = "",
    val nonIrrigatedLandAcres: String = "",
    val landTenureType: String = ""
) {
    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "primaryIncomeSource" to primaryIncomeSource,
        "primaryIncomeOther" to primaryIncomeOther.trim(),
        "secondaryIncomeSource" to secondaryIncomeSource.trim(),
        "annualHouseholdIncomeInr" to annualHouseholdIncomeInr.trim(),
        "governmentSchemes" to governmentSchemes,
        "governmentSchemeOther" to governmentSchemeOther.trim(),
        "accessToCredit" to accessToCredit,
        "shgCooperativeMembership" to shgCooperativeMembership,
        "cultivatedLandAcres" to cultivatedLandAcres.trim(),
        "aquacultureLandAcres" to aquacultureLandAcres.trim(),
        "nonIrrigatedLandAcres" to nonIrrigatedLandAcres.trim(),
        "landTenureType" to landTenureType
    )

    companion object {
        fun fromMap(map: Map<String, Any?>?): Section2IncomeLivelihood {
            if (map == null) return Section2IncomeLivelihood()
            val schemes = (map["governmentSchemes"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
            return Section2IncomeLivelihood(
                primaryIncomeSource = map["primaryIncomeSource"] as? String ?: "",
                primaryIncomeOther = map["primaryIncomeOther"] as? String ?: "",
                secondaryIncomeSource = map["secondaryIncomeSource"] as? String ?: "",
                annualHouseholdIncomeInr = map["annualHouseholdIncomeInr"]?.toString() ?: "",
                governmentSchemes = schemes,
                governmentSchemeOther = map["governmentSchemeOther"] as? String ?: "",
                accessToCredit = map["accessToCredit"] as? String ?: "",
                shgCooperativeMembership = map["shgCooperativeMembership"] as? String ?: "",
                cultivatedLandAcres = map["cultivatedLandAcres"]?.toString() ?: "",
                aquacultureLandAcres = map["aquacultureLandAcres"]?.toString() ?: "",
                nonIrrigatedLandAcres = map["nonIrrigatedLandAcres"]?.toString() ?: "",
                landTenureType = map["landTenureType"] as? String ?: ""
            )
        }
    }
}

// Section 03: All 14 Energy and Waterbody Resource Profile fields
data class Section3EnergyWater(
    val electricitySource: String = "",
    val monthlyElectricityBillInr: String = "",
    val hoursPowerSupplyPerDay: String = "",
    val cookingFuelUsed: String = "",
    val waterSourceType: String = "",
    val irrigationSource: String = "",
    val irrigationWaterAvailability: String = "",
    val undergroundWaterQuality: String = "",
    val averagePondDepthFt: String = "",
    val drinkingWaterSource: String = "",
    val floatingSolarWillingness: String = "",
    val electricityForFishFarming: List<String> = emptyList(),
    val householdAppliances: List<String> = emptyList(),
    val otherAppliances: String = "",
    val transportationOwned: List<String> = emptyList()
) {
    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "electricitySource" to electricitySource,
        "monthlyElectricityBillInr" to monthlyElectricityBillInr.trim(),
        "hoursPowerSupplyPerDay" to hoursPowerSupplyPerDay.trim(),
        "cookingFuelUsed" to cookingFuelUsed,
        "waterSourceType" to waterSourceType,
        "irrigationSource" to irrigationSource,
        "irrigationWaterAvailability" to irrigationWaterAvailability,
        "undergroundWaterQuality" to undergroundWaterQuality.trim(),
        "averagePondDepthFt" to averagePondDepthFt.trim(),
        "drinkingWaterSource" to drinkingWaterSource,
        "floatingSolarWillingness" to floatingSolarWillingness,
        "electricityForFishFarming" to electricityForFishFarming,
        "householdAppliances" to householdAppliances,
        "otherAppliances" to otherAppliances.trim(),
        "transportationOwned" to transportationOwned
    )

    companion object {
        fun fromMap(map: Map<String, Any?>?): Section3EnergyWater {
            if (map == null) return Section3EnergyWater()
            val fishElec = (map["electricityForFishFarming"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
            val appliances = (map["householdAppliances"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
            val transport = (map["transportationOwned"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
            return Section3EnergyWater(
                electricitySource = map["electricitySource"] as? String ?: "",
                monthlyElectricityBillInr = map["monthlyElectricityBillInr"]?.toString() ?: "",
                hoursPowerSupplyPerDay = map["hoursPowerSupplyPerDay"]?.toString() ?: "",
                cookingFuelUsed = map["cookingFuelUsed"] as? String ?: "",
                waterSourceType = map["waterSourceType"] as? String ?: "",
                irrigationSource = map["irrigationSource"] as? String ?: "",
                irrigationWaterAvailability = map["irrigationWaterAvailability"] as? String ?: "",
                undergroundWaterQuality = map["undergroundWaterQuality"] as? String ?: "",
                averagePondDepthFt = map["averagePondDepthFt"]?.toString() ?: "",
                drinkingWaterSource = map["drinkingWaterSource"] as? String ?: "",
                floatingSolarWillingness = map["floatingSolarWillingness"] as? String ?: "",
                electricityForFishFarming = fishElec,
                householdAppliances = appliances,
                otherAppliances = map["otherAppliances"] as? String ?: "",
                transportationOwned = transport
            )
        }
    }
}

// Section 04: Five Interventions
data class InterventionResponse(
    val key: String = "",
    val title: String = "",
    val aware: String = "",
    val currentlyUsing: String = "",
    val interestedInAdopting: String = "",
    val expectedBenefit: String = "",
    val nonAdoptionReason: String = ""
) {
    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "key" to key,
        "title" to title,
        "aware" to aware,
        "currentlyUsing" to currentlyUsing,
        "interestedInAdopting" to interestedInAdopting,
        "expectedBenefit" to expectedBenefit.trim(),
        "nonAdoptionReason" to nonAdoptionReason.trim()
    )

    companion object {
        val defaultInterventions: List<InterventionResponse> = listOf(
            InterventionResponse(
                key = "floating_solar_pv",
                title = "Floating Solar PV (Aquavoltaics) on Pond"
            ),
            InterventionResponse(
                key = "freshwater_mussel_pearl",
                title = "Freshwater Mussel Rearing / Pearl Production"
            ),
            InterventionResponse(
                key = "integrated_fish_mussel",
                title = "Integrated Fish + Mussel / Pearl Farming"
            ),
            InterventionResponse(
                key = "pearl_shell_value_addition",
                title = "Pearl / Shell Value Addition and Marketing"
            ),
            InterventionResponse(
                key = "women_led_enterprises",
                title = "Women-led Enterprises"
            )
        )

        fun fromList(raw: List<*>?): List<InterventionResponse> {
            val mapByKey = raw?.mapNotNull { entry ->
                val m = entry as? Map<*, *> ?: return@mapNotNull null
                val key = m["key"] as? String ?: return@mapNotNull null
                key to InterventionResponse(
                    key = key,
                    title = m["title"] as? String ?: "",
                    aware = m["aware"] as? String ?: "",
                    currentlyUsing = m["currentlyUsing"] as? String ?: "",
                    interestedInAdopting = m["interestedInAdopting"] as? String ?: "",
                    expectedBenefit = m["expectedBenefit"] as? String ?: "",
                    nonAdoptionReason = m["nonAdoptionReason"] as? String ?: ""
                )
            }?.toMap().orEmpty()
            return defaultInterventions.map { def ->
                mapByKey[def.key]?.copy(title = def.title) ?: def
            }
        }
    }
}

// Section 06: Additional Observations & Optional Supporting Attachments
data class Section6Observations(
    val enumeratorNotes: String = "",
    val supportingPhotoUri: String = "",
    val supportingDocName: String = "",
    val supportingDocUri: String = ""
) {
    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "enumeratorNotes" to enumeratorNotes.trim(),
        "supportingPhotoUri" to supportingPhotoUri,
        "supportingDocName" to supportingDocName.trim(),
        "supportingDocUri" to supportingDocUri
    )

    companion object {
        fun fromMap(map: Map<String, Any?>?): Section6Observations {
            if (map == null) return Section6Observations()
            return Section6Observations(
                enumeratorNotes = map["enumeratorNotes"] as? String ?: "",
                supportingPhotoUri = map["supportingPhotoUri"] as? String ?: "",
                supportingDocName = map["supportingDocName"] as? String ?: "",
                supportingDocUri = map["supportingDocUri"] as? String ?: ""
            )
        }
    }
}

// Section 07: Digital Signatures & Sign-off
data class Section7Signatures(
    val respondentName: String = "",
    val enumeratorName: String = "",
    val respondentSignatureData: String = "",
    val enumeratorSignatureData: String = ""
) {
    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "respondentName" to respondentName.trim(),
        "enumeratorName" to enumeratorName.trim(),
        "respondentSignatureData" to respondentSignatureData,
        "enumeratorSignatureData" to enumeratorSignatureData
    )

    companion object {
        fun fromMap(map: Map<String, Any?>?): Section7Signatures {
            if (map == null) return Section7Signatures()
            return Section7Signatures(
                respondentName = map["respondentName"] as? String ?: "",
                enumeratorName = map["enumeratorName"] as? String ?: "",
                respondentSignatureData = map["respondentSignatureData"] as? String ?: "",
                enumeratorSignatureData = map["enumeratorSignatureData"] as? String ?: ""
            )
        }
    }
}

@Keep
@IgnoreExtraProperties
data class BaselineSurvey(
    @DocumentId val id: String = "",
    val userId: String = "",
    val beneficiaryId: String = "",
    val beneficiaryCode: String = "",
    val surveyCode: String = "",
    val questionnaireVersion: Long = 1L,
    val status: String = "DRAFT",
    val consentObtained: Boolean = false,
    val village: String = "",
    val district: String = "",
    val headName: String = "",
    val respondentName: String = "",
    val enumeratorName: String = "",
    val section1: Map<String, Any?> = emptyMap(),
    val section2: Map<String, Any?> = emptyMap(),
    val section3: Map<String, Any?> = emptyMap(),
    val section4: List<Map<String, Any?>> = emptyList(),
    val section6: Map<String, Any?> = emptyMap(),
    val section7: Map<String, Any?> = emptyMap(),
    val customResponses: Map<String, String> = emptyMap(),
    val editCount: Long = 0L,
    @ServerTimestamp val submittedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedSection1(): Section1Demographics = Section1Demographics.fromMap(section1)
    fun parsedSection2(): Section2IncomeLivelihood = Section2IncomeLivelihood.fromMap(section2)
    fun parsedSection3(): Section3EnergyWater = Section3EnergyWater.fromMap(section3)
    fun parsedSection4(): List<InterventionResponse> = InterventionResponse.fromList(section4)
    fun parsedSection6(): Section6Observations = Section6Observations.fromMap(section6)
    fun parsedSection7(): Section7Signatures = Section7Signatures.fromMap(section7)
}

@Keep
@IgnoreExtraProperties
data class MusselObservation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val beneficiaryId: String = "",
    val surveyId: String = "",
    val beneficiaryName: String = "",
    val village: String = "",
    val stage: String = MusselStage.JUVENILE.name,
    val cultureActivity: String = MusselStage.JUVENILE.defaultActivity,
    val observationDate: String = "",
    val cultureCycle: String = "Cycle 1",
    val year: Long = 2026L,
    val stockingDensity: Double = 0.0,
    val numberAvailable: Long = 0L,
    val initialCohortCount: Long = 0L,
    val averageLengthMm: Double = 0.0,
    val averageWeightG: Double = 0.0,
    val mortalityCount: Long = 0L,
    val healthStatus: String = "Healthy",
    val remarks: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun stageEnum(): MusselStage = MusselStage.fromRaw(stage)

    // Never calculate survival percentage without a clearly recorded and validated initial cohort count
    fun validatedSurvivalPercentage(): Double? {
        if (initialCohortCount <= 0L) return null
        if (numberAvailable < 0L || numberAvailable > initialCohortCount) return null
        return (numberAvailable.toDouble() / initialCohortCount.toDouble()) * 100.0
    }
}

data class CustomQuestionDef(
    val id: String = "",
    val sectionLabel: String = "Additional Section",
    val prompt: String = "",
    val inputType: String = "TEXT", // TEXT, NUMBER, SELECT
    val options: List<String> = emptyList(),
    val required: Boolean = false,
    val active: Boolean = true
) {
    fun toMap(): Map<String, Any> = mapOf(
        "id" to id,
        "sectionLabel" to sectionLabel,
        "prompt" to prompt,
        "inputType" to inputType,
        "options" to options,
        "required" to required,
        "active" to active
    )

    companion object {
        fun fromMap(m: Map<*, *>): CustomQuestionDef = CustomQuestionDef(
            id = m["id"] as? String ?: "",
            sectionLabel = m["sectionLabel"] as? String ?: "Additional Section",
            prompt = m["prompt"] as? String ?: "",
            inputType = m["inputType"] as? String ?: "TEXT",
            options = (m["options"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
            required = m["required"] as? Boolean ?: false,
            active = m["active"] as? Boolean ?: true
        )
    }
}

@Keep
@IgnoreExtraProperties
data class QuestionnaireVersion(
    @DocumentId val id: String = "",
    val userId: String = "",
    val versionNumber: Long = 1L,
    val title: String = "SART Baseline Questionnaire v1.0",
    val active: Boolean = true,
    val customQuestions: List<Map<String, Any?>> = emptyList(),
    val disabledFieldIds: List<String> = emptyList(),
    val requiredFieldOverrides: Map<String, Boolean> = emptyMap(),
    val notes: String = "Original SART IIT Guwahati Beneficiary Profile – Aquavoltaics and Pearl Farming",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedCustomQuestions(): List<CustomQuestionDef> =
        customQuestions.map { CustomQuestionDef.fromMap(it) }
}

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val actorEmail: String = "",
    val actorRole: String = "",
    val action: String = "",
    val targetType: String = "",
    val targetId: String = "",
    val summary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

// Helper for Firestore server timestamps
fun serverTs(): Any = FieldValue.serverTimestamp()
