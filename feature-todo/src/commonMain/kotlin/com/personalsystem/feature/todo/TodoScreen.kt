package com.personalsystem.feature.todo

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personalsystem.ui.ComingSoonCard
import com.personalsystem.ui.GameText

/** Phase 1 builds the quest board here: list, details, and the new quest form. */
@Composable
fun TodoScreen(modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        GameText("Quest board", size = 40.sp, display = true)
        ComingSoonCard(
            "Quests",
            "Phase 1",
            "Create quests on their own, linked to a campaign (Theory, Practical or Research) or to the skill tree, with a fixed countdown, due date, priority, repeat and notes.",
        )
    }
}
