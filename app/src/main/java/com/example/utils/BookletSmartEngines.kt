package com.example.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.example.model.*
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatWriter
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

// ==================== 1. Kashida (تمديد الحروف العربية) ====================

object ArabicKashidaHelper {
    private val nonConnectingAfter = setOf('ا', 'أ', 'إ', 'آ', 'د', 'ذ', 'ر', 'ز', 'و', 'ؤ', 'ة', 'ى', 'ء')
    private val preferredStretchLetters = setOf('ك', 'ل', 'ب', 'ت', 'ث', 'ن', 'ي', 'س', 'ش', 'ص', 'ض', 'ط', 'ظ', 'ع', 'غ', 'ف', 'ق', 'م', 'ه')

    fun stretchLine(line: String, targetLength: Int): String {
        val trimmed = line.trim()
        if (trimmed.length >= targetLength || trimmed.length < 4) return line
        val needed = (targetLength - trimmed.length).coerceIn(1, 18)
        val candidates = mutableListOf<Int>()
        for (i in 0 until trimmed.length - 1) {
            val c = trimmed[i]
            val next = trimmed[i + 1]
            if (c in '\u0621'..'\u064A' && next in '\u0621'..'\u064A' && c !in nonConnectingAfter) {
                if (c in preferredStretchLetters) {
                    candidates.add(i)
                }
            }
        }
        if (candidates.isEmpty()) return line
        val extraPerSlot = (needed / candidates.size).coerceAtLeast(1)
        var remaining = needed
        val sb = StringBuilder(trimmed.length + needed)
        val candidateSet = candidates.toSet()
        for (i in trimmed.indices) {
            sb.append(trimmed[i])
            if (i in candidateSet && remaining > 0) {
                val addCount = minOf(extraPerSlot, remaining, 3)
                repeat(addCount) { sb.append('ـ') }
                remaining -= addCount
            }
        }
        return sb.toString()
    }

    fun applyKashidaJustification(text: String, maxCharsPerLineHint: Int = 46): String {
        val lines = text.split('\n')
        val maxLen = maxOf(
            maxCharsPerLineHint,
            lines.maxOfOrNull { it.trim().length } ?: 0
        ).coerceIn(20, 72)
        return lines.joinToString("\n") { line ->
            val t = line.trim()
            if (t.length >= (maxLen * 0.55f).toInt() && t.length < maxLen) {
                stretchLine(t, maxLen)
            } else line
        }
    }
}

// ==================== 2. Scientific Equation & Symbol Helper ====================

data class EquationSymbolItem(
    val label: String,
    val insertText: String,
    val description: String = ""
)

data class EquationCategory(
    val titleAr: String,
    val items: List<EquationSymbolItem>
)

