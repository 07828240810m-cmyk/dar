package com.example.utils

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.BackgroundColorSpan
import androidx.core.content.FileProvider
import com.example.model.*
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

object BookletVectorAndExportEngine {

    // ==================== Shared Vector Painters (Canvas) ====================

    fun drawPhysicsSymbolVector(
        canvas: Canvas,
        kind: PhysicsSymbolKind,
        bounds: RectF,
        strokeColorInt: Int,
        label: String = "",
        scaleFactor: Float = 1f
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = strokeColorInt
            style = Paint.Style.STROKE
            strokeWidth = 2.4f * scaleFactor
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = strokeColorInt
            style = Paint.Style.FILL
        }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = strokeColorInt
            textAlign = Paint.Align.CENTER
            textSize = min(bounds.width(), bounds.height()) * 0.24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val cx = bounds.centerX()
        val cy = bounds.centerY()
        val w = bounds.width()
        val h = bounds.height()
        val pad = min(w, h) * 0.14f
        val left = bounds.left + pad
        val right = bounds.right - pad
        val top = bounds.top + pad
        val bottom = bounds.bottom - pad
        val spanW = (right - left).coerceAtLeast(10f)
        val spanH = (bottom - top).coerceAtLeast(10f)

        when (kind) {
            PhysicsSymbolKind.RESISTOR -> {
                val p = Path()
                val lead = spanW * 0.18f
                p.moveTo(left, cy)
                p.lineTo(left + lead, cy)
                val zigW = (spanW - lead * 2f) / 6f
                val amp = spanH * 0.26f
                for (i in 0 until 6) {
                    val xMid = left + lead + zigW * (i + 0.5f)
                    val xEnd = left + lead + zigW * (i + 1f)
                    val yPeak = if (i % 2 == 0) cy - amp else cy + amp
                    p.lineTo(xMid, yPeak)
                    if (i == 5) p.lineTo(xEnd, cy)
                }
                p.lineTo(right, cy)
                canvas.drawPath(p, paint)
            }

            PhysicsSymbolKind.CAPACITOR -> {
                val gap = spanW * 0.14f
                val plateH = spanH * 0.56f
                canvas.drawLine(left, cy, cx - gap / 2f, cy, paint)
                canvas.drawLine(cx - gap / 2f, cy - plateH / 2f, cx - gap / 2f, cy + plateH / 2f, paint)
                canvas.drawLine(cx + gap / 2f, cy - plateH / 2f, cx + gap / 2f, cy + plateH / 2f, paint)
                canvas.drawLine(cx + gap / 2f, cy, right, cy, paint)
            }

            PhysicsSymbolKind.BULB -> {
                val r = min(spanW, spanH) * 0.30f
                canvas.drawLine(left, cy, cx - r, cy, paint)
                canvas.drawLine(cx + r, cy, right, cy, paint)
                canvas.drawCircle(cx, cy, r, paint)
                val d = r * 0.68f
                canvas.drawLine(cx - d, cy - d, cx + d, cy + d, paint)
                canvas.drawLine(cx - d, cy + d, cx + d, cy - d, paint)
            }

            PhysicsSymbolKind.SWITCH_OPEN -> {
                val r = 4f * scaleFactor
                val p1 = left + spanW * 0.25f
                val p2 = right - spanW * 0.25f
                canvas.drawLine(left, cy, p1, cy, paint)
                canvas.drawCircle(p1, cy, r, fillPaint)
                canvas.drawLine(p1, cy, p2 - spanW * 0.04f, cy - spanH * 0.28f, paint)
                canvas.drawCircle(p2, cy, r, fillPaint)
                canvas.drawLine(p2, cy, right, cy, paint)
            }

            PhysicsSymbolKind.SWITCH_CLOSED -> {
                val r = 4f * scaleFactor
                val p1 = left + spanW * 0.25f
                val p2 = right - spanW * 0.25f
                canvas.drawLine(left, cy, p1, cy, paint)
                canvas.drawCircle(p1, cy, r, fillPaint)
                canvas.drawLine(p1, cy, p2, cy - 2f * scaleFactor, paint)
                canvas.drawCircle(p2, cy, r, fillPaint)
                canvas.drawLine(p2, cy, right, cy, paint)
            }

            PhysicsSymbolKind.BATTERY -> {
                val gap = spanW * 0.14f
                val longH = spanH * 0.60f
                val shortH = spanH * 0.30f
                canvas.drawLine(left, cy, cx - gap / 2f, cy, paint)
                canvas.drawLine(cx - gap / 2f, cy - longH / 2f, cx - gap / 2f, cy + longH / 2f, paint)
                paint.strokeWidth = 3.6f * scaleFactor
                canvas.drawLine(cx + gap / 2f, cy - shortH / 2f, cx + gap / 2f, cy + shortH / 2f, paint)
                paint.strokeWidth = 2.4f * scaleFactor
                canvas.drawLine(cx + gap / 2f, cy, right, cy, paint)
                canvas.drawText("+", cx - gap - 6f * scaleFactor, cy - longH * 0.35f, textPaint)
            }

            PhysicsSymbolKind.AMMETER, PhysicsSymbolKind.VOLTMETER -> {
                val r = min(spanW, spanH) * 0.32f
                canvas.drawLine(left, cy, cx - r, cy, paint)
                canvas.drawLine(cx + r, cy, right, cy, paint)
                canvas.drawCircle(cx, cy, r, paint)
                val letter = if (kind == PhysicsSymbolKind.AMMETER) "A" else "V"
                val tp = Paint(textPaint).apply { textSize = r * 1.1f }
                canvas.drawText(letter, cx, cy + tp.textSize * 0.35f, tp)
            }

            PhysicsSymbolKind.INDUCTOR -> {
                val lead = spanW * 0.15f
                canvas.drawLine(left, cy, left + lead, cy, paint)
                val coilSpan = spanW - lead * 2f
                val loopW = coilSpan / 4f
                for (i in 0 until 4) {
                    val arcRect = RectF(
                        left + lead + i * loopW,
                        cy - loopW * 0.65f,
                        left + lead + (i + 1) * loopW,
                        cy + loopW * 0.65f
                    )
                    canvas.drawArc(arcRect, 180f, 180f, false, paint)
                }
                canvas.drawLine(right - lead, cy, right, cy, paint)
            }

            PhysicsSymbolKind.DIODE -> {
                val triW = spanW * 0.28f
                val triH = spanH * 0.44f
                canvas.drawLine(left, cy, cx - triW / 2f, cy, paint)
                val tri = Path().apply {
                    moveTo(cx - triW / 2f, cy - triH / 2f)
                    lineTo(cx - triW / 2f, cy + triH / 2f)
                    lineTo(cx + triW / 2f, cy)
                    close()
                }
                canvas.drawPath(tri, paint)
                canvas.drawLine(cx + triW / 2f, cy - triH / 2f, cx + triW / 2f, cy + triH / 2f, paint)
                canvas.drawLine(cx + triW / 2f, cy, right, cy, paint)
            }

            PhysicsSymbolKind.GROUND -> {
                val topY = top + spanH * 0.12f
                val stemY = cy + spanH * 0.05f
                canvas.drawLine(cx, topY, cx, stemY, paint)
                canvas.drawLine(cx - spanW * 0.32f, stemY, cx + spanW * 0.32f, stemY, paint)
                canvas.drawLine(cx - spanW * 0.21f, stemY + spanH * 0.16f, cx + spanW * 0.21f, stemY + spanH * 0.16f, paint)
                canvas.drawLine(cx - spanW * 0.10f, stemY + spanH * 0.32f, cx + spanW * 0.10f, stemY + spanH * 0.32f, paint)
            }

            PhysicsSymbolKind.CONVEX_LENS -> {
                val lensRect = RectF(cx - spanW * 0.18f, top, cx + spanW * 0.18f, bottom)
                canvas.drawArc(lensRect, -70f, 140f, false, paint)
                canvas.drawArc(lensRect, 110f, 140f, false, paint)
                val dash = Paint(paint).apply {
                    strokeWidth = 1.4f * scaleFactor
                    pathEffect = DashPathEffect(floatArrayOf(6f * scaleFactor, 4f * scaleFactor), 0f)
                }
                canvas.drawLine(left, cy, right, cy, dash)
            }

            PhysicsSymbolKind.CONCAVE_LENS -> {
                val wHalf = spanW * 0.18f
                canvas.drawLine(cx - wHalf, top, cx + wHalf, top, paint)
                canvas.drawLine(cx - wHalf, bottom, cx + wHalf, bottom, paint)
                val p = Path().apply {
                    moveTo(cx - wHalf, top)
                    quadTo(cx - wHalf * 0.25f, cy, cx - wHalf, bottom)
                    moveTo(cx + wHalf, top)
                    quadTo(cx + wHalf * 0.25f, cy, cx + wHalf, bottom)
                }
                canvas.drawPath(p, paint)
            }

            PhysicsSymbolKind.PRISM -> {
                val p = Path().apply {
                    moveTo(cx, top + spanH * 0.06f)
                    lineTo(right - spanW * 0.12f, bottom - spanH * 0.10f)
                    lineTo(left + spanW * 0.12f, bottom - spanH * 0.10f)
                    close()
                }
                canvas.drawPath(p, paint)
                // Incoming & refracted ray
                canvas.drawLine(left, cy + spanH * 0.08f, cx - spanW * 0.16f, cy, paint)
                canvas.drawLine(cx + spanW * 0.16f, cy + spanH * 0.04f, right, cy + spanH * 0.16f, paint)
            }

            PhysicsSymbolKind.MAGNET -> {
                val box = RectF(left + spanW * 0.1f, cy - spanH * 0.24f, right - spanW * 0.1f, cy + spanH * 0.24f)
                val leftHalf = RectF(box.left, box.top, cx, box.bottom)
                val northPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(60, 220, 38, 38)
                    style = Paint.Style.FILL
                }
                canvas.drawRect(leftHalf, northPaint)
                canvas.drawRect(box, paint)
                canvas.drawLine(cx, box.top, cx, box.bottom, paint)
                canvas.drawText("N", (box.left + cx) / 2f, cy + textPaint.textSize * 0.32f, textPaint)
                canvas.drawText("S", (cx + box.right) / 2f, cy + textPaint.textSize * 0.32f, textPaint)
            }

