package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.MonoFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun BeneficiariesScreen(
    userRole: UserRole,
    beneficiaries: List<Beneficiary>,
    surveys: List<BaselineSurvey>,
    musselObservations: List<MusselObservation>,
    openRegisterInitially: Boolean = false,
    onConsumeRegisterTrigger: () -> Unit = {},
    onRegisterBeneficiary: (String, String, Int, String, String, String, String, String, Boolean) -> Unit,
    onUpdateBeneficiary: (Beneficiary, String, String, Int, String, String, String, String, String) -> Unit,
    onOpenSurvey: (Beneficiary, BaselineSurvey?) -> Unit,
    onAddMusselObservation: (MusselObservation) -> Unit,
    onExportIndividualReport: (Beneficiary, ExportFormat) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("ALL") }
    var selectedVillage by remember { mutableStateOf("ALL") }
    var sortNewestFirst by remember { mutableStateOf(true) }

    var showRegisterDialog by remember { mutableStateOf(false) }
    var editingBeneficiary by remember { mutableStateOf<Beneficiary?>(null) }
    var quickMusselBeneficiary by remember { mutableStateOf<Beneficiary?>(null) }
    var exportingBeneficiary by remember { mutableStateOf<Beneficiary?>(null) }

    LaunchedEffect(openRegisterInitially) {
        if (openRegisterInitially) {
            showRegisterDialog = true
            onConsumeRegisterTrigger()
        }
    }

    val villages = remember(beneficiaries) {
        listOf("ALL") + beneficiaries.map { it.village.trim() }.filter { it.isNotBlank() }.distinct().sorted()
    }

    val filtered = remember(beneficiaries, searchQuery, statusFilter, selectedVillage, sortNewestFirst) {
        beneficiaries.filter { ben ->
            val q = searchQuery.trim().lowercase()
            val matchesSearch = q.isEmpty() ||
                ben.headName.lowercase().contains(q) ||
                ben.beneficiaryCode.lowercase().contains(q) ||
                ben.village.lowercase().contains(q) ||
                ben.district.lowercase().contains(q)
            val matchesStatus = statusFilter == "ALL" || ben.surveyStatus.equals(statusFilter, ignoreCase = true)
            val matchesVillage = selectedVillage == "ALL" || ben.village.equals(selectedVillage, ignoreCase = true)
            matchesSearch && matchesStatus && matchesVillage
        }.let { list ->
            if (sortNewestFirst) list.sortedByDescending { it.updatedAt?.seconds ?: 0L }
            else list.sortedBy { it.updatedAt?.seconds ?: 0L }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Beneficiary Directory", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            text = "${filtered.size} of ${beneficiaries.size} registered households",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FilterChip(
                        selected = !sortNewestFirst,
                        onClick = { sortNewestFirst = !sortNewestFirst },
                        label = { Text(if (sortNewestFirst) "Newest" else "Oldest") },
                        leadingIcon = { Icon(Icons.Outlined.SwapVert, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                }
            }

            // Search Input
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search name, Beneficiary ID, or village...") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = "Search") },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("beneficiary_search_input")
                )
            }

            // Status & Village Filter Chips
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf("ALL" to "All", "SUBMITTED" to "Submitted", "DRAFT" to "Drafts", "PENDING" to "Pending")) { (code, label) ->
                            FilterChip(
                                selected = statusFilter == code,
                                onClick = { statusFilter = code },
                                label = { Text(label) }
                            )
                        }
                    }
                    if (villages.size > 1) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(villages) { v ->
                                AssistChip(
                                    onClick = { selectedVillage = v },
                                    label = { Text(if (v == "ALL") "All Villages" else v) },
                                    colors = AssistChipDefaults.assistChipColors(
                                        containerColor = if (selectedVillage == v) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                                    )
                                )
                            }
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateBanner(
                        icon = Icons.Outlined.PersonSearch,
                        title = if (beneficiaries.isEmpty()) "No Beneficiaries Registered" else "No Matching Profiles",
                        message = if (beneficiaries.isEmpty()) {
                            "Tap Register Beneficiary to create a household profile and assign a unique DataBloom ID."
                        } else {
                            "Try clearing your search or village filter."
                        },
                        actionLabel = if (beneficiaries.isEmpty() && userRole.canCreateSurveys()) "Register Beneficiary" else null,
                        onAction = if (beneficiaries.isEmpty() && userRole.canCreateSurveys()) {
                            { showRegisterDialog = true }
                        } else null
                    )
                }
            } else {
                items(filtered, key = { it.id.ifBlank { it.beneficiaryCode } }) { ben ->
                    val linkedSurvey = surveys.firstOrNull { it.beneficiaryId == ben.id }
                    val benMussels = musselObservations.filter { it.beneficiaryId == ben.id }
                    val dateFmt = SimpleDateFormat("dd MMM yyyy", Locale.US)
                    val updatedDate = (ben.updatedAt ?: ben.createdAt)?.toDate() ?: Date()

                    DataBloomCard(contentPadding = PaddingValues(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = ben.beneficiaryCode,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = ben.headName,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${ben.village}, ${ben.district} • ${ben.gender.ifBlank { "—" }} • ${if (ben.age > 0) "${ben.age} yrs" else "Age N/A"} • ${ben.socialCategory.ifBlank { "Cat N/A" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusBadge(ben.surveyStatus)
                        }

                        Spacer(Modifier.height(10.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = linkedSurvey?.let { "Survey ${it.surveyCode} (Edits: ${it.editCount})" } ?: "No baseline survey yet",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${benMussels.size} mussel logs • ${dateFmt.format(updatedDate)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onOpenSurvey(ben, linkedSurvey) },
                                enabled = userRole.canCreateSurveys() || linkedSurvey != null,
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("open_survey_${ben.beneficiaryCode}")
                            ) {
                                Icon(Icons.AutoMirrored.Outlined.Assignment, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = when (ben.surveyStatus) {
                                        "SUBMITTED" -> if (userRole.canEditSubmittedSurveys()) "Review / Edit" else "View Survey"
                                        "DRAFT" -> "Resume Draft"
                                        else -> "Start Survey"
                                    },
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                            if (userRole.canRecordMusselData()) {
                                OutlinedButton(
                                    onClick = { quickMusselBeneficiary = ben },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                                ) {
                                    Icon(Icons.Outlined.Water, contentDescription = "Log mussel data", modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Mussel", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            if (userRole.canEditSubmittedSurveys()) {
                                IconButton(onClick = { editingBeneficiary = ben }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "Edit beneficiary profile")
                                }
                            }
                            IconButton(onClick = { exportingBeneficiary = ben }) {
                                Icon(Icons.Outlined.FileDownload, contentDescription = "Export individual report")
                            }
                        }
                    }
                }
            }
        }

        if (userRole.canCreateSurveys()) {
            ExtendedFloatingActionButton(
                onClick = { showRegisterDialog = true },
                icon = { Icon(Icons.Outlined.PersonAddAlt1, contentDescription = null) },
                text = { Text("Register Beneficiary") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .testTag("register_beneficiary_fab")
            )
        }
    }

    // Register / Edit Beneficiary Dialog
    if (showRegisterDialog || editingBeneficiary != null) {
        BeneficiaryFormDialog(
            initial = editingBeneficiary,
            onDismiss = {
                showRegisterDialog = false
                editingBeneficiary = null
            },
            onSave = { headName, gender, age, cat, village, block, district, phone, startNow ->
                val target = editingBeneficiary
                if (target != null) {
                    onUpdateBeneficiary(target, headName, gender, age, cat, village, block, district, phone)
                } else {
                    onRegisterBeneficiary(headName, gender, age, cat, village, block, district, phone, startNow)
                }
                showRegisterDialog = false
                editingBeneficiary = null
            }
        )
    }

    // Quick Longitudinal Mussel Observation Dialog
    quickMusselBeneficiary?.let { ben ->
        MusselObservationDialog(
            beneficiary = ben,
            surveyId = ben.latestSurveyId,
            onDismiss = { quickMusselBeneficiary = null },
            onSave = { obs ->
                onAddMusselObservation(obs)
                quickMusselBeneficiary = null
            }
        )
    }

    // Individual Beneficiary Report Export Dialog
    exportingBeneficiary?.let { ben ->
        AlertDialog(
            onDismissRequest = { exportingBeneficiary = null },
            title = { Text("Export Individual Report") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${ben.headName} (${ben.beneficiaryCode})",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "Choose a report format to download and share:",
                        style = MaterialTheme.typography.bodySmall
                    )
                    ExportFormat.entries.forEach { fmt ->
                        OutlinedButton(
                            onClick = {
                                onExportIndividualReport(ben, fmt)
                                exportingBeneficiary = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(fmt.label)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { exportingBeneficiary = null }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun BeneficiaryFormDialog(
    initial: Beneficiary?,
    onDismiss: () -> Unit,
    onSave: (String, String, Int, String, String, String, String, String, Boolean) -> Unit
) {
    var headName by remember { mutableStateOf(initial?.headName ?: "") }
    var gender by remember { mutableStateOf(initial?.gender ?: "") }
    var ageText by remember { mutableStateOf(if ((initial?.age ?: 0L) > 0L) initial!!.age.toString() else "") }
    var socialCategory by remember { mutableStateOf(initial?.socialCategory ?: "") }
    var village by remember { mutableStateOf(initial?.village ?: "") }
    var block by remember { mutableStateOf(initial?.block ?: "") }
    var district by remember { mutableStateOf(initial?.district ?: "Kamrup") }
    var phone by remember { mutableStateOf(initial?.phone ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Register New Beneficiary" else "Edit Beneficiary Profile") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LabeledInputField(
                    label = "Name of Head of Household",
                    value = headName,
                    onValueChange = { headName = it },
                    required = true,
                    tag = "reg_head_name"
                )
                SingleChoiceChips(
                    label = "Gender",
                    options = listOf("M", "F", "O"),
                    selected = gender,
                    onSelect = { gender = it },
                    testTagPrefix = "reg_gender"
                )
                LabeledInputField(
                    label = "Age (years)",
                    value = ageText,
                    onValueChange = { ageText = it.filter { ch -> ch.isDigit() } },
                    keyboardType = KeyboardType.Number,
                    tag = "reg_age"
                )
                SingleChoiceChips(
                    label = "Social Category",
                    options = listOf("SC", "ST", "OBC", "General"),
                    selected = socialCategory,
                    onSelect = { socialCategory = it },
                    testTagPrefix = "reg_cat"
                )
                LabeledInputField(
                    label = "Village / Panchayat",
                    value = village,
                    onValueChange = { village = it },
                    required = true,
                    tag = "reg_village"
                )
                LabeledInputField(
                    label = "Block",
                    value = block,
                    onValueChange = { block = it },
                    tag = "reg_block"
                )
                LabeledInputField(
                    label = "District",
                    value = district,
                    onValueChange = { district = it },
                    required = true,
                    tag = "reg_district"
                )
                LabeledInputField(
                    label = "Mobile Number",
                    value = phone,
                    onValueChange = { phone = it.filter { ch -> ch.isDigit() }.take(10) },
                    keyboardType = KeyboardType.Phone,
                    tag = "reg_phone"
                )
                if (errorMsg != null) {
                    Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (initial == null) {
                    OutlinedButton(
                        onClick = {
                            if (headName.isBlank() || village.isBlank() || district.isBlank()) {
                                errorMsg = "Head Name, Village, and District are required."
                                return@OutlinedButton
                            }
                            val age = ageText.toIntOrNull() ?: 0
                            onSave(headName, gender, age, socialCategory, village, block, district, phone, false)
                        }
                    ) {
                        Text("Save Only")
                    }
                }
                Button(
                    onClick = {
                        if (headName.isBlank() || village.isBlank() || district.isBlank()) {
                            errorMsg = "Head Name, Village, and District are required."
                            return@Button
                        }
                        val age = ageText.toIntOrNull() ?: 0
                        onSave(headName, gender, age, socialCategory, village, block, district, phone, initial == null)
                    },
                    modifier = Modifier.testTag("reg_save_start_button")
                ) {
                    Text(if (initial == null) "Save & Survey" else "Update")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
