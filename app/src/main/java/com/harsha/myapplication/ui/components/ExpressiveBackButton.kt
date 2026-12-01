package com.harsha.myapplication.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.dp

/**
 * The app's one back button, built on the Material 3 Expressive tonal icon button.
 *
 *  - 40dp visual container (the M3 "small" icon button size) with a 24dp arrow, inside a 48dp
 *    touch-target box. With the top bar's 4dp slot inset that puts the circle 8dp and the arrow
 *    glyph 16dp from the screen edge, which is the M3 spec and lines up with the 16dp content margin.
 *  - Round at rest; the container morphs shape on press ([IconButtonDefaults.shapes]).
 *
 * Use it in every top bar so they all match.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveBackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String = "Back",
) {
    // Do NOT force a size here: the button is a 40dp container inside a 48dp touch-target box.
    // A fixed .size(40.dp) from outside clamps that box to 40dp and pulls the arrow 4dp off the
    // M3 16dp mark.
    FilledTonalIconButton(
        onClick = onClick,
        modifier = modifier,
        shapes = IconButtonDefaults.shapes(),
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
    ) {
        Icon(
            Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = contentDescription,
            modifier = Modifier.size(24.dp),
        )
    }
}