object EquationCatalog {
    val categories: List<EquationCategory> = listOf(
        EquationCategory(
            "الأسس والجذور",
            listOf(
                EquationSymbolItem("x²", "x²", "تربيع"),
                EquationSymbolItem("x³", "x³", "تكعيب"),
                EquationSymbolItem("xⁿ", "xⁿ", "أس n"),
                EquationSymbolItem("x⁻¹", "x⁻¹", "أس سالب"),
                EquationSymbolItem("a₁", "a₁", "دليل 1"),
                EquationSymbolItem("a₂", "a₂", "دليل 2"),
                EquationSymbolItem("aₙ", "aₙ", "دليل n"),
                EquationSymbolItem("√x", "√(x)", "جذر تربيعي"),
                EquationSymbolItem("∛x", "∛(x)", "جذر تكعيبي"),
                EquationSymbolItem("ⁿ√x", "ⁿ√(x)", "جذر نوني"),
                EquationSymbolItem("10⁶", "× 10⁶", "صيغة علمية"),
                EquationSymbolItem("10⁻⁹", "× 10⁻⁹", "صيغة علمية سالبة")
            )
        ),
        EquationCategory(
            "الكسور والتفاضل والتكامل",
            listOf(
                EquationSymbolItem("a⁄b", "a / b", "كسر"),
                EquationSymbolItem("½", "½", "نصف"),
                EquationSymbolItem("⅓", "⅓", "ثلث"),
                EquationSymbolItem("¼", "¼", "ربع"),
                EquationSymbolItem("dy/dx", "dy/dx", "مشتقة"),
                EquationSymbolItem("∂y/∂x", "∂y/∂x", "مشتقة جزئية"),
                EquationSymbolItem("∫", "∫ f(x) dx", "تكامل غير محدد"),
                EquationSymbolItem("∫ₐᵇ", "∫ₐᵇ f(x) dx", "تكامل محدد"),
                EquationSymbolItem("∬", "∬", "تكامل ثنائي"),
                EquationSymbolItem("∮", "∮", "تكامل مغلق"),
                EquationSymbolItem("∑", "∑(i=1→n)", "مجموع"),
                EquationSymbolItem("∏", "∏", "جداء"),
                EquationSymbolItem("lim", "lim(x→0)", "غاية")
            )
        ),
        EquationCategory(
            "الأحرف اليونانية",
            listOf(
                EquationSymbolItem("α", "α", "ألفا"),
                EquationSymbolItem("β", "β", "بيتا"),
                EquationSymbolItem("γ", "γ", "غاما"),
                EquationSymbolItem("δ", "δ", "دلتا صغيرة"),
                EquationSymbolItem("Δ", "Δ", "دلتا كبيرة"),
                EquationSymbolItem("ε", "ε", "إبسيلون"),
                EquationSymbolItem("θ", "θ", "ثيتا"),
                EquationSymbolItem("λ", "λ", "لامدا"),
                EquationSymbolItem("μ", "μ", "ميو"),
                EquationSymbolItem("ν", "ν", "نيو"),
                EquationSymbolItem("π", "π", "باي"),
                EquationSymbolItem("ρ", "ρ", "رو / كثافة"),
                EquationSymbolItem("σ", "σ", "سيغما"),
                EquationSymbolItem("Σ", "Σ", "سيغما كبيرة"),
                EquationSymbolItem("τ", "τ", "تاو"),
                EquationSymbolItem("φ", "φ", "فاي"),
                EquationSymbolItem("Φ", "Φ", "تدفق فاي"),
                EquationSymbolItem("ψ", "ψ", "بساي"),
                EquationSymbolItem("ω", "ω", "أوميغا"),
                EquationSymbolItem("Ω", "Ω", "أوم")
            )
        ),
        EquationCategory(
            "المقارنة والمنطق والهندسة",
            listOf(
                EquationSymbolItem("±", "±", "موجب أو سالب"),
                EquationSymbolItem("×", "×", "ضرب"),
                EquationSymbolItem("÷", "÷", "قسمة"),
                EquationSymbolItem("⋅", "⋅", "ضرب نقطي"),
                EquationSymbolItem("≠", "≠", "لا يساوي"),
                EquationSymbolItem("≈", "≈", "تقريباً"),
                EquationSymbolItem("≡", "≡", "يطابق"),
                EquationSymbolItem("≤", "≤", "أصغر أو يساوي"),
                EquationSymbolItem("≥", "≥", "أكبر أو يساوي"),
                EquationSymbolItem("∞", "∞", "مالانهاية"),
                EquationSymbolItem("°", "°", "درجة"),
                EquationSymbolItem("∠", "∠", "زاوية"),
                EquationSymbolItem("⊥", "⊥", "عمودي"),
                EquationSymbolItem("∥", "∥", "يوازي"),
                EquationSymbolItem("△", "△", "مثلث"),
                EquationSymbolItem("∈", "∈", "ينتمي"),
                EquationSymbolItem("∉", "∉", "لا ينتمي"),
                EquationSymbolItem("∪", "∪", "اتحاد"),
                EquationSymbolItem("∩", "∩", "تقاطع"),
                EquationSymbolItem("⊂", "⊂", "مجموعة جزئية"),
                EquationSymbolItem("⇒", "⇒", "يؤدي إلى"),
                EquationSymbolItem("⇔", "⇔", "يكافئ")
            )
        ),
        EquationCategory(
            "الفيزياء والكهرباء",
            listOf(
                EquationSymbolItem("F = m⋅a", "F = m ⋅ a", "نيوتن الثاني"),
                EquationSymbolItem("E = m⋅c²", "E = m ⋅ c²", "أينشتاين"),
                EquationSymbolItem("V = I⋅R", "V = I ⋅ R", "قانون أوم"),
                EquationSymbolItem("P = I²⋅R", "P = I² ⋅ R", "القدرة"),
                EquationSymbolItem("KE = ½m⋅v²", "KE = ½ m ⋅ v²", "طاقة حركية"),
                EquationSymbolItem("F = G(m₁m₂)/r²", "F = G (m₁⋅m₂) / r²", "الجاذبية"),
                EquationSymbolItem("λ = v / f", "λ = v / f", "الطول الموجي"),
                EquationSymbolItem("1/f = 1/u + 1/v", "1/f = 1/u + 1/v", "العدسات"),
                EquationSymbolItem("μ₀", "μ₀", "نفاذية"),
                EquationSymbolItem("ε₀", "ε₀", "سماحية"),
                EquationSymbolItem("⃗", "F⃗", "متجه")
            )
        ),
        EquationCategory(
            "الكيمياء والمعادلات",
            listOf(
                EquationSymbolItem("H₂O", "H₂O", "ماء"),
                EquationSymbolItem("H₂SO₄", "H₂SO₄", "حامض الكبريتيك"),
                EquationSymbolItem("CO₂", "CO₂", "ثنائي أوكسيد الكربون"),
                EquationSymbolItem("NaCl", "NaCl", "كلوريد الصوديوم"),
                EquationSymbolItem("NH₃", "NH₃", "أمونيا"),
                EquationSymbolItem("→", " → ", "ينتج"),
                EquationSymbolItem("⇌", " ⇌ ", "تفاعل عكوس"),
                EquationSymbolItem("Δ→", " —Δ→ ", "تسخين"),
                EquationSymbolItem("↑", "↑", "تصاعد غاز"),
                EquationSymbolItem("↓", "↓", "راسب"),
                EquationSymbolItem("ΔH°", "ΔH°", "انثالبي قياسي"),
                EquationSymbolItem("pH = -log[H⁺]", "pH = -log[H⁺]", "الأس الهيدروجيني")
            )
        )
    )

