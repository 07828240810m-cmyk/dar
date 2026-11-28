package com.example.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.R
import com.example.model.*
import com.example.utils.OcrAndImportHelper
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

class BookletDesignerRepository(private val context: Context) {

    private val baseDir: File
        get() = File(context.filesDir, "booklet_designer").apply { mkdirs() }

    private val projectsFile: File
        get() = File(baseDir, "projects.json")

    private val templatesFile: File
        get() = File(baseDir, "templates.json")

    private fun db(): FirebaseFirestore =
        FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))

    // ==================== Local Offline Persistence ====================

    fun loadProjectsLocal(defaultTeacherName: String = "", defaultSubject: String = "الفيزياء", defaultGrade: String = "الثالث المتوسط"): List<BookletProject> {
        if (!projectsFile.exists()) {
            val starter = BookletProject(
                title = "ملزمة $defaultSubject",
                subjectName = defaultSubject,
                gradeTitle = defaultGrade,
                teacherName = defaultTeacherName,
                identity = BookletIdentityTemplate(
                    unifiedHeaderText = if (defaultTeacherName.isNotBlank()) "ملزمة $defaultSubject — إعداد الأستاذ $defaultTeacherName" else "ملزمة $defaultSubject — إعداد الأستاذ"
                )
            )
            saveProjectsLocal(listOf(starter))
            return listOf(starter)
        }
        return runCatching {
            val arr = JSONArray(projectsFile.readText(Charsets.UTF_8))
            val list = (0 until arr.length()).mapNotNull { idx ->
                runCatching { parseProject(arr.getJSONObject(idx)) }.getOrNull()
            }
            list.ifEmpty {
                listOf(BookletProject(title = "ملزمة $defaultSubject", subjectName = defaultSubject, gradeTitle = defaultGrade, teacherName = defaultTeacherName))
            }
        }.getOrElse {
            listOf(BookletProject(title = "ملزمة $defaultSubject", subjectName = defaultSubject, gradeTitle = defaultGrade, teacherName = defaultTeacherName))
        }
    }

    fun saveProjectsLocal(projects: List<BookletProject>) {
        runCatching {
            val arr = JSONArray()
            projects.forEach { arr.put(serializeProject(it)) }
            val tmp = File(baseDir, "projects.tmp")
            tmp.writeText(arr.toString(), Charsets.UTF_8)
            if (projectsFile.exists()) projectsFile.delete()
            tmp.renameTo(projectsFile)
        }
    }

    fun loadTemplatesLocal(): List<BookletTemplateItem> {
        val builtIns = defaultBuiltInBookletTemplates()
        if (!templatesFile.exists()) return builtIns
        val custom = runCatching {
            val arr = JSONArray(templatesFile.readText(Charsets.UTF_8))
            (0 until arr.length()).mapNotNull { idx ->
                runCatching { parseTemplateItem(arr.getJSONObject(idx)) }.getOrNull()
            }
        }.getOrDefault(emptyList())
        return builtIns + custom.filterNot { c -> builtIns.any { it.id == c.id } }
    }

    fun saveCustomTemplatesLocal(templates: List<BookletTemplateItem>) {
        runCatching {
            val customOnly = templates.filterNot { it.isBuiltIn }
            val arr = JSONArray()
            customOnly.forEach { arr.put(serializeTemplateItem(it)) }
            val tmp = File(baseDir, "templates.tmp")
            tmp.writeText(arr.toString(), Charsets.UTF_8)
            if (templatesFile.exists()) templatesFile.delete()
            tmp.renameTo(templatesFile)
        }
    }

    // ==================== Firebase Firestore Cloud Sync ====================

    suspend fun syncProjectToCloud(uid: String, project: BookletProject): Result<Unit> {
        return runCatching {
            val safeId = sanitizeFirestoreDocId(project.id)
            val payload = serializeProject(project).toString().let { raw ->
                if (raw.length <= 880_000) raw
                else {
                    // Strip heavy base64 previews if huge, keeping all local/text/vector structures intact
                    val slim = project.copy(
                        pages = project.pages.map { pg ->
                            pg.copy(elements = pg.elements.map { it.copy(imageBase64Small = "") })
                        }
                    )
                    serializeProject(slim).toString().take(890_000)
                }
            }
            val docRef = db().collection("users").document(uid)
                .collection("booklet_projects").document(safeId)
            val existing = runCatching { docRef.get().await() }.getOrNull()
            val now = FieldValue.serverTimestamp()
            if (existing != null && existing.exists()) {
                docRef.update(
                    mapOf(
                        "title" to project.title.ifBlank { "ملزمة" }.take(150),
                        "subjectName" to project.subjectName.take(75),
                        "gradeTitle" to project.gradeTitle.take(75),
                        "pageCount" to project.pages.size.coerceIn(1, 500),
                        "payloadJson" to payload,
                        "updatedAt" to now
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "projectId" to safeId,
                        "ownerUid" to uid,
                        "title" to project.title.ifBlank { "ملزمة" }.take(150),
                        "subjectName" to project.subjectName.take(75),
                        "gradeTitle" to project.gradeTitle.take(75),
                        "pageCount" to project.pages.size.coerceIn(1, 500),
                        "payloadJson" to payload,
                        "createdAt" to now,
                        "updatedAt" to now
                    )
                ).await()
            }
        }
    }

    suspend fun fetchProjectsFromCloud(uid: String): Result<List<BookletProject>> {
        return runCatching {
            val snap = db().collection("users").document(uid)
                .collection("booklet_projects")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .get()
                .await()
            snap.documents.mapNotNull { doc ->
                val raw = doc.getString("payloadJson") ?: return@mapNotNull null
                runCatching {
                    val serverTs = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time
                    val parsed = parseProject(JSONObject(raw))
                    if (serverTs != null && serverTs > parsed.updatedAtMillis) {
                        parsed.copy(updatedAtMillis = serverTs)
                    } else parsed
                }.getOrNull()
            }
        }
    }

    suspend fun deleteProjectFromCloud(uid: String, projectId: String): Result<Unit> {
        return runCatching {
            db().collection("users").document(uid)
                .collection("booklet_projects").document(sanitizeFirestoreDocId(projectId))
                .delete()
                .await()
        }
    }

    suspend fun syncTemplateToCloud(uid: String, item: BookletTemplateItem): Result<Unit> {
        if (item.isBuiltIn) return Result.success(Unit)
        return runCatching {
            val safeId = sanitizeFirestoreDocId(item.id)
            val payload = serializeTemplateItem(item).toString().take(195_000)
            val docRef = db().collection("users").document(uid)
                .collection("booklet_templates").document(safeId)
            val existing = runCatching { docRef.get().await() }.getOrNull()
            val now = FieldValue.serverTimestamp()
            if (existing != null && existing.exists()) {
                docRef.update(
                    mapOf(
                        "name" to item.name.ifBlank { "قالب" }.take(115),
                        "categoryTitle" to item.categoryTitle.take(75),
                        "payloadJson" to payload,
                        "updatedAt" to now
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "templateId" to safeId,
                        "ownerUid" to uid,
                        "name" to item.name.ifBlank { "قالب" }.take(115),
                        "categoryTitle" to item.categoryTitle.take(75),
                        "payloadJson" to payload,
                        "createdAt" to now,
                        "updatedAt" to now
                    ),
                    SetOptions.merge()
                ).await()
            }
        }
    }

    suspend fun fetchTemplatesFromCloud(uid: String): Result<List<BookletTemplateItem>> {
        return runCatching {
            val snap = db().collection("users").document(uid)
                .collection("booklet_templates")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .get()
                .await()
            snap.documents.mapNotNull { doc ->
                val raw = doc.getString("payloadJson") ?: return@mapNotNull null
                runCatching { parseTemplateItem(JSONObject(raw)).copy(isBuiltIn = false) }.getOrNull()
            }
        }
    }

    suspend fun deleteTemplateFromCloud(uid: String, templateId: String): Result<Unit> {
        return runCatching {
            db().collection("users").document(uid)
                .collection("booklet_templates").document(sanitizeFirestoreDocId(templateId))
                .delete()
                .await()
        }
    }

    // ==================== Word (.docx / .txt) Import into Booklet Pages ====================

    fun importWordOrTextUriToPages(uri: Uri, startPageNumber: Int): List<BookletPage> {
        val fileName = resolveDisplayName(uri)
        val plain = OcrAndImportHelper.extractPlainTextFromDocumentUri(context, uri, fileName).trim()
        if (plain.isBlank()) return emptyList()

        val lines = plain.lines().map { it.trimEnd() }.filter { it.isNotBlank() }
        val elements = mutableListOf<BookletElement>()

        // Group consecutive tab-separated rows into Table elements; otherwise accumulate paragraph blocks
        var i = 0
        while (i < lines.size) {
            if (lines[i].contains('\t')) {
                val tableRows = mutableListOf<List<String>>()
                while (i < lines.size && lines[i].contains('\t')) {
                    tableRows += lines[i].split('\t').map { it.trim() }
                    i++
                }
                elements += BookletElement(
                    type = BookletElementType.TABLE,
                    layerName = "جدول Word مستورد",
                    xPt = 40f,
                    yPt = 80f,
                    wPt = 515f,
                    hPt = (tableRows.size * 34f).coerceIn(90f, 360f),
                    tableRows = tableRows
                )
            } else {
                val paraBuf = StringBuilder()
                while (i < lines.size && !lines[i].contains('\t') && paraBuf.length < 360) {
                    if (paraBuf.isNotEmpty()) paraBuf.append('\n')
                    paraBuf.append(lines[i])
                    i++
                }
                val text = paraBuf.toString()
                val estLines = (text.lines().sumOf { (it.length / 46) + 1 }).coerceIn(1, 14)
                val estH = (estLines * 24f + 22f).coerceIn(58f, 310f)
                val isQ = text.startsWith("س") || text.contains("؟") || text.startsWith("علل") || text.startsWith("عرف")
                elements += BookletElement(
                    type = BookletElementType.TEXT,
                    layerName = "فقرة Word",
                    xPt = 40f,
                    yPt = 80f,
                    wPt = 515f,
                    hPt = estH,
                    role = if (isQ) BookletContentRole.QUESTION else BookletContentRole.NORMAL,
                    textColorHex = if (isQ) 0xFF1E3A8AL else 0xFF111827L,
                    fontId = if (isQ) "ar_almarai_bold" else "ar_cairo_bold",
                    text = text
                )
            }
        }

        // Paginate into clean A4 portrait pages
        val outPages = mutableListOf<BookletPage>()
        var pageEls = mutableListOf<BookletElement>()
        var cursorY = 72f
        var pgNum = startPageNumber
        val maxY = A4_HEIGHT_PT - 64f
        elements.forEachIndexed { idx, el ->
            if (cursorY + el.hPt > maxY && pageEls.isNotEmpty()) {
                outPages += BookletPage(
                    pageNumber = pgNum++,
                    chapterTitle = "محتوى مستورد",
                    elements = pageEls
                )
                pageEls = mutableListOf()
                cursorY = 72f
            }
            pageEls += el.copy(yPt = cursorY, zIndex = idx + 1)
            cursorY += el.hPt + 10f
        }
        if (pageEls.isNotEmpty()) {
            outPages += BookletPage(
                pageNumber = pgNum,
                chapterTitle = "محتوى مستورد",
                elements = pageEls
            )
        }
        return outPages
    }

    private fun resolveDisplayName(uri: Uri): String {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull() ?: uri.lastPathSegment ?: "document.docx"
    }

    private fun sanitizeFirestoreDocId(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        return if (cleaned.length >= 2) cleaned.take(100) else "bk_${UUID.randomUUID().toString().take(8)}"
    }

    // ==================== JSON Serialization ====================

    fun serializeProject(p: BookletProject): JSONObject = JSONObject().apply {
        put("id", p.id)
        put("title", p.title)
        put("subjectName", p.subjectName)
        put("gradeTitle", p.gradeTitle)
        put("teacherName", p.teacherName)
        put("createdAtMillis", p.createdAtMillis)
        put("updatedAtMillis", p.updatedAtMillis)
        put("focusModeEnabled", p.focusModeEnabled)
        put("showPhysicsChemLibrary", p.showPhysicsChemLibrary)
        put("showDistanceGuides", p.showDistanceGuides)
        put("favoriteToolIds", JSONArray().apply { p.favoriteToolIds.forEach { put(it) } })
        put("identity", serializeIdentity(p.identity))
        put("pages", JSONArray().apply { p.pages.forEach { put(serializePage(it)) } })
    }

    fun parseProject(obj: JSONObject): BookletProject {
        val pagesArr = obj.optJSONArray("pages") ?: JSONArray()
        val pages = (0 until pagesArr.length()).map { parsePage(pagesArr.getJSONObject(it)) }
            .ifEmpty { listOf(defaultInitialBookletPage()) }
        val favArr = obj.optJSONArray("favoriteToolIds") ?: JSONArray()
        val favs = (0 until favArr.length()).mapNotNull { favArr.optString(it).takeIf { s -> s.isNotBlank() } }
        return BookletProject(
            id = obj.optString("id", UUID.randomUUID().toString()),
            title = obj.optString("title", "ملزمة جديدة"),
            subjectName = obj.optString("subjectName", "الفيزياء"),
            gradeTitle = obj.optString("gradeTitle", "الثالث المتوسط"),
            teacherName = obj.optString("teacherName", ""),
            createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis()),
            updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis()),
            pages = pages,
            identity = obj.optJSONObject("identity")?.let { parseIdentity(it) } ?: BookletIdentityTemplate(),
            favoriteToolIds = favs,
            focusModeEnabled = obj.optBoolean("focusModeEnabled", false),
            showPhysicsChemLibrary = obj.optBoolean("showPhysicsChemLibrary", true),
            showDistanceGuides = obj.optBoolean("showDistanceGuides", true)
        )
    }

    private fun serializeIdentity(id: BookletIdentityTemplate): JSONObject = JSONObject().apply {
        put("unifiedHeaderText", id.unifiedHeaderText)
        put("unifiedFooterText", id.unifiedFooterText)
        put("unifiedHeaderColorHex", id.unifiedHeaderColorHex)
        put("unifiedFooterColorHex", id.unifiedFooterColorHex)
        put("useDistinctOddEvenColors", id.useDistinctOddEvenColors)
        put("oddHeaderColorHex", id.oddHeaderColorHex)
        put("oddFooterColorHex", id.oddFooterColorHex)
        put("evenHeaderColorHex", id.evenHeaderColorHex)
        put("evenFooterColorHex", id.evenFooterColorHex)
        put("showHeader", id.showHeader)
        put("showFooter", id.showFooter)
        put("showPageNumbers", id.showPageNumbers)
        put("numberingStyle", id.numberingStyle.name)
        put("defaultFrameStyle", id.defaultFrameStyle.name)
        put("customFrameFileName", id.customFrameFileName)
        put("frameColorHex", id.frameColorHex)
        put("watermarkEnabled", id.watermarkEnabled)
        put("watermarkText", id.watermarkText)
        put("watermarkOpacity", id.watermarkOpacity.toDouble())
        put("watermarkRotationDeg", id.watermarkRotationDeg.toDouble())
        put("questionRoleColorHex", id.questionRoleColorHex)
        put("answerRoleColorHex", id.answerRoleColorHex)
        put("noteRoleColorHex", id.noteRoleColorHex)
    }

    private fun parseIdentity(obj: JSONObject): BookletIdentityTemplate = BookletIdentityTemplate(
        unifiedHeaderText = obj.optString("unifiedHeaderText", "ملزمة المادة الدراسية — إعداد الأستاذ"),
        unifiedFooterText = obj.optString("unifiedFooterText", "مع أطيب التمنيات بالنجاح والتفوق"),
        unifiedHeaderColorHex = obj.optLong("unifiedHeaderColorHex", 0xFF1E3A8AL),
        unifiedFooterColorHex = obj.optLong("unifiedFooterColorHex", 0xFF334155L),
        useDistinctOddEvenColors = obj.optBoolean("useDistinctOddEvenColors", false),
        oddHeaderColorHex = obj.optLong("oddHeaderColorHex", 0xFF1E3A8AL),
        oddFooterColorHex = obj.optLong("oddFooterColorHex", 0xFF0F766EL),
        evenHeaderColorHex = obj.optLong("evenHeaderColorHex", 0xFF7C3AEDL),
        evenFooterColorHex = obj.optLong("evenFooterColorHex", 0xFFB45309L),
        showHeader = obj.optBoolean("showHeader", true),
        showFooter = obj.optBoolean("showFooter", true),
        showPageNumbers = obj.optBoolean("showPageNumbers", true),
        numberingStyle = runCatching { BookletNumberingStyle.valueOf(obj.optString("numberingStyle")) }.getOrDefault(BookletNumberingStyle.ARABIC_DIGITS),
        defaultFrameStyle = runCatching { ExamFrameStyle.valueOf(obj.optString("defaultFrameStyle")) }.getOrDefault(ExamFrameStyle.CLASSIC_DOUBLE),
        customFrameFileName = obj.optString("customFrameFileName", ""),
        frameColorHex = obj.optLong("frameColorHex", 0xFF1E3A8AL),
        watermarkEnabled = obj.optBoolean("watermarkEnabled", false),
        watermarkText = obj.optString("watermarkText", "نسخة الأستاذ"),
        watermarkOpacity = obj.optDouble("watermarkOpacity", 0.10).toFloat(),
        watermarkRotationDeg = obj.optDouble("watermarkRotationDeg", -32.0).toFloat(),
        questionRoleColorHex = obj.optLong("questionRoleColorHex", 0xFF1E3A8AL),
        answerRoleColorHex = obj.optLong("answerRoleColorHex", 0xFF0F766EL),
        noteRoleColorHex = obj.optLong("noteRoleColorHex", 0xFFB45309L)
    )

    private fun serializePage(pg: BookletPage): JSONObject = JSONObject().apply {
        put("id", pg.id)
        put("pageNumber", pg.pageNumber)
        put("chapterTitle", pg.chapterTitle)
        put("isCoverPage", pg.isCoverPage)
        put("isTocPage", pg.isTocPage)
        if (pg.customBgColorHex != null) put("customBgColorHex", pg.customBgColorHex)
        if (pg.frameStyleOverride != null) put("frameStyleOverride", pg.frameStyleOverride.name)
        put("elements", JSONArray().apply { pg.elements.forEach { put(serializeElement(it)) } })
    }

    private fun parsePage(obj: JSONObject): BookletPage {
        val elsArr = obj.optJSONArray("elements") ?: JSONArray()
        val els = (0 until elsArr.length()).map { parseElement(elsArr.getJSONObject(it)) }
        val customBg = if (obj.has("customBgColorHex") && !obj.isNull("customBgColorHex")) obj.optLong("customBgColorHex") else null
        val frameOverride = obj.optString("frameStyleOverride", "").takeIf { it.isNotBlank() }?.let { raw ->
            runCatching { ExamFrameStyle.valueOf(raw) }.getOrNull()
        }
        return BookletPage(
            id = obj.optString("id", UUID.randomUUID().toString()),
            pageNumber = obj.optInt("pageNumber", 1),
            chapterTitle = obj.optString("chapterTitle", "الفصل الأول"),
            isCoverPage = obj.optBoolean("isCoverPage", false),
            isTocPage = obj.optBoolean("isTocPage", false),
            customBgColorHex = customBg,
            frameStyleOverride = frameOverride,
            elements = els
        )
    }

    private fun serializeElement(el: BookletElement): JSONObject = JSONObject().apply {
        put("id", el.id)
        put("type", el.type.name)
        put("layerName", el.layerName)
        put("xPt", el.xPt.toDouble())
        put("yPt", el.yPt.toDouble())
        put("wPt", el.wPt.toDouble())
        put("hPt", el.hPt.toDouble())
        put("rotationDeg", el.rotationDeg.toDouble())
        put("opacity", el.opacity.toDouble())
        put("zIndex", el.zIndex)
        put("locked", el.locked)
        put("visible", el.visible)
        put("wrapTextAround", el.wrapTextAround)
        put("selectedForRevision", el.selectedForRevision)
        put("role", el.role.name)
        put("text", el.text)
        put("fontId", el.fontId)
        put("customFontFileName", el.customFontFileName)
        put("fontSizeSp", el.fontSizeSp.toDouble())
        put("fontWeightLevel", el.fontWeightLevel)
        put("textColorHex", el.textColorHex)
        put("bgColorHex", el.bgColorHex)
        put("borderColorHex", el.borderColorHex)
        put("borderWidthDp", el.borderWidthDp.toDouble())
        put("cornerRadiusDp", el.cornerRadiusDp.toDouble())
        put("highlightColorHex", el.highlightColorHex)
        put("highlightFullLine", el.highlightFullLine)
        put("highlightStartIdx", el.highlightStartIdx)
        put("highlightEndIdx", el.highlightEndIdx)
        put("textDir", el.textDir.name)
        put("align", el.align.name)
        put("letterSpacingSp", el.letterSpacingSp.toDouble())
        put("lineHeightMult", el.lineHeightMult.toDouble())
        put("enableKashidaStretch", el.enableKashidaStretch)
        put("shapeKind", el.shapeKind.name)
        put("fillColorHex", el.fillColorHex)
        put("strokeColorHex", el.strokeColorHex)
        put("strokeWidthDp", el.strokeWidthDp.toDouble())
        put("normalizedPathPoints", JSONArray().apply {
            el.normalizedPathPoints.forEach { pt ->
                put(JSONObject().apply { put("x", pt.x.toDouble()); put("y", pt.y.toDouble()) })
            }
        })
        put("imageFileName", el.imageFileName)
        put("imageBase64Small", el.imageBase64Small)
        put("tableRows", JSONArray().apply {
            el.tableRows.forEach { row ->
                put(JSONArray().apply { row.forEach { put(it) } })
            }
        })
        put("tableHeaderBgHex", el.tableHeaderBgHex)
        put("tableBorderHex", el.tableBorderHex)
        put("mindMapNodes", JSONArray().apply {
            el.mindMapNodes.forEach { n ->
                put(JSONObject().apply {
                    put("id", n.id)
                    put("parentId", n.parentId ?: JSONObject.NULL)
                    put("text", n.text)
                    put("colorHex", n.colorHex)
                    put("xNorm", n.xNorm.toDouble())
                    put("yNorm", n.yNorm.toDouble())
                })
            }
        })
        put("physicsSymbol", el.physicsSymbol.name)
        put("chemSymbol", el.chemSymbol.name)
        put("symbolLabel", el.symbolLabel)
        put("barcodeValue", el.barcodeValue)
        put("isQr", el.isQr)
    }

    private fun parseElement(obj: JSONObject): BookletElement {
        val ptsArr = obj.optJSONArray("normalizedPathPoints") ?: JSONArray()
        val pts = (0 until ptsArr.length()).map { i ->
            val p = ptsArr.getJSONObject(i)
            BookletPointNorm(p.optDouble("x", 0.0).toFloat(), p.optDouble("y", 0.0).toFloat())
        }
        val rowsArr = obj.optJSONArray("tableRows") ?: JSONArray()
        val rows = (0 until rowsArr.length()).map { r ->
            val rArr = rowsArr.getJSONArray(r)
            (0 until rArr.length()).map { c -> rArr.optString(c, "") }
        }.ifEmpty { BookletElement().tableRows }
        val mmArr = obj.optJSONArray("mindMapNodes") ?: JSONArray()
        val mmNodes = (0 until mmArr.length()).map { idx ->
            val n = mmArr.getJSONObject(idx)
            MindMapNodeData(
                id = n.optString("id", UUID.randomUUID().toString()),
                parentId = if (n.isNull("parentId")) null else n.optString("parentId").takeIf { it.isNotBlank() },
                text = n.optString("text", ""),
                colorHex = n.optLong("colorHex", 0xFF1E3A8AL),
                xNorm = n.optDouble("xNorm", 0.5).toFloat(),
                yNorm = n.optDouble("yNorm", 0.5).toFloat()
            )
        }.ifEmpty { defaultMindMapNodes() }

        return BookletElement(
            id = obj.optString("id", UUID.randomUUID().toString()),
            type = runCatching { BookletElementType.valueOf(obj.optString("type")) }.getOrDefault(BookletElementType.TEXT),
            layerName = obj.optString("layerName", ""),
            xPt = obj.optDouble("xPt", 40.0).toFloat(),
            yPt = obj.optDouble("yPt", 90.0).toFloat(),
            wPt = obj.optDouble("wPt", 480.0).toFloat(),
            hPt = obj.optDouble("hPt", 80.0).toFloat(),
            rotationDeg = obj.optDouble("rotationDeg", 0.0).toFloat(),
            opacity = obj.optDouble("opacity", 1.0).toFloat(),
            zIndex = obj.optInt("zIndex", 0),
            locked = obj.optBoolean("locked", false),
            visible = obj.optBoolean("visible", true),
            wrapTextAround = obj.optBoolean("wrapTextAround", false),
            selectedForRevision = obj.optBoolean("selectedForRevision", false),
            role = runCatching { BookletContentRole.valueOf(obj.optString("role")) }.getOrDefault(BookletContentRole.NORMAL),
            text = obj.optString("text", ""),
            fontId = obj.optString("fontId", "ar_almarai_bold"),
            customFontFileName = obj.optString("customFontFileName", ""),
            fontSizeSp = obj.optDouble("fontSizeSp", 15.0).toFloat(),
            fontWeightLevel = obj.optInt("fontWeightLevel", 700),
            textColorHex = obj.optLong("textColorHex", 0xFF111827L),
            bgColorHex = obj.optLong("bgColorHex", 0x00000000L),
            borderColorHex = obj.optLong("borderColorHex", 0x00000000L),
            borderWidthDp = obj.optDouble("borderWidthDp", 0.0).toFloat(),
            cornerRadiusDp = obj.optDouble("cornerRadiusDp", 8.0).toFloat(),
            highlightColorHex = obj.optLong("highlightColorHex", 0x00000000L),
            highlightFullLine = obj.optBoolean("highlightFullLine", true),
            highlightStartIdx = obj.optInt("highlightStartIdx", 0),
            highlightEndIdx = obj.optInt("highlightEndIdx", 0),
            textDir = runCatching { BookletTextDir.valueOf(obj.optString("textDir")) }.getOrDefault(BookletTextDir.RTL),
            align = runCatching { ExamTextAlign.valueOf(obj.optString("align")) }.getOrDefault(ExamTextAlign.RIGHT),
            letterSpacingSp = obj.optDouble("letterSpacingSp", 0.0).toFloat(),
            lineHeightMult = obj.optDouble("lineHeightMult", 1.4).toFloat(),
            enableKashidaStretch = obj.optBoolean("enableKashidaStretch", false),
            shapeKind = runCatching { BookletShapeKind.valueOf(obj.optString("shapeKind")) }.getOrDefault(BookletShapeKind.ROUNDED_RECT),
            fillColorHex = obj.optLong("fillColorHex", 0x1A1E3A8AL),
            strokeColorHex = obj.optLong("strokeColorHex", 0xFF1E3A8AL),
            strokeWidthDp = obj.optDouble("strokeWidthDp", 2.0).toFloat(),
            normalizedPathPoints = pts,
            imageFileName = obj.optString("imageFileName", ""),
            imageBase64Small = obj.optString("imageBase64Small", ""),
            tableRows = rows,
            tableHeaderBgHex = obj.optLong("tableHeaderBgHex", 0xFF1E3A8AL),
            tableBorderHex = obj.optLong("tableBorderHex", 0xFF94A3B8L),
            mindMapNodes = mmNodes,
            physicsSymbol = runCatching { PhysicsSymbolKind.valueOf(obj.optString("physicsSymbol")) }.getOrDefault(PhysicsSymbolKind.RESISTOR),
            chemSymbol = runCatching { ChemSymbolKind.valueOf(obj.optString("chemSymbol")) }.getOrDefault(ChemSymbolKind.BENZENE_RING),
            symbolLabel = obj.optString("symbolLabel", ""),
            barcodeValue = obj.optString("barcodeValue", "https://rafiq.teacher/booklet"),
            isQr = obj.optBoolean("isQr", true)
        )
    }

    fun serializeTemplateItem(t: BookletTemplateItem): JSONObject = JSONObject().apply {
        put("id", t.id)
        put("name", t.name)
        put("categoryTitle", t.categoryTitle)
        put("isBuiltIn", t.isBuiltIn)
        put("accentColorHex", t.accentColorHex)
        put("headerBgHex", t.headerBgHex)
        put("cornerRadiusDp", t.cornerRadiusDp.toDouble())
        put("borderWidthDp", t.borderWidthDp.toDouble())
        put("elements", JSONArray().apply { t.elements.forEach { put(serializeElement(it)) } })
    }

    fun parseTemplateItem(obj: JSONObject): BookletTemplateItem {
        val elsArr = obj.optJSONArray("elements") ?: JSONArray()
        val els = (0 until elsArr.length()).map { parseElement(elsArr.getJSONObject(it)) }
        return BookletTemplateItem(
            id = obj.optString("id", UUID.randomUUID().toString()),
            name = obj.optString("name", "قالب محفوظ"),
            categoryTitle = obj.optString("categoryTitle", "عام"),
            isBuiltIn = obj.optBoolean("isBuiltIn", false),
            accentColorHex = obj.optLong("accentColorHex", 0xFF1E3A8AL),
            headerBgHex = obj.optLong("headerBgHex", 0xFFDBEAFEL),
            cornerRadiusDp = obj.optDouble("cornerRadiusDp", 12.0).toFloat(),
            borderWidthDp = obj.optDouble("borderWidthDp", 1.8).toFloat(),
            elements = els
        )
    }
}
