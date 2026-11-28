package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BookletDesignerRepository
import com.example.model.*
import com.example.utils.BookletStudioHelpers
import com.example.utils.BookletVectorAndExportEngine
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

private data class StudioToolDef(
    val id: String,
    val label: String,
    val icon: ImageVector
)

private val allStudioTools = listOf(
    StudioToolDef("add_text", "إضافة نص", Icons.Filled.TextFields),
    StudioToolDef("add_equation", "معادلة", Icons.Filled.Functions),
    StudioToolDef("shapes_ink", "أشكال/رسام ذكي", Icons.Filled.Draw),
    StudioToolDef("phys_chem", "فيزياء/كيمياء", Icons.Filled.Science),
    StudioToolDef("crop_img_pdf", "قص صورة/PDF", Icons.Filled.Crop),
    StudioToolDef("add_table", "جدول", Icons.Filled.TableChart),
    StudioToolDef("add_mindmap", "خريطة ذهنية", Icons.Filled.AccountTree),
    StudioToolDef("import_word", "استيراد Word", Icons.Filled.Description),
    StudioToolDef("add_qr", "باركود/QR", Icons.Filled.QrCode2),
    StudioToolDef("templates", "القوالب", Icons.Filled.AutoAwesomeMosaic),
    StudioToolDef("layers", "الطبقات", Icons.Filled.Layers),
    StudioToolDef("identity", "الهوية والإطار", Icons.Filled.Style)
)

