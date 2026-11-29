package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.*
import com.example.ui.components.*

@Composable
fun SurveyConsentStep(
    beneficiary: Beneficiary,
    consentObtained: Boolean,
    onConsentChange: (Boolean) -> Unit
) {
    DataBloomCard {
        SectionHeading(
            stepBadge = "PRE-SURVEY CONSENT",
            title = "Respondent Informed Consent",
            subtitle = "Beneficiary: ${beneficiary.headName} (${beneficiary.beneficiaryCode}) • ${beneficiary.village}"
        )
        Spacer(Modifier.height(14.dp))
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
            shape = MaterialTheme.shapes.medium
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(Icons.Outlined.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = stringResource(id = R.string.consent_statement),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Checkbox(
                checked = consentObtained,
                onCheckedChange = onConsentChange,
                modifier = Modifier.testTag("consent_checkbox")
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Respondent voluntarily agrees to participate in this SART, IIT Guwahati baseline survey.",
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
fun SurveySection1Form(
    s1: Section1Demographics,
    canRevealSensitive: Boolean,
    onChange: (Section1Demographics) -> Unit
) {
    val issues = ValidationEngine.validateSection1(s1)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        DataBloomCard {
            SectionHeading(
                stepBadge = "SECTION 01 • 18 FIELDS",
                title = "Household Demographic & Socio-Economic Profile",
                subtitle = "Record accurate head-of-household demographics, age structure, housing & masked identifiers"
            )
            Spacer(Modifier.height(14.dp))

            // 1. Name of Head of Household
            LabeledInputField(
                label = "1. Name of Head of Household",
                value = s1.headName,
                onValueChange = { onChange(s1.copy(headName = it)) },
                required = true,
                tag = "s1_head_name"
            )
            Spacer(Modifier.height(10.dp))

            // 2. Gender (M/F/O)
            SingleChoiceChips(
                label = "2. Gender (M/F/O)",
                options = listOf("M", "F", "O"),
                selected = s1.gender,
                onSelect = { onChange(s1.copy(gender = it)) },
                required = true,
                testTagPrefix = "s1_gender"
            )
            Spacer(Modifier.height(10.dp))

            // 3 & 4. Age & Total Family Members
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                LabeledInputField(
                    label = "3. Age of Head (yrs)",
                    value = s1.ageOfHead,
                    onValueChange = { onChange(s1.copy(ageOfHead = it.filter { c -> c.isDigit() })) },
                    required = true,
                    keyboardType = KeyboardType.Number,
                    modifier = Modifier.weight(1f),
                    tag = "s1_age"
                )
                LabeledInputField(
                    label = "4. Total Family Members",
                    value = s1.totalFamilyMembers,
                    onValueChange = { onChange(s1.copy(totalFamilyMembers = it.filter { c -> c.isDigit() })) },
                    required = true,
                    keyboardType = KeyboardType.Number,
                    modifier = Modifier.weight(1f),
                    tag = "s1_total_family"
                )
            }
            Spacer(Modifier.height(10.dp))

            // 5. Social Category
            SingleChoiceChips(
                label = "5. Social Category",
                options = listOf("SC", "ST", "OBC", "General"),
                selected = s1.socialCategory,
                onSelect = { onChange(s1.copy(socialCategory = it)) },
                required = true,
                testTagPrefix = "s1_social"
            )
            Spacer(Modifier.height(10.dp))

            // 6 & 8. Male / Female Members
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                LabeledInputField(
                    label = "6. Male Members",
                    value = s1.maleMembers,
                    onValueChange = { onChange(s1.copy(maleMembers = it.filter { c -> c.isDigit() })) },
                    keyboardType = KeyboardType.Number,
                    modifier = Modifier.weight(1f),
                    tag = "s1_male"
                )
                LabeledInputField(
                    label = "8. Female Members",
                    value = s1.femaleMembers,
                    onValueChange = { onChange(s1.copy(femaleMembers = it.filter { c -> c.isDigit() })) },
                    keyboardType = KeyboardType.Number,
                    modifier = Modifier.weight(1f),
                    tag = "s1_female"
                )
            }
            Spacer(Modifier.height(10.dp))

            // 7, 10, 9. Children (0-14), Adults (15-59), Elderly (60+)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LabeledInputField(
                    label = "7. Children (0–14)",
                    value = s1.children0To14,
                    onValueChange = { onChange(s1.copy(children0To14 = it.filter { c -> c.isDigit() })) },
                    keyboardType = KeyboardType.Number,
                    modifier = Modifier.weight(1f),
                    tag = "s1_children"
                )
                LabeledInputField(
                    label = "10. Adults (15–59)",
                    value = s1.adults15To59,
                    onValueChange = { onChange(s1.copy(adults15To59 = it.filter { c -> c.isDigit() })) },
                    keyboardType = KeyboardType.Number,
                    modifier = Modifier.weight(1f),
                    tag = "s1_adults"
                )
                LabeledInputField(
                    label = "9. Elderly (60+)",
                    value = s1.elderly60Plus,
                    onValueChange = { onChange(s1.copy(elderly60Plus = it.filter { c -> c.isDigit() })) },
                    keyboardType = KeyboardType.Number,
                    modifier = Modifier.weight(1f),
                    tag = "s1_elderly"
                )
            }
            Spacer(Modifier.height(10.dp))

            // 11. Education Level of Members
            SingleChoiceChips(
                label = "11. Education Level of Members",
                options = listOf("None", "Primary", "Secondary", "Higher"),
                selected = s1.educationLevel,
                onSelect = { onChange(s1.copy(educationLevel = it)) },
                required = true,
                testTagPrefix = "s1_edu"
            )
            Spacer(Modifier.height(10.dp))

            // 12. Number of Earning Members
            LabeledInputField(
                label = "12. Number of Earning Members",
                value = s1.earningMembers,
                onValueChange = { onChange(s1.copy(earningMembers = it.filter { c -> c.isDigit() })) },
                keyboardType = KeyboardType.Number,
                tag = "s1_earning"
            )
            Spacer(Modifier.height(10.dp))

            // 13. Mobile Phone Ownership
            SingleChoiceChips(
                label = "13. Mobile Phone Ownership",
                options = listOf("Yes", "No"),
                selected = s1.mobilePhoneOwnership,
                onSelect = { onChange(s1.copy(mobilePhoneOwnership = it)) },
                testTagPrefix = "s1_mobile"
            )
            Spacer(Modifier.height(10.dp))

            // 14. Language(s) Spoken
            MultiChoiceChips(
                label = "14. Language(s) Spoken",
                options = listOf("Assamese", "Hindi", "Bengali", "Bodo", "English", "Other"),
                selectedList = s1.languagesSpoken,
                onToggle = { lang ->
                    val next = if (s1.languagesSpoken.contains(lang)) s1.languagesSpoken - lang else s1.languagesSpoken + lang
                    onChange(s1.copy(languagesSpoken = next))
                }
            )
            if (s1.languagesSpoken.contains("Other")) {
                Spacer(Modifier.height(8.dp))
                LabeledInputField(
                    label = "Specify Other Language(s)",
                    value = s1.otherLanguage,
                    onValueChange = { onChange(s1.copy(otherLanguage = it)) }
                )
            }
            Spacer(Modifier.height(10.dp))

            // 15. House Ownership
            SingleChoiceChips(
                label = "15. House Ownership",
                options = listOf("Own", "Rented", "Other"),
                selected = s1.houseOwnership,
                onSelect = { onChange(s1.copy(houseOwnership = it)) },
                testTagPrefix = "s1_house_own"
            )
            Spacer(Modifier.height(10.dp))

            // 16. Type of House
            SingleChoiceChips(
                label = "16. Type of House",
                options = listOf("Kutcha", "Semi-Pucca", "Pucca"),
                selected = s1.houseType,
                onSelect = { onChange(s1.copy(houseType = it)) },
                testTagPrefix = "s1_house_type"
            )
            Spacer(Modifier.height(10.dp))

            // 17. Aadhaar Card Number (Secure Masked)
            MaskedSensitiveField(
                label = "17. Aadhaar Card Number",
                value = s1.aadhaarNumber,
                onValueChange = { onChange(s1.copy(aadhaarNumber = it.take(16))) },
                placeholder = "12-digit Aadhaar (optional)",
                canReveal = canRevealSensitive,
                keyboardType = KeyboardType.Number,
                tag = "s1_aadhaar"
            )
            Spacer(Modifier.height(10.dp))

            // 18. PAN Card Number (Secure Masked)
            MaskedSensitiveField(
                label = "18. PAN Card Number",
                value = s1.panNumber,
                onValueChange = { onChange(s1.copy(panNumber = it.uppercase().take(10))) },
                placeholder = "ABCDE1234F (optional)",
                canReveal = canRevealSensitive,
                tag = "s1_pan"
            )
        }

        if (issues.isNotEmpty()) {
            ValidationSummaryCard(issues)
        }
    }
}

