@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.harsha.schedy.ui.more

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.harsha.schedy.data.MembersSyncRepository
import com.harsha.schedy.ui.components.ExpressiveGroupedList
import com.harsha.schedy.ui.components.ExpressiveListRow
import com.harsha.schedy.ui.components.StudyTopBar
import com.harsha.schedy.ui.theme.AppTokens

/** More tab: a list of extra pages. Currently: Members. */
@Composable
fun MoreScreen(onMembersClick: () -> Unit = {}) {
    val count = MembersSyncRepository.members.size
    Scaffold(
        topBar = { StudyTopBar(title = "More") },
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { innerPadding ->
        Column(
            Modifier.fillMaxSize().padding(innerPadding).verticalScroll(rememberScrollState())
                .padding(horizontal = AppTokens.ScreenMargin).padding(top = 8.dp, bottom = 32.dp),
        ) {
            ExpressiveGroupedList(listOf("members")) { _, pos ->
                ExpressiveListRow(
                    pos = pos,
                    leadingIcon = Icons.Outlined.Groups,
                    title = "Members",
                    subtitle = if (count > 0) "$count members" else "Congregation members",
                    onClick = onMembersClick,
                    showChevron = true,
                )
            }
        }
    }
}