    private val superscriptMap = mapOf(
        '0' to '⁰', '1' to '¹', '2' to '²', '3' to '³', '4' to '⁴',
        '5' to '⁵', '6' to '⁶', '7' to '⁷', '8' to '⁸', '9' to '⁹',
        '+' to '⁺', '-' to '⁻', '=' to '⁼', '(' to '⁽', ')' to '⁾',
        'n' to 'ⁿ', 'i' to 'ⁱ'
    )

    private val subscriptMap = mapOf(
        '0' to '₀', '1' to '₁', '2' to '₂', '3' to '₃', '4' to '₄',
        '5' to '₅', '6' to '₆', '7' to '₇', '8' to '₈', '9' to '₉',
        '+' to '₊', '-' to '₋', '=' to '₌', '(' to '₍', ')' to '₎',
        'a' to 'ₐ', 'e' to 'ₑ', 'i' to 'ᵢ', 'o' to 'ₒ', 'n' to 'ₙ', 'x' to 'ₓ'
    )

    /**
     * Converts shorthand `x^2`, `x^{n}`, `H_2O`, `\sqrt{x}` into clean Unicode scientific notation
     * for text blocks and table cells.
     */
    fun formatScientificInline(raw: String): String {
        var out = raw
        // \frac{a}{b} -> (a/b)
        out = out.replace(Regex("\\\\frac\\{([^}]+)\\}\\{([^}]+)\\}")) { m ->
            "${m.groupValues[1]} / ${m.groupValues[2]}"
        }
        // \sqrt{x} -> √(x)
        out = out.replace(Regex("\\\\sqrt\\{([^}]+)\\}")) { m ->
            "√(${m.groupValues[1]})"
        }
        // ^{...} or ^c
        out = out.replace(Regex("\\^\\{([^}]+)\\}")) { m ->
            m.groupValues[1].map { superscriptMap[it] ?: it }.joinToString("")
        }
        out = out.replace(Regex("\\^([0-9a-zA-Z+\\-])")) { m ->
            m.groupValues[1].map { superscriptMap[it] ?: it }.joinToString("")
        }
        // _{...} or _c
        out = out.replace(Regex("_\\{([^}]+)\\}")) { m ->
            m.groupValues[1].map { subscriptMap[it] ?: it }.joinToString("")
        }
        out = out.replace(Regex("_([0-9a-zA-Z+\\-])")) { m ->
            m.groupValues[1].map { subscriptMap[it] ?: it }.joinToString("")
        }
        return out
    }
}

// ==================== 3. Smart Ink Hand-Drawing Recognizer ====================

data class SmartRecognizedShape(
    val shapeKind: BookletShapeKind,
    val labelAr: String,
    val xPt: Float,
    val yPt: Float,
    val wPt: Float,
    val hPt: Float,
    val normalizedPath: List<BookletPointNorm>
)

object SmartShapeRecognizer {

