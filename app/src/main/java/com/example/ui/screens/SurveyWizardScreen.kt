package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.viewmodel.SurveyDraftState

private val StepLabels = listOf(
    "Consent",
    "01 Demo",
    "02 Income",
    "03 Energy",
    "04 Interv.",
    "05 Mussel",
    "06 Notes",
    "07 Sign",
    "Review"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SurveyWizardScreen(
    draft: SurveyDraftState,
    userRole: UserRole,
    musselObservations: List<MusselObservation>,
    activeCustomQuestions: List<CustomQuestionDef>,
    isSaving: Boolean,
    onUpdateDraft: ((SurveyDraftState) -> SurveyDraftState) -> Unit,
    onSaveDraft: (Boolean) -> Unit,
    onSubmit: () -> Unit,
    onAddMusselObservation: (MusselObservation) -> Unit,
    onDeleteMusselObservation: (String) -> Unit,
    onClose: () -> Unit
) {
    val benMussels = musselObservations.filter { it.beneficiaryId == draft.beneficiary.id }

    BackHandler {
        if (draft.currentStep > 0) {
            onUpdateDraft { it.copy(currentStep = it.currentStep - 1) }
        } else {
            onClose()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            Column(modifier = Modifier.background(MaterialTheme.colorScheme.surface)) {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = draft.beneficiary.headName,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "${draft.beneficiary.beneficiaryCode} • Step ${draft.currentStep + 1} of ${StepLabels.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onClose, modifier = Modifier.testTag("close_survey_wizard")) {
                            Icon(Icons.Outlined.Close, contentDescription = "Close survey")
                        }
                    },
                    actions = {
                        if (userRole.canCreateSurveys()) {
                            TextButton(
                                onClick = { onSaveDraft(false) },
                                enabled = !isSaving,
                                modifier = Modifier.testTag("save_draft_button")
                            ) {
                                Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Save Draft")
                            }
                        }
                    }
                )
                LinearProgressIndicator(
                    progress = { (draft.currentStep + 1).toFloat() / StepLabels.size.toFloat() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp),
                    color = MaterialTheme.colorScheme.secondary
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    itemsIndexed(StepLabels) { index, label ->
                        FilterChip(
                            selected = draft.currentStep == index,
                            onClick = { onUpdateDraft { it.copy(currentStep = index) } },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("step_tab_$index")
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            if (draft.currentStep > 0) {
                                onUpdateDraft { it.copy(currentStep = it.currentStep - 1) }
                            } else {
                                onClose()
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("wizard_prev_button")
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (draft.currentStep == 0) "Exit" else "Previous")
                    }

                    if (draft.currentStep < StepLabels.lastIndex) {
                        Button(
                            onClick = {
                                if (draft.currentStep > 0 && draft.existingSurvey?.status != "SUBMITTED" && userRole.canCreateSurveys()) {
                                    onSaveDraft(true) // Automatic background draft persistence
                                }
                                onUpdateDraft { it.copy(currentStep = (it.currentStep + 1).coerceAtMost(StepLabels.lastIndex)) }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("wizard_next_button")
                        ) {
                            Text("Next")
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    } else {
                        Button(
                            onClick = onSubmit,
                            enabled = !isSaving && userRole.canCreateSurveys(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                            modifier = Modifier.testTag("wizard_submit_button")
                        ) {
                            if (isSaving) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = MaterialTheme.colorScheme.onSecondary,
                                    strokeWidth = 2.dp
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Submitting...")
                            } else {
                                Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (draft.existingSurvey?.status == "SUBMITTED") "Save Revision" else "Submit Survey")
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                when (draft.currentStep) {
                    0 -> SurveyConsentStep(
                        beneficiary = draft.beneficiary,
                        consentObtained = draft.consentObtained,
                        onConsentChange = { checked -> onUpdateDraft { it.copy(consentObtained = checked) } }
                    )
                    1 -> SurveySection1Form(
                        s1 = draft.section1,
                        canRevealSensitive = userRole.canViewSensitiveIds(),
                        onChange = { s1 -> onUpdateDraft { it.copy(section1 = s1) } }
                    )
                    2 -> SurveySection2Form(
                        s2 = draft.section2,
                        onChange = { s2 -> onUpdateDraft { it.copy(section2 = s2) } }
                    )
                    3 -> SurveySection3Form(
                        s3 = draft.section3,
                        onChange = { s3 -> onUpdateDraft { it.copy(section3 = s3) } }
                    )
                    4 -> SurveySection4Form(
                        interventions = draft.section4,
                        onChange = { list -> onUpdateDraft { it.copy(section4 = list) } }
                    )
                    5 -> SurveySection5MusselForm(
                        beneficiary = draft.beneficiary,
                        surveyId = draft.existingSurvey?.id ?: "",
                        observations = benMussels,
                        onAddObservation = onAddMusselObservation,
                        onDeleteObservation = onDeleteMusselObservation
                    )
                    6 -> SurveySection6Form(
                        s6 = draft.section6,
                        onChange = { s6 -> onUpdateDraft { it.copy(section6 = s6) } }
                    )
                    7 -> SurveySection7Form(
                        s7 = draft.section7,
                        customQuestions = activeCustomQuestions,
                        customResponses = draft.customResponses,
                        onChange = { s7 -> onUpdateDraft { it.copy(section7 = s7) } },
                        onCustomResponseChange = { qId, ans ->
                            onUpdateDraft { it.copy(customResponses = it.customResponses + (qId to ans)) }
                        }
                    )
                    else -> SurveyReviewStep(
                        draft = draft,
                        musselCount = benMussels.size,
                        customQuestions = activeCustomQuestions
                    )
                }
            }
        }
    }
}
