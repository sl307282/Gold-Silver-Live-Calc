package com.goldsilver.livecalc.goals

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.goldsilver.livecalc.R
import com.goldsilver.livecalc.schemes.SchemesScreen
import com.goldsilver.livecalc.schemes.schemeColors
import com.goldsilver.livecalc.ui.viewmodel.GoldSilverViewModel

private const val TAB_GOALS = 0
private const val TAB_SCHEMES = 1

/** Gold Goals destination: the goal planner and the jeweller schemes tracker as two tabs. */
@Composable
fun GoldGoalsTabsScreen(
    goldSilverViewModel: GoldSilverViewModel,
    onBack: () -> Unit
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(TAB_GOALS) }
    val stateHolder = rememberSaveableStateHolder()
    val tabs: @Composable () -> Unit = {
        GoldGoalsTabRow(selectedTab = selectedTab, onSelect = { selectedTab = it })
    }

    stateHolder.SaveableStateProvider(selectedTab) {
        if (selectedTab == TAB_GOALS) {
            GoalPlannerScreen(
                goldSilverViewModel = goldSilverViewModel,
                onBack = onBack,
                headerTabs = tabs
            )
        } else {
            SchemesScreen(
                goldSilverViewModel = goldSilverViewModel,
                onBack = onBack,
                title = stringResource(R.string.title_gold_goals),
                headerTabs = tabs
            )
        }
    }
}

@Composable
private fun GoldGoalsTabRow(selectedTab: Int, onSelect: (Int) -> Unit) {
    val colors = schemeColors()
    Row(modifier = Modifier.fillMaxWidth()) {
        listOf(
            TAB_GOALS to R.string.schemes_tab_goals,
            TAB_SCHEMES to R.string.schemes_tab_schemes
        ).forEach { (tab, labelRes) ->
            val selected = tab == selectedTab
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .selectable(selected = selected, role = Role.Tab, onClick = { onSelect(tab) })
                    .testTag(if (tab == TAB_GOALS) "tab_goals" else "tab_schemes"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(labelRes),
                    color = if (selected) colors.gold else colors.textSecondary,
                    fontSize = 14.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(if (selected) colors.gold else Color.Transparent)
                )
            }
        }
    }
}
