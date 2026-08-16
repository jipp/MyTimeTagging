package de.wobilix.mytimetagging.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

object AppIcons {
    val Input: ImageVector
        get() {
            if (_input != null) return _input!!
            _input = materialIcon(name = "AutoMirrored.Filled.Input", autoMirror = true) {
                materialPath {
                    moveTo(21.0f, 3.01f)
                    horizontalLineTo(3.0f)
                    curveToRelative(-1.1f, 0.0f, -2.0f, 0.9f, -2.0f, 2.0f)
                    verticalLineTo(9.0f)
                    horizontalLineToRelative(2.0f)
                    verticalLineTo(4.99f)
                    horizontalLineToRelative(18.0f)
                    verticalLineToRelative(14.03f)
                    horizontalLineTo(3.0f)
                    verticalLineTo(15.0f)
                    horizontalLineTo(1.0f)
                    verticalLineToRelative(4.01f)
                    curveToRelative(0.0f, 1.1f, 0.9f, 1.98f, 2.0f, 1.98f)
                    horizontalLineToRelative(18.0f)
                    curveToRelative(1.1f, 0.0f, 2.0f, -0.88f, 2.0f, -1.98f)
                    verticalLineToRelative(-14.0f)
                    curveToRelative(0.0f, -1.11f, -0.9f, -2.0f, -2.0f, -2.0f)
                    close()
                    moveTo(11.0f, 16.0f)
                    lineToRelative(4.0f, -4.0f)
                    lineToRelative(-4.0f, -4.0f)
                    verticalLineToRelative(3.0f)
                    horizontalLineTo(1.0f)
                    verticalLineToRelative(2.0f)
                    horizontalLineToRelative(10.0f)
                    verticalLineToRelative(3.0f)
                    close()
                }
            }
            return _input!!
        }
    private var _input: ImageVector? = null

    val Visibility: ImageVector
        get() {
            if (_visibility != null) return _visibility!!
            _visibility = materialIcon(name = "Filled.Visibility") {
                materialPath {
                    moveTo(12.0f, 4.5f)
                    curveTo(7.0f, 4.5f, 2.73f, 7.61f, 1.0f, 12.0f)
                    curveToRelative(1.73f, 4.39f, 6.0f, 7.5f, 11.0f, 7.5f)
                    reflectiveCurveToRelative(9.27f, -3.11f, 11.0f, -7.5f)
                    curveToRelative(-1.73f, -4.39f, -6.0f, -7.5f, -11.0f, -7.5f)
                    close()
                    moveTo(12.0f, 17.0f)
                    curveToRelative(-2.76f, 0.0f, -5.0f, -2.24f, -5.0f, -5.0f)
                    reflectiveCurveToRelative(2.24f, -5.0f, 5.0f, -5.0f)
                    reflectiveCurveToRelative(5.0f, 2.24f, 5.0f, 5.0f)
                    reflectiveCurveToRelative(-2.24f, 5.0f, -5.0f, 5.0f)
                    close()
                    moveTo(12.0f, 9.0f)
                    curveToRelative(-1.66f, 0.0f, -3.0f, 1.34f, -3.0f, 3.0f)
                    reflectiveCurveToRelative(1.34f, 3.0f, 3.0f, 3.0f)
                    reflectiveCurveToRelative(3.0f, -1.34f, 3.0f, -3.0f)
                    reflectiveCurveToRelative(-1.34f, -3.0f, -3.0f, -3.0f)
                    close()
                }
            }
            return _visibility!!
        }
    private var _visibility: ImageVector? = null