@Composable
fun SurveySection2Form(
    s2: Section2IncomeLivelihood,
    onChange: (Section2IncomeLivelihood) -> Unit
) {
    val issues = ValidationEngine.validateSection2(s2)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        DataBloomCard {
            SectionHeading(
                stepBadge = "SECTION 02 • 10 FIELDS",
                title = "Income, Livelihood & Landholding",
                subtitle = "Capture household earnings, government scheme enrolment, credit access & land tenure"
            )
            Spacer(Modifier.height(14.dp))

            // 1. Primary Source of Income
            SingleChoiceChips(
                label = "1. Primary Source of Income",
                options = listOf("Farming", "Labour", "Business", "Other"),
                selected = s2.primaryIncomeSource,
                onSelect = { onChange(s2.copy(primaryIncomeSource = it)) },
                required = true,
                testTagPrefix = "s2_primary_income"
            )
            if (s2.primaryIncomeSource == "Other") {
                Spacer(Modifier.height(8.dp))
                LabeledInputField(
                    label = "Specify Primary Income",
                    value = s2.primaryIncomeOther,
                    onValueChange = { onChange(s2.copy(primaryIncomeOther = it)) }
                )
            }
            Spacer(Modifier.height(10.dp))

            // 2. Secondary Source of Income
            LabeledInputField(
                label = "2. Secondary Source of Income",
                value = s2.secondaryIncomeSource,
                onValueChange = { onChange(s2.copy(secondaryIncomeSource = it)) },
                placeholder = "e.g., Weaving, Dairy, Fisheries, None",
                tag = "s2_secondary_income"
            )
            Spacer(Modifier.height(10.dp))

            // 3. Annual Household Income (₹)
            LabeledInputField(
                label = "3. Annual Household Income (₹)",
                value = s2.annualHouseholdIncomeInr,
                onValueChange = { onChange(s2.copy(annualHouseholdIncomeInr = it.filter { c -> c.isDigit() || c == '.' })) },
                placeholder = "e.g., 120000",
                keyboardType = KeyboardType.Decimal,
                tag = "s2_annual_income"
            )
            Spacer(Modifier.height(10.dp))

            // 4. Participation in Government Schemes
            MultiChoiceChips(
                label = "4. Participation in Government Schemes",
                options = listOf("PM-KISAN", "MGNREGA", "Ujjwala", "Other"),
                selectedList = s2.governmentSchemes,
                onToggle = { scheme ->
                    val next = if (s2.governmentSchemes.contains(scheme)) s2.governmentSchemes - scheme else s2.governmentSchemes + scheme
                    onChange(s2.copy(governmentSchemes = next))
                }
            )
            if (s2.governmentSchemes.contains("Other")) {
                Spacer(Modifier.height(8.dp))
                LabeledInputField(
                    label = "Specify Other Scheme(s)",
                    value = s2.governmentSchemeOther,
                    onValueChange = { onChange(s2.copy(governmentSchemeOther = it)) }
                )
            }
            Spacer(Modifier.height(10.dp))

            // 5. Access to Credit
            SingleChoiceChips(
                label = "5. Access to Credit",
                options = listOf("Bank", "SHG", "MFI", "None"),
                selected = s2.accessToCredit,
                onSelect = { onChange(s2.copy(accessToCredit = it)) },
                testTagPrefix = "s2_credit"
            )
            Spacer(Modifier.height(10.dp))

            // 6. Membership in SHG/Cooperative
            SingleChoiceChips(
                label = "6. Membership in SHG / Cooperative",
                options = listOf("Yes", "No"),
                selected = s2.shgCooperativeMembership,
                onSelect = { onChange(s2.copy(shgCooperativeMembership = it)) },
                testTagPrefix = "s2_shg"
            )
            Spacer(Modifier.height(10.dp))

            // 7, 8, 9. Landholdings (acres)
            LabeledInputField(
                label = "7. Total Cultivated Land Owned (acres)",
                value = s2.cultivatedLandAcres,
                onValueChange = { onChange(s2.copy(cultivatedLandAcres = it.filter { c -> c.isDigit() || c == '.' })) },
                keyboardType = KeyboardType.Decimal,
                tag = "s2_cultivated_land"
            )
            Spacer(Modifier.height(10.dp))
            LabeledInputField(
                label = "8. Total Aquaculture Land Owned (acres)",
                value = s2.aquacultureLandAcres,
                onValueChange = { onChange(s2.copy(aquacultureLandAcres = it.filter { c -> c.isDigit() || c == '.' })) },
                keyboardType = KeyboardType.Decimal,
                tag = "s2_aquaculture_land"
            )
            Spacer(Modifier.height(10.dp))
            LabeledInputField(
                label = "9. Non-Irrigated Land (acres)",
                value = s2.nonIrrigatedLandAcres,
                onValueChange = { onChange(s2.copy(nonIrrigatedLandAcres = it.filter { c -> c.isDigit() || c == '.' })) },
                keyboardType = KeyboardType.Decimal,
                tag = "s2_non_irrigated_land"
            )
            Spacer(Modifier.height(10.dp))

            // 10. Type of Tenure
            SingleChoiceChips(
                label = "10. Type of Tenure",
                options = listOf("Owned", "Leased", "Sharecropped"),
                selected = s2.landTenureType,
                onSelect = { onChange(s2.copy(landTenureType = it)) },
                testTagPrefix = "s2_tenure"
            )
        }
        if (issues.isNotEmpty()) ValidationSummaryCard(issues)
    }
}

