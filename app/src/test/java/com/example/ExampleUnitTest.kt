package com.example

import com.example.data.*
import com.example.navigation.AppScreen
import com.example.navigation.NavigationController
import org.junit.Assert.*
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun `section1 validation catches family composition and earning member inconsistencies`() {
        val invalid = Section1Demographics(
            headName = "Ramesh Kalita",
            gender = "M",
            ageOfHead = "45",
            totalFamilyMembers = "4",
            socialCategory = "OBC",
            maleMembers = "3",
            femaleMembers = "3", // 3+3 > 4
            children0To14 = "2",
            adults15To59 = "2",
            elderly60Plus = "1", // 2+2+1 != 4
            educationLevel = "Secondary",
            earningMembers = "5" // 5 > 4
        )
        val issues = ValidationEngine.validateSection1(invalid)
        assertTrue(issues.any { it.field == "Family Composition" })
        assertTrue(issues.any { it.field == "Age Composition" })
        assertTrue(issues.any { it.field == "Earning Members" })
    }

    @Test
    fun `aadhaar and pan masking hides sensitive prefix digits`() {
        assertEquals("XXXX-XXXX-9012", ValidationEngine.maskAadhaar("123456789012"))
        assertEquals("XXXXX1234F", ValidationEngine.maskPan("abcde1234f"))
    }

    @Test
    fun `mussel survival percentage is null unless validated initial cohort count exists`() {
        val unvalidated = MusselObservation(
            stage = MusselStage.GROW_OUT.name,
            observationDate = "2026-11-28",
            numberAvailable = 180,
            initialCohortCount = 0L,
            mortalityCount = 20
        )
        assertNull(unvalidated.validatedSurvivalPercentage())

        val validated = unvalidated.copy(initialCohortCount = 200L)
        assertEquals(90.0, validated.validatedSurvivalPercentage()!!, 0.01)
    }

    @Test
    fun `analytics engine computes accurate summary stats and sample sizes`() {
        val ben1 = Beneficiary(id = "b1", beneficiaryCode = "DB-SART-2026-0001", headName = "Bimala Devi", village = "Hajo", district = "Kamrup", surveyStatus = "SUBMITTED")
        val ben2 = Beneficiary(id = "b2", beneficiaryCode = "DB-SART-2026-0002", headName = "Pranab Das", village = "Hajo", district = "Kamrup", surveyStatus = "SUBMITTED")
        val s1 = BaselineSurvey(
            id = "s1", beneficiaryId = "b1", beneficiaryCode = "DB-SART-2026-0001", surveyCode = "SUR-1",
            status = "SUBMITTED", consentObtained = true, village = "Hajo", headName = "Bimala Devi",
            section1 = Section1Demographics(headName = "Bimala Devi", gender = "F", ageOfHead = "40", totalFamilyMembers = "4", socialCategory = "OBC", educationLevel = "Secondary", mobilePhoneOwnership = "Yes").toFirestoreMap(),
            section2 = Section2IncomeLivelihood(primaryIncomeSource = "Farming", annualHouseholdIncomeInr = "100000", aquacultureLandAcres = "1.5").toFirestoreMap(),
            section3 = Section3EnergyWater(electricitySource = "Grid", averagePondDepthFt = "6.0", floatingSolarWillingness = "Yes").toFirestoreMap(),
            section4 = InterventionResponse.defaultInterventions.map { it.copy(aware = "Yes", currentlyUsing = "No", interestedInAdopting = "Yes").toFirestoreMap() }
        )
        val s2 = BaselineSurvey(
            id = "s2", beneficiaryId = "b2", beneficiaryCode = "DB-SART-2026-0002", surveyCode = "SUR-2",
            status = "SUBMITTED", consentObtained = true, village = "Hajo", headName = "Pranab Das",
            section1 = Section1Demographics(headName = "Pranab Das", gender = "M", ageOfHead = "50", totalFamilyMembers = "6", socialCategory = "SC", educationLevel = "Higher", mobilePhoneOwnership = "Yes").toFirestoreMap(),
            section2 = Section2IncomeLivelihood(primaryIncomeSource = "Farming", annualHouseholdIncomeInr = "200000", aquacultureLandAcres = "2.5").toFirestoreMap(),
            section3 = Section3EnergyWater(electricitySource = "Solar", averagePondDepthFt = "8.0", floatingSolarWillingness = "Yes").toFirestoreMap(),
            section4 = InterventionResponse.defaultInterventions.map { it.copy(aware = "No", currentlyUsing = "No", interestedInAdopting = "Yes").toFirestoreMap() }
        )
        val stats = AnalyticsEngine.compute(listOf(ben1, ben2), listOf(s1, s2), emptyList())
        assertEquals(2, stats.totalBeneficiaries)
        assertEquals(2, stats.submittedSurveys)
        assertEquals(100.0, stats.completionPercentage, 0.01)
        assertEquals(150_000.0, stats.annualIncomeStats.mean, 0.01)
        assertEquals(5.0, stats.householdSizeStats.mean, 0.01)
        assertEquals(7.0, stats.pondDepthStats.mean, 0.01)
        assertEquals(100.0, stats.interventionMetrics.first().interestedPct, 0.01)
    }

    @Test
    fun `navigation controller manages sealed class back stack across all screens`() {
        val controller = NavigationController()
        assertEquals(AppScreen.Dashboard, controller.currentScreen.value)
        assertFalse(controller.canNavigateBack)
        assertFalse(controller.popBackStack())

        val benList = AppScreen.BeneficiaryList(openRegisterDialog = true)
        val surveyForm = AppScreen.SurveyForm(beneficiaryId = "b1", surveyId = "s1")

        controller.navigateTo(benList)
        controller.navigateTo(surveyForm)
        controller.navigateTo(AppScreen.Analytics)

        assertEquals(
            listOf(AppScreen.Dashboard, benList, surveyForm, AppScreen.Analytics),
            controller.backStack.value
        )
        assertEquals(AppScreen.Analytics, controller.currentScreen.value)
        assertTrue(controller.canNavigateBack)

        assertTrue(controller.popBackStack())
        assertEquals(surveyForm, controller.currentScreen.value)

        assertTrue(controller.popBackStack())
        assertEquals(benList, controller.currentScreen.value)

        assertTrue(controller.popBackStack())
        assertEquals(AppScreen.Dashboard, controller.currentScreen.value)
        assertFalse(controller.canNavigateBack)
    }

    @Test
    fun `navigation controller deduplicates top-level routes and supports popUpTo`() {
        val controller = NavigationController()
        controller.navigateTopLevel(AppScreen.BeneficiaryList())
        controller.navigateTopLevel(AppScreen.Analytics)
        controller.navigateTopLevel(AppScreen.BeneficiaryList())

        assertEquals(
            listOf(AppScreen.Dashboard, AppScreen.Analytics, AppScreen.BeneficiaryList()),
            controller.backStack.value
        )

        controller.replaceCurrent(AppScreen.BeneficiaryList(openRegisterDialog = true))
        assertEquals(AppScreen.BeneficiaryList(openRegisterDialog = true), controller.currentScreen.value)

        controller.navigateTo(AppScreen.SurveyForm(beneficiaryId = "b2"))
        controller.popUpTo(AppScreen.Analytics.route, inclusive = false)
        assertEquals(listOf(AppScreen.Dashboard, AppScreen.Analytics), controller.backStack.value)
        assertEquals(AppScreen.Analytics, controller.currentScreen.value)

        controller.navigateTopLevel(AppScreen.Dashboard)
        assertEquals(listOf(AppScreen.Dashboard), controller.backStack.value)
    }
}
