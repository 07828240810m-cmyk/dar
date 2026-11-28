package com.example.model

import com.example.ui.theme.AppFontOption
import java.util.UUID

const val A4_WIDTH_PT = 595f
const val A4_HEIGHT_PT = 842f

enum class BookletWorkMode(val titleAr: String) {
    WRITE("كتابة"),
    EDIT("تحرير وتصميم"),
    PREVIEW("معاينة")
}

enum class BookletElementType(val titleAr: String) {
    TEXT("نص / سؤال"),
    IMAGE("صورة"),
    SHAPE("شكل هندسي"),
    TABLE("جدول"),
    MIND_MAP("خريطة ذهنية"),
    PHYSICS_SYMBOL("رمز فيزيائي"),
    CHEM_SYMBOL("رمز كيميائي"),
    BARCODE_QR("باركود / QR"),
    EQUATION_BOX("معادلة علمية"),
    INK_DRAWING("رسم ذكي")
}

enum class BookletContentRole(val titleAr: String, val defaultColorHex: Long) {
    NORMAL("عادي", 0xFF111827L),
    QUESTION("سؤال", 0xFF1E3A8AL),
    ANSWER("جواب", 0xFF0F766EL),
    NOTE("ملاحظة", 0xFFB45309L),
    IMPORTANT("مهم للمراجعة", 0xFF991B1BL)
}

enum class BookletTextDir(val titleAr: String) {
    RTL("يمين لليسار (عربي)"),
    LTR("يسار لليمين (إنكليزي/معادلة)")
}

enum class BookletNumberingStyle(val titleAr: String) {
    ARABIC_DIGITS("أرقام عربية (١، ٢، ٣)"),
    ENGLISH_DIGITS("أرقام إنكليزية (1, 2, 3)"),
    ARABIC_LETTERS("حروف عربية (أ، ب، ج)"),
    ENGLISH_LETTERS("حروف إنكليزية (A, B, C)"),
    BOTH_NUMBER_AND_LETTER("رقم + حرف (1 - أ)"),
    CIRCULAR_BADGE("أيقونات دائرية مرقمة")
}

enum class BookletShapeKind(val titleAr: String) {
    RECTANGLE("مستطيل"),
    ROUNDED_RECT("مستطيل منحني"),
    PILL_CURVE("كبسولة منحنية"),
    CIRCLE("دائرة"),
    OVAL("بيضوي"),
    TRIANGLE("مثلث"),
    RIGHT_TRIANGLE("مثلث قائم"),
    DIAMOND("معين"),
    PENTAGON("خماسي"),
    HEXAGON("سداسي"),
    STAR("نجمة"),
    ARROW_RIGHT("سهم يمين"),
    ARROW_LEFT("سهم يسار"),
    LINE("خط مستقيم"),
    DASHED_LINE("خط متقطع"),
    CURVED_LINE("منحنى")
}

enum class PhysicsSymbolKind(val titleAr: String, val unitHint: String) {
    RESISTOR("مقاومة كهربائية", "Ω"),
    CAPACITOR("متسعة / مكثف", "F"),
    BULB("مصباح كهربائي", "W"),
    SWITCH_OPEN("مفتاح مفتوح", "SW"),
    SWITCH_CLOSED("مفتاح مغلق", "SW"),
    BATTERY("بطارية / مصدر جهد", "V"),
    AMMETER("أميتر", "A"),
    VOLTMETER("فولتميتر", "V"),
    INDUCTOR("ملف / محث", "H"),
    DIODE("ثنائي (دايود)", "D"),
    GROUND("تأريض", "GND"),
    CONVEX_LENS("عدسة لامة (محدبة)", "f+"),
    CONCAVE_LENS("عدسة مفرقة (مقعرة)", "f-"),
    PRISM("منشور زجاجي", "n"),
    MAGNET("مغناطيس قطبي", "N/S"),
    VECTOR_ARROW("متجه فيزيائي", "F⃗")
}

