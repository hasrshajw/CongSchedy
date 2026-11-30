@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.harsha.myapplication.ui.notes

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.harsha.myapplication.data.NoteItem

/** Number of assembly programs that group into a single list card (BR, CO). */
const val AssemblyProgramCount = 2

private val ProgramLabels = listOf(
    "Branch Representative",
    "Circuit Overseer",
)

/** Display name for program index (0 = Branch Representative, 1 = Circuit Overseer). */
fun assemblyProgramLabel(index: Int): String =
    ProgramLabels.getOrElse(index) { "Program" }

/**
 * Which assembly program a note belongs to, or null if it is a normal note.
 *
 * Matches when the title starts with / equals the program name (optionally with
 * ":", " -", or a space), especially notes in the Assemblies folder.
 */
fun assemblyProgramIndex(note: NoteItem): Int? {
    val title = note.title.trim()
    if (title.isEmpty()) return null
    for (i in ProgramLabels.indices) {
        val label = ProgramLabels[i]
        val match = title.equals(label, ignoreCase = true) ||
            title.startsWith("$label ", ignoreCase = true) ||
            title.startsWith("$label:", ignoreCase = true) ||
            title.startsWith("$label -", ignoreCase = true) ||
            title.startsWith("$label–", ignoreCase = true) ||
            title.startsWith("$label—", ignoreCase = true)
        if (match) return i
    }
    return null
}

fun isAssemblyProgramNote(note: NoteItem): Boolean = assemblyProgramIndex(note) != null

/**
 * One card in the Notes list that stands in for every note of a given assembly program
 * (Branch Representative or Circuit Overseer). Tapping opens that program via [onClick].
 */
@Composable
fun AssemblyProgramGroupCard(
    programIndex: Int,
    noteCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val corner by animateDpAsState(
        if (pressed) 18.dp else 28.dp,
        MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "assemblyGroupCorner",
    )
    val accent = colors.primary
    val base = colors.surfaceContainerLow
    val container = remember(accent, base) { lerp(base, accent, 0.14f) }
    val edge = remember(accent, colors.outlineVariant) { lerp(colors.outlineVariant, accent, 0.55f) }
    val label = assemblyProgramLabel(programIndex)
    val countLabel = when (noteCount) {
        0 -> "No notes yet"
        1 -> "1 note"
        else -> "$noteCount notes"
    }

    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(corner),
        colors = CardDefaults.cardColors(containerColor = container),
        border = BorderStroke(1.dp, edge),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        interactionSource = interaction,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = MaterialShapes.Cookie6Sided.toShape(),
                color = accent.copy(alpha = 0.42f),
                modifier = Modifier.size(52.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Default.Groups,
                        contentDescription = null,
                        tint = lerp(accent, colors.onSurface, 0.35f),
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = label,
                    style = typography.titleMediumEmphasized,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = countLabel,
                    style = typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