@Composable
fun BookletDesignerScreen(
    state: AppState,
    currentUser: FirebaseUser?,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repo = remember(context) { BookletDesignerRepository(context) }

    var projects by remember {
        mutableStateOf(
            repo.loadProjectsLocal(
                defaultTeacherName = state.profile.teacherName,
                defaultSubject = state.profile.subjectName,
                defaultGrade = state.profile.preferredGrade.titleAr
            )
        )
    }
    var activeProjectIndex by remember { mutableIntStateOf(0) }
    var templatesVault by remember { mutableStateOf(repo.loadTemplatesLocal()) }

    val activeProject = projects.getOrElse(activeProjectIndex) { projects.first() }
    var currentPageIndex by remember { mutableIntStateOf(0) }
    val safePageIndex = currentPageIndex.coerceIn(0, (activeProject.pages.size - 1).coerceAtLeast(0))
    val activePage = activeProject.pages[safePageIndex]

    var workMode by remember { mutableStateOf(BookletWorkMode.EDIT) }
    var selectedElementId by remember { mutableStateOf<String?>(null) }
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var revisionPickMode by remember { mutableStateOf(false) }

    // Compare 2 pages mode
    var compareMode by remember { mutableStateOf(false) }
    var compareLeftIdx by remember { mutableIntStateOf(0) }
    var compareRightIdx by remember { mutableIntStateOf(0) }

    // Dialog states
    var editingPropsElement by remember { mutableStateOf<BookletElement?>(null) }
    var editingTableElement by remember { mutableStateOf<BookletElement?>(null) }
    var editingMindMapElement by remember { mutableStateOf<BookletElement?>(null) }
    var showEquationCreator by remember { mutableStateOf(false) }
    var showShapesInkDialog by remember { mutableStateOf(false) }
    var showPhysicsChemDialog by remember { mutableStateOf(false) }
    var showCropDialog by remember { mutableStateOf(false) }
    var showBarcodeDialog by remember { mutableStateOf(false) }
    var showTemplatesDialog by remember { mutableStateOf(false) }
    var showLayersDialog by remember { mutableStateOf(false) }
    var showIdentityDialog by remember { mutableStateOf(false) }
    var showSearchDialog by remember { mutableStateOf(false) }
    var showQuickBrowse by remember { mutableStateOf(false) }
    var showFocusDialog by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var showProjectSwitcher by remember { mutableStateOf(false) }

    var statusBadge by remember { mutableStateOf("حفظ تلقائي أوفلاين") }
    val snackbarHostState = remember { SnackbarHostState() }

    fun updateActiveProject(transform: (BookletProject) -> BookletProject) {
        val updated = transform(activeProject).copy(updatedAtMillis = System.currentTimeMillis())
        projects = projects.mapIndexed { idx, p -> if (idx == activeProjectIndex) updated else p }
    }

    fun updateActivePage(transform: (BookletPage) -> BookletPage) {
        updateActiveProject { proj ->
            val newPages = proj.pages.mapIndexed { idx, pg ->
                if (idx == safePageIndex) transform(pg) else pg
            }
            proj.copy(pages = newPages)
        }
    }

    fun insertElementOnActivePage(el: BookletElement) {
        val nextZ = (activePage.elements.maxOfOrNull { it.zIndex } ?: 0) + 1
        val created = el.copy(id = UUID.randomUUID().toString(), zIndex = nextZ)
        updateActivePage { pg -> pg.copy(elements = pg.elements + created) }
        selectedElementId = created.id
    }

    // Auto-save offline locally + optional Firebase cloud sync whenever project changes
    LaunchedEffect(activeProject, currentUser?.uid) {
        delay(350)
        withContext(Dispatchers.IO) {
            repo.saveProjectsLocal(projects)
        }
        statusBadge = if (currentUser != null) "جاري المزامنة..." else "محفوظ أوفلاين"
        if (currentUser != null) {
            val res = repo.syncProjectToCloud(currentUser.uid, activeProject)
            statusBadge = if (res.isSuccess) "متزامن سحابياً" else "محفوظ أوفلاين"
        }
    }

    // Initial cloud pull if user is signed in
    LaunchedEffect(currentUser?.uid) {
        val uid = currentUser?.uid ?: return@LaunchedEffect
        val remoteProjects = repo.fetchProjectsFromCloud(uid).getOrNull().orEmpty()
        if (remoteProjects.isNotEmpty()) {
            val merged = (projects + remoteProjects)
                .groupBy { it.id }
                .values
                .map { group -> group.maxBy { it.updatedAtMillis } }
                .sortedByDescending { it.updatedAtMillis }
            projects = merged
            repo.saveProjectsLocal(merged)
        }
        val remoteTemplates = repo.fetchTemplatesFromCloud(uid).getOrNull().orEmpty()
        if (remoteTemplates.isNotEmpty()) {
            val builtIn = defaultBuiltInBookletTemplates()
            val mergedTpls = builtIn + (templatesVault.filterNot { it.isBuiltIn } + remoteTemplates).distinctBy { it.id }
            templatesVault = mergedTpls
            repo.saveCustomTemplatesLocal(mergedTpls)
        }
    }

    // Word (.docx / .txt) Document Launcher
    val wordImporter = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val importedPages = withContext(Dispatchers.IO) {
                    repo.importWordOrTextUriToPages(uri, activeProject.pages.size + 1)
                }
                if (importedPages.isNotEmpty()) {
                    val startIdx = activeProject.pages.size
                    updateActiveProject { p -> p.copy(pages = p.pages + importedPages) }
                    currentPageIndex = startIdx
                    snackbarHostState.showSnackbar("تم استيراد ${importedPages.size} صفحات من Word بنجاح")
                } else {
                    snackbarHostState.showSnackbar("تعذر قراءة محتوى الملف")
                }
            }
        }
    }

    val selectedElement = activePage.elements.firstOrNull { it.id == selectedElementId }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 3.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth().statusBarsPadding()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("booklet_back_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { showProjectSwitcher = true }
                        ) {
                            Text(
                                text = activeProject.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "ص ${activePage.pageNumber}/${activeProject.pages.size} • $statusBadge",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        IconButton(onClick = { showSearchDialog = true }, modifier = Modifier.testTag("booklet_search_btn")) {
                            Icon(Icons.Filled.Search, contentDescription = "بحث في الملزمة")
                        }
                        IconButton(onClick = { showQuickBrowse = true }, modifier = Modifier.testTag("booklet_browse_btn")) {
                            Icon(Icons.Filled.GridView, contentDescription = "التصفح السريع")
                        }
                        IconButton(onClick = {
                            compareLeftIdx = safePageIndex
                            compareRightIdx = (safePageIndex + 1).coerceAtMost(activeProject.pages.lastIndex)
                            compareMode = !compareMode
                        }, modifier = Modifier.testTag("booklet_compare_btn")) {
                            Icon(Icons.Filled.Compare, contentDescription = "مقارنة صفحتين")
                        }
                        IconButton(onClick = { showExportDialog = true }, modifier = Modifier.testTag("booklet_export_btn")) {
                            Icon(Icons.Filled.IosShare, contentDescription = "تصدير PDF وصور")
                        }
                    }

                    // Work Modes + Focus Mode + Revision Extractor strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BookletWorkMode.entries.forEach { mode ->
                            FilterChip(
                                selected = workMode == mode && !revisionPickMode,
                                onClick = {
                                    revisionPickMode = false
                                    workMode = mode
                                    if (mode == BookletWorkMode.PREVIEW) selectedElementId = null
                                },
                                label = { Text(mode.titleAr) },
                                modifier = Modifier.testTag("work_mode_${mode.name.lowercase()}")
                            )
                        }
                        FilterChip(
                            selected = revisionPickMode,
                            onClick = { revisionPickMode = !revisionPickMode },
                            label = {
                                val count = activeProject.pages.sumOf { pg -> pg.elements.count { it.selectedForRevision || it.role == BookletContentRole.IMPORTANT } }
                                Text("ملزمة المراجعة ($count)")
                            },
                            leadingIcon = { Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.testTag("revision_extractor_toggle_btn")
                        )
                        if (revisionPickMode) {
                            Button(
                                onClick = {
                                    val rev = BookletStudioHelpers.buildRevisionBooklet(activeProject)
                                    if (rev != null) {
                                        projects = listOf(rev) + projects
                                        activeProjectIndex = 0
                                        currentPageIndex = 0
                                        revisionPickMode = false
                                        scope.launch {
                                            snackbarHostState.showSnackbar("تم إنشاء ملزمة مراجعة مركّزة مستقلة دون المساس بالأصل")
                                        }
                                    } else {
                                        scope.launch {
                                            snackbarHostState.showSnackbar("حدد عناصر أو أسئلة أولاً لاستخراجها")
                                        }
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.testTag("generate_revision_booklet_btn")
                            ) {
                                Text("استخراج الآن")
                            }
                        }
                        FilterChip(
                            selected = activeProject.focusModeEnabled,
                            onClick = { showFocusDialog = true },
                            label = { Text("وضع التركيز") },
                            leadingIcon = { Icon(Icons.Filled.CenterFocusStrong, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        )
                        if (zoomScale > 1.02f) {
                            AssistChip(
                                onClick = {
                                    zoomScale = 1f
                                    panOffset = Offset.Zero
                                },
                                label = { Text("إرجاع 100%") },
                                leadingIcon = { Icon(Icons.Filled.ZoomOutMap, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                modifier = Modifier.testTag("zoom_reset_100_btn")
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
        ) {
            if (compareMode) {
                BookletComparePagesView(
                    project = activeProject,
                    leftPageIndex = compareLeftIdx,
                    rightPageIndex = compareRightIdx,
                    onSelectLeftIndex = { compareLeftIdx = it },
                    onSelectRightIndex = { compareRightIdx = it },
                    onCloseCompare = { compareMode = false }
                )
            } else {
                // Selected Element Quick Actions Bar
                if (selectedElement != null && workMode != BookletWorkMode.PREVIEW) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilledTonalButton(
                                onClick = { editingPropsElement = selectedElement },
                                modifier = Modifier.testTag("selected_element_props_btn")
                            ) {
                                Icon(Icons.Filled.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("خصائص / نقل لصفحة")
                            }
                            if (selectedElement.type == BookletElementType.TABLE) {
                                FilledTonalButton(onClick = { editingTableElement = selectedElement }) {
                                    Text("تعديل الجدول")
                                }
                            }
                            if (selectedElement.type == BookletElementType.MIND_MAP) {
                                FilledTonalButton(onClick = { editingMindMapElement = selectedElement }) {
                                    Text("تعديل الخريطة")
                                }
                            }
                            IconButton(onClick = {
                                val next = selectedElement.copy(locked = !selectedElement.locked)
                                updateActivePage { pg -> pg.copy(elements = pg.elements.map { if (it.id == next.id) next else it }) }
                            }) {
                                Icon(
                                    if (selectedElement.locked) Icons.Filled.Lock else Icons.Filled.LockOpen,
                                    contentDescription = "قفل العنصر"
                                )
                            }
                            IconButton(onClick = {
                                insertElementOnActivePage(
                                    selectedElement.copy(
                                        xPt = (selectedElement.xPt + 16f).coerceAtMost(A4_WIDTH_PT - selectedElement.wPt - 10f),
                                        yPt = (selectedElement.yPt + 20f).coerceAtMost(A4_HEIGHT_PT - selectedElement.hPt - 16f)
                                    )
                                )
                            }) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = "تكرار العنصر")
                            }
                            IconButton(onClick = {
                                updateActivePage { pg -> pg.copy(elements = pg.elements.filterNot { it.id == selectedElement.id }) }
                                selectedElementId = null
                            }) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = "حذف العنصر", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }

                // Main A4 Portrait Canvas Area
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BookletA4InteractiveCanvas(
                        project = activeProject,
                        page = activePage,
                        workMode = workMode,
                        selectedElementId = selectedElementId,
                        revisionPickMode = revisionPickMode,
                        zoomScale = zoomScale,
                        panOffset = panOffset,
                        onZoomPanChange = { z, p ->
                            zoomScale = z
                            panOffset = p
                        },
                        onSelectElement = { selectedElementId = it },
                        onUpdateElement = { updated ->
                            updateActivePage { pg ->
                                pg.copy(elements = pg.elements.map { if (it.id == updated.id) updated else it })
                            }
                        },
                        onEditElementRequest = { el ->
                            when (el.type) {
                                BookletElementType.TABLE -> editingTableElement = el
                                BookletElementType.MIND_MAP -> editingMindMapElement = el
                                else -> editingPropsElement = el
                            }
                        },
                        onToggleRevisionMark = { el ->
                            updateActivePage { pg ->
                                pg.copy(elements = pg.elements.map {
                                    if (it.id == el.id) it.copy(selectedForRevision = !it.selectedForRevision) else it
                                })
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Dockable Studio Insert & Design Toolbar (hidden in Preview mode)
                if (workMode != BookletWorkMode.PREVIEW) {
                    val visibleTools = allStudioTools.filter { def ->
                        if (def.id == "phys_chem" && !activeProject.showPhysicsChemLibrary) return@filter false
                        if (!activeProject.focusModeEnabled || activeProject.favoriteToolIds.isEmpty()) true
                        else def.id in activeProject.favoriteToolIds
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = 4.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        LazyRow(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            itemsIndexed(visibleTools) { _, tool ->
                                FilledTonalButton(
                                    onClick = {
                                        when (tool.id) {
                                            "add_text" -> insertElementOnActivePage(
                                                BookletElement(
                                                    type = BookletElementType.TEXT,
                                                    layerName = "مربع نص",
                                                    xPt = 40f, yPt = 160f, wPt = 515f, hPt = 76f,
                                                    text = "اكتب السؤال أو الشرح هنا...",
                                                    fontId = "ar_almarai_bold",
                                                    align = ExamTextAlign.RIGHT,
                                                    textDir = BookletTextDir.RTL
                                                )
                                            )
                                            "add_equation" -> showEquationCreator = true
                                            "shapes_ink" -> showShapesInkDialog = true
                                            "phys_chem" -> showPhysicsChemDialog = true
                                            "crop_img_pdf" -> showCropDialog = true
                                            "add_table" -> {
                                                val tbl = BookletElement(
                                                    type = BookletElementType.TABLE,
                                                    layerName = "جدول علمي",
                                                    xPt = 40f, yPt = 190f, wPt = 515f, hPt = 165f
                                                )
                                                insertElementOnActivePage(tbl)
                                            }
                                            "add_mindmap" -> insertElementOnActivePage(
                                                BookletElement(
                                                    type = BookletElementType.MIND_MAP,
                                                    layerName = "خريطة ذهنية",
                                                    xPt = 45f, yPt = 180f, wPt = 505f, hPt = 250f
                                                )
                                            )
                                            "import_word" -> wordImporter.launch(
                                                arrayOf(
                                                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                                                    "text/plain"
                                                )
                                            )
                                            "add_qr" -> showBarcodeDialog = true
                                            "templates" -> showTemplatesDialog = true
                                            "layers" -> showLayersDialog = true
                                            "identity" -> showIdentityDialog = true
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("studio_tool_${tool.id}")
                                ) {
                                    Icon(tool.icon, contentDescription = null, modifier = Modifier.size(17.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(tool.label, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }

                // Bottom Page Tabs + Add/Cover/TOC/Duplicate Page Strip
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        activeProject.pages.forEachIndexed { idx, pg ->
                            val isSel = idx == safePageIndex
                            FilterChip(
                                selected = isSel,
                                onClick = {
                                    currentPageIndex = idx
                                    selectedElementId = null
                                },
                                label = {
                                    Text(
                                        when {
                                            pg.isCoverPage -> "الغلاف"
                                            pg.isTocPage -> "الفهرس"
                                            else -> "ص ${pg.pageNumber}"
                                        }
                                    )
                                },
                                modifier = Modifier.testTag("booklet_page_tab_$idx")
                            )
                        }

                        AssistChip(
                            onClick = {
                                val nextNum = (activeProject.pages.maxOfOrNull { it.pageNumber } ?: 0) + 1
                                val newPage = BookletPage(
                                    pageNumber = nextNum,
                                    chapterTitle = activePage.chapterTitle
                                )
                                updateActiveProject { p -> p.copy(pages = p.pages + newPage) }
                                currentPageIndex = activeProject.pages.size
                                selectedElementId = null
                            },
                            label = { Text("+ صفحة") },
                            modifier = Modifier.testTag("add_booklet_page_btn")
                        )

                        AssistChip(
                            onClick = {
                                val dupEls = activePage.elements.map { it.copy(id = UUID.randomUUID().toString()) }
                                val nextNum = (activeProject.pages.maxOfOrNull { it.pageNumber } ?: 0) + 1
                                val dupPage = activePage.copy(
                                    id = UUID.randomUUID().toString(),
                                    pageNumber = nextNum,
                                    elements = dupEls
                                )
                                updateActiveProject { p -> p.copy(pages = p.pages + dupPage) }
                                currentPageIndex = activeProject.pages.size
                            },
                            label = { Text("تكرار الصفحة") }
                        )

                        if (activeProject.pages.none { it.isCoverPage }) {
                            AssistChip(
                                onClick = {
                                    val cover = BookletPage(
                                        pageNumber = 0,
                                        chapterTitle = "الغلاف",
                                        isCoverPage = true
                                    )
                                    updateActiveProject { p -> p.copy(pages = listOf(cover) + p.pages) }
                                    currentPageIndex = 0
                                },
                                label = { Text("+ غلاف") }
                            )
                        }

                        if (activeProject.pages.none { it.isTocPage }) {
                            AssistChip(
                                onClick = {
                                    val toc = BookletPage(
                                        pageNumber = 0,
                                        chapterTitle = "الفهرس",
                                        isTocPage = true
                                    )
                                    val insertPos = if (activeProject.pages.firstOrNull()?.isCoverPage == true) 1 else 0
                                    updateActiveProject { p ->
                                        val mutable = p.pages.toMutableList()
                                        mutable.add(insertPos, toc)
                                        p.copy(pages = mutable)
                                    }
                                    currentPageIndex = insertPos
                                },
                                label = { Text("+ فهرس") }
                            )
                        }
                    }
                }
            }
        }
    }

    // ==================== Dialog Host Wiring ====================

    editingPropsElement?.let { el ->
        BookletElementPropertiesDialog(
            element = el,
            pages = activeProject.pages,
            currentPageIndex = safePageIndex,
            identity = activeProject.identity,
            onDismiss = { editingPropsElement = null },
            onSave = { updated ->
                updateActivePage { pg ->
                    pg.copy(elements = pg.elements.map { if (it.id == updated.id) updated else it })
                }
                editingPropsElement = null
            },
            onMoveToPage = { item, targetIdx ->
                if (targetIdx in activeProject.pages.indices && targetIdx != safePageIndex) {
                    val moved = item.copy(id = UUID.randomUUID().toString())
                    updateActiveProject { proj ->
                        val newPages = proj.pages.mapIndexed { pIdx, pg ->
                            when (pIdx) {
                                safePageIndex -> pg.copy(elements = pg.elements.filterNot { it.id == item.id })
                                targetIdx -> pg.copy(elements = pg.elements + moved)
                                else -> pg
                            }
                        }
                        proj.copy(pages = newPages)
                    }
                    editingPropsElement = null
                    currentPageIndex = targetIdx
                    selectedElementId = moved.id
                    scope.launch {
                        snackbarHostState.showSnackbar("تم نقل العنصر إلى صفحة ${activeProject.pages[targetIdx].pageNumber}")
                    }
                }
            },
            onDuplicate = { item ->
                insertElementOnActivePage(item.copy(yPt = (item.yPt + 24f).coerceAtMost(A4_HEIGHT_PT - item.hPt - 14f)))
                editingPropsElement = null
            },
            onSaveAsTemplate = { item ->
                val newTpl = BookletTemplateItem(
                    name = item.layerName.ifBlank { "قالب ${item.type.titleAr}" },
                    categoryTitle = "قوالبي",
                    isBuiltIn = false,
                    accentColorHex = item.textColorHex.takeIf { ((it ushr 24) and 0xFF) > 0 } ?: 0xFF1E3A8AL,
                    headerBgHex = item.bgColorHex.takeIf { ((it ushr 24) and 0xFF) > 0 } ?: 0xFFDBEAFEL,
                    cornerRadiusDp = item.cornerRadiusDp,
                    borderWidthDp = item.borderWidthDp,
                    elements = listOf(item)
                )
                templatesVault = templatesVault + newTpl
                repo.saveCustomTemplatesLocal(templatesVault)
                currentUser?.uid?.let { uid -> scope.launch { repo.syncTemplateToCloud(uid, newTpl) } }
                editingPropsElement = null
                scope.launch { snackbarHostState.showSnackbar("تم حفظ القالب في الخزينة ومزامنته") }
            },
            onDelete = { id ->
                updateActivePage { pg -> pg.copy(elements = pg.elements.filterNot { it.id == id }) }
                if (selectedElementId == id) selectedElementId = null
                editingPropsElement = null
            }
        )
    }

    editingTableElement?.let { el ->
        BookletTableEditorDialog(
            element = el,
            onDismiss = { editingTableElement = null },
            onSave = { updated ->
                updateActivePage { pg -> pg.copy(elements = pg.elements.map { if (it.id == updated.id) updated else it }) }
                editingTableElement = null
            }
        )
    }

    editingMindMapElement?.let { el ->
        BookletMindMapEditorDialog(
            element = el,
            onDismiss = { editingMindMapElement = null },
            onSave = { updated ->
                updateActivePage { pg -> pg.copy(elements = pg.elements.map { if (it.id == updated.id) updated else it }) }
                editingMindMapElement = null
            }
        )
    }

    if (showEquationCreator) {
        BookletEquationBuilderDialog(
            initialText = "",
            onDismiss = { showEquationCreator = false },
            onConfirmEquation = { eq ->
                insertElementOnActivePage(
                    BookletElement(
                        type = BookletElementType.EQUATION_BOX,
                        layerName = "معادلة علمية",
                        xPt = 70f, yPt = 210f, wPt = 440f, hPt = 64f,
                        text = eq,
                        fontId = "en_jetbrains_bold",
                        textDir = BookletTextDir.LTR,
                        align = ExamTextAlign.CENTER,
                        textColorHex = 0xFF1E3A8AL,
                        bgColorHex = 0xFFF8FAFCFL,
                        borderColorHex = 0xFF94A3B8L,
                        borderWidthDp = 1.2f
                    )
                )
                showEquationCreator = false
            }
        )
    }

    if (showShapesInkDialog) {
        BookletShapesAndSmartInkDialog(
            onDismiss = { showShapesInkDialog = false },
            onInsertElement = { el ->
                insertElementOnActivePage(el)
                showShapesInkDialog = false
            }
        )
    }

    if (showPhysicsChemDialog) {
        BookletPhysicsChemDialog(
            onDismiss = { showPhysicsChemDialog = false },
            onInsertSymbol = { el ->
                insertElementOnActivePage(el)
                showPhysicsChemDialog = false
            }
        )
    }

    if (showCropDialog) {
        BookletImagePdfCropDialog(
            onDismiss = { showCropDialog = false },
            onInsertImageElement = { el ->
                insertElementOnActivePage(el)
                showCropDialog = false
            }
        )
    }

    if (showBarcodeDialog) {
        BookletBarcodeDialog(
            onDismiss = { showBarcodeDialog = false },
            onInsert = { el ->
                insertElementOnActivePage(el)
                showBarcodeDialog = false
            }
        )
    }

    if (showTemplatesDialog) {
        BookletTemplatesVaultDialog(
            templates = templatesVault,
            selectedElement = selectedElement,
            onDismiss = { showTemplatesDialog = false },
            onApplyTemplate = { tpl ->
                tpl.elements.forEach { el ->
                    insertElementOnActivePage(el)
                }
                showTemplatesDialog = false
            },
            onCreateCustomFromSelected = { name, cat ->
                val sel = selectedElement ?: return@BookletTemplatesVaultDialog
                val newTpl = BookletTemplateItem(
                    name = name,
                    categoryTitle = cat,
                    isBuiltIn = false,
                    accentColorHex = sel.textColorHex.takeIf { ((it ushr 24) and 0xFF) > 0 } ?: 0xFF1E3A8AL,
                    headerBgHex = sel.bgColorHex.takeIf { ((it ushr 24) and 0xFF) > 0 } ?: 0xFFDBEAFEL,
                    cornerRadiusDp = sel.cornerRadiusDp,
                    borderWidthDp = sel.borderWidthDp,
                    elements = listOf(sel)
                )
                templatesVault = templatesVault + newTpl
                repo.saveCustomTemplatesLocal(templatesVault)
                currentUser?.uid?.let { uid -> scope.launch { repo.syncTemplateToCloud(uid, newTpl) } }
            },
            onDeleteCustomTemplate = { tpl ->
                templatesVault = templatesVault.filterNot { it.id == tpl.id }
                repo.saveCustomTemplatesLocal(templatesVault)
                currentUser?.uid?.let { uid -> scope.launch { repo.deleteTemplateFromCloud(uid, tpl.id) } }
            }
        )
    }

    if (showLayersDialog) {
        BookletLayersDialog(
            elements = activePage.elements,
            onDismiss = { showLayersDialog = false },
            onUpdateElements = { els -> updateActivePage { pg -> pg.copy(elements = els) } },
            onSelectElement = { selectedElementId = it }
        )
    }

    if (showIdentityDialog) {
        BookletIdentityAndPageSettingsDialog(
            project = activeProject,
            currentPage = activePage,
            onDismiss = { showIdentityDialog = false },
            onApply = { updatedProj, updatedPage ->
                updateActiveProject {
                    updatedProj.copy(
                        pages = updatedProj.pages.mapIndexed { idx, pg ->
                            if (idx == safePageIndex) updatedPage else pg
                        }
                    )
                }
                showIdentityDialog = false
            }
        )
    }

    if (showSearchDialog) {
        BookletSearchDialog(
            project = activeProject,
            onDismiss = { showSearchDialog = false },
            onJumpToHit = { hit ->
                currentPageIndex = hit.pageIndex.coerceIn(0, activeProject.pages.lastIndex)
                selectedElementId = hit.elementId
            }
        )
    }

    if (showQuickBrowse) {
        BookletQuickBrowseDialog(
            project = activeProject,
            currentPageIndex = safePageIndex,
            onDismiss = { showQuickBrowse = false },
            onSelectPage = { currentPageIndex = it; selectedElementId = null },
            onDuplicatePage = { idx ->
                val src = activeProject.pages[idx]
                val nextNum = (activeProject.pages.maxOfOrNull { it.pageNumber } ?: 0) + 1
                val dup = src.copy(
                    id = UUID.randomUUID().toString(),
                    pageNumber = nextNum,
                    elements = src.elements.map { it.copy(id = UUID.randomUUID().toString()) }
                )
                updateActiveProject { p -> p.copy(pages = p.pages + dup) }
            },
            onDeletePage = { idx ->
                if (activeProject.pages.size > 1) {
                    updateActiveProject { p ->
                        val remaining = p.pages.filterIndexed { i, _ -> i != idx }
                        p.copy(pages = remaining)
                    }
                    currentPageIndex = (safePageIndex).coerceAtMost((activeProject.pages.size - 2).coerceAtLeast(0))
                }
            }
        )
    }

    if (showFocusDialog) {
        BookletFocusToolsDialog(
            allTools = allStudioTools.map { it.id to it.label },
            favoriteIds = activeProject.favoriteToolIds,
            focusEnabled = activeProject.focusModeEnabled,
            onDismiss = { showFocusDialog = false },
            onSave = { en, favs ->
                updateActiveProject { it.copy(focusModeEnabled = en, favoriteToolIds = favs) }
                showFocusDialog = false
            }
        )
    }

    if (showExportDialog) {
        BookletExportDialog(
            project = activeProject,
            onDismiss = { showExportDialog = false },
            onExportPdf = { indices ->
                showExportDialog = false
                scope.launch {
                    val file = withContext(Dispatchers.IO) {
                        BookletVectorAndExportEngine.exportPagesToPdf(context, activeProject, indices)
                    }
                    if (file != null) {
                        BookletVectorAndExportEngine.shareExportedFiles(context, listOf(file), "application/pdf")
                    } else {
                        snackbarHostState.showSnackbar("تعذر إنشاء ملف PDF")
                    }
                }
            },
            onExportImages = { indices ->
                showExportDialog = false
                scope.launch {
                    val files = withContext(Dispatchers.IO) {
                        BookletVectorAndExportEngine.exportPagesToImages(context, activeProject, indices)
                    }
                    if (files.isNotEmpty()) {
                        BookletVectorAndExportEngine.shareExportedFiles(context, files, "image/png")
                    } else {
                        snackbarHostState.showSnackbar("تعذر تصدير الصور")
                    }
                }
            }
        )
    }

    if (showProjectSwitcher) {
        AlertDialog(
            onDismissRequest = { showProjectSwitcher = false },
            title = { Text("ملازمي المحفوظة (${projects.size})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            val fresh = BookletProject(
                                title = "ملزمة جديدة ${projects.size + 1}",
                                subjectName = state.profile.subjectName,
                                gradeTitle = state.profile.preferredGrade.titleAr,
                                teacherName = state.profile.teacherName
                            )
                            projects = listOf(fresh) + projects
                            activeProjectIndex = 0
                            currentPageIndex = 0
                            selectedElementId = null
                            showProjectSwitcher = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("+ إنشاء ملزمة جديدة")
                    }
                    projects.forEachIndexed { idx, p ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (idx == activeProjectIndex) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth().clickable {
                                activeProjectIndex = idx
                                currentPageIndex = 0
                                selectedElementId = null
                                showProjectSwitcher = false
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(p.title, fontWeight = FontWeight.Bold)
                                    Text("${p.pages.size} صفحات • ${p.subjectName}", style = MaterialTheme.typography.labelSmall)
                                }
                                if (projects.size > 1) {
                                    IconButton(onClick = {
                                        val delId = p.id
                                        projects = projects.filterIndexed { i, _ -> i != idx }
                                        activeProjectIndex = 0
                                        currentPageIndex = 0
                                        currentUser?.uid?.let { uid -> scope.launch { repo.deleteProjectFromCloud(uid, delId) } }
                                    }) {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = "حذف")
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showProjectSwitcher = false }) { Text("إغلاق") }
            }
        )
    }
}
