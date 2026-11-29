package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import com.example.ui.theme.MonoFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

@Composable
fun AdminPanelScreen(
    currentUser: UserProfile?,
    allUsers: List<UserProfile>,
    questionnaireVersions: List<QuestionnaireVersion>,
    activeVersion: QuestionnaireVersion,
    auditLogs: List<AuditLog>,
    onUpdateUserRole: (String, UserRole) -> Unit,
    onPublishQuestionnaireVersion: (String, List<CustomQuestionDef>, List<String>, Map<String, Boolean>, String) -> Unit,
    onExportFullBackup: (ExportFormat) -> Unit,
    onSignOut: () -> Unit
) {
    val role = currentUser?.roleEnum() ?: UserRole.FIELD_ENUMERATOR
    var selectedAdminTab by remember { mutableIntStateOf(0) }
    var showAddQuestionDialog by remember { mutableStateOf(false) }

    var editableQuestions by remember(activeVersion) {
        mutableStateOf(activeVersion.parsedCustomQuestions())
    }
    var versionNotes by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Profile & Role Identity Card
        item {
            DataBloomCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(currentUser?.displayName ?: "SART Member", style = MaterialTheme.typography.titleLarge)
                        Text(currentUser?.email ?: "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(6.dp))
                        StatusBadge(role.label)
                    }
                    OutlinedButton(onClick = onSignOut) {
                        Icon(Icons.Outlined.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Sign Out")
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Access scope: ${role.summary}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Admin Sub-Navigation
        item {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(listOf("Roles", "Questionnaire", "Audit Trail", "Backup", "About Us")) { idx, label ->
                    FilterChip(
                        selected = selectedAdminTab == idx,
                        onClick = { selectedAdminTab = idx },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.testTag("admin_tab_$idx")
                    )
                }
            }
        }

        when (selectedAdminTab) {
            0 -> {
                // USER ROLES & PERMISSIONS
                item {
                    DataBloomCard {
                        Text("Role-Based Access Control (RBAC)", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = if (role.canManageUsers()) "You have Administrator privileges to assign project roles."
                            else "Role management is restricted to Administrators.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                items(allUsers, key = { it.userId.ifBlank { it.email } }) { u ->
                    var expandedMenu by remember { mutableStateOf(false) }
                    DataBloomCard(contentPadding = PaddingValues(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(u.displayName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Text(u.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Box {
                                OutlinedButton(
                                    onClick = { if (role.canManageUsers()) expandedMenu = true },
                                    enabled = role.canManageUsers(),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(u.roleEnum().label, style = MaterialTheme.typography.labelSmall)
                                }
                                DropdownMenu(
                                    expanded = expandedMenu,
                                    onDismissRequest = { expandedMenu = false }
                                ) {
                                    UserRole.entries.forEach { targetRole ->
                                        DropdownMenuItem(
                                            text = {
                                                Column {
                                                    Text(targetRole.label, style = MaterialTheme.typography.labelLarge)
                                                    Text(targetRole.summary, style = MaterialTheme.typography.labelSmall)
                                                }
                                            },
                                            onClick = {
                                                expandedMenu = false
                                                onUpdateUserRole(u.userId, targetRole)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                // VERSION-CONTROLLED QUESTIONNAIRE EDITOR
                item {
                    DataBloomCard {
                        Text("Questionnaire Version Control", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Active Schema: v${activeVersion.versionNumber} (${activeVersion.title}). Publishing a new version preserves all previously submitted surveys on their original version.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        if (role.canManageQuestionnaire()) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { showAddQuestionDialog = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("add_custom_question_button")
                                ) {
                                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Add Question")
                                }
                                Button(
                                    onClick = {
                                        val nextVer = (questionnaireVersions.maxOfOrNull { it.versionNumber } ?: 1L) + 1L
                                        onPublishQuestionnaireVersion(
                                            "SART Baseline Questionnaire v$nextVer.0",
                                            editableQuestions,
                                            emptyList(),
                                            emptyMap(),
                                            versionNotes.ifBlank { "Updated custom fields (${editableQuestions.size} custom questions)" }
                                        )
                                        versionNotes = ""
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("publish_version_button")
                                ) {
                                    Text("Publish v${(questionnaireVersions.maxOfOrNull { it.versionNumber } ?: 1L) + 1L}")
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            LabeledInputField(
                                label = "Version Change Notes",
                                value = versionNotes,
                                onValueChange = { versionNotes = it },
                                placeholder = "Describe question additions or option updates..."
                            )
                        }
                    }
                }

                item {
                    DataBloomCard {
                        Text("Custom Questions (${editableQuestions.size})", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(8.dp))
                        if (editableQuestions.isEmpty()) {
                            Text(
                                "Core SART 7-section questionnaire is active. Administrators can add supplementary custom questions or dropdowns here.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            editableQuestions.forEachIndexed { idx, q ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(q.prompt, style = MaterialTheme.typography.labelLarge)
                                        Text(
                                            text = "${q.sectionLabel} • ${q.inputType} • ${if (q.required) "Mandatory" else "Optional"} • ${if (q.active) "Active" else "Deactivated"}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (role.canManageQuestionnaire()) {
                                        Switch(
                                            checked = q.active,
                                            onCheckedChange = { checked ->
                                                editableQuestions = editableQuestions.toMutableList().also {
                                                    it[idx] = q.copy(active = checked)
                                                }
                                            }
                                        )
                                    }
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
                    }
                }

                if (questionnaireVersions.isNotEmpty()) {
                    item {
                        DataBloomCard {
                            Text("Published Version History", style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.height(6.dp))
                            questionnaireVersions.forEach { v ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 5.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("v${v.versionNumber} — ${v.title}", style = MaterialTheme.typography.labelLarge)
                                        Text(v.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (v.active) StatusBadge("Active")
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
                    }
                }
            }

            2 -> {
                // IMMUTABLE AUDIT TRAIL
                item {
                    DataBloomCard {
                        Text("Submission & Edit Audit Trail", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Immutable record of survey submissions, authorized post-submission edits, mussel entries, role changes & exports (${auditLogs.size} events).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (auditLogs.isEmpty()) {
                    item {
                        EmptyStateBanner(
                            icon = Icons.Outlined.History,
                            title = "No Audit Events Yet",
                            message = "Actions such as beneficiary registrations, survey submissions, edits, and report exports will appear here automatically."
                        )
                    }
                } else {
                    items(auditLogs.take(40), key = { it.id.ifBlank { it.summary + it.targetId } }) { log ->
                        val fmt = SimpleDateFormat("dd MMM yyyy • HH:mm", Locale.US)
                        val dt = log.createdAt?.toDate() ?: Date()
                        DataBloomCard(contentPadding = PaddingValues(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = log.action,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = fmt.format(dt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(log.summary, style = MaterialTheme.typography.bodySmall)
                            Text(
                                text = "By ${log.actorEmail} (${log.actorRole})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            3 -> {
                // PROJECT BACKUP & DATA EXPORT
                item {
                    DataBloomCard {
                        Text("Project Backup & Data Export", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Export a snapshot of SART, IIT Guwahati baseline survey records for offline archiving or statistical analysis.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(14.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onExportFullBackup(ExportFormat.XLSX) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Outlined.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Export Full Baseline Workbook (.xlsx)")
                            }
                            OutlinedButton(
                                onClick = { onExportFullBackup(ExportFormat.CSV) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Outlined.GridOn, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Export Project Baseline CSV (.csv)")
                            }
                            OutlinedButton(
                                onClick = { onExportFullBackup(ExportFormat.PDF) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Export Executive Summary PDF (.pdf)")
                            }
                        }
                    }
                }
            }

            else -> {
                // ABOUT US SECTION
                item {
                    AboutUsContentCards()
                }
            }
        }
    }

    if (showAddQuestionDialog) {
        AddCustomQuestionDialog(
            onDismiss = { showAddQuestionDialog = false },
            onAdd = { q ->
                editableQuestions = editableQuestions + q
                showAddQuestionDialog = false
            }
        )
    }
}

@Composable
private fun AddCustomQuestionDialog(
    onDismiss: () -> Unit,
    onAdd: (CustomQuestionDef) -> Unit
) {
    var sectionLabel by remember { mutableStateOf("Supplementary Section") }
    var prompt by remember { mutableStateOf("") }
    var inputType by remember { mutableStateOf("TEXT") }
    var optionsCsv by remember { mutableStateOf("") }
    var required by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Custom Survey Question") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LabeledInputField("Section Name", sectionLabel, { sectionLabel = it })
                LabeledInputField("Question Prompt", prompt, { prompt = it }, required = true)
                SingleChoiceChips(
                    label = "Input Type",
                    options = listOf("TEXT", "NUMBER", "SELECT"),
                    selected = inputType,
                    onSelect = { inputType = it }
                )
                if (inputType == "SELECT") {
                    LabeledInputField(
                        label = "Dropdown Options (comma-separated)",
                        value = optionsCsv,
                        onValueChange = { optionsCsv = it },
                        placeholder = "Option A, Option B, Option C"
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = required, onCheckedChange = { required = it })
                    Text("Mandatory Field")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (prompt.isBlank()) return@Button
                    val opts = optionsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                    onAdd(
                        CustomQuestionDef(
                            id = "cq_${UUID.randomUUID().toString().take(8)}",
                            sectionLabel = sectionLabel.trim().ifBlank { "Supplementary Section" },
                            prompt = prompt.trim(),
                            inputType = inputType,
                            options = opts,
                            required = required,
                            active = true
                        )
                    )
                }
            ) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