    val BarChart: ImageVector
        get() {
            if (_barChart != null) return _barChart!!
            _barChart = materialIcon(name = "Filled.BarChart") {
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
            return _barChart!!
        }
    private var _barChart: ImageVector? = null

    val Upload: ImageVector
        get() {
            if (_upload != null) return _upload!!
            _upload = materialIcon(name = "Filled.Upload") {
                materialPath {
                    moveTo(5.0f, 20.0f)
                    horizontalLineToRelative(14.0f)
                    verticalLineToRelative(-2.0f)
                    horizontalLineTo(5.0f)
                    verticalLineToRelative(2.0f)
                    close()
                    moveTo(5.0f, 10.0f)
                    horizontalLineToRelative(4.0f)
                    verticalLineToRelative(6.0f)
                    horizontalLineToRelative(6.0f)
                    verticalLineToRelative(-6.0f)
                    horizontalLineToRelative(4.0f)
                    lineToRelative(-7.0f, -7.0f)
                    lineToRelative(-7.0f, 7.0f)
                    close()
                }
            }
            return _upload!!
        }
    private var _upload: ImageVector? = null

    val DeleteSweep: ImageVector
        get() {
            if (_deleteSweep != null) return _deleteSweep!!
            _deleteSweep = materialIcon(name = "Filled.DeleteSweep") {
                materialPath {
                    moveTo(15.0f, 16.0f)
                    horizontalLineToRelative(4.0f)
                    verticalLineToRelative(2.0f)
                    horizontalLineToRelative(-4.0f)
                    close()
                    moveTo(15.0f, 8.0f)
                    horizontalLineToRelative(7.0f)
                    verticalLineToRelative(2.0f)
                    horizontalLineToRelative(-7.0f)
                    close()
                    moveTo(15.0f, 12.0f)
                    horizontalLineToRelative(6.0f)
                    verticalLineToRelative(2.0f)
                    horizontalLineToRelative(-6.0f)
                    close()
                    moveTo(3.0f, 18.0f)
                    curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
                    horizontalLineToRelative(6.0f)
                    curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
                    verticalLineTo(8.0f)
                    horizontalLineTo(3.0f)
                    verticalLineToRelative(10.0f)
                    close()
                    moveTo(14.0f, 5.0f)
                    horizontalLineToRelative(-3.0f)
                    lineToRelative(-1.0f, -1.0f)
                    horizontalLineTo(6.0f)
                    lineToRelative(-1.0f, 1.0f)
                    horizontalLineTo(2.0f)
                    verticalLineToRelative(2.0f)
                    horizontalLineToRelative(12.0f)
                    verticalLineTo(5.0f)
                    close()
                }
            }
            return _deleteSweep!!
        }
    private var _deleteSweep: ImageVector? = null

    val Download: ImageVector
        get() {
            if (_download != null) return _download!!
            _download = materialIcon(name = "Filled.Download") {
                materialPath {
                    moveTo(19.0f, 9.0f)
                    horizontalLineToRelative(-4.0f)
                    verticalLineTo(3.0f)
                    horizontalLineTo(9.0f)
                    verticalLineToRelative(6.0f)
                    horizontalLineTo(5.0f)
                    lineToRelative(7.0f, 7.0f)
                    lineToRelative(7.0f, -7.0f)
                    close()
                    moveTo(5.0f, 18.0f)
                    verticalLineToRelative(2.0f)
                    horizontalLineToRelative(14.0f)
                    verticalLineToRelative(-2.0f)
                    horizontalLineTo(5.0f)
                    close()
                }
            }
            return _download!!
        }
    private var _download: ImageVector? = null

    val Feedback: ImageVector
        get() {
            if (_feedback != null) return _feedback!!
            _feedback = materialIcon(name = "Filled.Feedback") {
                materialPath {
                    moveTo(20.0f, 2.0f)
                    horizontalLineTo(4.0f)
                    curveToRelative(-1.1f, 0.0f, -1.99f, 0.9f, -1.99f, 2.0f)
                    lineTo(2.0f, 22.0f)
                    lineToRelative(4.0f, -4.0f)
                    horizontalLineToRelative(14.0f)
                    curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
                    verticalLineTo(4.0f)
                    curveToRelative(0.0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
                    close()
                    moveTo(13.0f, 14.0f)
                    horizontalLineToRelative(-2.0f)
                    verticalLineToRelative(-2.0f)
                    horizontalLineToRelative(2.0f)
                    verticalLineToRelative(2.0f)
                    close()
                    moveTo(13.0f, 10.0f)
                    horizontalLineToRelative(-2.0f)
                    verticalLineTo(6.0f)
                    horizontalLineToRelative(2.0f)
                    verticalLineToRelative(4.0f)
                    close()
                }
            }
            return _feedback!!
        }
    private var _feedback: ImageVector? = null

    val Stop: ImageVector
        get() {
            if (_stop != null) return _stop!!
            _stop = materialIcon(name = "Filled.Stop") {
                materialPath {
                    moveTo(6.0f, 6.0f)
                    horizontalLineToRelative(12.0f)
                    verticalLineToRelative(12.0f)
                    horizontalLineTo(6.0f)
                    close()
                }
            }
            return _stop!!
        }
    private var _stop: ImageVector? = null

    val DirectionsCar: ImageVector
        get() {
            if (_directionsCar != null) return _directionsCar!!
            _directionsCar = materialIcon(name = "Filled.DirectionsCar") {
                materialPath {
                    moveTo(18.92f, 6.01f)
                    curveTo(18.72f, 5.42f, 18.16f, 5.0f, 17.5f, 5.0f)
                    horizontalLineToRelative(-11.0f)
                    curveToRelative(-0.66f, 0.0f, -1.21f, 0.42f, -1.42f, 1.01f)
                    lineTo(3.0f, 12.0f)
                    verticalLineToRelative(8.0f)
                    curveToRelative(0.0f, 0.55f, 0.45f, 1.0f, 1.0f, 1.0f)
                    horizontalLineToRelative(1.0f)
                    curveToRelative(0.55f, 0.0f, 1.0f, -0.45f, 1.0f, -1.0f)
                    verticalLineToRelative(-1.0f)
                    horizontalLineToRelative(12.0f)
                    verticalLineToRelative(1.0f)
                    curveToRelative(0.0f, 0.55f, 0.45f, 1.0f, 1.0f, 1.0f)
                    horizontalLineToRelative(1.0f)
                    curveToRelative(0.55f, 0.0f, 1.0f, -0.45f, 1.0f, -1.0f)
                    verticalLineToRelative(-8.0f)
                    lineToRelative(-2.08f, -5.99f)
                    close()
                    moveTo(6.5f, 16.0f)
                    curveToRelative(-0.83f, 0.0f, -1.5f, -0.67f, -1.5f, -1.5f)
                    reflectiveCurveTo(5.67f, 13.0f, 6.5f, 13.0f)
                    reflectiveCurveToRelative(1.5f, 0.67f, 1.5f, 1.5f)
                    reflectiveCurveTo(7.33f, 16.0f, 6.5f, 16.0f)
                    close()
                    moveTo(17.5f, 16.0f)
                    curveToRelative(-0.83f, 0.0f, -1.5f, -0.67f, -1.5f, -1.5f)
                    reflectiveCurveToRelative(0.67f, -1.5f, 1.5f, -1.5f)
                    reflectiveCurveToRelative(1.5f, 0.67f, 1.5f, 1.5f)
                    reflectiveCurveToRelative(-0.67f, 1.5f, -1.5f, 1.5f)
                    close()
                    moveTo(5.0f, 11.0f)
                    lineToRelative(1.5f, -4.5f)
                    horizontalLineToRelative(11.0f)
                    lineTo(19.0f, 11.0f)
                    horizontalLineTo(5.0f)
                    close()
                }
            }
            return _directionsCar!!
        }
    private var _directionsCar: ImageVector? = null

    val Bolt: ImageVector
        get() {
            if (_bolt != null) return _bolt!!
            _bolt = materialIcon(name = "Filled.Bolt") {
                materialPath {
                    moveTo(11.0f, 21.0f)
                    horizontalLineToRelative(-1.0f)
                    lineToRelative(1.0f, -7.0f)
                    horizontalLineTo(7.5f)
                    curveToRelative(-0.58f, 0.0f, -0.57f, -0.32f, -0.38f, -0.66f)
                    curveToRelative(0.19f, -0.34f, 0.05f, -0.08f, 0.07f, -0.12f)
                    curveTo(8.48f, 10.94f, 10.42f, 7.54f, 13.0f, 3.0f)
                    horizontalLineToRelative(1.0f)
                    lineToRelative(-1.0f, 7.0f)
                    horizontalLineToRelative(3.5f)
                    curveToRelative(0.49f, 0.0f, 0.56f, 0.33f, 0.47f, 0.51f)
                    lineToRelative(-0.07f, 0.15f)
                    curveTo(12.96f, 17.55f, 11.0f, 21.0f, 11.0f, 21.0f)
                    close()
                }
            }
            return _bolt!!
        }
    private var _bolt: ImageVector? = null

    val MedicalServices: ImageVector
        get() {
            if (_medicalServices != null) return _medicalServices!!
            _medicalServices = materialIcon(name = "Filled.MedicalServices") {
                materialPath {
                    moveTo(20.0f, 6.0f)
                    horizontalLineToRelative(-4.0f)
                    verticalLineTo(4.0f)
                    curveToRelative(0.0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
                    horizontalLineToRelative(-4.0f)
                    curveToRelative(-1.1f, 0.0f, -2.0f, 0.9f, -2.0f, 2.0f)
                    verticalLineToRelative(2.0f)
                    horizontalLineTo(4.0f)
                    curveToRelative(-1.1f, 0.0f, -2.0f, 0.9f, -2.0f, 2.0f)
                    verticalLineToRelative(12.0f)
                    curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
                    horizontalLineToRelative(16.0f)
                    curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
                    verticalLineTo(8.0f)
                    curveToRelative(0.0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
                    close()
                    moveTo(10.0f, 4.0f)
                    horizontalLineToRelative(4.0f)
                    verticalLineToRelative(2.0f)
                    horizontalLineToRelative(-4.0f)
                    verticalLineTo(4.0f)
                    close()
                    moveTo(20.0f, 20.0f)
                    horizontalLineTo(4.0f)
                    verticalLineTo(8.0f)
                    horizontalLineToRelative(16.0f)
                    verticalLineTo(20.0f)
                    close()
                    moveTo(11.0f, 19.0f)
                    horizontalLineToRelative(2.0f)
                    verticalLineToRelative(-3.0f)
                    horizontalLineToRelative(3.0f)
                    verticalLineToRelative(-2.0f)
                    horizontalLineToRelative(-3.0f)
                    verticalLineToRelative(-3.0f)
                    horizontalLineToRelative(-2.0f)
                    verticalLineToRelative(3.0f)
                    horizontalLineTo(8.0f)
                    verticalLineToRelative(2.0f)
                    horizontalLineToRelative(3.0f)
                    verticalLineTo(19.0f)
                    close()
                }
            }
            return _medicalServices!!
        }
    private var _medicalServices: ImageVector? = null

    val BeachAccess: ImageVector
        get() {
            if (_beachAccess != null) return _beachAccess!!
            _beachAccess = materialIcon(name = "Filled.BeachAccess") {
                materialPath {
                    moveTo(21.0f, 19.1f)
                    lineToRelative(-8.2f, -8.2f)
                    lineToRelative(3.5f, -3.5f)
                    curveTo(16.8f, 6.9f, 17.0f, 6.2f, 17.0f, 5.5f)
                    reflectiveCurveTo(16.8f, 4.1f, 16.3f, 3.6f)
                    curveToRelative(-0.9f, -0.9f, -2.5f, -0.9f, -3.4f, 0.0f)
                    lineTo(9.4f, 7.1f)
                    lineTo(5.9f, 3.6f)
                    lineTo(4.5f, 5.0f)
                    lineTo(8.0f, 8.6f)
                    lineTo(3.6f, 13.0f)
                    curveToRelative(-0.9f, 0.9f, -0.9f, 2.5f, 0.0f, 3.4f)
                    curveToRelative(0.5f, 0.5f, 1.1f, 0.7f, 1.8f, 0.7f)
                    reflectiveCurveToRelative(1.3f, -0.2f, 1.8f, -0.7f)
                    lineToRelative(3.5f, -3.5f)
                    lineToRelative(8.2f, 8.2f)
                    lineToRelative(2.1f, -2.0f)
                    close()
                }
            }
            return _beachAccess!!
        }
    private var _beachAccess: ImageVector? = null

    val CalendarToday: ImageVector
        get() {
            if (_calendarToday != null) return _calendarToday!!
            _calendarToday = materialIcon(name = "Filled.CalendarToday") {
                materialPath {
                    moveTo(20.0f, 3.0f)
                    horizontalLineToRelative(-1.0f)
                    verticalLineTo(1.0f)
                    horizontalLineToRelative(-2.0f)
                    verticalLineToRelative(2.0f)
                    horizontalLineTo(7.0f)
                    verticalLineTo(1.0f)
                    horizontalLineTo(5.0f)
                    verticalLineToRelative(2.0f)
                    horizontalLineTo(4.0f)
                    curveToRelative(-1.1f, 0.0f, -2.0f, 0.9f, -2.0f, 2.0f)
                    verticalLineToRelative(16.0f)
                    curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
                    horizontalLineToRelative(16.0f)
                    curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
                    verticalLineTo(5.0f)
                    curveToRelative(0.0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
                    close()
                    moveTo(20.0f, 21.0f)
                    horizontalLineTo(4.0f)
                    verticalLineTo(8.0f)
                    horizontalLineToRelative(16.0f)
                    verticalLineTo(21.0f)
                    close()
                }
            }
            return _calendarToday!!
        }
    private var _calendarToday: ImageVector? = null

    val ExpandLess: ImageVector
        get() {
            if (_expandLess != null) return _expandLess!!
            _expandLess = materialIcon(name = "Filled.ExpandLess") {
                materialPath {
                    moveTo(12.0f, 8.0f)
                    lineToRelative(-6.0f, 6.0f)
                    lineToRelative(1.41f, 1.41f)
                    lineTo(12.0f, 10.83f)
                    lineToRelative(4.59f, 4.58f)
                    lineTo(18.0f, 14.0f)
                    close()
                }
            }
            return _expandLess!!
        }
    private var _expandLess: ImageVector? = null

    val ExpandMore: ImageVector
        get() {
            if (_expandMore != null) return _expandMore!!
            _expandMore = materialIcon(name = "Filled.ExpandMore") {
                materialPath {
                    moveTo(16.59f, 8.59f)
                    lineTo(12.0f, 13.17f)
                    lineToRelative(-4.59f, -4.58f)
                    lineTo(6.0f, 10.0f)
                    lineToRelative(6.0f, 6.0f)
                    lineToRelative(6.0f, -6.0f)
                    close()
                }
            }
            return _expandMore!!
        }
    private var _expandMore: ImageVector? = null

    val AccessTime: ImageVector
        get() {
            if (_accessTime != null) return _accessTime!!
            _accessTime = materialIcon(name = "Filled.AccessTime") {
                materialPath {
                    moveTo(11.99f, 2.0f)
                    curveTo(6.47f, 2.0f, 2.0f, 6.48f, 2.0f, 12.0f)
                    reflectiveCurveToRelative(4.47f, 10.0f, 9.99f, 10.0f)
                    curveTo(17.52f, 22.0f, 22.0f, 17.52f, 22.0f, 12.0f)
                    reflectiveCurveTo(17.52f, 2.0f, 11.99f, 2.0f)
                    close()
                    moveTo(12.0f, 20.0f)
                    curveToRelative(-4.42f, 0.0f, -8.0f, -3.58f, -8.0f, -8.0f)
                    reflectiveCurveToRelative(3.58f, -8.0f, 8.0f, -8.0f)
                    reflectiveCurveToRelative(8.0f, 3.58f, 8.0f, 8.0f)
                    reflectiveCurveToRelative(-3.58f, 8.0f, -8.0f, 8.0f)
                    close()
                    moveTo(12.5f, 7.0f)
                    horizontalLineTo(11.0f)
                    verticalLineToRelative(6.0f)
                    lineToRelative(5.25f, 3.15f)
                    lineToRelative(0.75f, -1.23f)
                    lineToRelative(-4.5f, -2.67f)
                    close()
                }
            }
            return _accessTime!!
        }
    private var _accessTime: ImageVector? = null

    val Folder: ImageVector
        get() {
            if (_folder != null) return _folder!!
            _folder = materialIcon(name = "Filled.Folder") {
                materialPath {
                    moveTo(10.0f, 4.0f)
                    horizontalLineTo(4.0f)
                    curveToRelative(-1.1f, 0.0f, -1.99f, 0.9f, -1.99f, 2.0f)
                    lineTo(2.0f, 18.0f)
                    curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
                    horizontalLineToRelative(16.0f)
                    curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
                    verticalLineTo(8.0f)
                    curveToRelative(0.0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
                    horizontalLineToRelative(-8.0f)
                    lineToRelative(-2.0f, -2.0f)
                    close()
                }
            }
            return _folder!!
        }
    private var _folder: ImageVector? = null
}

private fun materialIcon(
    name: String,
    autoMirror: Boolean = false,
    block: ImageVector.Builder.() -> ImageVector.Builder
): ImageVector = ImageVector.Builder(
    name = name,
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f,
    autoMirror = autoMirror
).block().build()

private fun ImageVector.Builder.materialPath(
    fillAlpha: Float = 1f,
    strokeAlpha: Float = 1f,
    pathBuilder: PathBuilder.() -> Unit
) = path(
    fill = SolidColor(Color.Black),
    fillAlpha = fillAlpha,
    strokeAlpha = strokeAlpha,
    pathBuilder = pathBuilder
)
