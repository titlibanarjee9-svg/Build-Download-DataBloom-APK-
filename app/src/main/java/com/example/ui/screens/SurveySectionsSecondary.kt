package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.MonoFontFamily
import com.example.viewmodel.SurveyDraftState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun SurveySection4Form(
    interventions: List<InterventionResponse>,
    onChange: (List<InterventionResponse>) -> Unit
) {
    val expandedKeys = remember { mutableStateMapOf(interventions.firstOrNull()?.key.orEmpty() to true) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        DataBloomCard {
            SectionHeading(
                stepBadge = "SECTION 04 • 5 INTERVENTIONS",
                title = "Intervention Awareness, Access & Aspirations",
                subtitle = "Expand each intervention card to record awareness, current usage, interest, expected benefits & reasons"
            )
        }

        interventions.forEachIndexed { index, item ->
            val isExpanded = expandedKeys[item.key] == true
            val isComplete = item.aware.isNotBlank() && item.currentlyUsing.isNotBlank() && item.interestedInAdopting.isNotBlank()

            DataBloomCard(contentPadding = PaddingValues(14.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { expandedKeys[item.key] = !isExpanded }
                        .testTag("intervention_card_${item.key}"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${index + 1}. ${item.title}",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = if (isComplete) "Aware: ${item.aware} • Using: ${item.currentlyUsing} • Interested: ${item.interestedInAdopting}"
                            else "Tap to complete intervention questions",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isComplete) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = if (isExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = if (isExpanded) "Collapse" else "Expand"
                    )
                }

                AnimatedVisibility(visible = isExpanded) {
                    Column(
                        modifier = Modifier.padding(top = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        SingleChoiceChips(
                            label = "Aware",
                            options = listOf("Yes", "No"),
                            selected = item.aware,
                            onSelect = { v ->
                                onChange(interventions.toMutableList().also { it[index] = item.copy(aware = v) })
                            },
                            required = true,
                            testTagPrefix = "s4_aware_${item.key}"
                        )
                        SingleChoiceChips(
                            label = "Currently Using",
                            options = listOf("Yes", "No"),
                            selected = item.currentlyUsing,
                            onSelect = { v ->
                                onChange(interventions.toMutableList().also { it[index] = item.copy(currentlyUsing = v) })
                            },
                            required = true,
                            testTagPrefix = "s4_using_${item.key}"
                        )
                        SingleChoiceChips(
                            label = "Interested in Adopting",
                            options = listOf("Yes", "No"),
                            selected = item.interestedInAdopting,
                            onSelect = { v ->
                                onChange(interventions.toMutableList().also { it[index] = item.copy(interestedInAdopting = v) })
                            },
                            required = true,
                            testTagPrefix = "s4_int_${item.key}"
                        )
                        LabeledInputField(
                            label = "If Yes, Purpose / Expected Benefit",
                            value = item.expectedBenefit,
                            onValueChange = { v ->
                                onChange(interventions.toMutableList().also { it[index] = item.copy(expectedBenefit = v) })
                            },
                            placeholder = "e.g., Additional household income, lower pump energy cost"
                        )
                        LabeledInputField(
                            label = "If No, Reason",
                            value = item.nonAdoptionReason,
                            onValueChange = { v ->
                                onChange(interventions.toMutableList().also { it[index] = item.copy(nonAdoptionReason = v) })
                            },
                            placeholder = "e.g., High initial capital, lack of technical training"
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SurveySection5MusselForm(
    beneficiary: Beneficiary,
    surveyId: String,
    observations: List<MusselObservation>,
    onAddObservation: (MusselObservation) -> Unit,
    onDeleteObservation: (String) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var preselectedStage by remember { mutableStateOf(MusselStage.JUVENILE) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        DataBloomCard {
            SectionHeading(
                stepBadge = "SECTION 05 • 8 STAGES",
                title = "Stage-Wise Mussel Profile",
                subtitle = "Repeatable date-wise, cycle-wise & year-wise freshwater pearl mussel monitoring table"
            )
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = {
                    preselectedStage = MusselStage.JUVENILE
                    showAddDialog = true
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_mussel_observation_button")
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Add Stage Observation")
            }
        }

        // Display all 8 official stages with repeatable observations under each
        MusselStage.entries.forEach { stage ->
            val stageObs = observations.filter { it.stageEnum() == stage }
            DataBloomCard(contentPadding = PaddingValues(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${stage.order}. ${stage.displayName}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = stage.defaultActivity,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FilledTonalButton(
                        onClick = {
                            preselectedStage = stage
                            showAddDialog = true
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = "Add for ${stage.displayName}", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("${stageObs.size}", style = MaterialTheme.typography.labelMedium)
                    }
                }

                if (stageObs.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    stageObs.forEach { obs ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${obs.observationDate} • ${obs.cultureCycle} (${obs.year})",
                                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.SemiBold)
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        StatusBadge(obs.healthStatus)
                                        if (obs.id.isNotBlank()) {
                                            IconButton(
                                                onClick = { onDeleteObservation(obs.id) },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete observation", modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Density: ${"%.1f".format(obs.stockingDensity)} | Avail: ${obs.numberAvailable} | Mort: ${obs.mortalityCount} | L: ${"%.1f".format(obs.averageLengthMm)}mm | W: ${"%.1f".format(obs.averageWeightG)}g",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily)
                                )
                                val surv = obs.validatedSurvivalPercentage()
                                Text(
                                    text = if (surv != null) "Validated Survival: ${"%.1f".format(surv)}% (initial cohort: ${obs.initialCohortCount})"
                                    else "Initial cohort not recorded (survival % omitted per protocol)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (obs.remarks.isNotBlank()) {
                                    Text(
                                        text = "Remarks: ${obs.remarks}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        MusselObservationDialog(
            beneficiary = beneficiary,
            surveyId = surveyId,
            initialStage = preselectedStage,
            onDismiss = { showAddDialog = false },
            onSave = { obs ->
                onAddObservation(obs)
                showAddDialog = false
            }
        )
    }
}

@Composable
fun MusselObservationDialog(
    beneficiary: Beneficiary,
    surveyId: String,
    initialStage: MusselStage = MusselStage.JUVENILE,
    onDismiss: () -> Unit,
    onSave: (MusselObservation) -> Unit
) {
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val currentYear = remember { Calendar.getInstance().get(Calendar.YEAR).toString() }

    var stage by remember { mutableStateOf(initialStage) }
    var dateStr by remember { mutableStateOf(today) }
    var cycle by remember { mutableStateOf("Cycle 1") }
    var yearStr by remember { mutableStateOf(currentYear) }
    var densityStr by remember { mutableStateOf("") }
    var availStr by remember { mutableStateOf("") }
    var cohortStr by remember { mutableStateOf("") }
    var lenStr by remember { mutableStateOf("") }
    var wtStr by remember { mutableStateOf("") }
    var mortStr by remember { mutableStateOf("0") }
    var healthStatus by remember { mutableStateOf("Healthy") }
    var remarks by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record Mussel Monitoring") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SingleChoiceChips(
                    label = "Mussel Stage / Category",
                    options = MusselStage.entries.map { it.displayName },
                    selected = stage.displayName,
                    onSelect = { name ->
                        stage = MusselStage.entries.first { it.displayName == name }
                    },
                    required = true
                )
                Text(
                    text = "Activity: ${stage.defaultActivity}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LabeledInputField(
                        label = "Date (YYYY-MM-DD)",
                        value = dateStr,
                        onValueChange = { dateStr = it },
                        required = true,
                        modifier = Modifier.weight(1.3f)
                    )
                    LabeledInputField(
                        label = "Year",
                        value = yearStr,
                        onValueChange = { yearStr = it.filter { c -> c.isDigit() }.take(4) },
                        keyboardType = KeyboardType.Number,
                        modifier = Modifier.weight(0.7f)
                    )
                }
                LabeledInputField(
                    label = "Culture Cycle / Period",
                    value = cycle,
                    onValueChange = { cycle = it },
                    placeholder = "e.g., Cycle 1 (15-day post-op)"
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LabeledInputField(
                        label = "Stocking Density",
                        value = densityStr,
                        onValueChange = { densityStr = it.filter { c -> c.isDigit() || c == '.' } },
                        keyboardType = KeyboardType.Decimal,
                        modifier = Modifier.weight(1f)
                    )
                    LabeledInputField(
                        label = "Number Available",
                        value = availStr,
                        onValueChange = { availStr = it.filter { c -> c.isDigit() } },
                        keyboardType = KeyboardType.Number,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LabeledInputField(
                        label = "Avg Length (mm)",
                        value = lenStr,
                        onValueChange = { lenStr = it.filter { c -> c.isDigit() || c == '.' } },
                        keyboardType = KeyboardType.Decimal,
                        modifier = Modifier.weight(1f)
                    )
                    LabeledInputField(
                        label = "Avg Weight (g)",
                        value = wtStr,
                        onValueChange = { wtStr = it.filter { c -> c.isDigit() || c == '.' } },
                        keyboardType = KeyboardType.Decimal,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LabeledInputField(
                        label = "Mortality (count)",
                        value = mortStr,
                        onValueChange = { mortStr = it.filter { c -> c.isDigit() } },
                        keyboardType = KeyboardType.Number,
                        modifier = Modifier.weight(1f)
                    )
                    LabeledInputField(
                        label = "Initial Cohort (opt.)",
                        value = cohortStr,
                        onValueChange = { cohortStr = it.filter { c -> c.isDigit() } },
                        keyboardType = KeyboardType.Number,
                        placeholder = "For survival %",
                        modifier = Modifier.weight(1f)
                    )
                }
                SingleChoiceChips(
                    label = "Health Status",
                    options = listOf("Healthy", "Moderate Stress", "Critical", "Harvest Ready"),
                    selected = healthStatus,
                    onSelect = { healthStatus = it }
                )
                LabeledInputField(
                    label = "Remarks / Health Observations",
                    value = remarks,
                    onValueChange = { remarks = it },
                    singleLine = false,
                    minLines = 2
                )
                if (validationError != null) {
                    Text(validationError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val candidate = MusselObservation(
                        beneficiaryId = beneficiary.id,
                        surveyId = surveyId,
                        beneficiaryName = beneficiary.headName,
                        village = beneficiary.village,
                        stage = stage.name,
                        cultureActivity = stage.defaultActivity,
                        observationDate = dateStr.trim(),
                        cultureCycle = cycle.trim().ifBlank { "Cycle 1" },
                        year = yearStr.toLongOrNull() ?: 2026L,
                        stockingDensity = densityStr.toDoubleOrNull() ?: 0.0,
                        numberAvailable = availStr.toLongOrNull() ?: 0L,
                        initialCohortCount = cohortStr.toLongOrNull() ?: 0L,
                        averageLengthMm = lenStr.toDoubleOrNull() ?: 0.0,
                        averageWeightG = wtStr.toDoubleOrNull() ?: 0.0,
                        mortalityCount = mortStr.toLongOrNull() ?: 0L,
                        healthStatus = healthStatus,
                        remarks = remarks.trim()
                    )
                    val issues = ValidationEngine.validateMusselObservation(candidate)
                    if (issues.isNotEmpty()) {
                        validationError = issues.first().message
                        return@Button
                    }
                    onSave(candidate)
                },
                modifier = Modifier.testTag("save_mussel_dialog_button")
            ) {
                Text("Save Observation")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun SurveySection6Form(
    s6: Section6Observations,
    onChange: (Section6Observations) -> Unit
) {
    // Zero-permission Android Photo Picker (Play Policy compliant)
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            onChange(s6.copy(supportingPhotoUri = uri.toString()))
        }
    }

    // Zero-permission Storage Access Framework document picker
    val docPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val name = uri.lastPathSegment?.substringAfterLast("/") ?: "supporting_document"
            onChange(s6.copy(supportingDocName = name, supportingDocUri = uri.toString()))
        }
    }

    DataBloomCard {
        SectionHeading(
            stepBadge = "SECTION 06",
            title = "Additional Observations & Supporting Media",
            subtitle = "Record field enumerator notes and optionally attach a pond/site photograph or document"
        )
        Spacer(Modifier.height(14.dp))

        LabeledInputField(
            label = "Additional Observations (Enumerator Notes)",
            value = s6.enumeratorNotes,
            onValueChange = { onChange(s6.copy(enumeratorNotes = it)) },
            placeholder = "Pond condition, sun exposure, farmer readiness, accessibility notes...",
            singleLine = false,
            minLines = 4,
            tag = "s6_notes"
        )
        Spacer(Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("s6_pick_photo_button")
            ) {
                Icon(Icons.Outlined.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Attach Photo")
            }
            OutlinedButton(
                onClick = { docPicker.launch(arrayOf("application/pdf", "image/*", "text/*")) },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("s6_pick_doc_button")
            ) {
                Icon(Icons.Outlined.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Attach Doc")
            }
        }

        if (s6.supportingPhotoUri.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            Text("Attached Pond / Field Photograph", style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(6.dp))
            AsyncImage(
                model = Uri.parse(s6.supportingPhotoUri),
                contentDescription = "Supporting survey photograph",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .clip(RoundedCornerShape(12.dp))
            )
        }
        if (s6.supportingDocName.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Outlined.Description, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                    Text(
                        text = "Document attached: ${s6.supportingDocName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
fun SurveySection7Form(
    s7: Section7Signatures,
    customQuestions: List<CustomQuestionDef>,
    customResponses: Map<String, String>,
    onChange: (Section7Signatures) -> Unit,
    onCustomResponseChange: (String, String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Optional Admin-Configured Custom Questions from active Questionnaire Version
        val activeCustom = customQuestions.filter { it.active }
        if (activeCustom.isNotEmpty()) {
            DataBloomCard {
                SectionHeading(
                    stepBadge = "CUSTOM QUESTIONS",
                    title = "Additional Project Fields",
                    subtitle = "Version-controlled custom questions configured by SART Administrator"
                )
                Spacer(Modifier.height(12.dp))
                activeCustom.forEach { q ->
                    if (q.inputType == "SELECT" && q.options.isNotEmpty()) {
                        SingleChoiceChips(
                            label = q.prompt,
                            options = q.options,
                            selected = customResponses[q.id] ?: "",
                            onSelect = { onCustomResponseChange(q.id, it) },
                            required = q.required
                        )
                    } else {
                        LabeledInputField(
                            label = q.prompt,
                            value = customResponses[q.id] ?: "",
                            onValueChange = { onCustomResponseChange(q.id, it) },
                            required = q.required,
                            keyboardType = if (q.inputType == "NUMBER") KeyboardType.Decimal else KeyboardType.Text
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                }
            }
        }

        DataBloomCard {
            SectionHeading(
                stepBadge = "SECTION 07 • SIGNATURES",
                title = "Respondent & Enumerator Sign-Off",
                subtitle = "Confirm names and capture digital signatures prior to final review"
            )
            Spacer(Modifier.height(14.dp))

            LabeledInputField(
                label = "1. Name of Respondent",
                value = s7.respondentName,
                onValueChange = { onChange(s7.copy(respondentName = it)) },
                required = true,
                tag = "s7_respondent_name"
            )
            Spacer(Modifier.height(10.dp))

            LabeledInputField(
                label = "2. Enumerator Name",
                value = s7.enumeratorName,
                onValueChange = { onChange(s7.copy(enumeratorName = it)) },
                required = true,
                tag = "s7_enumerator_name"
            )
            Spacer(Modifier.height(14.dp))

            DigitalSignaturePad(
                title = "3. Signature (Respondent)",
                serializedStrokes = s7.respondentSignatureData,
                onSignatureChanged = { onChange(s7.copy(respondentSignatureData = it)) }
            )
            Spacer(Modifier.height(14.dp))

            DigitalSignaturePad(
                title = "4. Signature (Enumerator)",
                serializedStrokes = s7.enumeratorSignatureData,
                onSignatureChanged = { onChange(s7.copy(enumeratorSignatureData = it)) }
            )
        }
    }
}

@Composable
fun SurveyReviewStep(
    draft: SurveyDraftState,
    musselCount: Int,
    customQuestions: List<CustomQuestionDef>
) {
    val issues = ValidationEngine.validateFullSubmission(
        consentObtained = draft.consentObtained,
        s1 = draft.section1,
        s2 = draft.section2,
        s3 = draft.section3,
        s4 = draft.section4,
        s7 = draft.section7,
        customQuestions = customQuestions,
        customResponses = draft.customResponses
    )

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        DataBloomCard {
            SectionHeading(
                stepBadge = "FINAL REVIEW",
                title = "Verify Baseline Survey Before Submission",
                subtitle = "Beneficiary ${draft.beneficiary.beneficiaryCode} • Questionnaire v${draft.questionnaireVersion}"
            )
            Spacer(Modifier.height(12.dp))

            ReviewRow("Consent Obtained", if (draft.consentObtained) "Yes (Confirmed)" else "Missing")
            ReviewRow("Sec 01 • Head & Family", "${draft.section1.headName} (${draft.section1.gender}, ${draft.section1.ageOfHead} yrs) • Family: ${draft.section1.totalFamilyMembers}")
            ReviewRow("Sec 01 • Category / Edu", "${draft.section1.socialCategory} / ${draft.section1.educationLevel}")
            ReviewRow("Sec 01 • Identifiers", "Aadhaar: ${ValidationEngine.maskAadhaar(draft.section1.aadhaarNumber).ifBlank { "Not provided" }} | PAN: ${ValidationEngine.maskPan(draft.section1.panNumber).ifBlank { "Not provided" }}")
            ReviewRow("Sec 02 • Income & Land", "${draft.section2.primaryIncomeSource} • ₹${draft.section2.annualHouseholdIncomeInr.ifBlank { "—" }} • Aqua: ${draft.section2.aquacultureLandAcres.ifBlank { "0" }} ac")
            ReviewRow("Sec 03 • Energy & Solar", "${draft.section3.electricitySource} • Pond: ${draft.section3.averagePondDepthFt.ifBlank { "—" }} ft • Floating Solar: ${draft.section3.floatingSolarWillingness}")
            ReviewRow("Sec 04 • Interventions", "${draft.section4.count { it.interestedInAdopting == "Yes" }} of 5 interested in adoption")
            ReviewRow("Sec 05 • Mussel Logs", "$musselCount stage observation(s) linked")
            ReviewRow("Sec 07 • Signatures", "Respondent: ${if (draft.section7.respondentSignatureData.isNotBlank()) "Signed" else "Unsigned"} • Enumerator: ${if (draft.section7.enumeratorSignatureData.isNotBlank()) "Signed" else "Unsigned"}")
        }

        if (issues.isNotEmpty()) {
            ValidationSummaryCard(issues)
        } else {
            DataBloomCard(containerColor = MaterialTheme.colorScheme.secondaryContainer) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                    Text(
                        text = "All required fields and logical validations passed. Ready to submit to SART central database.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }
    }
}

@Composable
private fun ReviewRow(label: String, value: String) {
    Column(modifier = Modifier.padding(vertical = 5.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium)
        HorizontalDivider(
            modifier = Modifier.padding(top = 6.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
        )
    }
}
