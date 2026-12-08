@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.harsha.schedy.ui.more

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.harsha.schedy.data.MembersSyncRepository
import com.harsha.schedy.telemetry.CrashReporter
import com.harsha.schedy.ui.components.ExpressiveBackButton
import com.harsha.schedy.ui.components.ExpressiveGroupedList
import com.harsha.schedy.ui.components.ExpressiveListRow
import com.harsha.schedy.ui.components.StudyTopBar
import com.harsha.schedy.ui.theme.AppTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * All congregation members, added from the admin website (members.html).
 * Opening the page runs the same version check as app open (1 read when nothing changed); pull down = the same sync.
 */
@Composable
fun MembersScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var refreshing by remember { mutableStateOf(false) }
    val pullRefreshState = rememberPullToRefreshState()
    val members = MembersSyncRepository.members

    LaunchedEffect(Unit) { MembersSyncRepository.syncInBackground() }

    fun refresh() {
        if (refreshing) return
        scope.launch {
            refreshing = true
            // Keep the indicator up for a minimum time so it never just flashes (same as Home / People).
            val minimumShown = launch { delay(600) }
            try { MembersSyncRepository.sync() }
            catch (e: Exception) {
                CrashReporter.record("MembersSync", e, "Refresh failed")
                Toast.makeText(context, "Couldn't refresh. Check your connection.", Toast.LENGTH_SHORT).show()
            }
            minimumShown.join()
            refreshing = false
        }
    }

    Scaffold(
        topBar = {
            StudyTopBar(
                title = "Members",
                subtitle = if (members.isEmpty()) null else "${members.size} members",
                navigationIcon = { ExpressiveBackButton(onClick = onBack) },
            )
        },
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = refreshing,
            onRefresh = ::refresh,
            state = pullRefreshState,
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            indicator = {
                // M3 Expressive morphing LoadingIndicator, same as Home and People.
                PullToRefreshDefaults.LoadingIndicator(
                    state = pullRefreshState,
                    isRefreshing = refreshing,
                    modifier = Modifier.align(Alignment.TopCenter),
                )
            },
        ) {
            if (members.isEmpty()) {
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = AppTokens.ScreenMargin),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        "No data found",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                        .padding(horizontal = AppTokens.ScreenMargin).padding(top = 8.dp, bottom = 32.dp),
                ) {
                    ExpressiveGroupedList(members) { m, pos ->
                        ExpressiveListRow(
                            pos = pos,
                            leadingIcon = Icons.Outlined.Person,
                            title = m.name,
                            subtitle = listOf(m.role, m.group, m.family).filter { it.isNotEmpty() }.joinToString(" · ").ifEmpty { null },
                            onClick = {},
                        )
                    }
                }
            }
        }
    }
}
