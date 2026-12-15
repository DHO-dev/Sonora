package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

object SonoraIcons {
    private fun buildVector(
        name: String,
        autoMirror: Boolean = false,
        vararg paths: String,
    ): ImageVector {
        val builder = ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
            autoMirror = autoMirror,
        )
        for (d in paths) {
            builder.addPath(
                pathData = PathParser().parsePathString(d).toNodes(),
                pathFillType = PathFillType.NonZero,
                fill = SolidColor(Color.Black),
            )
        }
        return builder.build()
    }

    val LibraryMusicFilled: ImageVector by lazy { buildVector("LibraryMusicFilled", paths = arrayOf("M20 2 L8 2 c-1.1 0 -2 0.9 -2 2 v12 c0 1.1 0.9 2 2 2 h12 c1.1 0 2 -0.9 2 -2 L22 4 c0 -1.1 -0.9 -2 -2 -2 Z M18 7 h-3 v5.5 c0 1.38 -1.12 2.5 -2.5 2.5 S10 13.88 10 12.5 s1.12 -2.5 2.5 -2.5 c0.57 0 1.08 0.19 1.5 0.51 L14 5 h4 v2 Z M4 6 L2 6 v14 c0 1.1 0.9 2 2 2 h14 v-2 L4 20 L4 6 Z")) }
    val LibraryMusicOutlined: ImageVector by lazy { buildVector("LibraryMusicOutlined", paths = arrayOf("M20 2 L8 2 c-1.1 0 -2 0.9 -2 2 v12 c0 1.1 0.9 2 2 2 h12 c1.1 0 2 -0.9 2 -2 L22 4 c0 -1.1 -0.9 -2 -2 -2 Z M20 16 L8 16 L8 4 h12 v12 Z M12.5 15 c1.38 0 2.5 -1.12 2.5 -2.5 L15 7 h3 L18 5 h-4 v5.51 c-0.42 -0.32 -0.93 -0.51 -1.5 -0.51 c-1.38 0 -2.5 1.12 -2.5 2.5 s1.12 2.5 2.5 2.5 Z M4 6 L2 6 v14 c0 1.1 0.9 2 2 2 h14 v-2 L4 20 L4 6 Z")) }
    val LibraryMusicRounded: ImageVector by lazy { buildVector("LibraryMusicRounded", paths = arrayOf("M20 2 L8 2 c-1.1 0 -2 0.9 -2 2 v12 c0 1.1 0.9 2 2 2 h12 c1.1 0 2 -0.9 2 -2 L22 4 c0 -1.1 -0.9 -2 -2 -2 Z M17 7 h-2 v5.37 c0 1.27 -0.9 2.44 -2.16 2.6 c-1.69 0.23 -3.11 -1.25 -2.8 -2.95 c0.2 -1.1 1.18 -1.95 2.3 -2.02 c0.63 -0.04 1.2 0.16 1.66 0.51 L14 6 c0 -0.55 0.45 -1 1 -1 h2 c0.55 0 1 0.45 1 1 s-0.45 1 -1 1 Z M3 6 c-0.55 0 -1 0.45 -1 1 v13 c0 1.1 0.9 2 2 2 h13 c0.55 0 1 -0.45 1 -1 s-0.45 -1 -1 -1 L5 20 c-0.55 0 -1 -0.45 -1 -1 L4 7 c0 -0.55 -0.45 -1 -1 -1 Z")) }
    val GraphicEq: ImageVector by lazy { buildVector("GraphicEq", paths = arrayOf("M8 18 c0.55 0 1 -0.45 1 -1 L9 7 c0 -0.55 -0.45 -1 -1 -1 s-1 0.45 -1 1 v10 c0 0.55 0.45 1 1 1 Z M12 22 c0.55 0 1 -0.45 1 -1 L13 3 c0 -0.55 -0.45 -1 -1 -1 s-1 0.45 -1 1 v18 c0 0.55 0.45 1 1 1 Z M4 14 c0.55 0 1 -0.45 1 -1 v-2 c0 -0.55 -0.45 -1 -1 -1 s-1 0.45 -1 1 v2 c0 0.55 0.45 1 1 1 Z M16 18 c0.55 0 1 -0.45 1 -1 L17 7 c0 -0.55 -0.45 -1 -1 -1 s-1 0.45 -1 1 v10 c0 0.55 0.45 1 1 1 Z M19 11 v2 c0 0.55 0.45 1 1 1 s1 -0.45 1 -1 v-2 c0 -0.55 -0.45 -1 -1 -1 s-1 0.45 -1 1 Z")) }
    val DeleteOutline: ImageVector by lazy { buildVector("DeleteOutline", paths = arrayOf("M6 19 c0 1.1 0.9 2 2 2 h8 c1.1 0 2 -0.9 2 -2 L18 9 c0 -1.1 -0.9 -2 -2 -2 L8 7 c-1.1 0 -2 0.9 -2 2 v10 Z M9 9 h6 c0.55 0 1 0.45 1 1 v8 c0 0.55 -0.45 1 -1 1 L9 19 c-0.55 0 -1 -0.45 -1 -1 v-8 c0 -0.55 0.45 -1 1 -1 Z M15.5 4 l-0.71 -0.71 c-0.18 -0.18 -0.44 -0.29 -0.7 -0.29 L9.91 3 c-0.26 0 -0.52 0.11 -0.7 0.29 L8.5 4 L6 4 c-0.55 0 -1 0.45 -1 1 s0.45 1 1 1 h12 c0.55 0 1 -0.45 1 -1 s-0.45 -1 -1 -1 h-2.5 Z")) }
    val DownloadForOffline: ImageVector by lazy { buildVector("DownloadForOffline", paths = arrayOf("M12 2 C6.49 2 2 6.49 2 12 s4.49 10 10 10 s10 -4.49 10 -10 S17.51 2 12 2 Z M11 10 V7 c0 -0.55 0.45 -1 1 -1 h0 c0.55 0 1 0.45 1 1 v3 h1.79 c0.45 0 0.67 0.54 0.35 0.85 l-2.79 2.79 c-0.2 0.2 -0.51 0.2 -0.71 0 l-2.79 -2.79 C8.54 10.54 8.76 10 9.21 10 H11 Z M16 17 H8 c-0.55 0 -1 -0.45 -1 -1 v0 c0 -0.55 0.45 -1 1 -1 h8 c0.55 0 1 0.45 1 1 v0 C17 16.55 16.55 17 16 17 Z")) }
    val PlaylistAdd: ImageVector by lazy { buildVector("PlaylistAdd", autoMirror = true, paths = arrayOf("M13 10 L3 10 c-0.55 0 -1 0.45 -1 1 s0.45 1 1 1 h10 c0.55 0 1 -0.45 1 -1 s-0.45 -1 -1 -1 Z M13 6 L3 6 c-0.55 0 -1 0.45 -1 1 s0.45 1 1 1 h10 c0.55 0 1 -0.45 1 -1 s-0.45 -1 -1 -1 Z M18 14 v-3 c0 -0.55 -0.45 -1 -1 -1 s-1 0.45 -1 1 v3 h-3 c-0.55 0 -1 0.45 -1 1 s0.45 1 1 1 h3 v3 c0 0.55 0.45 1 1 1 s1 -0.45 1 -1 v-3 h3 c0.55 0 1 -0.45 1 -1 s-0.45 -1 -1 -1 h-3 Z M3 16 h6 c0.55 0 1 -0.45 1 -1 s-0.45 -1 -1 -1 L3 14 c-0.55 0 -1 0.45 -1 1 s0.45 1 1 1 Z")) }
    val Pause: ImageVector by lazy { buildVector("Pause", paths = arrayOf("M8 19 c1.1 0 2 -0.9 2 -2 L10 7 c0 -1.1 -0.9 -2 -2 -2 s-2 0.9 -2 2 v10 c0 1.1 0.9 2 2 2 Z M14 7 v10 c0 1.1 0.9 2 2 2 s2 -0.9 2 -2 L18 7 c0 -1.1 -0.9 -2 -2 -2 s-2 0.9 -2 2 Z")) }
    val SkipNext: ImageVector by lazy { buildVector("SkipNext", paths = arrayOf("M7.58 16.89 l5.77 -4.07 c0.56 -0.4 0.56 -1.24 0 -1.63 L7.58 7.11 C6.91 6.65 6 7.12 6 7.93 v8.14 c0 0.81 0.91 1.28 1.58 0.82 Z M16 7 v10 c0 0.55 0.45 1 1 1 s1 -0.45 1 -1 V7 c0 -0.55 -0.45 -1 -1 -1 s-1 0.45 -1 1 Z")) }
    val SkipPrevious: ImageVector by lazy { buildVector("SkipPrevious", paths = arrayOf("M7 6 c0.55 0 1 0.45 1 1 v10 c0 0.55 -0.45 1 -1 1 s-1 -0.45 -1 -1 L6 7 c0 -0.55 0.45 -1 1 -1 Z M10.66 12.82 l5.77 4.07 c0.66 0.47 1.58 -0.01 1.58 -0.82 L18.01 7.93 c0 -0.81 -0.91 -1.28 -1.58 -0.82 l-5.77 4.07 c-0.57 0.4 -0.57 1.24 0 1.64 Z")) }
    val WifiOff: ImageVector by lazy { buildVector("WifiOff", paths = arrayOf("M20.06 10.14 c0.56 0.46 1.38 0.42 1.89 -0.09 c0.59 -0.59 0.55 -1.57 -0.1 -2.1 c-3.59 -2.94 -8.2 -4.03 -12.55 -3.26 l2.59 2.59 c2.89 -0.03 5.8 0.92 8.17 2.86 Z M17.79 11.97 c-0.78 -0.57 -1.63 -1 -2.52 -1.3 l2.95 2.95 c0.24 -0.58 0.1 -1.27 -0.43 -1.65 Z M13.95 16.23 c-1.22 -0.63 -2.68 -0.63 -3.91 0 c-0.59 0.31 -0.7 1.12 -0.23 1.59 l1.47 1.47 c0.39 0.39 1.02 0.39 1.41 0 l1.47 -1.47 c0.49 -0.47 0.39 -1.28 -0.21 -1.59 Z M19.68 17.9 L4.12 2.34 c-0.39 -0.39 -1.02 -0.39 -1.41 0 c-0.39 0.39 -0.39 1.02 0 1.41 L5.05 6.1 c-1.01 0.5 -1.99 1.11 -2.89 1.85 c-0.65 0.53 -0.69 1.51 -0.1 2.1 c0.51 0.51 1.32 0.56 1.87 0.1 c1 -0.82 2.1 -1.46 3.25 -1.93 l2.23 2.23 c-1.13 0.3 -2.21 0.8 -3.19 1.51 c-0.69 0.5 -0.73 1.51 -0.13 2.11 l0.01 0.01 c0.49 0.49 1.26 0.54 1.83 0.13 c1.19 -0.84 2.58 -1.26 3.97 -1.29 l6.37 6.37 c0.39 0.39 1.02 0.39 1.41 0 c0.39 -0.37 0.39 -1 0 -1.39 Z")) }
    val Tune: ImageVector by lazy { buildVector("Tune", paths = arrayOf("M3 18 c0 0.55 0.45 1 1 1 h5 v-2 L4 17 c-0.55 0 -1 0.45 -1 1 Z M3 6 c0 0.55 0.45 1 1 1 h9 L13 5 L4 5 c-0.55 0 -1 0.45 -1 1 Z M13 20 v-1 h7 c0.55 0 1 -0.45 1 -1 s-0.45 -1 -1 -1 h-7 v-1 c0 -0.55 -0.45 -1 -1 -1 s-1 0.45 -1 1 v4 c0 0.55 0.45 1 1 1 s1 -0.45 1 -1 Z M7 10 v1 L4 11 c-0.55 0 -1 0.45 -1 1 s0.45 1 1 1 h3 v1 c0 0.55 0.45 1 1 1 s1 -0.45 1 -1 v-4 c0 -0.55 -0.45 -1 -1 -1 s-1 0.45 -1 1 Z M21 12 c0 -0.55 -0.45 -1 -1 -1 h-9 v2 h9 c0.55 0 1 -0.45 1 -1 Z M16 9 c0.55 0 1 -0.45 1 -1 L17 7 h3 c0.55 0 1 -0.45 1 -1 s-0.45 -1 -1 -1 h-3 L17 4 c0 -0.55 -0.45 -1 -1 -1 s-1 0.45 -1 1 v4 c0 0.55 0.45 1 1 1 Z")) }
    val AutoAwesome: ImageVector by lazy { buildVector("AutoAwesome", paths = arrayOf("M19.46 8 l0.79 -1.75 L22 5.46 c0.39 -0.18 0.39 -0.73 0 -0.91 l-1.75 -0.79 L19.46 2 c-0.18 -0.39 -0.73 -0.39 -0.91 0 l-0.79 1.75 L16 4.54 c-0.39 0.18 -0.39 0.73 0 0.91 l1.75 0.79 L18.54 8 C18.72 8.39 19.28 8.39 19.46 8 Z M11.5 9.5 L9.91 6 C9.56 5.22 8.44 5.22 8.09 6 L6.5 9.5 L3 11.09 c-0.78 0.36 -0.78 1.47 0 1.82 l3.5 1.59 L8.09 18 c0.36 0.78 1.47 0.78 1.82 0 l1.59 -3.5 l3.5 -1.59 c0.78 -0.36 0.78 -1.47 0 -1.82 L11.5 9.5 Z M18.54 16 l-0.79 1.75 L16 18.54 c-0.39 0.18 -0.39 0.73 0 0.91 l1.75 0.79 L18.54 22 c0.18 0.39 0.73 0.39 0.91 0 l0.79 -1.75 L22 19.46 c0.39 -0.18 0.39 -0.73 0 -0.91 l-1.75 -0.79 L19.46 16 C19.28 15.61 18.72 15.61 18.54 16 Z")) }
    val MusicNote: ImageVector by lazy { buildVector("MusicNote", paths = arrayOf("M12 5 v8.55 c-0.94 -0.54 -2.1 -0.75 -3.33 -0.32 c-1.34 0.48 -2.37 1.67 -2.61 3.07 c-0.46 2.74 1.86 5.08 4.59 4.65 c1.96 -0.31 3.35 -2.11 3.35 -4.1 V7 h2 c1.1 0 2 -0.9 2 -2 s-0.9 -2 -2 -2 h-2 c-1.1 0 -2 0.9 -2 2 Z")) }
    val Shuffle: ImageVector by lazy { buildVector("Shuffle", paths = arrayOf("M10.59 9.17 L6.12 4.7 c-0.39 -0.39 -1.02 -0.39 -1.41 0 c-0.39 0.39 -0.39 1.02 0 1.41 l4.46 4.46 l1.42 -1.4 Z M15.35 4.85 l1.19 1.19 L4.7 17.88 c-0.39 0.39 -0.39 1.02 0 1.41 c0.39 0.39 1.02 0.39 1.41 0 L17.96 7.46 l1.19 1.19 c0.31 0.31 0.85 0.09 0.85 -0.36 L20 4.5 c0 -0.28 -0.22 -0.5 -0.5 -0.5 h-3.79 c-0.45 0 -0.67 0.54 -0.36 0.85 Z M14.83 13.41 l-1.41 1.41 l3.13 3.13 l-1.2 1.2 c-0.31 0.31 -0.09 0.85 0.36 0.85 h3.79 c0.28 0 0.5 -0.22 0.5 -0.5 v-3.79 c0 -0.45 -0.54 -0.67 -0.85 -0.35 l-1.19 1.19 l-3.13 -3.14 Z")) }
    val Repeat: ImageVector by lazy { buildVector("Repeat", paths = arrayOf("M7 7 h10 v1.79 c0 0.45 0.54 0.67 0.85 0.35 l2.79 -2.79 c0.2 -0.2 0.2 -0.51 0 -0.71 l-2.79 -2.79 c-0.31 -0.31 -0.85 -0.09 -0.85 0.36 L17 5 L6 5 c-0.55 0 -1 0.45 -1 1 v4 c0 0.55 0.45 1 1 1 s1 -0.45 1 -1 L7 7 Z M17 17 L7 17 v-1.79 c0 -0.45 -0.54 -0.67 -0.85 -0.35 l-2.79 2.79 c-0.2 0.2 -0.2 0.51 0 0.71 l2.79 2.79 c0.31 0.31 0.85 0.09 0.85 -0.36 L7 19 h11 c0.55 0 1 -0.45 1 -1 v-4 c0 -0.55 -0.45 -1 -1 -1 s-1 0.45 -1 1 v3 Z")) }
    val RepeatOne: ImageVector by lazy { buildVector("RepeatOne", paths = arrayOf("M7 7 h10 v1.79 c0 0.45 0.54 0.67 0.85 0.35 l2.79 -2.79 c0.2 -0.2 0.2 -0.51 0 -0.71 l-2.79 -2.79 c-0.31 -0.31 -0.85 -0.09 -0.85 0.36 L17 5 L6 5 c-0.55 0 -1 0.45 -1 1 v4 c0 0.55 0.45 1 1 1 s1 -0.45 1 -1 L7 7 Z M17 17 L7 17 v-1.79 c0 -0.45 -0.54 -0.67 -0.85 -0.35 l-2.79 2.79 c-0.2 0.2 -0.2 0.51 0 0.71 l2.79 2.79 c0.31 0.31 0.85 0.09 0.85 -0.36 L7 19 h11 c0.55 0 1 -0.45 1 -1 v-4 c0 -0.55 -0.45 -1 -1 -1 s-1 0.45 -1 1 v3 Z M13 14.25 L13 9.81 c0 -0.45 -0.36 -0.81 -0.81 -0.81 c-0.13 0 -0.25 0.03 -0.36 0.09 l-1.49 0.74 c-0.21 0.1 -0.34 0.32 -0.34 0.55 c0 0.34 0.28 0.62 0.62 0.62 h0.88 v3.25 c0 0.41 0.34 0.75 0.75 0.75 s0.75 -0.34 0.75 -0.75 Z")) }
}