enum class ChemSymbolKind(val titleAr: String) {
    BENZENE_RING("حلقة بنزين"),
    SINGLE_BOND("آصرة مفردة"),
    DOUBLE_BOND("آصرة مزدوجة"),
    TRIPLE_BOND("آصرة ثلاثية"),
    REACTION_ARROW("سهم تفاعل"),
    REVERSIBLE_ARROW("سهم اتزان عكوس"),
    HEAT_DELTA_ARROW("سهم تسخين (Δ)"),
    ERLENMEYER_FLASK("دورق مخروطي"),
    BEAKER("كأس زجاجي"),
    TEST_TUBE("أنبوب اختبار"),
    FUNNEL("قمع ترشيح"),
    BUNSEN_BURNER("موقد بنسن"),
    BALANCE_SCALE("ميزان مختبري"),
    ATOM_ORBIT("ذرة ومدارات")
}

data class MindMapNodeData(
    val id: String = UUID.randomUUID().toString(),
    val parentId: String? = null,
    val text: String = "فكرة",
    val colorHex: Long = 0xFF1E3A8AL,
    val xNorm: Float = 0.5f,
    val yNorm: Float = 0.5f
)

data class BookletPointNorm(
    val x: Float,
    val y: Float
)

data class BookletElement(
    val id: String = UUID.randomUUID().toString(),
    val type: BookletElementType = BookletElementType.TEXT,
    val layerName: String = "",
    val xPt: Float = 40f,
    val yPt: Float = 90f,
    val wPt: Float = 515f,
    val hPt: Float = 86f,
    val rotationDeg: Float = 0f,
    val opacity: Float = 1f,
    val zIndex: Int = 0,
    val locked: Boolean = false,
    val visible: Boolean = true,
    val wrapTextAround: Boolean = false,
    val selectedForRevision: Boolean = false,
    val role: BookletContentRole = BookletContentRole.NORMAL,
    // Text & Equation properties
    val text: String = "",
    val fontId: String = "ar_almarai_bold",
    val customFontFileName: String = "",
    val fontSizeSp: Float = 15f,
    val fontWeightLevel: Int = 700,
    val textColorHex: Long = 0xFF111827L,
    val bgColorHex: Long = 0x00000000L,
    val borderColorHex: Long = 0x00000000L,
    val borderWidthDp: Float = 0f,
    val cornerRadiusDp: Float = 8f,
    val highlightColorHex: Long = 0x00000000L,
    val highlightFullLine: Boolean = true,
    val highlightStartIdx: Int = 0,
    val highlightEndIdx: Int = 0,
    val textDir: BookletTextDir = BookletTextDir.RTL,
    val align: ExamTextAlign = ExamTextAlign.RIGHT,
    val letterSpacingSp: Float = 0f,
    val lineHeightMult: Float = 1.4f,
    val enableKashidaStretch: Boolean = false,
    // Shape & Smart Ink properties
    val shapeKind: BookletShapeKind = BookletShapeKind.ROUNDED_RECT,
    val fillColorHex: Long = 0x1A1E3A8AL,
    val strokeColorHex: Long = 0xFF1E3A8AL,
    val strokeWidthDp: Float = 2f,
    val normalizedPathPoints: List<BookletPointNorm> = emptyList(),
    // Image properties
    val imageFileName: String = "",
    val imageBase64Small: String = "",
    // Table properties (cells support math/equations syntax)
    val tableRows: List<List<String>> = listOf(
        listOf("المفهوم / القانون", "الرمز والوحدة", "مثال / تطبيق"),
        listOf("القدرة الكهربائية", "P = I ⋅ V (W)", "تطبيق مباشر"),
        listOf("قانون أوم", "R = V / I (Ω)", "مقاومة ثابتة")
    ),
    val tableHeaderBgHex: Long = 0xFF1E3A8AL,
    val tableBorderHex: Long = 0xFF94A3B8L,
    // Mind Map properties
    val mindMapNodes: List<MindMapNodeData> = defaultMindMapNodes(),
    // Physics & Chemistry symbol properties
    val physicsSymbol: PhysicsSymbolKind = PhysicsSymbolKind.RESISTOR,
    val chemSymbol: ChemSymbolKind = ChemSymbolKind.BENZENE_RING,
    val symbolLabel: String = "",
    // Barcode / QR properties
    val barcodeValue: String = "https://rafiq.teacher/booklet",
    val isQr: Boolean = true
)

