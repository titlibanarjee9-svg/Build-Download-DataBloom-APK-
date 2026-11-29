package com.example.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Type-safe sealed class hierarchy representing all primary and secondary screens in DataBloom.
 */
sealed class AppScreen(val route: String) {
    data object Dashboard : AppScreen("dashboard")
    data class BeneficiaryList(val openRegisterDialog: Boolean = false) : AppScreen("beneficiary_list")
    data class SurveyForm(val beneficiaryId: String, val surveyId: String? = null) : AppScreen("survey_form")
    data object Analytics : AppScreen("analytics")
    data object AdminPanel : AppScreen("admin_panel")
    data object AboutUs : AppScreen("about_us")
}

/**
 * Stateful back-stack NavigationController for managing AppScreen transitions inside MainActivity.
 */
class NavigationController(initialScreen: AppScreen = AppScreen.Dashboard) {

    private val _backStack = MutableStateFlow<List<AppScreen>>(listOf(initialScreen))
    val backStack: StateFlow<List<AppScreen>> = _backStack.asStateFlow()

    private val _currentScreen = MutableStateFlow(initialScreen)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    val canNavigateBack: Boolean
        get() = _backStack.value.size > 1

    /**
     * Pushes [screen] onto the back stack. If the top of the stack already has the same route,
     * replaces the top entry to avoid redundant duplicate entries.
     */
    fun navigateTo(screen: AppScreen) {
        _backStack.update { stack ->
            val updated = if (stack.lastOrNull()?.route == screen.route) {
                stack.dropLast(1) + screen
            } else {
                stack + screen
            }
            _currentScreen.value = updated.last()
            updated
        }
    }

    /**
     * Navigates to a top-level destination while preserving logical back-stack navigation back to Dashboard.
     */
    fun navigateTopLevel(screen: AppScreen) {
        _backStack.update { stack ->
            val updated = when (screen) {
                is AppScreen.Dashboard -> listOf(AppScreen.Dashboard)
                else -> {
                    val withoutExisting = stack.filterNot { it.route == screen.route }
                    val base = if (withoutExisting.isEmpty()) listOf(AppScreen.Dashboard) else withoutExisting
                    base + screen
                }
            }
            _currentScreen.value = updated.last()
            updated
        }
    }

    /**
     * Replaces the current screen on the top of the stack (e.g., consuming one-shot screen arguments).
     */
    fun replaceCurrent(screen: AppScreen) {
        _backStack.update { stack ->
            val updated = if (stack.isEmpty()) listOf(screen) else stack.dropLast(1) + screen
            _currentScreen.value = updated.last()
            updated
        }
    }

    /**
     * Pops the top destination off the back stack if more than one screen is present.
     * Returns true if a screen was popped, or false if already at the root screen.
     */
    fun popBackStack(): Boolean {
        var popped = false
        _backStack.update { stack ->
            if (stack.size > 1) {
                popped = true
                val updated = stack.dropLast(1)
                _currentScreen.value = updated.last()
                updated
            } else {
                stack
            }
        }
        return popped
    }

    /**
     * Pops entries until [targetRoute] is reached. If [inclusive] is true, pops [targetRoute] as well.
     */
    fun popUpTo(targetRoute: String, inclusive: Boolean = false) {
        _backStack.update { stack ->
            val targetIdx = stack.indexOfLast { it.route == targetRoute }
            if (targetIdx == -1) return@update stack
            val endIndex = if (inclusive) targetIdx else targetIdx + 1
            val updated = stack.take(endIndex).ifEmpty { listOf(AppScreen.Dashboard) }
            _currentScreen.value = updated.last()
            updated
        }
    }
}

@Composable
fun rememberNavigationController(
    key: Any = Unit,
    initialScreen: AppScreen = AppScreen.Dashboard
): NavigationController = remember(key) { NavigationController(initialScreen) }
