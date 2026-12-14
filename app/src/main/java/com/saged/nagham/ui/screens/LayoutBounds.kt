package com.saged.nagham.ui.screens

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.positionInRoot

/**
 * The rectangle this layout occupies in the root of the composition.
 *
 * Compose moved boundsInRoot() out of LayoutCoordinates and the screen code
 * still asks for it, so it is provided here, next to the screen that needs it.
 * Used to hand the cover art's position to the shared-element transition.
 */
fun LayoutCoordinates.boundsInRoot(): Rect {
    val topLeft = positionInRoot()
    return Rect(
        left = topLeft.x,
        top = topLeft.y,
        right = topLeft.x + size.width,
        bottom = topLeft.y + size.height,
    )
}