@Composable
fun SurveySection3Form(
    s3: Section3EnergyWater,
    onChange: (Section3EnergyWater) -> Unit
) {
    val issues = ValidationEngine.validateSection3(s3)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        DataBloomCard {
            SectionHeading(
                stepBadge = "SECTION 03 • 14 FIELDS",
                title = "Energy & Waterbody Resource Profile",
                subtitle = "Assess power access, pond resources, floating solar readiness, appliances & transport"
            )
            Spacer(Modifier.height(14.dp))

            // 1. Electricity Source
            SingleChoiceChips(
                label = "1. Electricity Source",
                options = listOf("Grid", "Solar", "None"),
                selected = s3.electricitySource,
                onSelect = { onChange(s3.copy(electricitySource = it)) },
                required = true,
                testTagPrefix = "s3_elec_src"
            )
            Spacer(Modifier.height(10.dp))

            // 2 & 3. Electricity Bill & Hours of Power Supply
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                LabeledInputField(
                    label = "2. Avg Monthly Bill (₹)",
                    value = s3.monthlyElectricityBillInr,
                    onValueChange = { onChange(s3.copy(monthlyElectricityBillInr = it.filter { c -> c.isDigit() || c == '.' })) },
                    keyboardType = KeyboardType.Decimal,
                    modifier = Modifier.weight(1f),
                    tag = "s3_bill"
                )
                LabeledInputField(
                    label = "3. Power Hrs / Day",
                    value = s3.hoursPowerSupplyPerDay,
                    onValueChange = { onChange(s3.copy(hoursPowerSupplyPerDay = it.filter { c -> c.isDigit() || c == '.' })) },
                    keyboardType = KeyboardType.Decimal,
                    modifier = Modifier.weight(1f),
                    tag = "s3_power_hrs"
                )
            }
            Spacer(Modifier.height(10.dp))

            // 4. Cooking Fuel Used
            SingleChoiceChips(
                label = "4. Cooking Fuel Used",
                options = listOf("LPG", "Wood", "Biofuel", "Others"),
                selected = s3.cookingFuelUsed,
                onSelect = { onChange(s3.copy(cookingFuelUsed = it)) },
                testTagPrefix = "s3_fuel"
            )
            Spacer(Modifier.height(10.dp))

            // 5. Type of Water Source
            SingleChoiceChips(
                label = "5. Type of Water Source",
                options = listOf("Well", "Pond", "Bore well", "Canal", "Other"),
                selected = s3.waterSourceType,
                onSelect = { onChange(s3.copy(waterSourceType = it)) },
                testTagPrefix = "s3_water_src"
            )
            Spacer(Modifier.height(10.dp))

            // 6. Source of Irrigation
            SingleChoiceChips(
                label = "6. Source of Irrigation",
                options = listOf("Canal", "Bore well", "Rain-fed", "Other"),
                selected = s3.irrigationSource,
                onSelect = { onChange(s3.copy(irrigationSource = it)) },
                testTagPrefix = "s3_irrig_src"
            )
            Spacer(Modifier.height(10.dp))

            // 7. Water Availability for Irrigation
            SingleChoiceChips(
                label = "7. Water Availability for Irrigation",
                options = listOf("Adequate", "Inadequate"),
                selected = s3.irrigationWaterAvailability,
                onSelect = { onChange(s3.copy(irrigationWaterAvailability = it)) },
                testTagPrefix = "s3_irrig_avail"
            )
            Spacer(Modifier.height(10.dp))

            // 8. Quality of Underground Water
            LabeledInputField(
                label = "8. Quality of Underground Water",
                value = s3.undergroundWaterQuality,
                onValueChange = { onChange(s3.copy(undergroundWaterQuality = it)) },
                placeholder = "e.g., Clear, Iron-rich, Turbid, Brackish",
                tag = "s3_gw_quality"
            )
            Spacer(Modifier.height(10.dp))

            // 9. Average Pond Depth (ft)
            LabeledInputField(
                label = "9. Average Pond Depth (ft)",
                value = s3.averagePondDepthFt,
                onValueChange = { onChange(s3.copy(averagePondDepthFt = it.filter { c -> c.isDigit() || c == '.' })) },
                keyboardType = KeyboardType.Decimal,
                tag = "s3_pond_depth"
            )
            Spacer(Modifier.height(10.dp))

            // 10. Drinking Water Source
            SingleChoiceChips(
                label = "10. Drinking Water Source",
                options = listOf("Tap", "Bore well", "Hand pump", "Others"),
                selected = s3.drinkingWaterSource,
                onSelect = { onChange(s3.copy(drinkingWaterSource = it)) },
                testTagPrefix = "s3_drinking"
            )
            Spacer(Modifier.height(10.dp))

            // 11. Willingness to Provide Pond Space for Floating Solar Installation
            SingleChoiceChips(
                label = "11. Willingness to Provide Pond Space for Floating Solar Installation",
                options = listOf("Yes", "No", "Need more information"),
                selected = s3.floatingSolarWillingness,
                onSelect = { onChange(s3.copy(floatingSolarWillingness = it)) },
                required = true,
                testTagPrefix = "s3_solar_willing"
            )
            Spacer(Modifier.height(10.dp))

            // 12. Electricity Used for Fish Farming
            MultiChoiceChips(
                label = "12. Electricity Used for Fish Farming",
                options = listOf("Pump", "Aerator", "Lighting", "Other", "None"),
                selectedList = s3.electricityForFishFarming,
                exclusiveOption = "None",
                onToggle = { opt ->
                    val next = toggleWithExclusive(s3.electricityForFishFarming, opt, "None")
                    onChange(s3.copy(electricityForFishFarming = next))
                }
            )
            Spacer(Modifier.height(10.dp))

            // 13. Household Appliances Owned (All 8 items)
            MultiChoiceChips(
                label = "13. Household Appliances Owned",
                options = listOf("TV", "Fan", "Fridge", "Mobile", "Mixer", "Washing Machine", "Computer", "Others"),
                selectedList = s3.householdAppliances,
                onToggle = { opt ->
                    val next = if (s3.householdAppliances.contains(opt)) s3.householdAppliances - opt else s3.householdAppliances + opt
                    onChange(s3.copy(householdAppliances = next))
                }
            )
            if (s3.householdAppliances.contains("Others")) {
                Spacer(Modifier.height(8.dp))
                LabeledInputField(
                    label = "Specify Other Appliances",
                    value = s3.otherAppliances,
                    onValueChange = { onChange(s3.copy(otherAppliances = it)) }
                )
            }
            Spacer(Modifier.height(10.dp))

            // 14. Ownership of Transportation (All 5 items)
            MultiChoiceChips(
                label = "14. Ownership of Transportation",
                options = listOf("Bicycle", "Bike", "Tractor", "Car", "None"),
                selectedList = s3.transportationOwned,
                exclusiveOption = "None",
                onToggle = { opt ->
                    val next = toggleWithExclusive(s3.transportationOwned, opt, "None")
                    onChange(s3.copy(transportationOwned = next))
                }
            )
        }
        if (issues.isNotEmpty()) ValidationSummaryCard(issues)
    }
}

private fun toggleWithExclusive(current: List<String>, option: String, exclusive: String): List<String> {
    if (option == exclusive) {
        return if (current.contains(exclusive)) emptyList() else listOf(exclusive)
    }
    val withoutExclusive = current - exclusive
    return if (withoutExclusive.contains(option)) withoutExclusive - option else withoutExclusive + option
}

@Composable
fun ValidationSummaryCard(issues: List<ValidationIssue>) {
    DataBloomCard(containerColor = MaterialTheme.colorScheme.errorContainer) {
        Text(
            text = "Validation Attention (${issues.size})",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onErrorContainer
        )
        Spacer(Modifier.height(4.dp))
        issues.take(5).forEach { issue ->
            Text(
                text = "• ${issue.field}: ${issue.message}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
        }
    }
}
