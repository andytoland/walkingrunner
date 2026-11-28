package com.antti.walkingrunner.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/** Simple built-in icons so the app does not need the huge extended icon library. */

val PauseIcon: ImageVector = ImageVector.Builder(
    name = "Pause",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f
).apply {
    path(fill = SolidColor(Color.Black)) {
        moveTo(9f, 6f)
        lineTo(11.4f, 6f)
        lineTo(11.4f, 18f)
        lineTo(9f, 18f)
        close()
        moveTo(12.6f, 6f)
        lineTo(15f, 6f)
        lineTo(15f, 18f)
        lineTo(12.6f, 18f)
        close()
    }
}.build()

val StopIcon: ImageVector = ImageVector.Builder(
    name = "Stop",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f
).apply {
    path(fill = SolidColor(Color.Black)) {
        moveTo(7f, 7f)
        lineTo(17f, 7f)
        lineTo(17f, 17f)
        lineTo(7f, 17f)
        close()
    }
}.build()

val MinusIcon: ImageVector = ImageVector.Builder(
    name = "Minus",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f
).apply {
    path(fill = SolidColor(Color.Black)) {
        moveTo(5f, 11f)
        lineTo(19f, 11f)
        lineTo(19f, 13f)
        lineTo(5f, 13f)
        close()
    }
}.build()