fun defaultMindMapNodes(): List<MindMapNodeData> {
    val rootId = "mm_root"
    return listOf(
        MindMapNodeData(rootId, null, "الموضوع الرئيسي", 0xFF1E3A8AL, 0.50f, 0.50f),
        MindMapNodeData("mm_b1", rootId, "المحور الأول", 0xFF0F766EL, 0.20f, 0.24f),
        MindMapNodeData("mm_b2", rootId, "المحور الثاني", 0xFFB45309L, 0.80f, 0.24f),
        MindMapNodeData("mm_b3", rootId, "ملاحظات هامة", 0xFF7C3AEDL, 0.20f, 0.78f),
        MindMapNodeData("mm_b4", rootId, "أمثلة وتطبيق", 0xFF0284C7L, 0.80f, 0.78f)
    )
}

data class BookletPage(
    val id: String = UUID.randomUUID().toString(),
    val pageNumber: Int = 1,
    val chapterTitle: String = "الفصل الأول",
    val isCoverPage: Boolean = false,
    val isTocPage: Boolean = false,
    val customBgColorHex: Long? = null,
    val frameStyleOverride: ExamFrameStyle? = null,
    val elements: List<BookletElement> = emptyList()
)

data class BookletIdentityTemplate(
    val unifiedHeaderText: String = "ملزمة المادة الدراسية — إعداد الأستاذ",
    val unifiedFooterText: String = "مع أطيب التمنيات بالنجاح والتفوق",
    val unifiedHeaderColorHex: Long = 0xFF1E3A8AL,
    val unifiedFooterColorHex: Long = 0xFF334155L,
    val useDistinctOddEvenColors: Boolean = false,
    val oddHeaderColorHex: Long = 0xFF1E3A8AL,
    val oddFooterColorHex: Long = 0xFF0F766EL,
    val evenHeaderColorHex: Long = 0xFF7C3AEDL,
    val evenFooterColorHex: Long = 0xFFB45309L,
    val showHeader: Boolean = true,
    val showFooter: Boolean = true,
    val showPageNumbers: Boolean = true,
    val numberingStyle: BookletNumberingStyle = BookletNumberingStyle.ARABIC_DIGITS,
    val defaultFrameStyle: ExamFrameStyle = ExamFrameStyle.CLASSIC_DOUBLE,
    val customFrameFileName: String = "",
    val frameColorHex: Long = 0xFF1E3A8AL,
    val watermarkEnabled: Boolean = false,
    val watermarkText: String = "نسخة الأستاذ",
    val watermarkOpacity: Float = 0.10f,
    val watermarkRotationDeg: Float = -32f,
    val questionRoleColorHex: Long = 0xFF1E3A8AL,
    val answerRoleColorHex: Long = 0xFF0F766EL,
    val noteRoleColorHex: Long = 0xFFB45309L
)

data class BookletTemplateItem(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "قالب جديد",
    val categoryTitle: String = "عام",
    val isBuiltIn: Boolean = false,
    val accentColorHex: Long = 0xFF1E3A8AL,
    val headerBgHex: Long = 0xFFDBEAFEL,
    val cornerRadiusDp: Float = 12f,
    val borderWidthDp: Float = 1.8f,
    val elements: List<BookletElement> = emptyList()
)

data class BookletProject(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "ملزمة جديدة",
    val subjectName: String = "الفيزياء",
    val gradeTitle: String = "الثالث المتوسط",
    val teacherName: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val pages: List<BookletPage> = listOf(defaultInitialBookletPage()),
    val identity: BookletIdentityTemplate = BookletIdentityTemplate(),
    val favoriteToolIds: List<String> = emptyList(),
    val focusModeEnabled: Boolean = false,
    val showPhysicsChemLibrary: Boolean = true,
    val showDistanceGuides: Boolean = true
)

