package com.harsha.schedy.ui.home

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/**
 * Fixed Google-style tonal colours for the Home screen (red / blue / green / yellow).
 * They do NOT follow the app theme, so Home stays colourful however the theme colours change.
 */
@Immutable
internal data class HomeTone(
    val container: Color,    // card / button background
    val onContainer: Color,  // text + icons on [container]
    val accent: Color,       // section titles, small highlights on the sheet background
)

internal enum class HomeToneKind { Red, Blue, Green, Yellow }

@Composable
internal fun homeTone(kind: HomeToneKind): HomeTone {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    return when (kind) {
        HomeToneKind.Red -> if (dark) HomeTone(Color(0xFF8C1D18), Color(0xFFF9DEDC), Color(0xFFF2B8B5))
        else HomeTone(Color(0xFFF9DEDC), Color(0xFF410E0B), Color(0xFFB3261E))
        HomeToneKind.Blue -> if (dark) HomeTone(Color(0xFF0842A0), Color(0xFFD3E3FD), Color(0xFFA8C7FA))
        else HomeTone(Color(0xFFD3E3FD), Color(0xFF041E49), Color(0xFF0B57D0))
        HomeToneKind.Green -> if (dark) HomeTone(Color(0xFF0F5223), Color(0xFFC4EED0), Color(0xFF6DD58C))
        else HomeTone(Color(0xFFC4EED0), Color(0xFF072711), Color(0xFF146C2E))
        HomeToneKind.Yellow -> if (dark) HomeTone(Color(0xFF5B4A00), Color(0xFFFFE9A8), Color(0xFFFFD85A))
        else HomeTone(Color(0xFFFFE9A8), Color(0xFF3B2F00), Color(0xFF7A5900))
    }
}
