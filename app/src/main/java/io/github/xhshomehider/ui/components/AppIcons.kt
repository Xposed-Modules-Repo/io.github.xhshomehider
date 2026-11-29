package io.github.xhshomehider.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * 精简内联的 6 个官方 Material Icons 矢量图标，避免引入 material-icons-extended 整库。
 */
object AppIcons {

    val Shield: ImageVector by lazy {
        ImageVector.Builder("Shield", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 2f)
                lineTo(4f, 5f)
                verticalLineTo(11.09f)
                curveTo(4f, 16.14f, 7.41f, 20.85f, 12f, 22f)
                curveTo(16.59f, 20.85f, 20f, 16.14f, 20f, 11.09f)
                verticalLineTo(5f)
                lineTo(12f, 2f)
                close()
            }
        }.build()
    }

    val Tune: ImageVector by lazy {
        ImageVector.Builder("Tune", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(3f, 17f)
                verticalLineTo(19f)
                horizontalLineTo(9f)
                verticalLineTo(17f)
                horizontalLineTo(3f)
                close()
                moveTo(3f, 5f)
                verticalLineTo(7f)
                horizontalLineTo(13f)
                verticalLineTo(5f)
                horizontalLineTo(3f)
                close()
                moveTo(13f, 21f)
                verticalLineTo(19f)
                horizontalLineTo(21f)
                verticalLineTo(17f)
                horizontalLineTo(13f)
                verticalLineTo(15f)
                horizontalLineTo(11f)
                verticalLineTo(21f)
                horizontalLineTo(13f)
                close()
                moveTo(7f, 9f)
                verticalLineTo(11f)
                horizontalLineTo(3f)
                verticalLineTo(13f)
                horizontalLineTo(7f)
                verticalLineTo(15f)
                horizontalLineTo(9f)
                verticalLineTo(9f)
                horizontalLineTo(7f)
                close()
                moveTo(21f, 13f)
                verticalLineTo(11f)
                horizontalLineTo(11f)
                verticalLineTo(13f)
                horizontalLineTo(21f)
                close()
                moveTo(15f, 9f)
                horizontalLineTo(17f)
                verticalLineTo(7f)
                horizontalLineTo(21f)
                verticalLineTo(5f)
                horizontalLineTo(17f)
                verticalLineTo(3f)
                horizontalLineTo(15f)
                verticalLineTo(9f)
                close()
            }
        }.build()
    }

    val Insights: ImageVector by lazy {
        ImageVector.Builder("Insights", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(21f, 8f)
                curveTo(19.55f, 8f, 18.74f, 9.44f, 19.07f, 10.51f)
                lineTo(15.52f, 14.07f)
                curveTo(15.22f, 13.98f, 14.78f, 13.98f, 14.48f, 14.07f)
                lineTo(11.93f, 11.52f)
                curveTo(12.27f, 10.45f, 11.46f, 9f, 10f, 9f)
                curveTo(8.55f, 9f, 7.73f, 10.44f, 8.07f, 11.52f)
                lineTo(3.51f, 16.07f)
                curveTo(2.44f, 15.74f, 1f, 16.55f, 1f, 18f)
                curveTo(1f, 19.1f, 1.9f, 20f, 3f, 20f)
                curveTo(4.45f, 20f, 5.26f, 18.56f, 4.93f, 17.49f)
                lineTo(9.48f, 12.93f)
                curveTo(9.78f, 13.02f, 10.22f, 13.02f, 10.52f, 12.93f)
                lineTo(13.07f, 15.48f)
                curveTo(12.73f, 16.55f, 13.54f, 18f, 15f, 18f)
                curveTo(16.45f, 18f, 17.27f, 16.56f, 16.93f, 15.48f)
                lineTo(20.49f, 11.93f)
                curveTo(21.56f, 12.26f, 23f, 11.45f, 23f, 10f)
                curveTo(23f, 8.9f, 22.1f, 8f, 21f, 8f)
                close()
                moveTo(15f, 9f)
                lineTo(15.94f, 6.93f)
                lineTo(18f, 6f)
                lineTo(15.94f, 5.07f)
                lineTo(15f, 3f)
                lineTo(14.08f, 5.07f)
                lineTo(12f, 6f)
                lineTo(14.08f, 6.93f)
                lineTo(15f, 9f)
                close()
                moveTo(3.5f, 11f)
                lineTo(4f, 9f)
                lineTo(6f, 8.5f)
                lineTo(4f, 8f)
                lineTo(3.5f, 6f)
                lineTo(3f, 8f)
                lineTo(1f, 8.5f)
                lineTo(3f, 9f)
                lineTo(3.5f, 11f)
                close()
            }
        }.build()
    }

    val Timer: ImageVector by lazy {
        ImageVector.Builder("Timer", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(15f, 1f)
                horizontalLineTo(9f)
                verticalLineTo(3f)
                horizontalLineTo(15f)
                verticalLineTo(1f)
                close()
                moveTo(11f, 14f)
                horizontalLineTo(13f)
                verticalLineTo(8f)
                horizontalLineTo(11f)
                verticalLineTo(14f)
                close()
                moveTo(19.03f, 7.39f)
                lineTo(20.45f, 5.97f)
                curveTo(20.02f, 5.46f, 19.55f, 4.98f, 19.04f, 4.56f)
                lineTo(17.62f, 5.98f)
                curveTo(16.07f, 4.74f, 14.12f, 4f, 12f, 4f)
                curveTo(7.03f, 4f, 3f, 8.03f, 3f, 13f)
                curveTo(3f, 17.97f, 7.02f, 22f, 12f, 22f)
                curveTo(16.97f, 22f, 21f, 17.97f, 21f, 13f)
                curveTo(21f, 10.88f, 20.26f, 8.93f, 19.03f, 7.39f)
                close()
                moveTo(12f, 20f)
                curveTo(8.13f, 20f, 5f, 16.87f, 5f, 13f)
                curveTo(5f, 9.13f, 8.13f, 6f, 12f, 6f)
                curveTo(15.87f, 6f, 19f, 9.13f, 19f, 13f)
                curveTo(19f, 16.87f, 15.87f, 20f, 12f, 20f)
                close()
            }
        }.build()
    }

    val StreakFlame: ImageVector by lazy {
        ImageVector.Builder("StreakFlame", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(13.5f, 0.67f)
                curveTo(13.5f, 0.67f, 14.24f, 3.32f, 14.24f, 5.47f)
                curveTo(14.24f, 7.53f, 12.89f, 9.2f, 10.83f, 9.2f)
                curveTo(8.76f, 9.2f, 7.2f, 7.53f, 7.2f, 5.47f)
                lineTo(7.23f, 5.11f)
                curveTo(5.21f, 7.51f, 4f, 10.62f, 4f, 14f)
                curveTo(4f, 18.42f, 7.58f, 22f, 12f, 22f)
                curveTo(16.42f, 22f, 20f, 18.42f, 20f, 14f)
                curveTo(20f, 8.61f, 17.41f, 3.8f, 13.5f, 0.67f)
                close()
                moveTo(11.71f, 19f)
                curveTo(9.93f, 19f, 8.49f, 17.6f, 8.49f, 15.84f)
                curveTo(8.49f, 14.22f, 9.54f, 13.08f, 11.3f, 12.72f)
                curveTo(13.07f, 12.36f, 14.9f, 11.51f, 15.92f, 10.14f)
                curveTo(16.31f, 11.43f, 16.51f, 12.79f, 16.51f, 14.2f)
                curveTo(16.51f, 16.85f, 14.36f, 19f, 11.71f, 19f)
                close()
            }
        }.build()
    }

    val OpenExternal: ImageVector by lazy {
        ImageVector.Builder("OpenExternal", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(19f, 19f)
                horizontalLineTo(5f)
                verticalLineTo(5f)
                horizontalLineTo(12f)
                verticalLineTo(3f)
                horizontalLineTo(5f)
                curveTo(3.89f, 3f, 3f, 3.9f, 3f, 5f)
                verticalLineTo(19f)
                curveTo(3f, 20.1f, 3.89f, 21f, 5f, 21f)
                horizontalLineTo(19f)
                curveTo(20.1f, 21f, 21f, 20.1f, 21f, 19f)
                verticalLineTo(12f)
                horizontalLineTo(19f)
                verticalLineTo(19f)
                close()
                moveTo(14f, 3f)
                verticalLineTo(5f)
                horizontalLineTo(17.59f)
                lineTo(7.76f, 14.83f)
                lineTo(9.17f, 16.24f)
                lineTo(19f, 6.41f)
                verticalLineTo(10f)
                horizontalLineTo(21f)
                verticalLineTo(3f)
                horizontalLineTo(14f)
                close()
            }
        }.build()
    }
}
