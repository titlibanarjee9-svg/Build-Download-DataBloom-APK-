package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Calendar
import java.util.UUID

class DataBloomRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    companion object {
        const val BOOTSTRAPPED_ADMIN_EMAIL = "titlibanarjee9@gmail.com"
    }

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun isBootstrappedAdminSession(): Boolean {
        val user = auth.currentUser ?: return false
        return user.email.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true) && user.isEmailVerified
    }

    // Ensure user profile exists on sign-in with zero self-escalation risk
    suspend fun ensureUserProfile(): Result<UserProfile> {
        val user = auth.currentUser
            ?: return Result.failure(IllegalStateException("Not authenticated"))
        val path = "users/${user.uid}"
        return try {
            val docRef = db.collection("users").document(user.uid)
            val snap = docRef.get().await()
            if (snap.exists()) {
                val existing = snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                Result.success(existing ?: UserProfile(id = user.uid, userId = user.uid))
            } else {
                val initialRole = if (isBootstrappedAdminSession()) {
                    UserRole.ADMINISTRATOR.name
                } else {
                    UserRole.FIELD_ENUMERATOR.name
                }
                val displayName = user.displayName?.takeIf { it.isNotBlank() }
                    ?: user.email?.substringBefore("@")
                    ?: "SART Member"
                val payload = mapOf(
                    "userId" to user.uid,
                    "displayName" to displayName.take(120),
                    "email" to (user.email ?: "user@iitg.ac.in").take(200),
                    "role" to initialRole,
                    "designation" to "SART, IIT Guwahati",
                    "languagePreference" to "en",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                Result.success(
                    UserProfile(
                        id = user.uid,
                        userId = user.uid,
                        displayName = displayName,
                        email = user.email ?: "",
                        role = initialRole,
                        designation = "SART, IIT Guwahati",
                        languagePreference = "en"
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val root = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(root, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeAllUsers(): Flow<List<UserProfile>> = flow {
        val uid = requireUserId()
        val path = "users"
        val query = if (isBootstrappedAdminSession()) {
            db.collection(path)
        } else {
            db.collection(path).whereEqualTo("userId", uid)
        }
        emitAll(
            query.snapshots()
                .map { snap -> snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val root = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) handleFirestoreError(root, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeBeneficiaries(): Flow<List<Beneficiary>> = flow {
        val uid = requireUserId()
        val path = "beneficiaries"
        val query = if (isBootstrappedAdminSession()) {
            db.collection(path)
        } else {
            db.collection(path).whereEqualTo("userId", uid)
        }
        emitAll(
            query.snapshots()
                .map { snap -> snap.toObjects(Beneficiary::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val root = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) handleFirestoreError(root, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeSurveys(): Flow<List<BaselineSurvey>> = flow {
        val uid = requireUserId()
        val path = "surveys"
        val query = if (isBootstrappedAdminSession()) {
            db.collection(path)
        } else {
            db.collection(path).whereEqualTo("userId", uid)
        }
        emitAll(
            query.snapshots()
                .map { snap -> snap.toObjects(BaselineSurvey::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val root = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) handleFirestoreError(root, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeMusselObservations(): Flow<List<MusselObservation>> = flow {
        val uid = requireUserId()
        val path = "mussel_observations"
        val query = if (isBootstrappedAdminSession()) {
            db.collection(path)
        } else {
            db.collection(path).whereEqualTo("userId", uid)
        }
        emitAll(
            query.snapshots()
                .map { snap -> snap.toObjects(MusselObservation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val root = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) handleFirestoreError(root, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeQuestionnaireVersions(): Flow<List<QuestionnaireVersion>> = flow {
        val uid = requireUserId()
        val path = "questionnaire_versions"
        val query = if (isBootstrappedAdminSession()) {
            db.collection(path)
        } else {
            db.collection(path).whereEqualTo("userId", uid)
        }
        emitAll(
            query.snapshots()
                .map { snap -> snap.toObjects(QuestionnaireVersion::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val root = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) handleFirestoreError(root, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeAuditLogs(): Flow<List<AuditLog>> = flow {
        val uid = requireUserId()
        val path = "audit_logs"
        val query = if (isBootstrappedAdminSession()) {
            db.collection(path)
        } else {
            db.collection(path).whereEqualTo("userId", uid)
        }
        emitAll(
            query.snapshots()
                .map { snap -> snap.toObjects(AuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val root = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) handleFirestoreError(root, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun updateLanguagePreference(lang: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val safeLang = if (lang == "as") "as" else "en"
            db.collection("users").document(uid).update(
                mapOf(
                    "languagePreference" to safeLang,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserRole(targetUid: String, newRole: UserRole, actorRole: String): Result<Unit> {
        val path = "users/$targetUid"
        return try {
            requireUserId()
            db.collection("users").document(targetUid).update(
                mapOf(
                    "role" to newRole.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAuditEvent(
                actorRole = actorRole,
                action = "ROLE_UPDATED",
                targetType = "USER",
                targetId = targetUid,
                summary = "Updated user role to ${newRole.label}"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun registerBeneficiary(
        headName: String,
        gender: String,
        age: Int,
        socialCategory: String,
        village: String,
        block: String,
        district: String,
        phone: String,
        enumeratorName: String,
        actorRole: String
    ): Result<Beneficiary> {
        val docRef = db.collection("beneficiaries").document()
        val path = docRef.path
        return try {
            val uid = requireUserId()
            val year = Calendar.getInstance().get(Calendar.YEAR)
            val suffix = UUID.randomUUID().toString().take(4).uppercase()
            val code = "DB-SART-$year-$suffix"
            val payload = mapOf(
                "userId" to uid,
                "beneficiaryCode" to code,
                "headName" to headName.trim().take(120),
                "gender" to gender,
                "age" to age.coerceIn(0, 120).toLong(),
                "socialCategory" to socialCategory,
                "village" to village.trim().take(120),
                "block" to block.trim().take(120),
                "district" to district.trim().take(120),
                "phone" to phone.trim().take(24),
                "surveyStatus" to "PENDING",
                "latestSurveyId" to "",
                "enumeratorName" to enumeratorName.trim().take(120),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            logAuditEvent(
                actorRole = actorRole,
                action = "BENEFICIARY_CREATED",
                targetType = "BENEFICIARY",
                targetId = code,
                summary = "Registered beneficiary ${headName.trim()} ($code) in ${village.trim()}"
            )
            Result.success(
                Beneficiary(
                    id = docRef.id,
                    userId = uid,
                    beneficiaryCode = code,
                    headName = headName.trim(),
                    gender = gender,
                    age = age.toLong(),
                    socialCategory = socialCategory,
                    village = village.trim(),
                    block = block.trim(),
                    district = district.trim(),
                    phone = phone.trim(),
                    surveyStatus = "PENDING",
                    enumeratorName = enumeratorName.trim()
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateBeneficiaryProfile(
        beneficiary: Beneficiary,
        headName: String,
        gender: String,
        age: Int,
        socialCategory: String,
        village: String,
        block: String,
        district: String,
        phone: String,
        actorRole: String
    ): Result<Unit> {
        val path = "beneficiaries/${beneficiary.id}"
        return try {
            requireUserId()
            require(beneficiary.id.isNotBlank())
            db.collection("beneficiaries").document(beneficiary.id).update(
                mapOf(
                    "headName" to headName.trim().take(120),
                    "gender" to gender,
                    "age" to age.coerceIn(0, 120).toLong(),
                    "socialCategory" to socialCategory,
                    "village" to village.trim().take(120),
                    "block" to block.trim().take(120),
                    "district" to district.trim().take(120),
                    "phone" to phone.trim().take(24),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAuditEvent(
                actorRole = actorRole,
                action = "BENEFICIARY_EDITED",
                targetType = "BENEFICIARY",
                targetId = beneficiary.beneficiaryCode,
                summary = "Updated beneficiary profile for ${headName.trim()} (${beneficiary.beneficiaryCode})"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveSurvey(
        existingSurvey: BaselineSurvey?,
        beneficiary: Beneficiary,
        questionnaireVersion: Long,
        submitFinal: Boolean,
        consentObtained: Boolean,
        section1: Section1Demographics,
        section2: Section2IncomeLivelihood,
        section3: Section3EnergyWater,
        section4: List<InterventionResponse>,
        section6: Section6Observations,
        section7: Section7Signatures,
        customResponses: Map<String, String>,
        actorRole: String
    ): Result<Pair<String, String>> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val isNew = existingSurvey == null || existingSurvey.id.isBlank()
        val docRef = if (isNew) {
            db.collection("surveys").document()
        } else {
            db.collection("surveys").document(existingSurvey!!.id)
        }
        val path = docRef.path
        return try {
            val year = Calendar.getInstance().get(Calendar.YEAR)
            val surveyCode = existingSurvey?.surveyCode?.takeIf { it.isNotBlank() }
                ?: "SUR-$year-${UUID.randomUUID().toString().take(4).uppercase()}"
            val targetStatus = if (submitFinal) "SUBMITTED" else (existingSurvey?.status ?: "DRAFT")
            val wasAlreadySubmitted = existingSurvey?.status == "SUBMITTED"
            val nextEditCount = if (wasAlreadySubmitted) existingSurvey!!.editCount + 1L else (existingSurvey?.editCount ?: 0L)

            val resolvedHeadName = section1.headName.trim().ifBlank { beneficiary.headName }.take(120)
            val resolvedVillage = beneficiary.village.trim().ifBlank { "Guwahati" }.take(120)
            val resolvedDistrict = beneficiary.district.trim().take(120)

            if (isNew) {
                val payload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "beneficiaryId" to beneficiary.id,
                    "beneficiaryCode" to beneficiary.beneficiaryCode,
                    "surveyCode" to surveyCode,
                    "questionnaireVersion" to questionnaireVersion,
                    "status" to targetStatus,
                    "consentObtained" to consentObtained,
                    "village" to resolvedVillage,
                    "district" to resolvedDistrict,
                    "headName" to resolvedHeadName,
                    "respondentName" to section7.respondentName.trim().take(120),
                    "enumeratorName" to section7.enumeratorName.trim().take(120),
                    "section1" to section1.toFirestoreMap(),
                    "section2" to section2.toFirestoreMap(),
                    "section3" to section3.toFirestoreMap(),
                    "section4" to section4.map { it.toFirestoreMap() },
                    "section6" to section6.toFirestoreMap(),
                    "section7" to section7.toFirestoreMap(),
                    "customResponses" to customResponses,
                    "editCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (submitFinal) {
                    payload["submittedAt"] = FieldValue.serverTimestamp()
                }
                docRef.set(payload).await()
            } else {
                val updatePayload = mutableMapOf<String, Any>(
                    "consentObtained" to consentObtained,
                    "village" to resolvedVillage,
                    "district" to resolvedDistrict,
                    "headName" to resolvedHeadName,
                    "respondentName" to section7.respondentName.trim().take(120),
                    "enumeratorName" to section7.enumeratorName.trim().take(120),
                    "section1" to section1.toFirestoreMap(),
                    "section2" to section2.toFirestoreMap(),
                    "section3" to section3.toFirestoreMap(),
                    "section4" to section4.map { it.toFirestoreMap() },
                    "section6" to section6.toFirestoreMap(),
                    "section7" to section7.toFirestoreMap(),
                    "customResponses" to customResponses,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!wasAlreadySubmitted) {
                    updatePayload["status"] = targetStatus
                    if (submitFinal) {
                        updatePayload["submittedAt"] = FieldValue.serverTimestamp()
                    }
                } else {
                    updatePayload["editCount"] = nextEditCount
                }
                docRef.update(updatePayload).await()
            }

            // Sync beneficiary status & demographic summary
            val updatedAge = ValidationEngine.parseNonNegativeInt(section1.ageOfHead)?.coerceIn(0, 120)?.toLong()
                ?: beneficiary.age
            db.collection("beneficiaries").document(beneficiary.id).update(
                mapOf(
                    "headName" to resolvedHeadName,
                    "gender" to section1.gender.ifBlank { beneficiary.gender },
                    "age" to updatedAge,
                    "socialCategory" to section1.socialCategory.ifBlank { beneficiary.socialCategory },
                    "surveyStatus" to targetStatus,
                    "latestSurveyId" to docRef.id,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            if (submitFinal || wasAlreadySubmitted) {
                logAuditEvent(
                    actorRole = actorRole,
                    action = if (wasAlreadySubmitted) "SURVEY_EDITED" else "SURVEY_SUBMITTED",
                    targetType = "SURVEY",
                    targetId = surveyCode,
                    summary = if (wasAlreadySubmitted) {
                        "Edited submitted survey $surveyCode (revision #$nextEditCount) for ${beneficiary.beneficiaryCode}"
                    } else {
                        "Submitted baseline survey $surveyCode for ${beneficiary.beneficiaryCode} ($resolvedHeadName)"
                    }
                )
            }
            Result.success(docRef.id to surveyCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveMusselObservation(
        observation: MusselObservation,
        actorRole: String
    ): Result<String> {
        val isNew = observation.id.isBlank()
        val docRef = if (isNew) {
            db.collection("mussel_observations").document()
        } else {
            db.collection("mussel_observations").document(observation.id)
        }
        val path = docRef.path
        return try {
            val uid = requireUserId()
            if (isNew) {
                val payload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "beneficiaryId" to observation.beneficiaryId,
                    "surveyId" to observation.surveyId,
                    "beneficiaryName" to observation.beneficiaryName.trim().take(120),
                    "village" to observation.village.trim().take(120),
                    "stage" to observation.stage,
                    "cultureActivity" to observation.cultureActivity.trim().take(160),
                    "observationDate" to observation.observationDate.trim().take(32),
                    "cultureCycle" to observation.cultureCycle.trim().ifBlank { "Cycle 1" }.take(64),
                    "year" to observation.year,
                    "stockingDensity" to observation.stockingDensity.coerceAtLeast(0.0),
                    "numberAvailable" to observation.numberAvailable.coerceAtLeast(0L),
                    "initialCohortCount" to observation.initialCohortCount.coerceAtLeast(0L),
                    "averageLengthMm" to observation.averageLengthMm.coerceAtLeast(0.0),
                    "averageWeightG" to observation.averageWeightG.coerceAtLeast(0.0),
                    "mortalityCount" to observation.mortalityCount.coerceAtLeast(0L),
                    "healthStatus" to observation.healthStatus.trim().ifBlank { "Healthy" }.take(120),
                    "remarks" to observation.remarks.trim().take(500),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "surveyId" to observation.surveyId,
                        "beneficiaryName" to observation.beneficiaryName.trim().take(120),
                        "village" to observation.village.trim().take(120),
                        "stage" to observation.stage,
                        "cultureActivity" to observation.cultureActivity.trim().take(160),
                        "observationDate" to observation.observationDate.trim().take(32),
                        "cultureCycle" to observation.cultureCycle.trim().ifBlank { "Cycle 1" }.take(64),
                        "year" to observation.year,
                        "stockingDensity" to observation.stockingDensity.coerceAtLeast(0.0),
                        "numberAvailable" to observation.numberAvailable.coerceAtLeast(0L),
                        "initialCohortCount" to observation.initialCohortCount.coerceAtLeast(0L),
                        "averageLengthMm" to observation.averageLengthMm.coerceAtLeast(0.0),
                        "averageWeightG" to observation.averageWeightG.coerceAtLeast(0.0),
                        "mortalityCount" to observation.mortalityCount.coerceAtLeast(0L),
                        "healthStatus" to observation.healthStatus.trim().ifBlank { "Healthy" }.take(120),
                        "remarks" to observation.remarks.trim().take(500),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            logAuditEvent(
                actorRole = actorRole,
                action = "MUSSEL_RECORDED",
                targetType = "MUSSEL_OBSERVATION",
                targetId = docRef.id,
                summary = "Recorded ${observation.stageEnum().displayName} observation (${observation.observationDate}) for ${observation.beneficiaryName}"
            )
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMusselObservation(observationId: String): Result<Unit> {
        val path = "mussel_observations/$observationId"
        return try {
            requireUserId()
            db.collection("mussel_observations").document(observationId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun publishQuestionnaireVersion(
        nextVersionNumber: Long,
        title: String,
        customQuestions: List<CustomQuestionDef>,
        disabledFieldIds: List<String>,
        requiredOverrides: Map<String, Boolean>,
        notes: String,
        previousActiveVersionIds: List<String>,
        actorRole: String
    ): Result<Unit> {
        val docRef = db.collection("questionnaire_versions").document("v$nextVersionNumber")
        val path = docRef.path
        return try {
            val uid = requireUserId()
            // Deactivate prior versions so previous surveys keep referencing their archived version
            previousActiveVersionIds.forEach { prevId ->
                db.collection("questionnaire_versions").document(prevId).update(
                    mapOf("active" to false, "updatedAt" to FieldValue.serverTimestamp())
                ).await()
            }
            val payload = mapOf(
                "userId" to uid,
                "versionNumber" to nextVersionNumber,
                "title" to title.trim().take(120),
                "active" to true,
                "customQuestions" to customQuestions.map { it.toMap() },
                "disabledFieldIds" to disabledFieldIds.take(100),
                "requiredFieldOverrides" to requiredOverrides,
                "notes" to notes.trim().take(500),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            logAuditEvent(
                actorRole = actorRole,
                action = "QUESTIONNAIRE_UPDATED",
                targetType = "QUESTIONNAIRE_VERSION",
                targetId = "v$nextVersionNumber",
                summary = "Published questionnaire v$nextVersionNumber: ${title.trim()}"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun logAuditEvent(
        actorRole: String,
        action: String,
        targetType: String,
        targetId: String,
        summary: String
    ): Result<Unit> {
        val docRef = db.collection("audit_logs").document()
        val path = docRef.path
        return try {
            val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not authenticated"))
            val payload = mapOf(
                "userId" to user.uid,
                "actorEmail" to (user.email ?: "user@iitg.ac.in").take(200),
                "actorRole" to actorRole.ifBlank { UserRole.FIELD_ENUMERATOR.name }.take(64),
                "action" to action.take(64),
                "targetType" to targetType.take(64),
                "targetId" to targetId.take(128),
                "summary" to summary.take(500),
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }
}
