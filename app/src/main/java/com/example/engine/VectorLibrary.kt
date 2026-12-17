package com.example.engine

import android.graphics.Path as AndroidPath
import androidx.compose.ui.graphics.Path as ComposePath
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class VectorSpec(
    val id: String,
    val label: String,
    val svgPathData: String, // normalized in 0..100 viewBox
    val buildAndroidPath: (w: Float, h: Float) -> AndroidPath
)

object VectorLibrary {

    val vectors: List<VectorSpec> = listOf(
        VectorSpec(
            id = "prism",
            label = "Prism Diamond",
            svgPathData = "M50 4 L94 46 L50 96 L6 46 Z M50 18 L76 46 L50 80 L24 46 Z"
        ) { w, h ->
            AndroidPath().apply {
                fillType = AndroidPath.FillType.EVEN_ODD
                moveTo(w * 0.50f, h * 0.04f)
                lineTo(w * 0.94f, h * 0.46f)
                lineTo(w * 0.50f, h * 0.96f)
                lineTo(w * 0.06f, h * 0.46f)
                close()
                moveTo(w * 0.50f, h * 0.22f)
                lineTo(w * 0.74f, h * 0.46f)
                lineTo(w * 0.50f, h * 0.76f)
                lineTo(w * 0.26f, h * 0.46f)
                close()
            }
        },
        VectorSpec(
            id = "pen_nib",
            label = "Pen Nib",
            svgPathData = "M50 5 L84 52 L66 95 L34 95 L16 52 Z M50 42 A8 8 0 1 0 50 58 A8 8 0 1 0 50 42 Z"
        ) { w, h ->
            AndroidPath().apply {
                fillType = AndroidPath.FillType.EVEN_ODD
                moveTo(w * 0.50f, h * 0.05f)
                lineTo(w * 0.84f, h * 0.52f)
                lineTo(w * 0.66f, h * 0.95f)
                lineTo(w * 0.34f, h * 0.95f)
                lineTo(w * 0.16f, h * 0.52f)
                close()
                addCircle(w * 0.50f, h * 0.50f, minOf(w, h) * 0.09f, AndroidPath.Direction.CW)
                addRect(w * 0.48f, h * 0.08f, w * 0.52f, h * 0.44f, AndroidPath.Direction.CW)
            }
        },
        VectorSpec(
            id = "crown",
            label = "Royal Crown",
            svgPathData = "M10 78 L16 28 L38 52 L50 18 L62 52 L84 28 L90 78 Z M12 84 L88 84 L88 92 L12 92 Z"
        ) { w, h ->
            AndroidPath().apply {
                moveTo(w * 0.10f, h * 0.76f)
                lineTo(w * 0.16f, h * 0.26f)
                lineTo(w * 0.38f, h * 0.52f)
                lineTo(w * 0.50f, h * 0.16f)
                lineTo(w * 0.62f, h * 0.52f)
                lineTo(w * 0.84f, h * 0.26f)
                lineTo(w * 0.90f, h * 0.76f)
                close()
                addRect(w * 0.12f, h * 0.82f, w * 0.88f, h * 0.90f, AndroidPath.Direction.CW)
            }
        },
        VectorSpec(
            id = "bolt",
            label = "Lightning",
            svgPathData = "M58 4 L18 56 L48 56 L40 96 L84 42 L54 42 Z"
        ) { w, h ->
            AndroidPath().apply {
                moveTo(w * 0.58f, h * 0.04f)
                lineTo(w * 0.18f, h * 0.56f)
                lineTo(w * 0.48f, h * 0.56f)
                lineTo(w * 0.40f, h * 0.96f)
                lineTo(w * 0.84f, h * 0.42f)
                lineTo(w * 0.54f, h * 0.42f)
                close()
            }
        },
        VectorSpec(
            id = "starburst",
            label = "Starburst",
            svgPathData = buildPolygonSvgPath(8, 46f, 20f)
        ) { w, h ->
            buildStarAndroidPath(w, h, points = 8, innerRatio = 0.45f)
        },
        VectorSpec(
            id = "hexagon",
            label = "Hex Crest",
            svgPathData = "M50 5 L90 27 L90 73 L50 95 L10 73 L10 27 Z M50 22 L74 36 L74 64 L50 78 L26 64 L26 36 Z"
        ) { w, h ->
            AndroidPath().apply {
                fillType = AndroidPath.FillType.EVEN_ODD
                moveTo(w * 0.50f, h * 0.05f)
                lineTo(w * 0.90f, h * 0.27f)
                lineTo(w * 0.90f, h * 0.73f)
                lineTo(w * 0.50f, h * 0.95f)
                lineTo(w * 0.10f, h * 0.73f)
                lineTo(w * 0.10f, h * 0.27f)
                close()
                moveTo(w * 0.50f, h * 0.22f)
                lineTo(w * 0.74f, h * 0.36f)
                lineTo(w * 0.74f, h * 0.64f)
                lineTo(w * 0.50f, h * 0.78f)
                lineTo(w * 0.26f, h * 0.64f)
                lineTo(w * 0.26f, h * 0.36f)
                close()
            }
        },
        VectorSpec(
            id = "sparkle",
            label = "Sparkle",
            svgPathData = "M50 4 Q56 44 96 50 Q56 56 50 96 Q44 56 4 50 Q44 44 50 4 Z"
        ) { w, h ->
            AndroidPath().apply {
                moveTo(w * 0.50f, h * 0.04f)
                quadTo(w * 0.56f, h * 0.44f, w * 0.96f, h * 0.50f)
                quadTo(w * 0.56f, h * 0.56f, w * 0.50f, h * 0.96f)
                quadTo(w * 0.44f, h * 0.56f, w * 0.04f, h * 0.50f)
                quadTo(w * 0.44f, h * 0.44f, w * 0.50f, h * 0.04f)
                close()
            }
        },
        VectorSpec(
            id = "shield",
            label = "Shield",
            svgPathData = "M50 6 L88 20 L84 58 C80 78 65 90 50 95 C35 90 20 78 16 58 L12 20 Z"
        ) { w, h ->
            AndroidPath().apply {
                moveTo(w * 0.50f, h * 0.06f)
                lineTo(w * 0.88f, h * 0.20f)
                lineTo(w * 0.84f, h * 0.58f)
                cubicTo(w * 0.80f, h * 0.78f, w * 0.65f, h * 0.90f, w * 0.50f, h * 0.95f)
                cubicTo(w * 0.35f, h * 0.90f, w * 0.20f, h * 0.78f, w * 0.16f, h * 0.58f)
                lineTo(w * 0.12f, h * 0.20f)
                close()
            }
        },
        VectorSpec(
            id = "leaf",
            label = "Botanical Leaf",
            svgPathData = "M86 14 C35 14 14 42 14 86 C58 86 86 65 86 14 Z"
        ) { w, h ->
            AndroidPath().apply {
                fillType = AndroidPath.FillType.EVEN_ODD
                moveTo(w * 0.86f, h * 0.14f)
                cubicTo(w * 0.34f, h * 0.14f, w * 0.14f, h * 0.42f, w * 0.14f, h * 0.86f)
                cubicTo(w * 0.58f, h * 0.86f, w * 0.86f, h * 0.64f, w * 0.86f, h * 0.14f)
                close()
            }
        },
        VectorSpec(
            id = "aperture",
            label = "Studio Lens",
            svgPathData = "M50 8 A42 42 0 1 0 50 92 A42 42 0 1 0 50 8 Z M50 28 A22 22 0 1 1 50 72 A22 22 0 1 1 50 28 Z"
        ) { w, h ->
            val rOuter = minOf(w, h) * 0.44f
            val rInner = minOf(w, h) * 0.22f
            AndroidPath().apply {
                fillType = AndroidPath.FillType.EVEN_ODD
                addCircle(w * 0.5f, h * 0.5f, rOuter, AndroidPath.Direction.CW)
                addCircle(w * 0.5f, h * 0.5f, rInner, AndroidPath.Direction.CW)
            }
        },
        VectorSpec(
            id = "wave",
            label = "Motion Wave",
            svgPathData = "M6 58 Q28 22 50 54 T94 42 L94 74 Q72 86 50 66 T6 78 Z"
        ) { w, h ->
            AndroidPath().apply {
                moveTo(w * 0.06f, h * 0.54f)
                quadTo(w * 0.28f, h * 0.18f, w * 0.50f, h * 0.50f)
                quadTo(w * 0.72f, h * 0.82f, w * 0.94f, h * 0.42f)
                lineTo(w * 0.94f, h * 0.68f)
                quadTo(w * 0.72f, h * 0.96f, w * 0.50f, h * 0.70f)
                quadTo(w * 0.28f, h * 0.44f, w * 0.06f, h * 0.78f)
                close()
            }
        },
        VectorSpec(
            id = "heart",
            label = "Heart Mark",
            svgPathData = "M50 88 C20 68 8 48 8 30 A20 20 0 0 1 50 24 A20 20 0 0 1 92 30 C92 48 80 68 50 88 Z"
        ) { w, h ->
            AndroidPath().apply {
                moveTo(w * 0.50f, h * 0.88f)
                cubicTo(w * 0.18f, h * 0.68f, w * 0.08f, h * 0.48f, w * 0.08f, h * 0.32f)
                cubicTo(w * 0.08f, h * 0.14f, w * 0.34f, h * 0.10f, w * 0.50f, h * 0.28f)
                cubicTo(w * 0.66f, h * 0.10f, w * 0.92f, h * 0.14f, w * 0.92f, h * 0.32f)
                cubicTo(w * 0.92f, h * 0.48f, w * 0.82f, h * 0.68f, w * 0.50f, h * 0.88f)
                close()
            }
        }
    )

