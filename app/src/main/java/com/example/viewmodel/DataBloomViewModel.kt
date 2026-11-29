package com.example.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class SubmissionConfirmation(
    val beneficiaryCode: String,
    val surveyCode: String,
    val headName: String,
    val isRevision: Boolean
)

data class SurveyDraftState(
    val beneficiary: Beneficiary,
    val existingSurvey: BaselineSurvey? = null,
    val questionnaireVersion: Long = 1L,
    val consentObtained: Boolean = false,
    val section1: Section1Demographics = Section1Demographics(),
    val section2: Section2IncomeLivelihood = Section2IncomeLivelihood(),
    val section3: Section3EnergyWater = Section3EnergyWater(),
    val section4: List<InterventionResponse> = InterventionResponse.defaultInterventions,
    val section6: Section6Observations = Section6Observations(),
    val section7: Section7Signatures = Section7Signatures(),
    val customResponses: Map<String, String> = emptyMap(),
    val currentStep: Int = 0 // 0=Consent, 1..7=Sections 01..07, 8=Review
)

class DataBloomViewModel(
    private val repository: DataBloomRepository,
    private val currentUserId: String
) : ViewModel() {

    private companion object {
        const val TAG = "DataBloomVM"
        const val STOP_TIMEOUT = 5000L
    }

    init {
        viewModelScope.launch {
            repository.ensureUserProfile()
        }
    }

    val userProfile: StateFlow<UserProfile?> = repository.observeUserProfile(currentUserId)
        .catch { error ->
            val root = unwrapFirestoreError(error)
            Log.w(TAG, "Error observing user profile", root)
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), null)

    val allUsers: StateFlow<List<UserProfile>> = repository.observeAllUsers()
        .catch { error ->
            val root = unwrapFirestoreError(error)
            Log.w(TAG, "Error observing users", root)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    val beneficiariesState: StateFlow<UiState<List<Beneficiary>>> = repository.observeBeneficiaries()
        .map<List<Beneficiary>, UiState<List<Beneficiary>>> { list ->
            UiState.Success(list.sortedByDescending { it.updatedAt?.seconds ?: 0L })
        }
        .catch { error ->
            val root = unwrapFirestoreError(error)
            Log.w(TAG, "Error observing beneficiaries", root)
            emit(UiState.Error(root.message ?: "Failed to load beneficiaries"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), UiState.Loading)

    val surveysState: StateFlow<UiState<List<BaselineSurvey>>> = repository.observeSurveys()
        .map<List<BaselineSurvey>, UiState<List<BaselineSurvey>>> { list ->
            UiState.Success(list.sortedByDescending { it.updatedAt?.seconds ?: 0L })
        }
        .catch { error ->
            val root = unwrapFirestoreError(error)
            Log.w(TAG, "Error observing surveys", root)
            emit(UiState.Error(root.message ?: "Failed to load surveys"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), UiState.Loading)

    val musselObservations: StateFlow<List<MusselObservation>> = repository.observeMusselObservations()
        .map { list -> list.sortedByDescending { it.observationDate } }
        .catch { error ->
            val root = unwrapFirestoreError(error)
            Log.w(TAG, "Error observing mussel observations", root)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    val questionnaireVersions: StateFlow<List<QuestionnaireVersion>> = repository.observeQuestionnaireVersions()
        .map { list -> list.sortedByDescending { it.versionNumber } }
        .catch { error ->
            val root = unwrapFirestoreError(error)
            Log.w(TAG, "Error observing questionnaire versions", root)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    val auditLogs: StateFlow<List<AuditLog>> = repository.observeAuditLogs()
        .map { list -> list.sortedByDescending { it.createdAt?.seconds ?: 0L } }
        .catch { error ->
            val root = unwrapFirestoreError(error)
            Log.w(TAG, "Error observing audit logs", root)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    val analyticsSummary: StateFlow<AnalyticsSummary> = combine(
        beneficiariesState,
        surveysState,
        musselObservations
    ) { benState, surState, obs ->
        val bens = (benState as? UiState.Success)?.data ?: emptyList()
        val surs = (surState as? UiState.Success)?.data ?: emptyList()
        AnalyticsEngine.compute(bens, surs, obs)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), AnalyticsSummary())

    val activeQuestionnaireVersion: StateFlow<QuestionnaireVersion> = questionnaireVersions
        .map { list -> list.firstOrNull { it.active } ?: list.firstOrNull() ?: QuestionnaireVersion() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), QuestionnaireVersion())

    private val _activeSurveyDraft = MutableStateFlow<SurveyDraftState?>(null)
    val activeSurveyDraft: StateFlow<SurveyDraftState?> = _activeSurveyDraft.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _submissionConfirmation = MutableStateFlow<SubmissionConfirmation?>(null)
    val submissionConfirmation: StateFlow<SubmissionConfirmation?> = _submissionConfirmation.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun clearSubmissionConfirmation() {
        _submissionConfirmation.value = null
    }

    fun toggleLanguage() {
        val currentLang = userProfile.value?.languagePreference ?: "en"
        val next = if (currentLang == "en") "as" else "en"
        viewModelScope.launch {
            repository.updateLanguagePreference(next)
                .onSuccess {
                    _statusMessage.value = if (next == "as") "Interface labels switched to Assamese (অসমীয়া)" else "Interface labels switched to English"
                }
        }
    }

    fun registerBeneficiary(
        headName: String,
        gender: String,
        age: Int,
        socialCategory: String,
        village: String,
        block: String,
        district: String,
        phone: String,
        startSurveyImmediately: Boolean = false
    ) {
        val role = userProfile.value?.roleEnum() ?: UserRole.FIELD_ENUMERATOR
        if (!role.canCreateSurveys()) {
            _statusMessage.value = "Your role (${role.label}) has read-only access."
            return
        }
        viewModelScope.launch {
            _isSaving.value = true
            val enumName = userProfile.value?.displayName ?: "Enumerator"
            repository.registerBeneficiary(
                headName = headName,
                gender = gender,
                age = age,
                socialCategory = socialCategory,
                village = village,
                block = block,
                district = district,
                phone = phone,
                enumeratorName = enumName,
                actorRole = role.name
            ).onSuccess { ben ->
                _statusMessage.value = "Registered ${ben.headName} (${ben.beneficiaryCode})"
                if (startSurveyImmediately) {
                    openSurveyForBeneficiary(ben, existingSurvey = null)
                }
            }.onFailure { err ->
                _statusMessage.value = "Registration failed: ${err.localizedMessage ?: "Please retry"}"
            }
            _isSaving.value = false
        }
    }

    fun updateBeneficiaryProfile(
        beneficiary: Beneficiary,
        headName: String,
        gender: String,
        age: Int,
        socialCategory: String,
        village: String,
        block: String,
        district: String,
        phone: String
    ) {
        val role = userProfile.value?.roleEnum() ?: UserRole.FIELD_ENUMERATOR
        if (!role.canEditSubmittedSurveys()) {
            _statusMessage.value = "Permission denied for role: ${role.label}"
            return
        }
        viewModelScope.launch {
            _isSaving.value = true
            repository.updateBeneficiaryProfile(
                beneficiary, headName, gender, age, socialCategory, village, block, district, phone, role.name
            ).onSuccess {
                _statusMessage.value = "Updated profile for ${beneficiary.beneficiaryCode}"
            }.onFailure { err ->
                _statusMessage.value = "Update failed: ${err.localizedMessage ?: "Error"}"
            }
            _isSaving.value = false
        }
    }

    fun openSurveyForBeneficiary(beneficiary: Beneficiary, existingSurvey: BaselineSurvey?) {
        val enumName = userProfile.value?.displayName ?: ""
        val activeVersion = activeQuestionnaireVersion.value
        val draft = if (existingSurvey != null) {
            SurveyDraftState(
                beneficiary = beneficiary,
                existingSurvey = existingSurvey,
                questionnaireVersion = existingSurvey.questionnaireVersion,
                consentObtained = existingSurvey.consentObtained,
                section1 = existingSurvey.parsedSection1().let {
                    if (it.headName.isBlank()) it.copy(headName = beneficiary.headName) else it
                },
                section2 = existingSurvey.parsedSection2(),
                section3 = existingSurvey.parsedSection3(),
                section4 = existingSurvey.parsedSection4(),
                section6 = existingSurvey.parsedSection6(),
                section7 = existingSurvey.parsedSection7().let {
                    it.copy(
                        respondentName = it.respondentName.ifBlank { beneficiary.headName },
                        enumeratorName = it.enumeratorName.ifBlank { enumName }
                    )
                },
                customResponses = existingSurvey.customResponses,
                currentStep = 0
            )
        } else {
            SurveyDraftState(
                beneficiary = beneficiary,
                existingSurvey = null,
                questionnaireVersion = activeVersion.versionNumber,
                consentObtained = false,
                section1 = Section1Demographics(
                    headName = beneficiary.headName,
                    gender = beneficiary.gender,
                    ageOfHead = if (beneficiary.age > 0L) beneficiary.age.toString() else "",
                    socialCategory = beneficiary.socialCategory
                ),
                section2 = Section2IncomeLivelihood(),
                section3 = Section3EnergyWater(),
                section4 = InterventionResponse.defaultInterventions,
                section6 = Section6Observations(),
                section7 = Section7Signatures(
                    respondentName = beneficiary.headName,
                    enumeratorName = enumName
                ),
                customResponses = emptyMap(),
                currentStep = 0
            )
        }
        _activeSurveyDraft.value = draft
    }

    fun updateDraft(transform: (SurveyDraftState) -> SurveyDraftState) {
        _activeSurveyDraft.update { current -> current?.let(transform) }
    }

    fun closeSurveyWizard() {
        _activeSurveyDraft.value = null
    }

    fun saveSurveyDraft(silent: Boolean = false) {
        val draft = _activeSurveyDraft.value ?: return
        val role = userProfile.value?.roleEnum() ?: UserRole.FIELD_ENUMERATOR
        if (!role.canCreateSurveys()) {
            _statusMessage.value = "Read-only role cannot modify surveys."
            return
        }
        viewModelScope.launch {
            _isSaving.value = true
            repository.saveSurvey(
                existingSurvey = draft.existingSurvey,
                beneficiary = draft.beneficiary,
                questionnaireVersion = draft.questionnaireVersion,
                submitFinal = false,
                consentObtained = draft.consentObtained,
                section1 = draft.section1,
                section2 = draft.section2,
                section3 = draft.section3,
                section4 = draft.section4,
                section6 = draft.section6,
                section7 = draft.section7,
                customResponses = draft.customResponses,
                actorRole = role.name
            ).onSuccess { (docId, code) ->
                _activeSurveyDraft.update { cur ->
                    cur?.copy(
                        existingSurvey = (cur.existingSurvey ?: BaselineSurvey()).copy(
                            id = docId,
                            surveyCode = code,
                            beneficiaryId = cur.beneficiary.id,
                            beneficiaryCode = cur.beneficiary.beneficiaryCode,
                            questionnaireVersion = cur.questionnaireVersion,
                            status = cur.existingSurvey?.status ?: "DRAFT"
                        )
                    )
                }
                if (!silent) {
                    _statusMessage.value = "Draft saved ($code)"
                }
            }.onFailure { err ->
                if (!silent) {
                    _statusMessage.value = "Save draft failed: ${err.localizedMessage ?: "Retry"}"
                }
            }
            _isSaving.value = false
        }
    }

    fun submitActiveSurvey() {
        val draft = _activeSurveyDraft.value ?: return
        val role = userProfile.value?.roleEnum() ?: UserRole.FIELD_ENUMERATOR
        if (!role.canCreateSurveys()) {
            _statusMessage.value = "Your role (${role.label}) does not have submission permission."
            return
        }
        val activeQs = activeQuestionnaireVersion.value.parsedCustomQuestions()
        val issues = ValidationEngine.validateFullSubmission(
            consentObtained = draft.consentObtained,
            s1 = draft.section1,
            s2 = draft.section2,
            s3 = draft.section3,
            s4 = draft.section4,
            s7 = draft.section7,
            customQuestions = activeQs,
            customResponses = draft.customResponses
        )
        if (issues.isNotEmpty()) {
            _statusMessage.value = "${issues.size} validation issue(s): ${issues.first().message}"
            return
        }
        viewModelScope.launch {
            _isSaving.value = true
            val wasSubmitted = draft.existingSurvey?.status == "SUBMITTED"
            repository.saveSurvey(
                existingSurvey = draft.existingSurvey,
                beneficiary = draft.beneficiary,
                questionnaireVersion = draft.questionnaireVersion,
                submitFinal = true,
                consentObtained = draft.consentObtained,
                section1 = draft.section1,
                section2 = draft.section2,
                section3 = draft.section3,
                section4 = draft.section4,
                section6 = draft.section6,
                section7 = draft.section7,
                customResponses = draft.customResponses,
                actorRole = role.name
            ).onSuccess { (_, surveyCode) ->
                _submissionConfirmation.value = SubmissionConfirmation(
                    beneficiaryCode = draft.beneficiary.beneficiaryCode,
                    surveyCode = surveyCode,
                    headName = draft.section1.headName.ifBlank { draft.beneficiary.headName },
                    isRevision = wasSubmitted
                )
                _activeSurveyDraft.value = null
            }.onFailure { err ->
                _statusMessage.value = "Submission failed: ${err.localizedMessage ?: "Please retry"}"
            }
            _isSaving.value = false
        }
    }

    fun saveMusselObservation(obs: MusselObservation) {
        val role = userProfile.value?.roleEnum() ?: UserRole.FIELD_ENUMERATOR
        if (!role.canRecordMusselData()) {
            _statusMessage.value = "Your role (${role.label}) cannot modify mussel monitoring records."
            return
        }
        val issues = ValidationEngine.validateMusselObservation(obs)
        if (issues.isNotEmpty()) {
            _statusMessage.value = issues.first().message
            return
        }
        viewModelScope.launch {
            _isSaving.value = true
            repository.saveMusselObservation(obs, role.name)
                .onSuccess {
                    _statusMessage.value = "Saved ${obs.stageEnum().displayName} observation (${obs.observationDate})"
                }
                .onFailure { err ->
                    _statusMessage.value = "Failed to save observation: ${err.localizedMessage ?: "Error"}"
                }
            _isSaving.value = false
        }
    }

    fun deleteMusselObservation(observationId: String) {
        val role = userProfile.value?.roleEnum() ?: UserRole.FIELD_ENUMERATOR
        if (!role.canRecordMusselData()) return
        viewModelScope.launch {
            repository.deleteMusselObservation(observationId)
                .onSuccess { _statusMessage.value = "Mussel observation removed" }
                .onFailure { err -> _statusMessage.value = "Delete failed: ${err.localizedMessage}" }
        }
    }

    fun updateUserRole(targetUid: String, newRole: UserRole) {
        val role = userProfile.value?.roleEnum() ?: UserRole.FIELD_ENUMERATOR
        if (!role.canManageUsers()) {
            _statusMessage.value = "Only Administrators can manage user roles."
            return
        }
        viewModelScope.launch {
            repository.updateUserRole(targetUid, newRole, role.name)
                .onSuccess { _statusMessage.value = "Updated role to ${newRole.label}" }
                .onFailure { err -> _statusMessage.value = "Role update failed: ${err.localizedMessage}" }
        }
    }

    fun publishNewQuestionnaireVersion(
        title: String,
        customQuestions: List<CustomQuestionDef>,
        disabledFieldIds: List<String>,
        requiredOverrides: Map<String, Boolean>,
        notes: String
    ) {
        val role = userProfile.value?.roleEnum() ?: UserRole.FIELD_ENUMERATOR
        if (!role.canManageQuestionnaire()) {
            _statusMessage.value = "Only Administrators can modify questionnaire versions."
            return
        }
        viewModelScope.launch {
            _isSaving.value = true
            val existing = questionnaireVersions.value
            val nextVer = (existing.maxOfOrNull { it.versionNumber } ?: 1L) + 1L
            val activeIds = existing.filter { it.active && it.id.isNotBlank() }.map { it.id }
            repository.publishQuestionnaireVersion(
                nextVersionNumber = nextVer,
                title = title,
                customQuestions = customQuestions,
                disabledFieldIds = disabledFieldIds,
                requiredOverrides = requiredOverrides,
                notes = notes,
                previousActiveVersionIds = activeIds,
                actorRole = role.name
            ).onSuccess {
                _statusMessage.value = "Published Questionnaire v$nextVer (previous surveys retain original schema)"
            }.onFailure { err ->
                _statusMessage.value = "Version publish failed: ${err.localizedMessage}"
            }
            _isSaving.value = false
        }
    }

    fun exportReport(
        context: Context,
        category: ReportCategory,
        format: ExportFormat,
        selectedBeneficiary: Beneficiary? = null
    ) {
        val bens = (beneficiariesState.value as? UiState.Success)?.data ?: emptyList()
        val surs = (surveysState.value as? UiState.Success)?.data ?: emptyList()
        val obs = musselObservations.value
        val stats = analyticsSummary.value
        val role = userProfile.value?.role ?: UserRole.FIELD_ENUMERATOR.name

        viewModelScope.launch {
            val result = ReportExporter.generateAndShareReport(
                context = context,
                category = category,
                format = format,
                beneficiaries = bens,
                surveys = surs,
                musselObs = obs,
                analytics = stats,
                selectedBeneficiary = selectedBeneficiary
            )
            result.onSuccess {
                _statusMessage.value = "Generated ${format.label}: ${category.title}"
                try {
                    repository.logAuditEvent(
                        actorRole = role,
                        action = "REPORT_EXPORTED",
                        targetType = "REPORT",
                        targetId = category.name,
                        summary = "Exported ${category.title} as ${format.label}"
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                }
            }.onFailure { err ->
                _statusMessage.value = "Export failed: ${err.localizedMessage ?: "Unable to export"}"
            }
        }
    }
}