    fun recognizeStroke(
        rawPoints: List<Pair<Float, Float>>,
        canvasWidth: Float,
        canvasHeight: Float
    ): SmartRecognizedShape {
        if (rawPoints.size < 3 || canvasWidth <= 0f || canvasHeight <= 0f) {
            return SmartRecognizedShape(
                shapeKind = BookletShapeKind.LINE,
                labelAr = "خط",
                xPt = 100f, yPt = 160f, wPt = 180f, hPt = 40f,
                normalizedPath = emptyList()
            )
        }
        val minX = rawPoints.minOf { it.first }
        val maxX = rawPoints.maxOf { it.first }
        val minY = rawPoints.minOf { it.second }
        val maxY = rawPoints.maxOf { it.second }
        val spanW = (maxX - minX).coerceAtLeast(18f)
        val spanH = (maxY - minY).coerceAtLeast(18f)
        val diag = hypot(spanW, spanH)

        val startEndDist = hypot(
            rawPoints.last().first - rawPoints.first().first,
            rawPoints.last().second - rawPoints.first().second
        )
        val isClosed = startEndDist < diag * 0.34f

        val totalLength = rawPoints.zipWithNext { a, b ->
            hypot(b.first - a.first, b.second - a.second)
        }.sum().coerceAtLeast(1f)

        val normalizedPath = rawPoints.map { (px, py) ->
            BookletPointNorm(
                x = ((px - minX) / spanW).coerceIn(0f, 1f),
                y = ((py - minY) / spanH).coerceIn(0f, 1f)
            )
        }

        val targetW = ((spanW / canvasWidth) * A4_WIDTH_PT).coerceIn(48f, A4_WIDTH_PT - 60f)
        val targetH = ((spanH / canvasHeight) * 520f).coerceIn(36f, 440f)
        val targetX = ((minX / canvasWidth) * A4_WIDTH_PT).coerceIn(24f, A4_WIDTH_PT - targetW - 24f)
        val targetY = 120f + ((minY / canvasHeight) * 420f).coerceIn(0f, A4_HEIGHT_PT - targetH - 60f)

        // Straightness check for open strokes
        if (!isClosed) {
            val lineRatio = startEndDist / totalLength
            if (lineRatio > 0.86f) {
                return SmartRecognizedShape(
                    shapeKind = BookletShapeKind.LINE,
                    labelAr = "خط مستقيم دقيق",
                    xPt = targetX, yPt = targetY,
                    wPt = maxOf(targetW, 80f), hPt = maxOf(targetH, 28f),
                    normalizedPath = normalizedPath
                )
            }
            val simplified = douglasPeucker(rawPoints, diag * 0.08f)
            if (simplified.size in 3..5 && lineRatio > 0.65f) {
                val dx = rawPoints.last().first - rawPoints.first().first
                return SmartRecognizedShape(
                    shapeKind = if (dx >= 0f) BookletShapeKind.ARROW_RIGHT else BookletShapeKind.ARROW_LEFT,
                    labelAr = "سهم هندسي",
                    xPt = targetX, yPt = targetY, wPt = maxOf(targetW, 90f), hPt = maxOf(targetH, 40f),
                    normalizedPath = normalizedPath
                )
            }
            return SmartRecognizedShape(
                shapeKind = BookletShapeKind.CURVED_LINE,
                labelAr = "منحنى ناعم",
                xPt = targetX, yPt = targetY, wPt = targetW, hPt = targetH,
                normalizedPath = normalizedPath
            )
        }

        // Closed stroke: compare Circle/Oval vs Triangle vs Rectangle/Diamond
        val cx = rawPoints.map { it.first }.average().toFloat()
        val cy = rawPoints.map { it.second }.average().toFloat()
        val radii = rawPoints.map { hypot(it.first - cx, it.second - cy) }
        val meanR = radii.average().toFloat().coerceAtLeast(1f)
        val stdR = sqrt(radii.map { (it - meanR) * (it - meanR) }.average().toFloat())
        val cv = stdR / meanR

        val aspect = min(spanW, spanH) / max(spanW, spanH)
        if (cv < 0.175f) {
            val circleSize = maxOf(targetW, targetH)
            return if (aspect >= 0.72f) {
                SmartRecognizedShape(
                    shapeKind = BookletShapeKind.CIRCLE,
                    labelAr = "دائرة إلكترونية متطابقة",
                    xPt = targetX, yPt = targetY, wPt = circleSize, hPt = circleSize,
                    normalizedPath = normalizedPath
                )
            } else {
                SmartRecognizedShape(
                    shapeKind = BookletShapeKind.OVAL,
                    labelAr = "شكل بيضوي متطابق",
                    xPt = targetX, yPt = targetY, wPt = targetW, hPt = targetH,
                    normalizedPath = normalizedPath
                )
            }
        }

        val simplifiedClosed = douglasPeucker(rawPoints, diag * 0.085f)
        val vertices = if (simplifiedClosed.size > 2 &&
            hypot(
                simplifiedClosed.last().first - simplifiedClosed.first().first,
                simplifiedClosed.last().second - simplifiedClosed.first().second
            ) < diag * 0.18f
        ) {
            simplifiedClosed.dropLast(1)
        } else {
            simplifiedClosed
        }

        return when (vertices.size) {
            3 -> SmartRecognizedShape(
                shapeKind = BookletShapeKind.TRIANGLE,
                labelAr = "مثلث إلكتروني متطابق",
                xPt = targetX, yPt = targetY, wPt = targetW, hPt = targetH,
                normalizedPath = normalizedPath
            )
            4 -> {
                // Check diamond vs rectangle by corner positions
                val centerTopDist = abs(vertices.minBy { it.second }.first - cx)
                if (centerTopDist < spanW * 0.16f && abs(vertices.maxBy { it.second }.first - cx) < spanW * 0.16f) {
                    SmartRecognizedShape(
                        shapeKind = BookletShapeKind.DIAMOND,
                        labelAr = "معين هندسي",
                        xPt = targetX, yPt = targetY, wPt = targetW, hPt = targetH,
                        normalizedPath = normalizedPath
                    )
                } else {
                    SmartRecognizedShape(
                        shapeKind = BookletShapeKind.RECTANGLE,
                        labelAr = "مستطيل / مربع إلكتروني",
                        xPt = targetX, yPt = targetY, wPt = targetW, hPt = targetH,
                        normalizedPath = normalizedPath
                    )
                }
            }
            5 -> SmartRecognizedShape(
                shapeKind = BookletShapeKind.PENTAGON,
                labelAr = "مضلع خماسي",
                xPt = targetX, yPt = targetY, wPt = targetW, hPt = targetH,
                normalizedPath = normalizedPath
            )
            6 -> SmartRecognizedShape(
                shapeKind = BookletShapeKind.HEXAGON,
                labelAr = "مضلع سداسي",
                xPt = targetX, yPt = targetY, wPt = targetW, hPt = targetH,
                normalizedPath = normalizedPath
            )
            else -> SmartRecognizedShape(
                shapeKind = if (cv < 0.28f) BookletShapeKind.OVAL else BookletShapeKind.CURVED_LINE,
                labelAr = if (cv < 0.28f) "بيضوي متطابق" else "منحنى مرسوم",
                xPt = targetX, yPt = targetY, wPt = targetW, hPt = targetH,
                normalizedPath = normalizedPath
            )
        }
    }

