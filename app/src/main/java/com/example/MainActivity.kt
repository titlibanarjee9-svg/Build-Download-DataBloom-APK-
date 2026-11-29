package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.GoogleAuthHelper
import com.example.data.*
import com.example.navigation.AppScreen
import com.example.navigation.rememberNavigationController
import com.example.ui.screens.*
import com.example.ui.theme.DataBloomTheme
import com.example.ui.theme.MonoFontFamily
import com.example.viewmodel.DataBloomViewModel
import com.example.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DataBloomTheme {
                DataBloomRoot()
            }
        }
    }
}

@Composable
private fun DataBloomRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        // Key composition and ViewModel by uid so sign-out or account switch tears down cleanly
        key(user.uid) {
            AuthenticatedDataBloomApp(currentUserId = user.uid)
        }
    }
}

@Composable
private fun AuthenticatedDataBloomApp(currentUserId: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: DataBloomViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                DataBloomViewModel(DataBloomRepository(db), currentUserId)
            }
        }
    )

    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val allUsers by viewModel.allUsers.collectAsStateWithLifecycle()
    val beneficiariesState by viewModel.beneficiariesState.collectAsStateWithLifecycle()
    val surveysState by viewModel.surveysState.collectAsStateWithLifecycle()
    val musselObservations by viewModel.musselObservations.collectAsStateWithLifecycle()
    val questionnaireVersions by viewModel.questionnaireVersions.collectAsStateWithLifecycle()
    val activeVersion by viewModel.activeQuestionnaireVersion.collectAsStateWithLifecycle()
    val auditLogs by viewModel.auditLogs.collectAsStateWithLifecycle()
    val analytics by viewModel.analyticsSummary.collectAsStateWithLifecycle()
    val activeDraft by viewModel.activeSurveyDraft.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val submissionConfirmation by viewModel.submissionConfirmation.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()

    val beneficiaries = (beneficiariesState as? UiState.Success)?.data ?: emptyList()
    val surveys = (surveysState as? UiState.Success)?.data ?: emptyList()
    val userRole = userProfile?.roleEnum() ?: UserRole.FIELD_ENUMERATOR
    val lang = userProfile?.languagePreference ?: "en"

    val navController = rememberNavigationController(key = currentUserId)
    val currentScreen by navController.currentScreen.collectAsStateWithLifecycle()
    val backStack by navController.backStack.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusMessage) {
        statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    // Keep NavigationController synchronized when survey drafts open asynchronously or close on submit
    LaunchedEffect(activeDraft, currentScreen) {
        val draft = activeDraft
        if (draft != null && currentScreen !is AppScreen.SurveyForm) {
            navController.navigateTo(
                AppScreen.SurveyForm(
                    beneficiaryId = draft.beneficiary.id,
                    surveyId = draft.existingSurvey?.id
                )
            )
        } else if (draft == null && currentScreen is AppScreen.SurveyForm) {
            navController.popBackStack()
        }
    }

    // Handle Android Back navigation cleanly through the NavigationController back stack
    BackHandler(enabled = backStack.size > 1 && currentScreen !is AppScreen.SurveyForm) {
        navController.popBackStack()
    }

    val performSignOut = {
        GoogleAuthHelper.signOut(credentialManager, scope)
    }

    val openSurveyScreen: (Beneficiary, BaselineSurvey?) -> Unit = { ben, sur ->
        viewModel.openSurveyForBeneficiary(ben, sur)
        navController.navigateTo(AppScreen.SurveyForm(beneficiaryId = ben.id, surveyId = sur?.id))
    }

    // Render full-screen SurveyForm when at the top of the back stack with an active draft
    val draft = activeDraft
    if (currentScreen is AppScreen.SurveyForm && draft != null) {
        SurveyWizardScreen(
            draft = draft,
            userRole = userRole,
            musselObservations = musselObservations,
            activeCustomQuestions = activeVersion.parsedCustomQuestions(),
            isSaving = isSaving,
            onUpdateDraft = viewModel::updateDraft,
            onSaveDraft = viewModel::saveSurveyDraft,
            onSubmit = viewModel::submitActiveSurvey,
            onAddMusselObservation = viewModel::saveMusselObservation,
            onDeleteMusselObservation = viewModel::deleteMusselObservation,
            onClose = {
                viewModel.closeSurveyWizard()
                navController.popBackStack()
            }
        )
    } else {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavigationRail = maxWidth >= 680.dp

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (!useNavigationRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 4.dp
                        ) {
                            NavigationBarItem(
                                selected = currentScreen is AppScreen.Dashboard,
                                onClick = { navController.navigateTopLevel(AppScreen.Dashboard) },
                                icon = {
                                    Icon(
                                        if (currentScreen is AppScreen.Dashboard) Icons.Filled.Dashboard else Icons.Outlined.Dashboard,
                                        contentDescription = BilingualLabels.navHome(lang)
                                    )
                                },
                                label = { Text(BilingualLabels.navHome(lang)) },
                                modifier = Modifier.testTag("nav_home")
                            )
                            NavigationBarItem(
                                selected = currentScreen is AppScreen.BeneficiaryList,
                                onClick = { navController.navigateTopLevel(AppScreen.BeneficiaryList()) },
                                icon = {
                                    Icon(
                                        if (currentScreen is AppScreen.BeneficiaryList) Icons.Filled.Groups else Icons.Outlined.Groups,
                                        contentDescription = BilingualLabels.navBeneficiaries(lang)
                                    )
                                },
                                label = { Text(BilingualLabels.navBeneficiaries(lang)) },
                                modifier = Modifier.testTag("nav_beneficiaries")
                            )
                            NavigationBarItem(
                                selected = currentScreen is AppScreen.Analytics,
                                onClick = { navController.navigateTopLevel(AppScreen.Analytics) },
                                icon = {
                                    Icon(
                                        if (currentScreen is AppScreen.Analytics) Icons.Filled.Analytics else Icons.Outlined.Analytics,
                                        contentDescription = BilingualLabels.navAnalytics(lang)
                                    )
                                },
                                label = { Text(BilingualLabels.navAnalytics(lang)) },
                                modifier = Modifier.testTag("nav_analytics")
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useNavigationRail) {
                        NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                            Spacer(Modifier.height(12.dp))
                            NavigationRailItem(
                                selected = currentScreen is AppScreen.Dashboard,
                                onClick = { navController.navigateTopLevel(AppScreen.Dashboard) },
                                icon = {
                                    Icon(
                                        if (currentScreen is AppScreen.Dashboard) Icons.Filled.Dashboard else Icons.Outlined.Dashboard,
                                        contentDescription = "Home"
                                    )
                                },
                                label = { Text(BilingualLabels.navHome(lang)) }
                            )
                            NavigationRailItem(
                                selected = currentScreen is AppScreen.BeneficiaryList,
                                onClick = { navController.navigateTopLevel(AppScreen.BeneficiaryList()) },
                                icon = {
                                    Icon(
                                        if (currentScreen is AppScreen.BeneficiaryList) Icons.Filled.Groups else Icons.Outlined.Groups,
                                        contentDescription = "Beneficiaries"
                                    )
                                },
                                label = { Text(BilingualLabels.navBeneficiaries(lang)) }
                            )
                            NavigationRailItem(
                                selected = currentScreen is AppScreen.Analytics,
                                onClick = { navController.navigateTopLevel(AppScreen.Analytics) },
                                icon = {
                                    Icon(
                                        if (currentScreen is AppScreen.Analytics) Icons.Filled.Analytics else Icons.Outlined.Analytics,
                                        contentDescription = "Analytics"
                                    )
                                },
                                label = { Text(BilingualLabels.navAnalytics(lang)) }
                            )
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        // Surface load error banner cleanly if any stream reported an error
                        val benError = (beneficiariesState as? UiState.Error)?.message
                        val surError = (surveysState as? UiState.Error)?.message

                        Column(modifier = Modifier.fillMaxSize()) {
                            if (benError != null || surError != null) {
                                Surface(
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = benError ?: surError ?: "Sync issue",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                    )
                                }
                            }

                            when (val screen = currentScreen) {
                                is AppScreen.Dashboard -> HomeDashboardScreen(
                                    userProfile = userProfile,
                                    analytics = analytics,
                                    beneficiaries = beneficiaries,
                                    surveys = surveys,
                                    onStartNewSurvey = {
                                        navController.navigateTo(AppScreen.BeneficiaryList(openRegisterDialog = true))
                                    },
                                    onOpenBeneficiaries = {
                                        navController.navigateTopLevel(AppScreen.BeneficiaryList())
                                    },
                                    onOpenAnalytics = {
                                        navController.navigateTopLevel(AppScreen.Analytics)
                                    },
                                    onOpenAdmin = {
                                        navController.navigateTo(AppScreen.AdminPanel)
                                    },
                                    onOpenAboutUs = {
                                        navController.navigateTo(AppScreen.AboutUs)
                                    },
                                    onOpenSurvey = openSurveyScreen,
                                    onToggleLanguage = viewModel::toggleLanguage,
                                    onSignOut = performSignOut
                                )

                                is AppScreen.BeneficiaryList -> BeneficiariesScreen(
                                    userRole = userRole,
                                    beneficiaries = beneficiaries,
                                    surveys = surveys,
                                    musselObservations = musselObservations,
                                    openRegisterInitially = screen.openRegisterDialog,
                                    onConsumeRegisterTrigger = {
                                        navController.replaceCurrent(AppScreen.BeneficiaryList(openRegisterDialog = false))
                                    },
                                    onRegisterBeneficiary = { head, gen, age, cat, vil, blk, dist, phone, startNow ->
                                        viewModel.registerBeneficiary(head, gen, age, cat, vil, blk, dist, phone, startNow)
                                    },
                                    onUpdateBeneficiary = { ben, head, gen, age, cat, vil, blk, dist, phone ->
                                        viewModel.updateBeneficiaryProfile(ben, head, gen, age, cat, vil, blk, dist, phone)
                                    },
                                    onOpenSurvey = openSurveyScreen,
                                    onAddMusselObservation = viewModel::saveMusselObservation,
                                    onExportIndividualReport = { ben, fmt ->
                                        viewModel.exportReport(context, ReportCategory.INDIVIDUAL_BENEFICIARY, fmt, ben)
                                    }
                                )

                                is AppScreen.Analytics -> AnalyticsScreen(
                                    analytics = analytics,
                                    beneficiaries = beneficiaries,
                                    onExportReport = { category, fmt, ben ->
                                        viewModel.exportReport(context, category, fmt, ben)
                                    }
                                )

                                is AppScreen.AdminPanel -> AdminPanelScreen(
                                    currentUser = userProfile,
                                    allUsers = allUsers,
                                    questionnaireVersions = questionnaireVersions,
                                    activeVersion = activeVersion,
                                    auditLogs = auditLogs,
                                    onUpdateUserRole = viewModel::updateUserRole,
                                    onPublishQuestionnaireVersion = viewModel::publishNewQuestionnaireVersion,
                                    onExportFullBackup = { fmt ->
                                        viewModel.exportReport(context, ReportCategory.OVERALL_BASELINE, fmt)
                                    },
                                    onSignOut = performSignOut
                                )

                                is AppScreen.AboutUs -> AboutUsScreen(
                                    onNavigateBack = { navController.popBackStack() }
                                )

                                is AppScreen.SurveyForm -> {
                                    // Handled full-screen above when activeDraft is present; auto-popped otherwise
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Post-submission confirmation dialog showing generated Beneficiary ID & Survey ID
    submissionConfirmation?.let { conf ->
        AlertDialog(
            onDismissRequest = viewModel::clearSubmissionConfirmation,
            icon = {
                Icon(
                    imageVector = Icons.Outlined.Verified,
                    contentDescription = "Survey submitted",
                    tint = MaterialTheme.colorScheme.secondary
                )
            },
            title = {
                Text(if (conf.isRevision) "Survey Revision Saved" else "Baseline Survey Submitted")
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Household: ${conf.headName}", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "Beneficiary ID: ${conf.beneficiaryCode}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoFontFamily)
                    )
                    Text(
                        text = "Survey ID: ${conf.surveyCode}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoFontFamily)
                    )
                    Text(
                        text = "Stored in the SART central cloud database and immediately reflected in the live Analytics dashboard.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.clearSubmissionConfirmation()
                    navController.navigateTopLevel(AppScreen.Analytics)
                }) {
                    Text("View Analytics")
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::clearSubmissionConfirmation) {
                    Text("Done")
                }
            }
        )
    }
}
