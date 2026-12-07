package com.pulse.music.ui.icon

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

@Suppress("CheckReturnValue")
val PulseIcons.Menu: ImageVector
    get() {
        if (_Menu != null) {
            return _Menu!!
        }
        _Menu =
            ImageVector.Builder(
                name = "Menu",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
                autoMirror = false,
            ).apply {
                path(
                    fill = SolidColor(Color.Black),
                    fillAlpha = 1f,
                    stroke = null,
                    strokeAlpha = 1f,
                    strokeLineWidth = 1f,
                    strokeLineCap = StrokeCap.Butt,
                    strokeLineJoin = StrokeJoin.Bevel,
                    strokeLineMiter = 1f,
                    pathFillType = PathFillType.NonZero,
                ) {
                    // Top line
                    moveTo(4f, 7.5f)
                    quadTo(3f, 7.5f, 3f, 6.5f)
                    quadTo(3f, 5.5f, 4f, 5.5f)
                    horizontalLineTo(20f)
                    quadTo(21f, 5.5f, 21f, 6.5f)
                    quadTo(21f, 7.5f, 20f, 7.5f)
                    horizontalLineTo(4f)
                    close()
                    // Middle line
                    moveTo(4f, 13f)
                    quadTo(3f, 13f, 3f, 12f)
                    quadTo(3f, 11f, 4f, 11f)
                    horizontalLineTo(20f)
                    quadTo(21f, 11f, 21f, 12f)
                    quadTo(21f, 13f, 20f, 13f)
                    horizontalLineTo(4f)
                    close()
                    // Bottom line
                    moveTo(4f, 18.5f)
                    quadTo(3f, 18.5f, 3f, 17.5f)
                    quadTo(3f, 16.5f, 4f, 16.5f)
                    horizontalLineTo(20f)
                    quadTo(21f, 16.5f, 21f, 17.5f)
                    quadTo(21f, 18.5f, 20f, 18.5f)
                    horizontalLineTo(4f)
                    close()
                }
            }.build()
        return _Menu!!
    }

private var _Menu: ImageVector? = null
