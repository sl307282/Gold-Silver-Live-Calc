package com.goldsilver.livecalc

import com.goldsilver.livecalc.ui.components.SmartToolsCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ToolNavigationDispatchTest {

    @Test
    fun homeDetailToolRoutes_dispatchDirectlyWithoutTabSwitch() {
        val detailRoutes = listOf(
            "gold_calc",
            "silver_calc",
            "loan_estimator",
            "jewellery_emi",
            "physical_vs_digital_gold",
            "gold_goals",
            "jeweller_schemes",
            "ring_bangle_size",
            "purchase_planner",
            "best_deal_finder",
            "verify_bill",
            "shagun_vault",
            "hallmark",
            "alerts"
        )
        detailRoutes.forEach { route ->
            assertFalse("Detail route $route must not be treated as tab route", AppNavigationDispatch.isTabRoute(route))
            assertTrue(
                "Tapping $route from Home (dashboard) must open directly",
                AppNavigationDispatch.shouldNavigateToDetail(
                    targetRoute = route,
                    currentRoute = "dashboard",
                    lastClickElapsedMs = 0L,
                    nowElapsedMs = 1_000L
                )
            )
            assertTrue(
                "Tapping $route from Tools tab must open directly",
                AppNavigationDispatch.shouldNavigateToDetail(
                    targetRoute = route,
                    currentRoute = "tools",
                    lastClickElapsedMs = 0L,
                    nowElapsedMs = 1_000L
                )
            )
        }
    }

    @Test
    fun loanEstimator_doubleTapAndDuplicateDestinationAreGuarded() {
        // Immediate duplicate tap within 500ms debounce window is blocked
        assertFalse(
            AppNavigationDispatch.shouldNavigateToDetail(
                targetRoute = "loan_estimator",
                currentRoute = "dashboard",
                lastClickElapsedMs = 1_000L,
                nowElapsedMs = 1_250L
            )
        )
        // Re-navigating while already on loan_estimator is blocked
        assertFalse(
            AppNavigationDispatch.shouldNavigateToDetail(
                targetRoute = "loan_estimator",
                currentRoute = "loan_estimator",
                lastClickElapsedMs = 1_000L,
                nowElapsedMs = 2_000L
            )
        )
        // Tab routes go via navigateToTab, never detail navigation
        listOf("dashboard", "charts", "tools", "settings").forEach { tab ->
            assertTrue(AppNavigationDispatch.isTabRoute(tab))
            assertFalse(
                AppNavigationDispatch.shouldNavigateToDetail(
                    targetRoute = tab,
                    currentRoute = "dashboard",
                    lastClickElapsedMs = 0L,
                    nowElapsedMs = 2_000L
                )
            )
        }
    }

    @Test
    fun smartToolsCatalog_positionsFourSectionsAndTracksDynamicCount() {
        val toolsOrder = SmartToolsCatalog.orderedDescriptors().map { it.id }
        assertEquals(SmartToolsCatalog.totalCount, toolsOrder.size)
        assertEquals(16, SmartToolsCatalog.totalCount)

        assertEquals(
            listOf(
                "gold_calc",
                "silver_calc",
                "purchase_planner",
                "best_deal_finder",
                "loan_estimator",
                "jewellery_emi",
                "physical_vs_digital_gold",
                "gold_goals",
                "jeweller_schemes",
                "verify_bill",
                "hallmark",
                "ring_bangle_size",
                "shagun_vault",
                "alerts",
                "share_rates",
                "hear_rates"
            ),
            toolsOrder
        )
    }
}