    fun find(id: String): VectorSpec = vectors.find { it.id == id } ?: vectors.first()

    fun buildStarAndroidPath(w: Float, h: Float, points: Int = 5, innerRatio: Float = 0.42f): AndroidPath {
        val cx = w / 2f
        val cy = h / 2f
        val outerR = minOf(w, h) * 0.48f
        val innerR = outerR * innerRatio
        val path = AndroidPath()
        val total = points * 2
        for (i in 0 until total) {
            val r = if (i % 2 == 0) outerR else innerR
            val angle = -PI / 2.0 + i * PI / points
            val px = cx + (cos(angle) * r).toFloat()
            val py = cy + (sin(angle) * r).toFloat()
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        path.close()
        return path
    }

    fun buildTriangleAndroidPath(w: Float, h: Float): AndroidPath = AndroidPath().apply {
        moveTo(w * 0.5f, h * 0.04f)
        lineTo(w * 0.96f, h * 0.96f)
        lineTo(w * 0.04f, h * 0.96f)
        close()
    }

    fun buildStarComposePath(w: Float, h: Float, points: Int = 5, innerRatio: Float = 0.42f): ComposePath {
        val cx = w / 2f
        val cy = h / 2f
        val outerR = minOf(w, h) * 0.48f
        val innerR = outerR * innerRatio
        val path = ComposePath()
        val total = points * 2
        for (i in 0 until total) {
            val r = if (i % 2 == 0) outerR else innerR
            val angle = -PI / 2.0 + i * PI / points
            val px = cx + (cos(angle) * r).toFloat()
            val py = cy + (sin(angle) * r).toFloat()
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        path.close()
        return path
    }

    private fun buildPolygonSvgPath(points: Int, outerR: Float, innerR: Float): String {
        val sb = StringBuilder()
        val total = points * 2
        for (i in 0 until total) {
            val r = if (i % 2 == 0) outerR else innerR
            val angle = -PI / 2.0 + i * PI / points
            val px = (50.0 + cos(angle) * r).toInt()
            val py = (50.0 + sin(angle) * r).toInt()
            sb.append(if (i == 0) "M$px $py " else "L$px $py ")
        }
        sb.append("Z")
        return sb.toString()
    }
}
