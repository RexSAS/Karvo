package com.karvo.ui.racers

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * The Racers mark: a racer in a downhill tuck. "skiing" from Temaki (github.com/rapideditor/temaki), CC0 1.0
 * (public domain, no credit needed). One colour, so Icon tints it like any Material icon.
 */
val RacerIcon: ImageVector by lazy {
    ImageVector.Builder("Skiing", 24.dp, 24.dp, 50f, 50f).addPath(
        addPathNodes(
            "M44.17 18.64c2.12 0 3.83-1.73 3.83-3.86s-1.71-3.85-3.83-3.85c-2.11 0-3.82 1.72-3.82 3.85s1.72 3.86 3.82 3.86" +
                "m-1.08 26.44L2.79 21.22L2 22.58l40.28 23.87c1.85 1.11 4.23.5 5.33-1.37l-1.34-.81a2.313 2.313 0 0 1-3.19.81z" +
                "m3.88-17.91l-6.85-4.03l-.79-10.34a4.18 4.18 0 0 0-1.76-3.03L27.7 3.88a5.03 5.03 0 0 0-7.04 1.4c-.86 1.29-1.1 2.92-.68 4.24" +
                "l2.68 8.84l-8.08 2.6a3.16 3.16 0 0 0-1.93 2.54c-.21 1.72 1.06 2.86 2.77 3.06c.39.05.65-.07 1.01-.16l11.03-3.68" +
                "c.81-.3 1.69-1.11 1.78-1.81c.06-.51.23-.95.12-1.25l-1.68-6.05l6.63 3.98l.8 5.8c.07 1.01.53 1.74 1.3 2.18l8.67 5.11" +
                "c.95.53 2.15.17 2.67-.8c.53-.96.17-2.18-.78-2.7z",
        ),
        fill = SolidColor(Color.Black),
    ).build()
}