fun defaultInitialBookletPage(): BookletPage {
    return BookletPage(
        pageNumber = 1,
        chapterTitle = "الفصل الأول",
        elements = listOf(
            BookletElement(
                type = BookletElementType.TEXT,
                layerName = "عنوان الفصل",
                xPt = 40f,
                yPt = 78f,
                wPt = 515f,
                hPt = 56f,
                zIndex = 1,
                role = BookletContentRole.QUESTION,
                text = "الفصل الأول: المفاهيم الأساسية والمسائل المحلولة",
                fontId = "ar_almarai_extrabold",
                fontSizeSp = 19f,
                fontWeightLevel = 800,
                textColorHex = 0xFF1E3A8AL,
                bgColorHex = 0xFFEFF6FFL,
                borderColorHex = 0xFF1E3A8AL,
                borderWidthDp = 1.5f,
                cornerRadiusDp = 12f,
                align = ExamTextAlign.CENTER
            ),
            BookletElement(
                type = BookletElementType.TEXT,
                layerName = "سؤال نموذجي",
                xPt = 40f,
                yPt = 152f,
                wPt = 515f,
                hPt = 78f,
                zIndex = 2,
                role = BookletContentRole.QUESTION,
                text = "س١/ عرّف المفهوم الأساسي ثم اذكر أهم تطبيقاته العملية؟",
                fontId = "ar_almarai_bold",
                fontSizeSp = 15f,
                fontWeightLevel = 700,
                textColorHex = 0xFF1E3A8AL,
                align = ExamTextAlign.RIGHT
            ),
            BookletElement(
                type = BookletElementType.TEXT,
                layerName = "جواب نموذجي",
                xPt = 40f,
                yPt = 242f,
                wPt = 515f,
                hPt = 105f,
                zIndex = 3,
                role = BookletContentRole.ANSWER,
                text = "ج/ يُكتب الجواب الواضح هنا مع دعم تمديد الحروف وتنسيق المعادلات العلمية مثل E = m⋅c² أو √(x² + y²).",
                fontId = "ar_cairo_bold",
                fontSizeSp = 14.5f,
                fontWeightLevel = 600,
                textColorHex = 0xFF0F766EL,
                bgColorHex = 0xFFF0FDFAFL,
                borderColorHex = 0xFF0F766EL,
                borderWidthDp = 1f,
                cornerRadiusDp = 10f,
                align = ExamTextAlign.RIGHT
            )
        )
    )
}