    private fun douglasPeucker(pts: List<Pair<Float, Float>>, epsilon: Float): List<Pair<Float, Float>> {
        if (pts.size < 3) return pts
        var maxDist = 0f
        var index = 0
        val start = pts.first()
        val end = pts.last()
        for (i in 1 until pts.size - 1) {
            val d = pointToSegmentDistance(pts[i], start, end)
            if (d > maxDist) {
                index = i
                maxDist = d
            }
        }
        return if (maxDist > epsilon) {
            val left = douglasPeucker(pts.subList(0, index + 1), epsilon)
            val right = douglasPeucker(pts.subList(index, pts.size), epsilon)
            left.dropLast(1) + right
        } else {
            listOf(start, end)
        }
    }

    private fun pointToSegmentDistance(
        p: Pair<Float, Float>,
        a: Pair<Float, Float>,
        b: Pair<Float, Float>
    ): Float {
        val dx = b.first - a.first
        val dy = b.second - a.second
        val lenSq = dx * dx + dy * dy
        if (lenSq == 0f) return hypot(p.first - a.first, p.second - a.second)
        val t = (((p.first - a.first) * dx + (p.second - a.second) * dy) / lenSq).coerceIn(0f, 1f)
        val projX = a.first + t * dx
        val projY = a.second + t * dy
        return hypot(p.first - projX, p.second - projY)
    }
}

// ==================== 4. Image / PDF Cropper + Background Cleaner ====================

object BookletImageAndPdfHelper {

    fun mediaDir(context: Context): File =
        File(context.filesDir, "booklet_designer/media").apply { mkdirs() }

    fun mediaFile(context: Context, fileName: String): File =
        File(mediaDir(context), fileName)

