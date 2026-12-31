package id.thuhri.tido.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

object TidoIcons {
    private val White = SolidColor(Color.White)

    private fun icon(name: String, block: ImageVector.Builder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply(block).build()

    private fun PathBuilder.circle(cx: Float, cy: Float, r: Float) {
        val k = 0.5522848f * r
        moveTo(cx, cy - r)
        curveTo(cx + k, cy - r, cx + r, cy - k, cx + r, cy)
        curveTo(cx + r, cy + k, cx + k, cy + r, cx, cy + r)
        curveTo(cx - k, cy + r, cx - r, cy + k, cx - r, cy)
        curveTo(cx - r, cy - k, cx - k, cy - r, cx, cy - r)
        close()
    }

    val Home by lazy {
        icon("Home") {
            path(stroke = White, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(3f, 10.5f); lineTo(12f, 3f); lineTo(21f, 10.5f)
                moveTo(5f, 9.5f); lineTo(5f, 20f); lineTo(19f, 20f); lineTo(19f, 9.5f)
                moveTo(9.5f, 20f); lineTo(9.5f, 14f); lineTo(14.5f, 14f); lineTo(14.5f, 20f)
            }
        }
    }

    val Search by lazy {
        icon("Search") {
            path(stroke = White, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round) {
                circle(11f, 11f, 6.5f)
                moveTo(16f, 16f); lineTo(20.5f, 20.5f)
            }
        }
    }

    val Library by lazy {
        icon("Library") {
            path(stroke = White, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(5f, 5f); lineTo(5f, 19f)
                moveTo(10f, 5f); lineTo(10f, 19f)
                moveTo(15f, 6f); lineTo(20f, 19f)
            }
        }
    }

    val Play by lazy {
        icon("Play") {
            path(fill = White) {
                moveTo(7f, 4.5f); lineTo(19.5f, 12f); lineTo(7f, 19.5f); close()
            }
        }
    }

    val Pause by lazy {
        icon("Pause") {
            path(fill = White) {
                moveTo(6.5f, 4.5f); lineTo(10.5f, 4.5f); lineTo(10.5f, 19.5f); lineTo(6.5f, 19.5f); close()
                moveTo(13.5f, 4.5f); lineTo(17.5f, 4.5f); lineTo(17.5f, 19.5f); lineTo(13.5f, 19.5f); close()
            }
        }
    }

    val SkipNext by lazy {
        icon("SkipNext") {
            path(fill = White) {
                moveTo(5f, 5.5f); lineTo(15f, 12f); lineTo(5f, 18.5f); close()
                moveTo(16.5f, 5.5f); lineTo(19f, 5.5f); lineTo(19f, 18.5f); lineTo(16.5f, 18.5f); close()
            }
        }
    }

    val SkipPrev by lazy {
        icon("SkipPrev") {
            path(fill = White) {
                moveTo(19f, 5.5f); lineTo(9f, 12f); lineTo(19f, 18.5f); close()
                moveTo(5f, 5.5f); lineTo(7.5f, 5.5f); lineTo(7.5f, 18.5f); lineTo(5f, 18.5f); close()
            }
        }
    }

    val HeartOutline by lazy {
        icon("HeartOutline") {
            path(stroke = White, strokeLineWidth = 2f, strokeLineJoin = StrokeJoin.Round, strokeLineCap = StrokeCap.Round) {
                moveTo(12f, 20.2f)
                curveTo(6.5f, 16.3f, 3.5f, 13.3f, 3.5f, 9.2f)
                curveTo(3.5f, 6.4f, 5.7f, 4.3f, 8.3f, 4.3f)
                curveTo(10.0f, 4.3f, 11.3f, 5.2f, 12f, 6.5f)
                curveTo(12.7f, 5.2f, 14.0f, 4.3f, 15.7f, 4.3f)
                curveTo(18.3f, 4.3f, 20.5f, 6.4f, 20.5f, 9.2f)
                curveTo(20.5f, 13.3f, 17.5f, 16.3f, 12f, 20.2f)
                close()
            }
        }
    }

    val HeartFilled by lazy {
        icon("HeartFilled") {
            path(fill = White, pathFillType = PathFillType.NonZero) {
                moveTo(12f, 20.4f)
                curveTo(6.4f, 16.4f, 3.3f, 13.3f, 3.3f, 9.1f)
                curveTo(3.3f, 6.2f, 5.6f, 4.1f, 8.2f, 4.1f)
                curveTo(10.0f, 4.1f, 11.3f, 5.0f, 12f, 6.3f)
                curveTo(12.7f, 5.0f, 14.0f, 4.1f, 15.8f, 4.1f)
                curveTo(18.4f, 4.1f, 20.7f, 6.2f, 20.7f, 9.1f)
                curveTo(20.7f, 13.3f, 17.6f, 16.4f, 12f, 20.4f)
                close()
            }
        }
    }

    val ChevronDown by lazy {
        icon("ChevronDown") {
            path(stroke = White, strokeLineWidth = 2.2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(6f, 9f); lineTo(12f, 15f); lineTo(18f, 9f)
            }
        }
    }

    val ArrowBack by lazy {
        icon("ArrowBack") {
            path(stroke = White, strokeLineWidth = 2.1f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(19f, 12f); lineTo(5.5f, 12f)
                moveTo(11.5f, 6f); lineTo(5.5f, 12f); lineTo(11.5f, 18f)
            }
        }
    }

    val Close by lazy {
        icon("Close") {
            path(stroke = White, strokeLineWidth = 2.1f, strokeLineCap = StrokeCap.Round) {
                moveTo(6f, 6f); lineTo(18f, 18f)
                moveTo(18f, 6f); lineTo(6f, 18f)
            }
        }
    }

    val Queue by lazy {
        icon("Queue") {
            path(stroke = White, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round) {
                moveTo(4f, 7f); lineTo(16f, 7f)
                moveTo(4f, 12f); lineTo(16f, 12f)
                moveTo(4f, 17f); lineTo(12f, 17f)
            }
            path(fill = White) {
                moveTo(16f, 14f); lineTo(21f, 17f); lineTo(16f, 20f); close()
            }
        }
    }

    val Lyrics by lazy {
        icon("Lyrics") {
            path(stroke = White, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 6f); lineTo(20f, 6f); lineTo(20f, 15f); lineTo(11f, 15f); lineTo(7f, 19f); lineTo(7f, 15f); lineTo(4f, 15f); close()
                moveTo(8f, 10f); lineTo(16f, 10f)
                moveTo(8f, 12.5f); lineTo(13f, 12.5f)
            }
        }
    }

