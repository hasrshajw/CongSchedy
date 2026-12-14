@file:OptIn(ExperimentalMaterial3Api::class)

package com.harsha.schedy.ui.meetings

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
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
import androidx.compose.ui.unit.Dp
import com.harsha.schedy.data.ScheduleSync
import com.harsha.schedy.telemetry.CrashReporter
import com.harsha.schedy.ui.components.PullRefreshLoadingIndicator
import com.harsha.schedy.ui.theme.AppTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Shell shared by the Midweek, Sunday and Field Service pages:
 *  - syncs [sync] when the page opens (1 read when nothing changed),
 *  - pull down = the same sync as app open,
 *  - [hasData] false = a centred "No data found" (scrollable, so pull-to-refresh also works there).
 *
 * Pull indicator matches Home / Meetings: M3 Expressive [PullRefreshLoadingIndicator].
 *
 * [topPadding] is the top bar's height; [content] is the page body (it fills the box and scrolls itself).
 */
@Composable
internal fun SyncedBox(
    sync: ScheduleSync,
    hasData: Boolean,
    topPadding: Dp,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var refreshing by remember { mutableStateOf(false) }
    val pullRefreshState = rememberPullToRefreshState()

    LaunchedEffect(sync) { sync.syncInBackground() }

    fun refresh() {
        if (refreshing) return
        scope.launch {
            refreshing = true
            // Keep the indicator up for a minimum time so it never just flashes (same as Home).
            val minimumShown = launch { delay(600) }
            try {
                sync.sync()
            } catch (e: Exception) {
                CrashReporter.record("ScheduleSync/${sync.kind.id}", e, "Refresh failed")
                Toast.makeText(context, "Couldn't refresh. Check your connection.", Toast.LENGTH_SHORT).show()
            } finally {
                minimumShown.join()
                refreshing = false
            }
        }
    }

    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = ::refresh,
        state = pullRefreshState,
        modifier = Modifier.fillMaxSize().padding(top = topPadding),
        indicator = {
            PullRefreshLoadingIndicator(
                state = pullRefreshState,
                isRefreshing = refreshing,
                modifier = Modifier.align(Alignment.TopCenter),
            )
        },
    ) {
        if (hasData) content()
        else Column(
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
    }
}

/** Assignee text for a part: one line per non-blank value, "label: name" or just "name" (label null). */
internal fun labeledLines(vararg lines: Pair<String?, String>): String =
    lines.filter { it.second.isNotBlank() }
        .joinToString("\n") { (label, name) -> if (label == null) name else "$label: $name" }