    fun saveBitmapAsMediaFile(context: Context, bitmap: Bitmap, prefix: String = "crop"): Pair<String, String> {
        val name = "${prefix}_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(5)}.png"
        val out = mediaFile(context, name)
        FileOutputStream(out).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
        }
        // Small JPEG preview for optional Firebase sync
        val smallScale = minOf(1f, 360f / maxOf(bitmap.width, bitmap.height).coerceAtLeast(1))
        val smallBmp = if (smallScale < 1f) {
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * smallScale).toInt().coerceAtLeast(1),
                (bitmap.height * smallScale).toInt().coerceAtLeast(1),
                true
            )
        } else bitmap
        val baos = ByteArrayOutputStream()
        smallBmp.compress(Bitmap.CompressFormat.JPEG, 70, baos)
        val b64 = android.util.Base64.encodeToString(baos.toByteArray(), android.util.Base64.NO_WRAP)
            .takeIf { it.length <= 65_000 }
            ?: ""
        return name to b64
    }

    fun getPdfPageCount(context: Context, uri: Uri): Int {
        return runCatching {
            val tmp = File(context.cacheDir, "tmp_crop_pdf.pdf")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tmp).use { output -> input.copyTo(output) }
            } ?: return 0
            ParcelFileDescriptor.open(tmp, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer -> renderer.pageCount }
            }
        }.getOrDefault(0)
    }

    fun renderPdfPageBitmap(context: Context, uri: Uri, pageIndex: Int): Bitmap? {
        return runCatching {
            val tmp = File(context.cacheDir, "tmp_crop_pdf.pdf")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tmp).use { output -> input.copyTo(output) }
            } ?: return null
            ParcelFileDescriptor.open(tmp, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    val safeIdx = pageIndex.coerceIn(0, (renderer.pageCount - 1).coerceAtLeast(0))
                    renderer.openPage(safeIdx).use { page ->
                        val scale = 2
                        val bmp = Bitmap.createBitmap(page.width * scale, page.height * scale, Bitmap.Config.ARGB_8888)
                        bmp.eraseColor(Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bmp
                    }
                }
            }
        }.getOrNull()
    }

    fun cropBitmapNormalized(
        source: Bitmap,
        leftFrac: Float,
        topFrac: Float,
        rightFrac: Float,
        bottomFrac: Float
    ): Bitmap {
        val l = (leftFrac.coerceIn(0f, 0.95f) * source.width).toInt().coerceIn(0, source.width - 2)
        val t = (topFrac.coerceIn(0f, 0.95f) * source.height).toInt().coerceIn(0, source.height - 2)
        val r = (rightFrac.coerceIn(leftFrac + 0.04f, 1f) * source.width).toInt().coerceIn(l + 2, source.width)
        val b = (bottomFrac.coerceIn(topFrac + 0.04f, 1f) * source.height).toInt().coerceIn(t + 2, source.height)
        return Bitmap.createBitmap(source, l, t, r - l, b - t)
    }

    /**
     * Cleans scanned/photographed paper backgrounds by lifting light gray/beige shadows
     * to crisp pure white while preserving dark ink/text and colored diagrams.
     */
    fun cleanPaperBackground(source: Bitmap): Bitmap {
        val w = source.width
        val h = source.height
        val pixels = IntArray(w * h)
        source.getPixels(pixels, 0, w, 0, 0, w, h)
        for (i in pixels.indices) {
            val px = pixels[i]
            val a = Color.alpha(px)
            if (a < 20) continue
            val r = Color.red(px)
            val g = Color.green(px)
            val b = Color.blue(px)
            val maxC = maxOf(r, g, b)
            val minC = minOf(r, g, b)
            val lum = (0.299f * r + 0.587f * g + 0.114f * b)
            val saturation = maxC - minC
            if (lum > 172f && saturation < 38) {
                pixels[i] = Color.argb(a, 255, 255, 255)
            } else if (lum < 140f) {
                // Slight crisp contrast darken on ink
                val nr = (r * 0.85f).toInt().coerceIn(0, 255)
                val ng = (g * 0.85f).toInt().coerceIn(0, 255)
                val nb = (b * 0.85f).toInt().coerceIn(0, 255)
                pixels[i] = Color.argb(a, nr, ng, nb)
            }
        }
        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, w, 0, 0, w, h)
        }
    }

    fun generateBarcodeBitmap(content: String, isQr: Boolean, widthPx: Int = 360, heightPx: Int = 360): Bitmap? {
        return runCatching {
            val safeText = content.ifBlank { "RAFIQ" }
            val format = if (isQr) BarcodeFormat.QR_CODE else BarcodeFormat.CODE_128
            val targetW = if (isQr) widthPx else maxOf(widthPx, 480)
            val targetH = if (isQr) heightPx else 150
            val hints = mapOf(EncodeHintType.CHARACTER_SET to "UTF-8", EncodeHintType.MARGIN to 1)
            val matrix = MultiFormatWriter().encode(safeText, format, targetW, targetH, hints)
            val bmp = Bitmap.createBitmap(matrix.width, matrix.height, Bitmap.Config.ARGB_8888)
            val row = IntArray(matrix.width)
            for (y in 0 until matrix.height) {
                for (x in 0 until matrix.width) {
                    row[x] = if (matrix[x, y]) Color.BLACK else Color.WHITE
                }
                bmp.setPixels(row, 0, matrix.width, 0, y, matrix.width, 1)
            }
            bmp
        }.getOrNull()
    }
}