    val Shuffle by lazy {
        icon("Shuffle") {
            path(stroke = White, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 7f); lineTo(8f, 7f); lineTo(16f, 17f); lineTo(20f, 17f)
                moveTo(18f, 14.5f); lineTo(20.5f, 17f); lineTo(18f, 19.5f)
                moveTo(4f, 17f); lineTo(8f, 17f); lineTo(10.5f, 13.8f)
                moveTo(13.5f, 10.2f); lineTo(16f, 7f); lineTo(20f, 7f)
                moveTo(18f, 4.5f); lineTo(20.5f, 7f); lineTo(18f, 9.5f)
            }
        }
    }

    val Repeat by lazy {
        icon("Repeat") {
            path(stroke = White, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(17f, 3.5f); lineTo(20f, 6.5f); lineTo(17f, 9.5f)
                moveTo(4f, 11f); lineTo(4f, 9f); curveTo(4f, 7.6f, 5.1f, 6.5f, 6.5f, 6.5f); lineTo(20f, 6.5f)
                moveTo(7f, 20.5f); lineTo(4f, 17.5f); lineTo(7f, 14.5f)
                moveTo(20f, 13f); lineTo(20f, 15f); curveTo(20f, 16.4f, 18.9f, 17.5f, 17.5f, 17.5f); lineTo(4f, 17.5f)
            }
        }
    }

    val Refresh by lazy {
        icon("Refresh") {
            path(stroke = White, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(20f, 11.5f)
                curveTo(19.7f, 7.3f, 16.3f, 4f, 12f, 4f)
                curveTo(8.5f, 4f, 5.5f, 6.3f, 4.4f, 9.5f)
                moveTo(4f, 12.5f)
                curveTo(4.3f, 16.7f, 7.7f, 20f, 12f, 20f)
                curveTo(15.5f, 20f, 18.5f, 17.7f, 19.6f, 14.5f)
                moveTo(16f, 4f); lineTo(20f, 4f); lineTo(20f, 8f)
            }
        }
    }

    val Plus by lazy {
        icon("Plus") {
            path(stroke = White, strokeLineWidth = 2.2f, strokeLineCap = StrokeCap.Round) {
                moveTo(12f, 5f); lineTo(12f, 19f)
                moveTo(5f, 12f); lineTo(19f, 12f)
            }
        }
    }

    val Trash by lazy {
        icon("Trash") {
            path(stroke = White, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 7f); lineTo(20f, 7f)
                moveTo(9f, 7f); lineTo(9f, 4.5f); lineTo(15f, 4.5f); lineTo(15f, 7f)
                moveTo(6.5f, 7f); lineTo(7.5f, 19.5f); lineTo(16.5f, 19.5f); lineTo(17.5f, 7f)
                moveTo(10f, 11f); lineTo(10f, 16f)
                moveTo(14f, 11f); lineTo(14f, 16f)
            }
        }
    }

    val Radio by lazy {
        icon("Radio") {
            path(stroke = White, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round) {
                circle(12f, 12f, 2.2f)
                moveTo(7.8f, 7.8f); curveTo(5.5f, 10.1f, 5.5f, 13.9f, 7.8f, 16.2f)
                moveTo(16.2f, 7.8f); curveTo(18.5f, 10.1f, 18.5f, 13.9f, 16.2f, 16.2f)
                moveTo(4.8f, 4.8f); curveTo(1.1f, 8.5f, 1.1f, 15.5f, 4.8f, 19.2f)
                moveTo(19.2f, 4.8f); curveTo(22.9f, 8.5f, 22.9f, 15.5f, 19.2f, 19.2f)
            }
        }
    }

    val MoreVert by lazy {
        icon("MoreVert") {
            path(fill = White) {
                circle(12f, 6f, 1.6f)
                circle(12f, 12f, 1.6f)
                circle(12f, 18f, 1.6f)
            }
        }
    }

    val Check by lazy {
        icon("Check") {
            path(stroke = White, strokeLineWidth = 2.4f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(5f, 12.5f); lineTo(9.8f, 17.5f); lineTo(19.2f, 6.8f)
            }
        }
    }

    val Logout by lazy {
        icon("Logout") {
            path(stroke = White, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(10f, 4f); lineTo(5f, 4f); lineTo(5f, 20f); lineTo(10f, 20f)
                moveTo(9f, 12f); lineTo(20f, 12f)
                moveTo(16f, 8f); lineTo(20f, 12f); lineTo(16f, 16f)
            }
        }
    }

    val MusicNote by lazy {
        icon("MusicNote") {
            path(stroke = White, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(10f, 17.5f); lineTo(10f, 6f); lineTo(19f, 4f); lineTo(19f, 15.5f)
            }
            path(fill = White) {
                circle(7.8f, 17.8f, 2.4f)
                circle(16.8f, 15.8f, 2.4f)
            }
        }
    }
}
