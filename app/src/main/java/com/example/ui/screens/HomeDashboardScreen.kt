package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeDashboardScreen(
    userProfile: UserProfile?,
    analytics: AnalyticsSummary,
    beneficiaries: List<Beneficiary>,
    surveys: List<BaselineSurvey>,
    onStartNewSurvey: () -> Unit,
    onOpenBeneficiaries: () -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenAdmin: () -> Unit,
    onOpenAboutUs: () -> Unit,
    onOpenSurvey: (Beneficiary, BaselineSurvey?) -> Unit,
    onToggleLanguage: () -> Unit,
    onSignOut: () -> Unit
) {
    val lang = userProfile?.languagePreference ?: "en"
    val role = userProfile?.roleEnum() ?: UserRole.FIELD_ENUMERATOR
    val recentSurveys = surveys.take(5)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Institutional Header Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_databloom_emblem),
                        contentDescription = "DataBloom logo",
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Column {
                        Text(
                            text = "DATABLOOM",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "SART • IIT Guwahati",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    FilledTonalIconButton(
                        onClick = onToggleLanguage,
                        modifier = Modifier.testTag("toggle_language_button")
                    ) {
                        Text(
                            text = if (lang == "as") "অ" else "EN",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    FilledTonalIconButton(
                        onClick = onOpenAdmin,
                        modifier = Modifier.testTag("open_admin_icon_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AdminPanelSettings,
                            contentDescription = "Administration & Profile",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    FilledTonalIconButton(
                        onClick = onOpenAboutUs,
                        modifier = Modifier.testTag("open_about_us_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = stringResource(R.string.about_us_title),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = onSignOut,
                        modifier = Modifier.testTag("sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Logout,
                            contentDescription = "Sign Out",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Welcome Institutional Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .clip(RoundedCornerShape(22.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_aquavoltaics),
                    contentDescription = "Aquavoltaics and Pearl Farming banner",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    ForestTealDark.copy(alpha = 0.92f),
                                    ForestTeal.copy(alpha = 0.72f),
                                    Color.Transparent
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = Color.White.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = role.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Surface(
                            color = EmeraldAccent.copy(alpha = 0.9f),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "Baseline Live",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Column {
                        Text(
                            text = "Welcome, ${userProfile?.displayName?.substringBefore(" ") ?: "Team"}",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Beneficiary Profile — Aquavoltaics & Freshwater Pearl Farming",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.92f),
                            maxLines = 2
                        )
                    }
                }
            }
        }

        // Primary CTA Button: Start New Survey
        item {
            Button(
                onClick = onStartNewSurvey,
                enabled = role.canCreateSurveys(),
                shape = RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(vertical = 15.dp, horizontal = 18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("start_new_survey_button")
            ) {
                Icon(Icons.Outlined.AddCircleOutline, contentDescription = null, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(10.dp))
                Text(
                    text = BilingualLabels.startSurvey(lang),
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }

        // 2x2 KPI Statistical Cards
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiTile(
                        title = BilingualLabels.totalBeneficiaries(lang),
                        value = analytics.totalBeneficiaries.toString(),
                        subtitle = "Households",
                        icon = Icons.Outlined.Groups,
                        accentColor = ForestTeal,
                        accentBg = ForestTealContainer,
                        modifier = Modifier.weight(1f)
                    )
                    KpiTile(
                        title = BilingualLabels.submittedSurveys(lang),
                        value = analytics.submittedSurveys.toString(),
                        subtitle = "Verified",
                        icon = Icons.Outlined.CheckCircleOutline,
                        accentColor = EmeraldAccent,
                        accentBg = EmeraldContainer,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiTile(
                        title = BilingualLabels.pendingSurveys(lang),
                        value = (analytics.pendingBeneficiaries + analytics.draftSurveys).toString(),
                        subtitle = "${analytics.draftSurveys} drafts",
                        icon = Icons.Outlined.PendingActions,
                        accentColor = SolarAmber,
                        accentBg = SolarAmberContainer,
                        modifier = Modifier.weight(1f)
                    )
                    KpiTile(
                        title = BilingualLabels.completionRate(lang),
                        value = "${"%.0f".format(analytics.completionPercentage)}%",
                        subtitle = "${analytics.totalMusselObservations} mussel logs",
                        icon = Icons.Outlined.DonutLarge,
                        accentColor = PearlBlue,
                        accentBg = PearlBlueContainer,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Survey Completion Progress Bar Card
        item {
            DataBloomCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Baseline Survey Progress", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "${analytics.submittedSurveys} of ${analytics.totalBeneficiaries} beneficiaries completed",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "${"%.1f".format(analytics.completionPercentage)}%",
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily),
                        color = EmeraldAccent
                    )
                }
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { (analytics.completionPercentage / 100.0).toFloat().coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(6.dp)),
                    color = EmeraldAccent,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }
        }

        // Quick Access Shortcuts
        item {
            Text("Quick Access", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickAccessTile(
                    label = "Beneficiary DB",
                    subtitle = "${beneficiaries.size} profiles",
                    icon = Icons.Outlined.Badge,
                    onClick = onOpenBeneficiaries,
                    tag = "quick_beneficiaries_card",
                    modifier = Modifier.weight(1f)
                )
                QuickAccessTile(
                    label = "Analytics & Export",
                    subtitle = "XLSX • CSV • PDF",
                    icon = Icons.Outlined.Analytics,
                    onClick = onOpenAnalytics,
                    tag = "quick_analytics_card",
                    modifier = Modifier.weight(1f)
                )
                QuickAccessTile(
                    label = "Admin & Audit",
                    subtitle = role.label.substringBefore(" "),
                    icon = Icons.Outlined.Tune,
                    onClick = onOpenAdmin,
                    tag = "quick_admin_card",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Recent Survey Submissions
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Recent Survey Submissions", style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = onOpenBeneficiaries) {
                    Text("View All")
                }
            }
        }

        if (recentSurveys.isEmpty()) {
            item {
                EmptyStateBanner(
                    icon = Icons.AutoMirrored.Outlined.Assignment,
                    title = "No Baseline Surveys Recorded Yet",
                    message = "Register your first beneficiary household and complete the 7-section Aquavoltaics & Pearl Farming questionnaire.",
                    actionLabel = if (role.canCreateSurveys()) "Start First Survey" else null,
                    onAction = if (role.canCreateSurveys()) onStartNewSurvey else null
                )
            }
        } else {
            items(recentSurveys, key = { it.id.ifBlank { it.surveyCode } }) { survey ->
                val ben = beneficiaries.firstOrNull { it.id == survey.beneficiaryId }
                val dateFmt = SimpleDateFormat("dd MMM yyyy", Locale.US)
                val ts = (survey.submittedAt ?: survey.updatedAt ?: survey.createdAt)?.toDate() ?: Date()
                DataBloomCard(
                    modifier = Modifier.clickable {
                        if (ben != null) onOpenSurvey(ben, survey)
                    },
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = survey.headName.ifBlank { "Unnamed Household" },
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${survey.beneficiaryCode} • ${survey.village}",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        StatusBadge(survey.status)
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Survey ${survey.surveyCode} • v${survey.questionnaireVersion}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = dateFmt.format(ts),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // About Us Quick Card
        item {
            DataBloomCard(
                modifier = Modifier
                    .testTag("home_about_us_card")
                    .clickable(onClick = onOpenAboutUs),
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = stringResource(R.string.about_us_title),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = stringResource(R.string.about_us_title),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                            )
                            Text(
                                text = "${stringResource(R.string.about_us_credits_heading)}: ${stringResource(R.string.about_us_developer_name)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.Outlined.ChevronRight,
                        contentDescription = "Open About Us",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickAccessTile(
    label: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier
) {
    DataBloomCard(
        modifier = modifier
            .testTag(tag)
            .clickable(onClick = onClick),
        contentPadding = PaddingValues(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(19.dp)
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