// ==================== 5. Revision Extractor, Search, Distance Guides & Numbering ====================

data class BookletSearchHit(
    val pageIndex: Int,
    val pageNumber: Int,
    val chapterTitle: String,
    val elementId: String,
    val snippet: String
)

data class ElementDistanceGuide(
    val isHorizontal: Boolean,
    val x1Pt: Float,
    val y1Pt: Float,
    val x2Pt: Float,
    val y2Pt: Float,
    val labelText: String
)

object BookletStudioHelpers {

    fun formatPageNumber(pageNumber: Int, style: BookletNumberingStyle): String {
        val arabicLetters = listOf("أ", "ب", "ج", "د", "هـ", "و", "ز", "ح", "ط", "ي", "ك", "ل", "م", "ن", "س", "ع", "ف", "ص", "ق", "ر", "ش", "ت", "ث", "خ", "ذ", "ض", "ظ", "غ")
        val indDigits = mapOf('0' to '٠', '1' to '١', '2' to '٢', '3' to '٣', '4' to '٤', '5' to '٥', '6' to '٦', '7' to '٧', '8' to '٨', '9' to '٩')
        fun toArabicDigits(n: Int) = n.toString().map { indDigits[it] ?: it }.joinToString("")
        fun toArabicLetter(n: Int): String {
            val idx = (n - 1).coerceAtLeast(0)
            return if (idx < arabicLetters.size) arabicLetters[idx] else "${arabicLetters[idx % arabicLetters.size]}${(idx / arabicLetters.size) + 1}"
        }
        fun toEnglishLetter(n: Int): String {
            val idx = (n - 1).coerceAtLeast(0)
            val c = ('A' + (idx % 26))
            return if (idx < 26) c.toString() else "$c${(idx / 26) + 1}"
        }
        return when (style) {
            BookletNumberingStyle.ARABIC_DIGITS -> toArabicDigits(pageNumber)
            BookletNumberingStyle.ENGLISH_DIGITS -> pageNumber.toString()
            BookletNumberingStyle.ARABIC_LETTERS -> toArabicLetter(pageNumber)
            BookletNumberingStyle.ENGLISH_LETTERS -> toEnglishLetter(pageNumber)
            BookletNumberingStyle.BOTH_NUMBER_AND_LETTER -> "${toArabicDigits(pageNumber)} - ${toArabicLetter(pageNumber)}"
            BookletNumberingStyle.CIRCULAR_BADGE -> toArabicDigits(pageNumber)
        }
    }

    fun searchInBooklet(
        project: BookletProject,
        query: String,
        chapterFilter: String = ""
    ): List<BookletSearchHit> {
        val nq = StudentSearchAndVoiceHelper.normalizeArabic(query)
        if (nq.isBlank()) return emptyList()
        val hits = mutableListOf<BookletSearchHit>()
        project.pages.forEachIndexed { pIdx, page ->
            if (chapterFilter.isNotBlank() && !page.chapterTitle.contains(chapterFilter, ignoreCase = true)) {
                return@forEachIndexed
            }
            page.elements.forEach { el ->
                val rawText = buildString {
                    when (el.type) {
                        BookletElementType.TEXT, BookletElementType.EQUATION_BOX -> append(el.text)
                        BookletElementType.TABLE -> el.tableRows.flatten().forEach { append(it).append(' ') }
                        BookletElementType.MIND_MAP -> el.mindMapNodes.forEach { append(it.text).append(' ') }
                        BookletElementType.PHYSICS_SYMBOL -> append(el.symbolLabel).append(' ').append(el.physicsSymbol.titleAr)
                        BookletElementType.CHEM_SYMBOL -> append(el.symbolLabel).append(' ').append(el.chemSymbol.titleAr)
                        BookletElementType.BARCODE_QR -> append(el.barcodeValue)
                        else -> append(el.layerName)
                    }
                }
                if (StudentSearchAndVoiceHelper.normalizeArabic(rawText).contains(nq)) {
                    hits += BookletSearchHit(
                        pageIndex = pIdx,
                        pageNumber = page.pageNumber,
                        chapterTitle = page.chapterTitle,
                        elementId = el.id,
                        snippet = rawText.trim().take(90)
                    )
                }
            }
        }
        return hits
    }

