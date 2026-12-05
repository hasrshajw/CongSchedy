@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.harsha.schedy.ui.meetings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.harsha.schedy.ui.components.ExpressiveBackButton
import com.harsha.schedy.ui.components.StudyTopBar

/** Blank page with only the top bar and a back arrow (content comes later). */
@Composable
private fun BlankMeetingScreen(title: String, onBack: () -> Unit) {
    Scaffold(
        topBar = {
            StudyTopBar(
                title = title,
                navigationIcon = { ExpressiveBackButton(onClick = onBack) },
            )
        },
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { innerPadding ->
        Box(Modifier.fillMaxSize().padding(innerPadding))
    }
}

/** Opened from the Midweek meeting row on the Meetings tab. Intentionally blank for now. */
@Composable
fun MidweekMeetingScreen(onBack: () -> Unit) = BlankMeetingScreen("Midweek Meeting", onBack)

/** Opened from the Field Service meeting row on the Meetings tab. Intentionally blank for now. */
@Composable
fun FieldServiceMeetingScreen(onBack: () -> Unit) = BlankMeetingScreen("Field Service Meeting", onBack)

/** Opened from the Sunday meeting row on the Meetings tab. Intentionally blank for now. */
@Composable
fun SundayMeetingScreen(onBack: () -> Unit) = BlankMeetingScreen("Sunday Meeting", onBack)
