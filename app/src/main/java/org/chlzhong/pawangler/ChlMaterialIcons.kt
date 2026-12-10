package org.chlzhong.pawangler

import androidx.compose.material.icons.materialIcon
import androidx.compose.material.icons.materialPath
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.vector.ImageVector

// Material Symbols that are not in material-icons-core, drawn here instead of pulling in the large extended icon library.


/** Material "filter_list" icon (not in the core icon set; drawn here to avoid the large extended icon library). */
val FilterListIcon: ImageVector by lazy {
    materialIcon(name = "Filled.FilterList") {
        materialPath {
            moveTo(10.0f, 18.0f)
            horizontalLineToRelative(4.0f)
            verticalLineToRelative(-2.0f)
            horizontalLineToRelative(-4.0f)
            verticalLineToRelative(2.0f)
            close()
            moveTo(3.0f, 6.0f)
            verticalLineToRelative(2.0f)
            horizontalLineToRelative(18.0f)
            verticalLineTo(6.0f)
            horizontalLineTo(3.0f)
            close()
            moveTo(6.0f, 13.0f)
            horizontalLineToRelative(12.0f)
            verticalLineToRelative(-2.0f)
            horizontalLineTo(6.0f)
            verticalLineToRelative(2.0f)
            close()
        }
    }
}

/** Material "sort" icon (also drawn here). */
val SortIcon: ImageVector by lazy {
    materialIcon(name = "Filled.Sort") {
        materialPath {
            moveTo(3.0f, 18.0f)
            horizontalLineToRelative(6.0f)
            verticalLineToRelative(-2.0f)
            horizontalLineTo(3.0f)
            verticalLineToRelative(2.0f)
            close()
            moveTo(3.0f, 6.0f)
            verticalLineToRelative(2.0f)
            horizontalLineToRelative(18.0f)
            verticalLineTo(6.0f)
            horizontalLineTo(3.0f)
            close()
            moveTo(3.0f, 13.0f)
            horizontalLineToRelative(12.0f)
            verticalLineToRelative(-2.0f)
            horizontalLineTo(3.0f)
            verticalLineToRelative(2.0f)
            close()
        }
    }
}

// ---- icons for the Settings sections (simple geometric shapes, drawn here for the same reason) ----

/** "Appearance": a ring with a half-filled disc (contrast). */
val AppearanceIcon: ImageVector by lazy {
    materialIcon(name = "Filled.Appearance") {
        materialPath(pathFillType = PathFillType.EvenOdd) {
            moveTo(12.0f, 2.0f)
            arcTo(10.0f, 10.0f, 0.0f, true, true, 12.0f, 22.0f)
            arcTo(10.0f, 10.0f, 0.0f, true, true, 12.0f, 2.0f)
            close()
            moveTo(12.0f, 4.0f)
            arcTo(8.0f, 8.0f, 0.0f, true, true, 12.0f, 20.0f)
            arcTo(8.0f, 8.0f, 0.0f, true, true, 12.0f, 4.0f)
            close()
        }
        materialPath {
            moveTo(12.0f, 5.5f)
            arcTo(6.5f, 6.5f, 0.0f, false, true, 12.0f, 18.5f)
            close()
        }
    }
}

/** "Display": a 2x2 grid of cards. */
val DisplayIcon: ImageVector by lazy {
    materialIcon(name = "Filled.Display") {
        materialPath {
            moveTo(3.0f, 3.0f); horizontalLineToRelative(8.0f); verticalLineToRelative(8.0f); horizontalLineToRelative(-8.0f); close()
            moveTo(13.0f, 3.0f); horizontalLineToRelative(8.0f); verticalLineToRelative(8.0f); horizontalLineToRelative(-8.0f); close()
            moveTo(3.0f, 13.0f); horizontalLineToRelative(8.0f); verticalLineToRelative(8.0f); horizontalLineToRelative(-8.0f); close()
            moveTo(13.0f, 13.0f); horizontalLineToRelative(8.0f); verticalLineToRelative(8.0f); horizontalLineToRelative(-8.0f); close()
        }
    }
}

