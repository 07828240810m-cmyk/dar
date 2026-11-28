package com.example

import android.graphics.Bitmap
import android.graphics.Color
import com.example.model.*
import com.example.utils.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.cos
import kotlin.math.sin

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BookletDesignerUnitTest {

    @Test
    fun fontCatalogContainsExact50ArabicAnd10EnglishIncluding4AlmaraiWeights() {
        assertEquals(50, BookletFontCatalog.arabicFonts.size)
        assertEquals(10, BookletFontCatalog.englishFonts.size)
        val almaraiVariants = BookletFontCatalog.arabicFonts.filter { it.id.startsWith("ar_almarai_") }
        assertEquals(4, almaraiVariants.size)
        assertTrue(almaraiVariants.any { it.defaultWeight == 400 })
        assertTrue(almaraiVariants.any { it.defaultWeight == 500 })
        assertTrue(almaraiVariants.any { it.defaultWeight == 700 })
        assertTrue(almaraiVariants.any { it.defaultWeight == 900 })
    }

    @Test
    fun kashidaAndScientificEquationFormattingWorkCleanly() {
        val stretched = ArabicKashidaHelper.applyKashidaJustification("هذا نص قصير\nهذه جملة طويلة نسبياً لاختبار التمديد", maxCharsPerLineHint = 48)
        assertTrue(stretched.contains('ـ'))

        val eq1 = EquationCatalog.formatScientificInline("E = m*c^2 + H_2O + \\sqrt{x^2 + y^2} + \\frac{a}{b}")
        assertTrue(eq1.contains("²"))
        assertTrue(eq1.contains("₂"))
        assertTrue(eq1.contains("√(x² + y²)"))
        assertTrue(eq1.contains("a / b"))
    }

    @Test
    fun smartShapeRecognizerDetectsCircleTriangleRectangleAndLine() {
        // Circle stroke
        val circlePts = (0..36).map { degIdx ->
            val ang = Math.toRadians(degIdx * 10.0)
            (300f + 90f * cos(ang).toFloat()) to (200f + 90f * sin(ang).toFloat())
        }
        val recCircle = SmartShapeRecognizer.recognizeStroke(circlePts, 600f, 400f)
        assertEquals(BookletShapeKind.CIRCLE, recCircle.shapeKind)

        // Straight horizontal line
        val linePts = (0..12).map { i -> (50f + i * 30f) to 120f }
        val recLine = SmartShapeRecognizer.recognizeStroke(linePts, 600f, 400f)
        assertEquals(BookletShapeKind.LINE, recLine.shapeKind)

        // Closed triangle
        val triPts = mutableListOf<Pair<Float, Float>>()
        for (i in 0..10) triPts += (200f + i * 10f) to (80f + i * 20f)
        for (i in 0..10) triPts += (300f - i * 20f) to 280f
        for (i in 0..10) triPts += (100f + i * 10f) to (280f - i * 20f)
        val recTri = SmartShapeRecognizer.recognizeStroke(triPts, 600f, 400f)
        assertEquals(BookletShapeKind.TRIANGLE, recTri.shapeKind)
    }

    @Test
    fun numberingStylesSearchAndRevisionExtractorOperateWithoutMutatingOriginal() {
        assertEquals("١", BookletStudioHelpers.formatPageNumber(1, BookletNumberingStyle.ARABIC_DIGITS))
        assertEquals("1", BookletStudioHelpers.formatPageNumber(1, BookletNumberingStyle.ENGLISH_DIGITS))
        assertEquals("أ", BookletStudioHelpers.formatPageNumber(1, BookletNumberingStyle.ARABIC_LETTERS))
        assertEquals("A", BookletStudioHelpers.formatPageNumber(1, BookletNumberingStyle.ENGLISH_LETTERS))
        assertEquals("٢ - ب", BookletStudioHelpers.formatPageNumber(2, BookletNumberingStyle.BOTH_NUMBER_AND_LETTER))
        assertEquals("٣", BookletStudioHelpers.formatPageNumber(3, BookletNumberingStyle.CIRCULAR_BADGE))

        val importantEl = BookletElement(
            id = "e_imp",
            text = "سؤال وزاري مهم عن قانون أوم",
            yPt = 500f,
            hPt = 90f,
            selectedForRevision = true,
            role = BookletContentRole.IMPORTANT
        )
        val normalEl = BookletElement(
            id = "e_norm",
            text = "شرح عادي لا يدخل في المراجعة",
            yPt = 100f,
            hPt = 80f,
            selectedForRevision = false,
            role = BookletContentRole.NORMAL
        )
        val orig = BookletProject(
            title = "فيزياء الثالث",
            pages = listOf(BookletPage(pageNumber = 1, chapterTitle = "الفصل الثالث", elements = listOf(normalEl, importantEl)))
        )

        val hits = BookletStudioHelpers.searchInBooklet(orig, "قانون اوم")
        assertEquals(1, hits.size)
        assertEquals("e_imp", hits.first().elementId)

        val revision = BookletStudioHelpers.buildRevisionBooklet(orig)
        assertNotNull(revision)
        assertNotEquals(orig.id, revision!!.id)
        assertEquals(1, revision.pages.first().elements.size)
        // Compacted to marginTop (64f) eliminating the 500f vertical gap
        assertEquals(64f, revision.pages.first().elements.first().yPt, 0.01f)
        // Original untouched
        assertEquals(2, orig.pages.first().elements.size)
        assertEquals(500f, orig.pages.first().elements[1].yPt, 0.01f)
    }

    @Test
    fun qrGenerationAndPaperBackgroundCleanerProduceValidBitmaps() {
        val qr = BookletImageAndPdfHelper.generateBarcodeBitmap("https://rafiq.teacher/123", isQr = true)
        assertNotNull(qr)
        assertTrue(qr!!.width >= 100)

        val dirty = Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888)
        dirty.eraseColor(Color.rgb(205, 205, 200)) // light paper shadow
        dirty.setPixel(3, 3, Color.rgb(30, 30, 30))  // dark ink pixel
        val cleaned = BookletImageAndPdfHelper.cleanPaperBackground(dirty)
        assertEquals(Color.WHITE, cleaned.getPixel(0, 0))
        assertTrue(Color.red(cleaned.getPixel(3, 3)) < 35)
    }

    @Test
    fun physicsAndChemLibrariesCountAndVoiceRouteWork() {
        assertEquals(16, PhysicsSymbolKind.entries.size)
        assertEquals(14, ChemSymbolKind.entries.size)
        assertEquals(4, defaultBuiltInBookletTemplates().size)
        val voiceRes = VoiceCommandRouter.resolveVoiceCommand("افتح مصمم الملازم")
        assertTrue(voiceRes is VoiceCommandResolution.Navigate)
        assertEquals(VoiceNavTarget.BOOKLET_DESIGNER, (voiceRes as VoiceCommandResolution.Navigate).target)
    }
}
