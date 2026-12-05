package com.personalsystem.feature.selfdev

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

/** Phase 3 builds the skill tree here: item types as templates, books, goals, daily and hourly habits. */
@Composable
fun SelfDevScreen(modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        GameText("Skill tree", size = 40.sp, display = true)
        ComingSoonCard(
            "Skills",
            "Phase 3",
            "Books and courses with a chapter map, daily habits with a streak calendar, and hourly habits where every hour must count.",
        )
    }
}