            PhysicsSymbolKind.VECTOR_ARROW -> {
                canvas.drawLine(left, cy, right - spanW * 0.12f, cy, paint)
                val head = Path().apply {
                    moveTo(right, cy)
                    lineTo(right - spanW * 0.22f, cy - spanH * 0.18f)
                    lineTo(right - spanW * 0.22f, cy + spanH * 0.18f)
                    close()
                }
                canvas.drawPath(head, fillPaint)
            }
        }

        val effectiveLabel = label.ifBlank { kind.unitHint }
        if (effectiveLabel.isNotBlank()) {
            val lp = Paint(textPaint).apply {
                textSize = (min(w, h) * 0.17f).coerceIn(9f * scaleFactor, 15f * scaleFactor)
            }
            canvas.drawText(effectiveLabel, cx, bounds.bottom - 3f * scaleFactor, lp)
        }
    }

    fun drawChemSymbolVector(
        canvas: Canvas,
        kind: ChemSymbolKind,
        bounds: RectF,
        strokeColorInt: Int,
        label: String = "",
        scaleFactor: Float = 1f
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = strokeColorInt
            style = Paint.Style.STROKE
            strokeWidth = 2.3f * scaleFactor
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = strokeColorInt
            style = Paint.Style.FILL
        }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = strokeColorInt
            textAlign = Paint.Align.CENTER
            textSize = (min(bounds.width(), bounds.height()) * 0.19f).coerceIn(9f * scaleFactor, 16f * scaleFactor)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val cx = bounds.centerX()
        val cy = bounds.centerY()
        val pad = min(bounds.width(), bounds.height()) * 0.14f
        val left = bounds.left + pad
        val right = bounds.right - pad
        val top = bounds.top + pad
        val bottom = bounds.bottom - pad
        val spanW = (right - left).coerceAtLeast(10f)
        val spanH = (bottom - top).coerceAtLeast(10f)

        when (kind) {
            ChemSymbolKind.BENZENE_RING -> {
                val r = min(spanW, spanH) * 0.42f
                val hex = Path()
                for (i in 0 until 6) {
                    val ang = Math.toRadians((60 * i - 90).toDouble())
                    val px = cx + (r * cos(ang)).toFloat()
                    val py = cy + (r * sin(ang)).toFloat()
                    if (i == 0) hex.moveTo(px, py) else hex.lineTo(px, py)
                }
                hex.close()
                canvas.drawPath(hex, paint)
                canvas.drawCircle(cx, cy, r * 0.56f, paint)
            }

            ChemSymbolKind.SINGLE_BOND -> {
                canvas.drawLine(left + spanW * 0.1f, cy, right - spanW * 0.1f, cy, paint)
            }

            ChemSymbolKind.DOUBLE_BOND -> {
                val dy = spanH * 0.09f
                canvas.drawLine(left + spanW * 0.1f, cy - dy, right - spanW * 0.1f, cy - dy, paint)
                canvas.drawLine(left + spanW * 0.1f, cy + dy, right - spanW * 0.1f, cy + dy, paint)
            }

            ChemSymbolKind.TRIPLE_BOND -> {
                val dy = spanH * 0.13f
                canvas.drawLine(left + spanW * 0.1f, cy - dy, right - spanW * 0.1f, cy - dy, paint)
                canvas.drawLine(left + spanW * 0.1f, cy, right - spanW * 0.1f, cy, paint)
                canvas.drawLine(left + spanW * 0.1f, cy + dy, right - spanW * 0.1f, cy + dy, paint)
            }

            ChemSymbolKind.REACTION_ARROW -> {
                canvas.drawLine(left, cy, right - spanW * 0.14f, cy, paint)
                val head = Path().apply {
                    moveTo(right, cy)
                    lineTo(right - spanW * 0.22f, cy - spanH * 0.16f)
                    lineTo(right - spanW * 0.22f, cy + spanH * 0.16f)
                    close()
                }
                canvas.drawPath(head, fillPaint)
            }

            ChemSymbolKind.REVERSIBLE_ARROW -> {
                val dy = spanH * 0.12f
                // Top arrow right
                canvas.drawLine(left, cy - dy, right, cy - dy, paint)
                canvas.drawLine(right, cy - dy, right - spanW * 0.18f, cy - dy - spanH * 0.12f, paint)
                // Bottom arrow left
                canvas.drawLine(left, cy + dy, right, cy + dy, paint)
                canvas.drawLine(left, cy + dy, left + spanW * 0.18f, cy + dy + spanH * 0.12f, paint)
            }

            ChemSymbolKind.HEAT_DELTA_ARROW -> {
                canvas.drawLine(left, cy + spanH * 0.08f, right - spanW * 0.12f, cy + spanH * 0.08f, paint)
                val head = Path().apply {
                    moveTo(right, cy + spanH * 0.08f)
                    lineTo(right - spanW * 0.20f, cy - spanH * 0.06f)
                    lineTo(right - spanW * 0.20f, cy + spanH * 0.22f)
                    close()
                }
                canvas.drawPath(head, fillPaint)
                canvas.drawText("Δ", cx, cy - spanH * 0.08f, textPaint)
            }

            ChemSymbolKind.ERLENMEYER_FLASK -> {
                val neckW = spanW * 0.24f
                val p = Path().apply {
                    moveTo(cx - neckW / 2f, top)
                    lineTo(cx + neckW / 2f, top)
                    moveTo(cx - neckW / 2f, top)
                    lineTo(cx - neckW / 2f, top + spanH * 0.30f)
                    lineTo(left + spanW * 0.12f, bottom - spanH * 0.08f)
                    lineTo(right - spanW * 0.12f, bottom - spanH * 0.08f)
                    lineTo(cx + neckW / 2f, top + spanH * 0.30f)
                    lineTo(cx + neckW / 2f, top)
                }
                canvas.drawPath(p, paint)
                canvas.drawLine(left + spanW * 0.24f, cy + spanH * 0.20f, right - spanW * 0.24f, cy + spanH * 0.20f, paint)
            }

            ChemSymbolKind.BEAKER -> {
                val bLeft = left + spanW * 0.18f
                val bRight = right - spanW * 0.18f
                val p = Path().apply {
                    moveTo(bLeft - spanW * 0.06f, top)
                    lineTo(bLeft, top + spanH * 0.10f)
                    lineTo(bLeft, bottom - spanH * 0.06f)
                    lineTo(bRight, bottom - spanH * 0.06f)
                    lineTo(bRight, top)
                }
                canvas.drawPath(p, paint)
                // Graduations
                for (i in 1..3) {
                    val yTick = top + spanH * (0.22f * i)
                    canvas.drawLine(bLeft, yTick, bLeft + spanW * 0.14f, yTick, paint)
                }
            }

            ChemSymbolKind.TEST_TUBE -> {
                val tW = spanW * 0.26f
                val p = Path().apply {
                    moveTo(cx - tW / 2f - 4f * scaleFactor, top)
                    lineTo(cx + tW / 2f + 4f * scaleFactor, top)
                    moveTo(cx - tW / 2f, top)
                    lineTo(cx - tW / 2f, bottom - tW / 2f)
                    arcTo(RectF(cx - tW / 2f, bottom - tW, cx + tW / 2f, bottom), 180f, -180f, false)
                    lineTo(cx + tW / 2f, top)
                }
                canvas.drawPath(p, paint)
            }

            ChemSymbolKind.FUNNEL -> {
                val p = Path().apply {
                    moveTo(left + spanW * 0.12f, top + spanH * 0.08f)
                    lineTo(right - spanW * 0.12f, top + spanH * 0.08f)
                    lineTo(cx + spanW * 0.07f, cy + spanH * 0.06f)
                    lineTo(cx + spanW * 0.07f, bottom)
                    moveTo(cx - spanW * 0.07f, bottom)
                    lineTo(cx - spanW * 0.07f, cy + spanH * 0.06f)
                    lineTo(left + spanW * 0.12f, top + spanH * 0.08f)
                }
                canvas.drawPath(p, paint)
            }

            ChemSymbolKind.BUNSEN_BURNER -> {
                canvas.drawLine(left + spanW * 0.2f, bottom, right - spanW * 0.2f, bottom, paint)
                canvas.drawRect(RectF(cx - spanW * 0.08f, cy, cx + spanW * 0.08f, bottom), paint)
                val flame = Path().apply {
                    moveTo(cx, top)
                    quadTo(cx + spanW * 0.22f, cy - spanH * 0.12f, cx, cy)
                    quadTo(cx - spanW * 0.22f, cy - spanH * 0.12f, cx, top)
                }
                canvas.drawPath(flame, paint)
            }

            ChemSymbolKind.BALANCE_SCALE -> {
                canvas.drawLine(cx, top + spanH * 0.12f, cx, bottom, paint)
                canvas.drawLine(left + spanW * 0.2f, bottom, right - spanW * 0.2f, bottom, paint)
                canvas.drawLine(left + spanW * 0.12f, top + spanH * 0.22f, right - spanW * 0.12f, top + spanH * 0.22f, paint)
                canvas.drawArc(RectF(left + spanW * 0.04f, cy, left + spanW * 0.34f, cy + spanH * 0.24f), 0f, 180f, false, paint)
                canvas.drawArc(RectF(right - spanW * 0.34f, cy, right - spanW * 0.04f, cy + spanH * 0.24f), 0f, 180f, false, paint)
            }

            ChemSymbolKind.ATOM_ORBIT -> {
                val rx = spanW * 0.42f
                val ry = spanH * 0.18f
                canvas.drawCircle(cx, cy, min(spanW, spanH) * 0.08f, fillPaint)
                for (deg in listOf(0f, 60f, -60f)) {
                    canvas.save()
                    canvas.rotate(deg, cx, cy)
                    canvas.drawOval(RectF(cx - rx, cy - ry, cx + rx, cy + ry), paint)
                    canvas.restore()
                }
            }
        }

        if (label.isNotBlank()) {
            canvas.drawText(label, cx, bounds.bottom - 2f * scaleFactor, textPaint)
        }
    }

    fun drawShapeVector(
        canvas: Canvas,
        el: BookletElement,
        rect: RectF,
        scaleFactor: Float
    ) {
        val fillColor = el.fillColorHex.toInt()
        val strokeColor = el.strokeColorHex.toInt()
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fillColor
            style = Paint.Style.FILL
            alpha = (Color.alpha(fillColor) * el.opacity).toInt().coerceIn(0, 255)
        }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = strokeColor
            style = Paint.Style.STROKE
            strokeWidth = el.strokeWidthDp.coerceAtLeast(1f) * scaleFactor
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            alpha = (255 * el.opacity).toInt().coerceIn(0, 255)
            if (el.shapeKind == BookletShapeKind.DASHED_LINE) {
                pathEffect = DashPathEffect(floatArrayOf(10f * scaleFactor, 7f * scaleFactor), 0f)
            }
        }

        val rad = el.cornerRadiusDp * scaleFactor
        val path = Path()
        when (el.shapeKind) {
            BookletShapeKind.RECTANGLE -> {
                canvas.drawRect(rect, fillPaint)
                canvas.drawRect(rect, strokePaint)
                return
            }
            BookletShapeKind.ROUNDED_RECT -> {
                canvas.drawRoundRect(rect, rad, rad, fillPaint)
                canvas.drawRoundRect(rect, rad, rad, strokePaint)
                return
            }
            BookletShapeKind.PILL_CURVE -> {
                val pillR = min(rect.width(), rect.height()) / 2f
                canvas.drawRoundRect(rect, pillR, pillR, fillPaint)
                canvas.drawRoundRect(rect, pillR, pillR, strokePaint)
                return
            }
            BookletShapeKind.CIRCLE -> {
                val r = min(rect.width(), rect.height()) / 2f
                canvas.drawCircle(rect.centerX(), rect.centerY(), r, fillPaint)
                canvas.drawCircle(rect.centerX(), rect.centerY(), r, strokePaint)
                return
            }
            BookletShapeKind.OVAL -> {
                canvas.drawOval(rect, fillPaint)
                canvas.drawOval(rect, strokePaint)
                return
            }
            BookletShapeKind.TRIANGLE -> {
                path.moveTo(rect.centerX(), rect.top)
                path.lineTo(rect.right, rect.bottom)
                path.lineTo(rect.left, rect.bottom)
                path.close()
            }
            BookletShapeKind.RIGHT_TRIANGLE -> {
                path.moveTo(rect.left, rect.top)
                path.lineTo(rect.left, rect.bottom)
                path.lineTo(rect.right, rect.bottom)
                path.close()
            }
            BookletShapeKind.DIAMOND -> {
                path.moveTo(rect.centerX(), rect.top)
                path.lineTo(rect.right, rect.centerY())
                path.lineTo(rect.centerX(), rect.bottom)
                path.lineTo(rect.left, rect.centerY())
                path.close()
            }
            BookletShapeKind.PENTAGON -> buildRegularPolygon(path, rect, 5, -90.0)
            BookletShapeKind.HEXAGON -> buildRegularPolygon(path, rect, 6, -90.0)
            BookletShapeKind.STAR -> {
                val cx = rect.centerX()
                val cy = rect.centerY()
                val outerR = min(rect.width(), rect.height()) / 2f
                val innerR = outerR * 0.44f
                for (i in 0 until 10) {
                    val r = if (i % 2 == 0) outerR else innerR
                    val ang = Math.toRadians((i * 36.0) - 90.0)
                    val px = cx + (r * cos(ang)).toFloat()
                    val py = cy + (r * sin(ang)).toFloat()
                    if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                path.close()
            }
            BookletShapeKind.ARROW_RIGHT -> {
                val cy = rect.centerY()
                canvas.drawLine(rect.left, cy, rect.right - rect.width() * 0.14f, cy, strokePaint)
                path.moveTo(rect.right, cy)
                path.lineTo(rect.right - rect.width() * 0.24f, cy - rect.height() * 0.28f)
                path.lineTo(rect.right - rect.width() * 0.24f, cy + rect.height() * 0.28f)
                path.close()
                canvas.drawPath(path, Paint(strokePaint).apply { style = Paint.Style.FILL })
                return
            }
            BookletShapeKind.ARROW_LEFT -> {
                val cy = rect.centerY()
                canvas.drawLine(rect.left + rect.width() * 0.14f, cy, rect.right, cy, strokePaint)
                path.moveTo(rect.left, cy)
                path.lineTo(rect.left + rect.width() * 0.24f, cy - rect.height() * 0.28f)
                path.lineTo(rect.left + rect.width() * 0.24f, cy + rect.height() * 0.28f)
                path.close()
                canvas.drawPath(path, Paint(strokePaint).apply { style = Paint.Style.FILL })
                return
            }
            BookletShapeKind.LINE, BookletShapeKind.DASHED_LINE -> {
                canvas.drawLine(rect.left, rect.centerY(), rect.right, rect.centerY(), strokePaint)
                return
            }
            BookletShapeKind.CURVED_LINE -> {
                if (el.normalizedPathPoints.size >= 2) {
                    el.normalizedPathPoints.forEachIndexed { idx, pt ->
                        val px = rect.left + pt.x * rect.width()
                        val py = rect.top + pt.y * rect.height()
                        if (idx == 0) path.moveTo(px, py) else path.lineTo(px, py)
                    }
                } else {
                    path.moveTo(rect.left, rect.bottom)
                    path.cubicTo(
                        rect.left + rect.width() * 0.35f, rect.top,
                        rect.left + rect.width() * 0.65f, rect.bottom,
                        rect.right, rect.top
                    )
                }
                canvas.drawPath(path, strokePaint)
                return
            }
        }
        canvas.drawPath(path, fillPaint)
        canvas.drawPath(path, strokePaint)
    }

    private fun buildRegularPolygon(path: Path, rect: RectF, sides: Int, startAngleDeg: Double) {
        val cx = rect.centerX()
        val cy = rect.centerY()
        val rx = rect.width() / 2f
        val ry = rect.height() / 2f
        for (i in 0 until sides) {
            val ang = Math.toRadians(startAngleDeg + (360.0 / sides) * i)
            val px = cx + (rx * cos(ang)).toFloat()
            val py = cy + (ry * sin(ang)).toFloat()
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        path.close()
    }

    // ==================== Full A4 Page Render (for PDF & PNG Export) ====================

    fun renderBookletPageToCanvas(
        context: Context,
        canvas: Canvas,
        project: BookletProject,
        page: BookletPage,
        scaleFactor: Float = 2f
    ) {
        val wPx = A4_WIDTH_PT * scaleFactor
        val hPx = A4_HEIGHT_PT * scaleFactor

        // 1. White crisp page background (or page custom tint)
        val bgColor = page.customBgColorHex?.toInt() ?: Color.WHITE
        canvas.drawColor(bgColor)

        val identity = project.identity

        // 2. Watermark
        if (identity.watermarkEnabled && identity.watermarkText.isNotBlank()) {
            val wmPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb((identity.watermarkOpacity.coerceIn(0.03f, 0.45f) * 255).toInt(), 30, 58, 138)
                textSize = 42f * scaleFactor
                textAlign = Paint.Align.CENTER
                typeface = BookletFontCatalog.resolveAndroidTypeface(context, "ar_almarai_bold", "", 700)
            }
            canvas.save()
            canvas.rotate(identity.watermarkRotationDeg, wPx / 2f, hPx / 2f)
            canvas.drawText(identity.watermarkText, wPx / 2f, hPx / 2f, wmPaint)
            canvas.restore()
        }

        // 3. Page Frame
        val effectiveFrame = page.frameStyleOverride ?: identity.defaultFrameStyle
        drawPageFrame(context, canvas, effectiveFrame, identity, wPx, hPx, scaleFactor)

        // 4. Identity Header & Footer (Unified or Distinct Odd/Even)
        val isOdd = page.pageNumber % 2 != 0
        val headerColor = if (identity.useDistinctOddEvenColors) {
            (if (isOdd) identity.oddHeaderColorHex else identity.evenHeaderColorHex).toInt()
        } else identity.unifiedHeaderColorHex.toInt()
        val footerColor = if (identity.useDistinctOddEvenColors) {
            (if (isOdd) identity.oddFooterColorHex else identity.evenFooterColorHex).toInt()
        } else identity.unifiedFooterColorHex.toInt()

        if (identity.showHeader && !page.isCoverPage) {
            val hPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = headerColor
                textSize = 11.5f * scaleFactor
                textAlign = Paint.Align.RIGHT
                typeface = BookletFontCatalog.resolveAndroidTypeface(context, "ar_almarai_bold", "", 700)
            }
            canvas.drawText(identity.unifiedHeaderText, wPx - 36f * scaleFactor, 38f * scaleFactor, hPaint)
            val chPaint = Paint(hPaint).apply { textAlign = Paint.Align.LEFT }
            canvas.drawText(page.chapterTitle, 36f * scaleFactor, 38f * scaleFactor, chPaint)
            val lineP = Paint().apply {
                color = headerColor
                strokeWidth = 1.2f * scaleFactor
                alpha = 130
            }
            canvas.drawLine(36f * scaleFactor, 46f * scaleFactor, wPx - 36f * scaleFactor, 46f * scaleFactor, lineP)
        }

        if (identity.showFooter && !page.isCoverPage) {
            val fLineP = Paint().apply {
                color = footerColor
                strokeWidth = 1f * scaleFactor
                alpha = 120
            }
            canvas.drawLine(36f * scaleFactor, hPx - 46f * scaleFactor, wPx - 36f * scaleFactor, hPx - 46f * scaleFactor, fLineP)
            val fPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = footerColor
                textSize = 11f * scaleFactor
                textAlign = Paint.Align.RIGHT
                typeface = BookletFontCatalog.resolveAndroidTypeface(context, "ar_cairo_bold", "", 600)
            }
            canvas.drawText(identity.unifiedFooterText, wPx - 36f * scaleFactor, hPx - 26f * scaleFactor, fPaint)
        }

        if (identity.showPageNumbers && !page.isCoverPage) {
            val numStr = BookletStudioHelpers.formatPageNumber(page.pageNumber, identity.numberingStyle)
            val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = footerColor
                textSize = 12f * scaleFactor
                textAlign = Paint.Align.CENTER
                typeface = BookletFontCatalog.resolveAndroidTypeface(context, "ar_almarai_bold", "", 700)
            }
            val cx = if (identity.showFooter) 52f * scaleFactor else wPx / 2f
            val cy = hPx - 30f * scaleFactor
            if (identity.numberingStyle == BookletNumberingStyle.CIRCULAR_BADGE) {
                val badgeFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = footerColor
                    style = Paint.Style.FILL
                }
                canvas.drawCircle(cx, cy - 4f * scaleFactor, 13f * scaleFactor, badgeFill)
                numPaint.color = Color.WHITE
            }
            canvas.drawText(numStr, cx, cy, numPaint)
        }

        // 5. Special Cover Page or TOC banner
        if (page.isCoverPage && page.elements.isEmpty()) {
            val titleP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = identity.unifiedHeaderColorHex.toInt()
                textSize = 28f * scaleFactor
                textAlign = Paint.Align.CENTER
                typeface = BookletFontCatalog.resolveAndroidTypeface(context, "ar_almarai_extrabold", "", 900)
            }
            canvas.drawText(project.title, wPx / 2f, hPx * 0.36f, titleP)
            titleP.textSize = 18f * scaleFactor
            titleP.color = Color.DKGRAY
            canvas.drawText("${project.subjectName} — ${project.gradeTitle}", wPx / 2f, hPx * 0.44f, titleP)
        } else if (page.isTocPage) {
            val tocTitleP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = identity.unifiedHeaderColorHex.toInt()
                textSize = 18f * scaleFactor
                textAlign = Paint.Align.CENTER
                typeface = BookletFontCatalog.resolveAndroidTypeface(context, "ar_almarai_extrabold", "", 800)
            }
            canvas.drawText("فهرس موضوعات الملزمة", wPx / 2f, 82f * scaleFactor, tocTitleP)
            val itemP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                textSize = 13f * scaleFactor
                textAlign = Paint.Align.RIGHT
                typeface = BookletFontCatalog.resolveAndroidTypeface(context, "ar_cairo_bold", "", 600)
            }
            val chapters = project.pages.filter { !it.isCoverPage && !it.isTocPage }
                .groupBy { it.chapterTitle }
                .entries
                .take(18)
            var rowY = 120f * scaleFactor
            chapters.forEach { (ch, pgs) ->
                val firstPg = pgs.minOfOrNull { it.pageNumber } ?: 1
                canvas.drawText("$ch  ..................  ص ${BookletStudioHelpers.formatPageNumber(firstPg, identity.numberingStyle)}", wPx - 46f * scaleFactor, rowY, itemP)
                rowY += 28f * scaleFactor
            }
        }

        // 6. Page Elements sorted by zIndex
        page.elements.filter { it.visible }.sortedBy { it.zIndex }.forEach { el ->
            drawElementToCanvas(context, canvas, el, scaleFactor)
        }
    }

    private fun drawPageFrame(
        context: Context,
        canvas: Canvas,
        frameStyle: ExamFrameStyle,
        identity: BookletIdentityTemplate,
        wPx: Float,
        hPx: Float,
        scaleFactor: Float
    ) {
        if (frameStyle == ExamFrameStyle.NONE) return
        val frameColor = identity.frameColorHex.toInt()
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = frameColor
            style = Paint.Style.STROKE
            strokeWidth = 2.2f * scaleFactor
        }
        val m1 = 16f * scaleFactor
        val m2 = 22f * scaleFactor
        when (frameStyle) {
            ExamFrameStyle.CLASSIC_DOUBLE -> {
                canvas.drawRect(m1, m1, wPx - m1, hPx - m1, p)
                p.strokeWidth = 1.1f * scaleFactor
                canvas.drawRect(m2, m2, wPx - m2, hPx - m2, p)
            }
            ExamFrameStyle.ROYAL_ORNAMENT -> {
                canvas.drawRoundRect(RectF(m1, m1, wPx - m1, hPx - m1), 16f * scaleFactor, 16f * scaleFactor, p)
                p.strokeWidth = 1.1f * scaleFactor
                canvas.drawRoundRect(RectF(m2, m2, wPx - m2, hPx - m2), 12f * scaleFactor, 12f * scaleFactor, p)
                val fillP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = frameColor; style = Paint.Style.FILL }
                val cR = 4f * scaleFactor
                listOf(m1 to m1, wPx - m1 to m1, m1 to hPx - m1, wPx - m1 to hPx - m1).forEach { (cx, cy) ->
                    canvas.drawCircle(cx, cy, cR, fillP)
                }
            }
            ExamFrameStyle.MODERN_MINIMAL -> {
                p.strokeWidth = 3.2f * scaleFactor
                canvas.drawLine(m1, m1, wPx - m1, m1, p)
                canvas.drawLine(m1, hPx - m1, wPx - m1, hPx - m1, p)
            }
            ExamFrameStyle.CUSTOM_PNG -> {
                val f = if (identity.customFrameFileName.isNotBlank()) BookletImageAndPdfHelper.mediaFile(context, identity.customFrameFileName) else null
                val bmp = if (f != null && f.exists()) runCatching { BitmapFactory.decodeFile(f.absolutePath) }.getOrNull() else null
                if (bmp != null) {
                    canvas.drawBitmap(bmp, null, RectF(0f, 0f, wPx, hPx), null)
                } else {
                    canvas.drawRect(m1, m1, wPx - m1, hPx - m1, p)
                }
            }
            ExamFrameStyle.NONE -> Unit
        }
    }

    private fun drawElementToCanvas(
        context: Context,
        canvas: Canvas,
        el: BookletElement,
        scaleFactor: Float
    ) {
        val rect = RectF(
            el.xPt * scaleFactor,
            el.yPt * scaleFactor,
            (el.xPt + el.wPt) * scaleFactor,
            (el.yPt + el.hPt) * scaleFactor
        )
        canvas.save()
        if (el.rotationDeg != 0f) {
            canvas.rotate(el.rotationDeg, rect.centerX(), rect.centerY())
        }

        // Optional card backdrop & border for non-shape elements
        if (el.type != BookletElementType.SHAPE && el.type != BookletElementType.INK_DRAWING) {
            val bgAlpha = Color.alpha(el.bgColorHex.toInt())
            if (bgAlpha > 0) {
                val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = el.bgColorHex.toInt()
                    style = Paint.Style.FILL
                    alpha = (bgAlpha * el.opacity).toInt().coerceIn(0, 255)
                }
                val r = el.cornerRadiusDp * scaleFactor
                canvas.drawRoundRect(rect, r, r, bgPaint)
            }
            if (el.borderWidthDp > 0f && Color.alpha(el.borderColorHex.toInt()) > 0) {
                val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = el.borderColorHex.toInt()
                    style = Paint.Style.STROKE
                    strokeWidth = el.borderWidthDp * scaleFactor
                    alpha = (255 * el.opacity).toInt().coerceIn(0, 255)
                }
                val r = el.cornerRadiusDp * scaleFactor
                canvas.drawRoundRect(rect, r, r, borderPaint)
            }
        }

        when (el.type) {
            BookletElementType.TEXT, BookletElementType.EQUATION_BOX -> {
                val rawFormatted = EquationCatalog.formatScientificInline(el.text)
                val finalDisplay = if (el.enableKashidaStretch) {
                    ArabicKashidaHelper.applyKashidaJustification(rawFormatted)
                } else rawFormatted

                val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = el.textColorHex.toInt()
                    textSize = el.fontSizeSp * scaleFactor
                    letterSpacing = el.letterSpacingSp * 0.05f
                    typeface = BookletFontCatalog.resolveAndroidTypeface(
                        context, el.fontId, el.customFontFileName, el.fontWeightLevel
                    )
                    alpha = (255 * el.opacity).toInt().coerceIn(0, 255)
                }

                val spanned = SpannableStringBuilder(finalDisplay)
                val hlColor = el.highlightColorHex.toInt()
                if (Color.alpha(hlColor) > 0 && finalDisplay.isNotEmpty()) {
                    if (el.highlightFullLine) {
                        spanned.setSpan(BackgroundColorSpan(hlColor), 0, finalDisplay.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    } else {
                        val s = el.highlightStartIdx.coerceIn(0, finalDisplay.length)
                        val e = el.highlightEndIdx.coerceIn(s, finalDisplay.length)
                        if (e > s) {
                            spanned.setSpan(BackgroundColorSpan(hlColor), s, e, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                        }
                    }
                }

                val layoutAlign = when (el.align) {
                    ExamTextAlign.CENTER -> Layout.Alignment.ALIGN_CENTER
                    ExamTextAlign.LEFT -> if (el.textDir == BookletTextDir.RTL) Layout.Alignment.ALIGN_OPPOSITE else Layout.Alignment.ALIGN_NORMAL
                    ExamTextAlign.RIGHT -> if (el.textDir == BookletTextDir.RTL) Layout.Alignment.ALIGN_NORMAL else Layout.Alignment.ALIGN_OPPOSITE
                }

                val pad = 8f * scaleFactor
                val availW = (rect.width() - pad * 2f).toInt().coerceAtLeast(16)
                val staticLayout = StaticLayout.Builder
                    .obtain(spanned, 0, spanned.length, tp, availW)
                    .setAlignment(layoutAlign)
                    .setLineSpacing(0f, el.lineHeightMult.coerceIn(1f, 2.2f))
                    .build()

                canvas.save()
                canvas.translate(rect.left + pad, rect.top + pad)
                canvas.clipRect(0f, 0f, availW.toFloat(), (rect.height() - pad * 2f).coerceAtLeast(10f))
                staticLayout.draw(canvas)
                canvas.restore()
            }

            BookletElementType.SHAPE, BookletElementType.INK_DRAWING -> {
                drawShapeVector(canvas, el, rect, scaleFactor)
            }

            BookletElementType.PHYSICS_SYMBOL -> {
                drawPhysicsSymbolVector(canvas, el.physicsSymbol, rect, el.strokeColorHex.toInt(), el.symbolLabel, scaleFactor)
            }

            BookletElementType.CHEM_SYMBOL -> {
                drawChemSymbolVector(canvas, el.chemSymbol, rect, el.strokeColorHex.toInt(), el.symbolLabel, scaleFactor)
            }

            BookletElementType.IMAGE -> {
                val bmp = decodeElementBitmap(context, el)
                if (bmp != null) {
                    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                        alpha = (255 * el.opacity).toInt().coerceIn(0, 255)
                    }
                    canvas.drawBitmap(bmp, null, rect, paint)
                }
            }

            BookletElementType.BARCODE_QR -> {
                val bmp = BookletImageAndPdfHelper.generateBarcodeBitmap(
                    content = el.barcodeValue,
                    isQr = el.isQr,
                    widthPx = rect.width().toInt().coerceIn(120, 600),
                    heightPx = rect.height().toInt().coerceIn(80, 600)
                )
                if (bmp != null) {
                    canvas.drawBitmap(bmp, null, rect, null)
                }
            }

            BookletElementType.TABLE -> {
                drawTableToCanvas(context, canvas, el, rect, scaleFactor)
            }

            BookletElementType.MIND_MAP -> {
                drawMindMapToCanvas(context, canvas, el, rect, scaleFactor)
            }
        }
        canvas.restore()
    }

    private fun decodeElementBitmap(context: Context, el: BookletElement): Bitmap? {
        if (el.imageFileName.isNotBlank()) {
            val f = BookletImageAndPdfHelper.mediaFile(context, el.imageFileName)
            if (f.exists()) {
                return runCatching { BitmapFactory.decodeFile(f.absolutePath) }.getOrNull()
            }
        }
        if (el.imageBase64Small.isNotBlank()) {
            return runCatching {
                val bytes = android.util.Base64.decode(el.imageBase64Small, android.util.Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }.getOrNull()
        }
        return null
    }

    private fun drawTableToCanvas(
        context: Context,
        canvas: Canvas,
        el: BookletElement,
        rect: RectF,
        scaleFactor: Float
    ) {
        val rows = el.tableRows
        if (rows.isEmpty()) return
        val colCount = rows.maxOfOrNull { it.size }?.coerceAtLeast(1) ?: 1
        val rowH = rect.height() / rows.size.toFloat()
        val colW = rect.width() / colCount.toFloat()

        val headerFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = el.tableHeaderBgHex.toInt()
            style = Paint.Style.FILL
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = el.tableBorderHex.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 1.2f * scaleFactor
        }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            textSize = (el.fontSizeSp * 0.85f).coerceIn(9f, 16f) * scaleFactor
            typeface = BookletFontCatalog.resolveAndroidTypeface(context, el.fontId, el.customFontFileName, 700)
        }

        rows.forEachIndexed { rIdx, row ->
            val top = rect.top + rIdx * rowH
            val bottom = top + rowH
            if (rIdx == 0) {
                canvas.drawRect(rect.left, top, rect.right, bottom, headerFill)
            }
            for (cIdx in 0 until colCount) {
                // RTL right-to-left column order
                val visualCol = colCount - 1 - cIdx
                val cellLeft = rect.left + visualCol * colW
                val cellRight = cellLeft + colW
                canvas.drawRect(cellLeft, top, cellRight, bottom, borderPaint)
                val cellVal = EquationCatalog.formatScientificInline(row.getOrNull(cIdx).orEmpty())
                textPaint.color = if (rIdx == 0) Color.WHITE else Color.rgb(17, 24, 39)
                canvas.drawText(
                    cellVal.take(28),
                    (cellLeft + cellRight) / 2f,
                    top + rowH / 2f + textPaint.textSize * 0.35f,
                    textPaint
                )
            }
        }
    }

    private fun drawMindMapToCanvas(
        context: Context,
        canvas: Canvas,
        el: BookletElement,
        rect: RectF,
        scaleFactor: Float
    ) {
        val nodes = el.mindMapNodes
        if (nodes.isEmpty()) return
        val byId = nodes.associateBy { it.id }

        val branchPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.2f * scaleFactor
        }
        val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            textSize = 11f * scaleFactor
            typeface = BookletFontCatalog.resolveAndroidTypeface(context, "ar_almarai_bold", "", 700)
        }

        // Connections first
        nodes.forEach { node ->
            val parent = node.parentId?.let { byId[it] } ?: return@forEach
            val sx = rect.left + parent.xNorm * rect.width()
            val sy = rect.top + parent.yNorm * rect.height()
            val ex = rect.left + node.xNorm * rect.width()
            val ey = rect.top + node.yNorm * rect.height()
            branchPaint.color = node.colorHex.toInt()
            val p = Path().apply {
                moveTo(sx, sy)
                cubicTo((sx + ex) / 2f, sy, (sx + ex) / 2f, ey, ex, ey)
            }
            canvas.drawPath(p, branchPaint)
        }

        // Nodes
        nodes.forEach { node ->
            val cx = rect.left + node.xNorm * rect.width()
            val cy = rect.top + node.yNorm * rect.height()
            val isRoot = node.parentId == null
            val bw = (if (isRoot) 110f else 88f) * scaleFactor
            val bh = (if (isRoot) 34f else 28f) * scaleFactor
            val nodeRect = RectF(cx - bw / 2f, cy - bh / 2f, cx + bw / 2f, cy + bh / 2f)
            boxPaint.color = node.colorHex.toInt()
            canvas.drawRoundRect(nodeRect, bh / 2f, bh / 2f, boxPaint)
            canvas.drawText(node.text.take(18), cx, cy + textPaint.textSize * 0.34f, textPaint)
        }
    }

    // ==================== Export PDF & High-Res PNG Images ====================

    fun exportPagesToPdf(
        context: Context,
        project: BookletProject,
        pageIndices: Set<Int>
    ): File? {
        val selected = if (pageIndices.isEmpty()) project.pages.indices.toList() else pageIndices.sorted().filter { it in project.pages.indices }
        if (selected.isEmpty()) return null

        val exportDir = File(context.cacheDir, "booklet_exports").apply { mkdirs() }
        val safeTitle = project.title.replace(Regex("[^a-zA-Z0-9\\u0600-\\u06FF_-]"), "_").ifBlank { "booklet" }
        val outFile = File(exportDir, "${safeTitle}_${System.currentTimeMillis() % 10000}.pdf")

        return runCatching {
            val doc = PdfDocument()
            selected.forEachIndexed { outIdx, pIdx ->
                val page = project.pages[pIdx]
                val info = PdfDocument.PageInfo.Builder(A4_WIDTH_PT.toInt(), A4_HEIGHT_PT.toInt(), outIdx + 1).create()
                val pdfPage = doc.startPage(info)
                renderBookletPageToCanvas(context, pdfPage.canvas, project, page, scaleFactor = 1f)
                doc.finishPage(pdfPage)
            }
            FileOutputStream(outFile).use { fos -> doc.writeTo(fos) }
            doc.close()
            outFile
        }.getOrNull()
    }

    fun exportPagesToImages(
        context: Context,
        project: BookletProject,
        pageIndices: Set<Int>
    ): List<File> {
        val selected = if (pageIndices.isEmpty()) project.pages.indices.toList() else pageIndices.sorted().filter { it in project.pages.indices }
        if (selected.isEmpty()) return emptyList()

        val exportDir = File(context.cacheDir, "booklet_exports").apply { mkdirs() }
        val scale = 2f // 1190 x 1684 crisp high-DPI A4 PNG
        val wPx = (A4_WIDTH_PT * scale).toInt()
        val hPx = (A4_HEIGHT_PT * scale).toInt()

        val result = mutableListOf<File>()
        selected.forEach { pIdx ->
            val page = project.pages[pIdx]
            val bmp = Bitmap.createBitmap(wPx, hPx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            renderBookletPageToCanvas(context, canvas, project, page, scaleFactor = scale)
            val f = File(exportDir, "booklet_page_${page.pageNumber}_${System.currentTimeMillis() % 10000}.png")
            FileOutputStream(f).use { fos ->
                bmp.compress(Bitmap.CompressFormat.PNG, 100, fos)
            }
            bmp.recycle()
            result += f
        }
        return result
    }

    fun shareExportedFiles(context: Context, files: List<File>, mimeType: String) {
        if (files.isEmpty()) return
        val authority = "${context.packageName}.fileprovider"
        if (files.size == 1) {
            val uri = FileProvider.getUriForFile(context, authority, files.first())
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "مشاركة / حفظ الملزمة"))
        } else {
            val uris = ArrayList(files.map { FileProvider.getUriForFile(context, authority, it) })
            val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = mimeType
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "مشاركة صفحات الملزمة"))
        }
    }
}