    /**
     * Builds an independent Revision Booklet from all elements marked `selectedForRevision == true`
     * or `role == IMPORTANT`, compacting vertical gaps cleanly without modifying the original project.
     */
    fun buildRevisionBooklet(source: BookletProject): BookletProject? {
        val picked = source.pages.flatMap { page ->
            page.elements.filter {
                it.selectedForRevision || it.role == BookletContentRole.IMPORTANT
            }
        }
        if (picked.isEmpty()) return null

        val marginTop = 64f
        val marginBottom = A4_HEIGHT_PT - 64f
        val gapPt = 10f
        val outPages = mutableListOf<BookletPage>()
        var currentElements = mutableListOf<BookletElement>()
        var cursorY = marginTop
        var pageNum = 1

        picked.forEachIndexed { idx, original ->
            val safeW = original.wPt.coerceIn(80f, A4_WIDTH_PT - 64f)
            val safeH = original.hPt.coerceIn(36f, marginBottom - marginTop - 16f)
            if (cursorY + safeH > marginBottom && currentElements.isNotEmpty()) {
                outPages += BookletPage(
                    pageNumber = pageNum++,
                    chapterTitle = "مراجعة مركّزة",
                    elements = currentElements
                )
                currentElements = mutableListOf()
                cursorY = marginTop
            }
            val safeX = original.xPt.coerceIn(32f, A4_WIDTH_PT - safeW - 32f)
            currentElements += original.copy(
                id = UUID.randomUUID().toString(),
                xPt = safeX,
                yPt = cursorY,
                wPt = safeW,
                hPt = safeH,
                zIndex = idx + 1,
                locked = false
            )
            cursorY += safeH + gapPt
        }
        if (currentElements.isNotEmpty()) {
            outPages += BookletPage(
                pageNumber = pageNum,
                chapterTitle = "مراجعة مركّزة",
                elements = currentElements
            )
        }
        val now = System.currentTimeMillis()
        return source.copy(
            id = UUID.randomUUID().toString(),
            title = "مراجعة مركّزة: ${source.title}",
            createdAtMillis = now,
            updatedAtMillis = now,
            pages = outPages
        )
    }

    /**
     * Computes live distance/measurement guides (in millimeters, since A4 = 210x297mm)
     * from the selected element to page margins and nearest neighbor elements.
     */
    fun computeDistanceGuides(
        selected: BookletElement,
        allElements: List<BookletElement>
    ): List<ElementDistanceGuide> {
        val guides = mutableListOf<ElementDistanceGuide>()
        val mmPerPtX = 210f / A4_WIDTH_PT
        val mmPerPtY = 297f / A4_HEIGHT_PT

        val selLeft = selected.xPt
        val selRight = selected.xPt + selected.wPt
        val selTop = selected.yPt
        val selBottom = selected.yPt + selected.hPt
        val midY = selTop + selected.hPt / 2f
        val midX = selLeft + selected.wPt / 2f

        // Left & Right page edges
        if (selLeft > 8f) {
            guides += ElementDistanceGuide(
                isHorizontal = true,
                x1Pt = 0f, y1Pt = midY, x2Pt = selLeft, y2Pt = midY,
                labelText = "${(selLeft * mmPerPtX).roundToInt()} mm"
            )
        }
        val rightGap = A4_WIDTH_PT - selRight
        if (rightGap > 8f) {
            guides += ElementDistanceGuide(
                isHorizontal = true,
                x1Pt = selRight, y1Pt = midY, x2Pt = A4_WIDTH_PT, y2Pt = midY,
                labelText = "${(rightGap * mmPerPtX).roundToInt()} mm"
            )
        }

        // Nearest element above and below
        val others = allElements.filter { it.id != selected.id && it.visible }
        val above = others.filter { (it.yPt + it.hPt) <= selTop + 2f }.maxByOrNull { it.yPt + it.hPt }
        if (above != null) {
            val gap = (selTop - (above.yPt + above.hPt)).coerceAtLeast(0f)
            guides += ElementDistanceGuide(
                isHorizontal = false,
                x1Pt = midX, y1Pt = above.yPt + above.hPt, x2Pt = midX, y2Pt = selTop,
                labelText = "${(gap * mmPerPtY).roundToInt()} mm"
            )
        } else if (selTop > 8f) {
            guides += ElementDistanceGuide(
                isHorizontal = false,
                x1Pt = midX, y1Pt = 0f, x2Pt = midX, y2Pt = selTop,
                labelText = "${(selTop * mmPerPtY).roundToInt()} mm"
            )
        }
        return guides
    }
}