/** "Behavior": three sliders. */
val BehaviorIcon: ImageVector by lazy {
    materialIcon(name = "Filled.Behavior") {
        materialPath {
            moveTo(3.0f, 5.0f); horizontalLineToRelative(18.0f); verticalLineToRelative(2.0f); horizontalLineToRelative(-18.0f); close()
            moveTo(3.0f, 11.0f); horizontalLineToRelative(18.0f); verticalLineToRelative(2.0f); horizontalLineToRelative(-18.0f); close()
            moveTo(3.0f, 17.0f); horizontalLineToRelative(18.0f); verticalLineToRelative(2.0f); horizontalLineToRelative(-18.0f); close()
            moveTo(14.0f, 3.0f); horizontalLineToRelative(4.0f); verticalLineToRelative(6.0f); horizontalLineToRelative(-4.0f); close()
            moveTo(6.0f, 9.0f); horizontalLineToRelative(4.0f); verticalLineToRelative(6.0f); horizontalLineToRelative(-4.0f); close()
            moveTo(11.0f, 15.0f); horizontalLineToRelative(4.0f); verticalLineToRelative(6.0f); horizontalLineToRelative(-4.0f); close()
        }
    }
}

/** "Data & sharing": a floppy disk. */
val DataIcon: ImageVector by lazy {
    materialIcon(name = "Filled.Data") {
        materialPath(pathFillType = PathFillType.EvenOdd) {
            moveTo(5.0f, 3.0f); lineTo(17.0f, 3.0f); lineTo(21.0f, 7.0f); lineTo(21.0f, 19.0f)
            lineTo(19.0f, 21.0f); lineTo(5.0f, 21.0f); lineTo(3.0f, 19.0f); lineTo(3.0f, 5.0f); close()
            moveTo(7.0f, 5.0f); horizontalLineToRelative(8.0f); verticalLineToRelative(4.0f); horizontalLineToRelative(-8.0f); close()
            moveTo(7.0f, 13.0f); horizontalLineToRelative(10.0f); verticalLineToRelative(6.0f); horizontalLineToRelative(-10.0f); close()
        }
    }
}

// ---- icons for the About page ----

/** "Open in new": a bracket with an arrow leaving its top-right corner (opens a web page). */
val OpenInNewIcon: ImageVector by lazy {
    materialIcon(name = "Filled.OpenInNew") {
        materialPath {
            moveTo(3.0f, 3.0f); lineTo(12.0f, 3.0f); lineTo(12.0f, 5.0f); lineTo(5.0f, 5.0f)
            lineTo(5.0f, 19.0f); lineTo(19.0f, 19.0f); lineTo(19.0f, 12.0f); lineTo(21.0f, 12.0f)
            lineTo(21.0f, 21.0f); lineTo(3.0f, 21.0f); close()
            moveTo(14.0f, 3.0f); lineTo(14.0f, 5.0f); lineTo(17.59f, 5.0f); lineTo(7.76f, 14.83f)
            lineTo(9.17f, 16.24f); lineTo(19.0f, 6.41f); lineTo(19.0f, 10.0f); lineTo(21.0f, 10.0f)
            lineTo(21.0f, 3.0f); close()
        }
    }
}

/** "Description": a page with a clipped corner and two text lines (open-source licenses). */
val DescriptionIcon: ImageVector by lazy {
    materialIcon(name = "Filled.Description") {
        materialPath(pathFillType = PathFillType.EvenOdd) {
            moveTo(6.0f, 2.0f); lineTo(14.0f, 2.0f); lineTo(20.0f, 8.0f); lineTo(20.0f, 20.0f)
            lineTo(18.0f, 22.0f); lineTo(6.0f, 22.0f); lineTo(4.0f, 20.0f); lineTo(4.0f, 4.0f); close()
            moveTo(8.0f, 11.0f); horizontalLineToRelative(8.0f); verticalLineToRelative(2.0f); horizontalLineToRelative(-8.0f); close()
            moveTo(8.0f, 15.0f); horizontalLineToRelative(8.0f); verticalLineToRelative(2.0f); horizontalLineToRelative(-8.0f); close()
        }
    }
}

/** Material "bar_chart" icon: the stats button (bottom-right floating button). */
val StatsIcon: ImageVector by lazy {
    materialIcon(name = "Filled.BarChart") {
        materialPath {
            moveTo(5.0f, 9.2f)
            horizontalLineToRelative(3.0f)
            verticalLineTo(19.0f)
            horizontalLineTo(5.0f)
            close()
            moveTo(10.6f, 5.0f)
            horizontalLineToRelative(2.8f)
            verticalLineToRelative(14.0f)
            horizontalLineToRelative(-2.8f)
            close()
            moveTo(16.2f, 13.0f)
            horizontalLineTo(19.0f)
            verticalLineToRelative(6.0f)
            horizontalLineToRelative(-2.8f)
            close()
        }
    }
}