fun defaultBuiltInBookletTemplates(): List<BookletTemplateItem> {
    return listOf(
        BookletTemplateItem(
            id = "builtin_problems",
            name = "قالب المسائل المحلولة",
            categoryTitle = "المسائل",
            isBuiltIn = true,
            accentColorHex = 0xFF1E3A8AL,
            headerBgHex = 0xFFDBEAFEL,
            cornerRadiusDp = 12f,
            borderWidthDp = 1.8f,
            elements = listOf(
                BookletElement(
                    type = BookletElementType.TEXT,
                    layerName = "نص المسألة",
                    xPt = 40f, yPt = 120f, wPt = 515f, hPt = 84f,
                    role = BookletContentRole.QUESTION,
                    text = "مثال (١): احسب مقدار الكمية المطلوبة إذا علمت أن المعطيات كالآتي...",
                    fontId = "ar_almarai_bold",
                    fontSizeSp = 15f,
                    fontWeightLevel = 700,
                    textColorHex = 0xFF1E3A8AL,
                    bgColorHex = 0xFFDBEAFEL,
                    borderColorHex = 0xFF1E3A8AL,
                    borderWidthDp = 1.5f,
                    cornerRadiusDp = 12f
                ),
                BookletElement(
                    type = BookletElementType.TEXT,
                    layerName = "خطوات الحل",
                    xPt = 40f, yPt = 216f, wPt = 515f, hPt = 120f,
                    role = BookletContentRole.ANSWER,
                    text = "الحل:\n١- المعطيات:\n٢- القانون:  F = m ⋅ a\n٣- الناتج النهائي:",
                    fontId = "ar_cairo_bold",
                    fontSizeSp = 14.5f,
                    fontWeightLevel = 600,
                    textColorHex = 0xFF0F766EL,
                    bgColorHex = 0xFFF8FAFCFL,
                    borderColorHex = 0xFFCBD5E1L,
                    borderWidthDp = 1.2f,
                    cornerRadiusDp = 10f
                )
            )
        ),
        BookletTemplateItem(
            id = "builtin_definitions",
            name = "قالب مؤطر للتعاريف",
            categoryTitle = "التعاريف",
            isBuiltIn = true,
            accentColorHex = 0xFF0F766EL,
            headerBgHex = 0xFFCCFBF1L,
            cornerRadiusDp = 14f,
            borderWidthDp = 2f,
            elements = listOf(
                BookletElement(
                    type = BookletElementType.TEXT,
                    layerName = "بطاقة تعريف",
                    xPt = 44f, yPt = 140f, wPt = 507f, hPt = 92f,
                    role = BookletContentRole.QUESTION,
                    text = "التعريف المهم:\nهو المصطلح العلمي الذي يصف الظاهرة بدقة ووضوح...",
                    fontId = "ar_almarai_extrabold",
                    fontSizeSp = 15f,
                    fontWeightLevel = 700,
                    textColorHex = 0xFF0F766EL,
                    bgColorHex = 0xFFCCFBF1L,
                    borderColorHex = 0xFF0F766EL,
                    borderWidthDp = 2f,
                    cornerRadiusDp = 14f
                )
            )
        ),
        BookletTemplateItem(
            id = "builtin_reasons",
            name = "قالب التعاليل والملاحظات",
            categoryTitle = "التعاليل",
            isBuiltIn = true,
            accentColorHex = 0xFFB45309L,
            headerBgHex = 0xFFFEF3C7L,
            cornerRadiusDp = 12f,
            borderWidthDp = 1.6f,
            elements = listOf(
                BookletElement(
                    type = BookletElementType.TEXT,
                    layerName = "علل ما يأتي",
                    xPt = 40f, yPt = 140f, wPt = 515f, hPt = 56f,
                    role = BookletContentRole.QUESTION,
                    text = "علل: لماذا يحدث هذا التغير عند زيادة درجة الحرارة؟",
                    fontId = "ar_almarai_bold",
                    fontSizeSp = 15f,
                    fontWeightLevel = 700,
                    textColorHex = 0xFF92400EL,
                    bgColorHex = 0xFFFEF3C7L,
                    borderColorHex = 0xFFB45309L,
                    borderWidthDp = 1.5f,
                    cornerRadiusDp = 10f
                ),
                BookletElement(
                    type = BookletElementType.TEXT,
                    layerName = "جواب التعليل",
                    xPt = 40f, yPt = 204f, wPt = 515f, hPt = 74f,
                    role = BookletContentRole.ANSWER,
                    text = "الجواب: وذلك بسبب زيادة الطاقة الحركية للجزيئات.",
                    fontId = "ar_tajawal_bold",
                    fontSizeSp = 14.5f,
                    fontWeightLevel = 700,
                    textColorHex = 0xFF1E293BL,
                    bgColorHex = 0xFFFFFFFFL,
                    borderColorHex = 0xFFE2E8F0L,
                    borderWidthDp = 1f,
                    cornerRadiusDp = 10f
                )
            )
        ),
        BookletTemplateItem(
            id = "builtin_comparison",
            name = "قالب جدول مقارنة",
            categoryTitle = "المقارنات",
            isBuiltIn = true,
            accentColorHex = 0xFF7C3AEDL,
            headerBgHex = 0xFFEDE9FEL,
            cornerRadiusDp = 10f,
            borderWidthDp = 1.5f,
            elements = listOf(
                BookletElement(
                    type = BookletElementType.TABLE,
                    layerName = "جدول المقارنة",
                    xPt = 40f, yPt = 130f, wPt = 515f, hPt = 190f,
                    tableRows = listOf(
                        listOf("وجه المقارنة", "النوع الأول", "النوع الثاني"),
                        listOf("التعريف", "يُكتب هنا", "يُكتب هنا"),
                        listOf("العلاقة الرياضية", "x² + y² = r²", "E = h⋅ν"),
                        listOf("الوحدة القياسية", "متر (m)", "جول (J)")
                    ),
                    tableHeaderBgHex = 0xFF7C3AEDL,
                    tableBorderHex = 0xFF94A3B8L
                )
            )
        )
    )
}
