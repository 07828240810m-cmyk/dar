package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.RectF
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.*
import com.example.utils.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID

val bookletStudioColorSwatches: List<Long> = listOf(
    0xFF111827L, 0xFF1E3A8AL, 0xFF0F766EL, 0xFF991B1BL, 0xFFB45309L,
    0xFF7C3AEDL, 0xFF0284C7L, 0xFF16A34AL, 0xFFDB2777L, 0xFF475569L,
    0xFFFFFFFFL, 0xFFEFF6FFL, 0xFFCCFBF1L, 0xFFFEF3C7L, 0xFFFEE2E2L,
    0xFFEDE9FEL, 0x00000000L
)

@Composable
fun ColorSwatchRow(
    selectedHex: Long,
    onSelectHex: (Long) -> Unit,
    allowTransparent: Boolean = true
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        bookletStudioColorSwatches
            .filter { allowTransparent || ((it ushr 24) and 0xFF) > 0 }
            .forEach { hex ->
                val isTransparent = ((hex ushr 24) and 0xFF) == 0L
                val isSel = selectedHex == hex
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(if (isTransparent) Color(0xFFF1F5F9) else Color(hex))
                        .border(
                            width = if (isSel) 2.5.dp else 1.dp,
                            color = if (isSel) MaterialTheme.colorScheme.primary else Color(0xFF94A3B8),
                            shape = CircleShape
                        )
                        .clickable { onSelectHex(hex) },
                    contentAlignment = Alignment.Center
                ) {
                    if (isTransparent) {
                        Icon(Icons.Filled.Block, contentDescription = "شفاف", modifier = Modifier.size(16.dp), tint = Color(0xFF64748B))
                    } else if (isSel) {
                        Icon(
                            Icons.Filled.Check,
                            contentDescription = "محدد",
                            modifier = Modifier.size(15.dp),
                            tint = if (hex == 0xFFFFFFFFL || hex == 0xFFEFF6FFL || hex == 0xFFFEF3C7L) Color.Black else Color.White
                        )
                    }
                }
            }
    }
}

// ==================== 1. Element Properties, Typography (50 Ar + 10 En + Upload), Roles, Highlighter, Move-to-Page ====================

@Composable
fun BookletElementPropertiesDialog(
    element: BookletElement,
    pages: List<BookletPage>,
    currentPageIndex: Int,
    identity: BookletIdentityTemplate,
    onDismiss: () -> Unit,
    onSave: (BookletElement) -> Unit,
    onMoveToPage: (BookletElement, Int) -> Unit,
    onDuplicate: (BookletElement) -> Unit,
    onSaveAsTemplate: (BookletElement) -> Unit,
    onDelete: (String) -> Unit
) {
    val context = LocalContext.current
    var draft by remember(element.id) { mutableStateOf(element) }
    var activeTab by remember { mutableIntStateOf(0) } // 0=Content/Typography, 1=Colors/Highlight, 2=Layout/Move
    var fontLangFilter by remember { mutableIntStateOf(0) } // 0=Arabic(50), 1=English(10), 2=Custom
    var fontQuery by remember { mutableStateOf("") }
    var showEquationInsert by remember { mutableStateOf(false) }
    var customFonts by remember { mutableStateOf(BookletFontCatalog.listCustomFontFiles(context)) }

    val customFontPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val imported = BookletFontCatalog.importCustomFontUri(context, uri, uri.lastPathSegment ?: "font.ttf")
            if (imported != null) {
                customFonts = BookletFontCatalog.listCustomFontFiles(context)
                draft = draft.copy(customFontFileName = imported)
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.90f)
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "خصائص العنصر: ${draft.type.titleAr}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "إغلاق")
                    }
                }

                TabRow(selectedTabIndex = activeTab) {
                    Tab(selected = activeTab == 0, onClick = { activeTab = 0 }, text = { Text("النص والخطوط") })
                    Tab(selected = activeTab == 1, onClick = { activeTab = 1 }, text = { Text("الألوان والتأشير") })
                    Tab(selected = activeTab == 2, onClick = { activeTab = 2 }, text = { Text("التموضع والنقل") })
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    when (activeTab) {
                        0 -> {
                            if (draft.type == BookletElementType.TEXT || draft.type == BookletElementType.EQUATION_BOX) {
                                OutlinedTextField(
                                    value = draft.text,
                                    onValueChange = { draft = draft.copy(text = it) },
                                    label = { Text("محتوى النص أو المعادلة (يدعم x^2 و H_2O)") },
                                    minLines = 3,
                                    maxLines = 6,
                                    modifier = Modifier.fillMaxWidth().testTag("element_text_input")
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilledTonalButton(onClick = { showEquationInsert = true }) {
                                        Icon(Icons.Filled.Functions, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("إدراج معادلة / رمز علمي")
                                    }
                                    FilterChip(
                                        selected = draft.enableKashidaStretch,
                                        onClick = { draft = draft.copy(enableKashidaStretch = !draft.enableKashidaStretch) },
                                        label = { Text("تمديد الحروف (ـ)") }
                                    )
                                }

                                Text("تصنيف المحتوى (تلوين تلقائي ذكي):", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(BookletContentRole.entries) { role ->
                                        val roleColor = when (role) {
                                            BookletContentRole.QUESTION -> identity.questionRoleColorHex
                                            BookletContentRole.ANSWER -> identity.answerRoleColorHex
                                            BookletContentRole.NOTE -> identity.noteRoleColorHex
                                            else -> role.defaultColorHex
                                        }
                                        FilterChip(
                                            selected = draft.role == role,
                                            onClick = {
                                                draft = draft.copy(role = role, textColorHex = roleColor)
                                            },
                                            label = { Text(role.titleAr) }
                                        )
                                    }
                                }
                            } else if (draft.type == BookletElementType.PHYSICS_SYMBOL || draft.type == BookletElementType.CHEM_SYMBOL) {
                                OutlinedTextField(
                                    value = draft.symbolLabel,
                                    onValueChange = { draft = draft.copy(symbolLabel = it) },
                                    label = { Text("تسمية أو قيمة الرمز (مثال: R = 10Ω)") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            } else if (draft.type == BookletElementType.BARCODE_QR) {
                                OutlinedTextField(
                                    value = draft.barcodeValue,
                                    onValueChange = { draft = draft.copy(barcodeValue = it) },
                                    label = { Text("رابط أو نص الباركود / QR") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            // Direction & Alignment
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("المحاذاة والاتجاه:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    ExamTextAlign.entries.forEach { al ->
                                        FilterChip(
                                            selected = draft.align == al,
                                            onClick = { draft = draft.copy(align = al) },
                                            label = { Text(al.titleAr) }
                                        )
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                BookletTextDir.entries.forEach { d ->
                                    FilterChip(
                                        selected = draft.textDir == d,
                                        onClick = { draft = draft.copy(textDir = d) },
                                        label = { Text(d.titleAr) }
                                    )
                                }
                            }

                            // Font size, weight, letter & line spacing
                            Text("حجم الخط: ${draft.fontSizeSp.toInt()} | السماكة: ${draft.fontWeightLevel}", fontWeight = FontWeight.SemiBold)
                            Slider(
                                value = draft.fontSizeSp,
                                onValueChange = { draft = draft.copy(fontSizeSp = it) },
                                valueRange = 9f..36f
                            )
                            Slider(
                                value = draft.fontWeightLevel.toFloat(),
                                onValueChange = { draft = draft.copy(fontWeightLevel = ((it / 100f).toInt() * 100).coerceIn(300, 900)) },
                                valueRange = 300f..900f,
                                steps = 5
                            )
                            Text("تباعد السطور (${String.format("%.1f", draft.lineHeightMult)}) وتباعد الأحرف (${String.format("%.1f", draft.letterSpacingSp)})")
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Slider(
                                    value = draft.lineHeightMult,
                                    onValueChange = { draft = draft.copy(lineHeightMult = it) },
                                    valueRange = 1.0f..2.2f,
                                    modifier = Modifier.weight(1f)
                                )
                                Slider(
                                    value = draft.letterSpacingSp,
                                    onValueChange = { draft = draft.copy(letterSpacingSp = it) },
                                    valueRange = 0f..5f,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            // 50 Arabic + 10 English + Custom Uploaded Fonts
                            HorizontalDivider()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("الخطوط (50 عربي + 10 إنكليزي)", fontWeight = FontWeight.Bold)
                                TextButton(onClick = {
                                    customFontPicker.launch(arrayOf("font/ttf", "font/otf", "application/octet-stream", "*/*"))
                                }) {
                                    Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("رفع خط TTF/OTF")
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilterChip(selected = fontLangFilter == 0, onClick = { fontLangFilter = 0 }, label = { Text("عربي (${BookletFontCatalog.arabicFonts.size})") })
                                FilterChip(selected = fontLangFilter == 1, onClick = { fontLangFilter = 1 }, label = { Text("إنكليزي (${BookletFontCatalog.englishFonts.size})") })
                                FilterChip(selected = fontLangFilter == 2, onClick = { fontLangFilter = 2 }, label = { Text("مرفوعة (${customFonts.size})") })
                            }
                            OutlinedTextField(
                                value = fontQuery,
                                onValueChange = { fontQuery = it },
                                label = { Text("ابحث عن خط (مثل: المراعي، القاهرة، تجوال...)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            if (fontLangFilter == 2) {
                                if (customFonts.isEmpty()) {
                                    Text("لم يتم رفع خطوط مخصصة بعد.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                } else {
                                    customFonts.forEach { file ->
                                        val selected = draft.customFontFileName == file.name
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { draft = draft.copy(customFontFileName = file.name) }
                                        ) {
                                            Text(file.name, modifier = Modifier.padding(10.dp), fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            } else {
                                val pool = if (fontLangFilter == 0) BookletFontCatalog.arabicFonts else BookletFontCatalog.englishFonts
                                val filtered = pool.filter { fontQuery.isBlank() || it.displayName.contains(fontQuery, ignoreCase = true) }
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    filtered.forEach { entry ->
                                        val isSel = draft.customFontFileName.isBlank() && draft.fontId == entry.id
                                        val ff = BookletFontCatalog.resolveComposeFontFamily(context, entry.id, "", entry.defaultWeight)
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (isSel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                            border = if (isSel) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    draft = draft.copy(
                                                        fontId = entry.id,
                                                        customFontFileName = "",
                                                        fontWeightLevel = entry.defaultWeight
                                                    )
                                                }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = entry.displayName,
                                                    fontFamily = ff,
                                                    fontWeight = BookletFontCatalog.composeWeightFromLevel(entry.defaultWeight),
                                                    fontSize = 14.sp,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Text(entry.weightLabelAr, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        1 -> {
                            Text("لون النص / الرمز:", fontWeight = FontWeight.Bold)
                            ColorSwatchRow(
                                selectedHex = if (draft.type == BookletElementType.SHAPE || draft.type == BookletElementType.PHYSICS_SYMBOL || draft.type == BookletElementType.CHEM_SYMBOL) draft.strokeColorHex else draft.textColorHex,
                                onSelectHex = { hex ->
                                    draft = if (draft.type == BookletElementType.SHAPE || draft.type == BookletElementType.PHYSICS_SYMBOL || draft.type == BookletElementType.CHEM_SYMBOL) {
                                        draft.copy(strokeColorHex = hex)
                                    } else {
                                        draft.copy(textColorHex = hex)
                                    }
                                },
                                allowTransparent = false
                            )

                            Text("لون خلفية المربع / التعبئة:", fontWeight = FontWeight.Bold)
                            ColorSwatchRow(
                                selectedHex = if (draft.type == BookletElementType.SHAPE) draft.fillColorHex else draft.bgColorHex,
                                onSelectHex = { hex ->
                                    draft = if (draft.type == BookletElementType.SHAPE) {
                                        draft.copy(fillColorHex = hex)
                                    } else {
                                        draft.copy(bgColorHex = hex)
                                    }
                                }
                            )

                            Text("لون الإطار والحدود:", fontWeight = FontWeight.Bold)
                            ColorSwatchRow(
                                selectedHex = draft.borderColorHex,
                                onSelectHex = { hex ->
                                    val bw = if (((hex ushr 24) and 0xFF) > 0 && draft.borderWidthDp == 0f) 1.5f else draft.borderWidthDp
                                    draft = draft.copy(borderColorHex = hex, borderWidthDp = bw)
                                }
                            )

                            Text("انحناء الزوايا (من حاد إلى دائري): ${draft.cornerRadiusDp.toInt()} dp")
                            Slider(
                                value = draft.cornerRadiusDp,
                                onValueChange = { draft = draft.copy(cornerRadiusDp = it) },
                                valueRange = 0f..36f
                            )

                            Text("الشفافية (Opacity): ${(draft.opacity * 100).toInt()}%")
                            Slider(
                                value = draft.opacity,
                                onValueChange = { draft = draft.copy(opacity = it) },
                                valueRange = 0.15f..1f
                            )

                            HorizontalDivider()
                            Text("قلم التأشير (Highlighter) على السطر أو الكلمات:", fontWeight = FontWeight.Bold)
                            ColorSwatchRow(
                                selectedHex = draft.highlightColorHex,
                                onSelectHex = { hex -> draft = draft.copy(highlightColorHex = hex) }
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = draft.highlightFullLine,
                                    onClick = { draft = draft.copy(highlightFullLine = true) },
                                    label = { Text("تأشير كامل السطر") }
                                )
                                FilterChip(
                                    selected = !draft.highlightFullLine,
                                    onClick = { draft = draft.copy(highlightFullLine = false) },
                                    label = { Text("تأشير كلمات محددة") }
                                )
                            }
                            if (!draft.highlightFullLine && draft.text.isNotEmpty()) {
                                val maxLen = draft.text.length.toFloat().coerceAtLeast(1f)
                                Text("نطاق التأشير من حرف ${draft.highlightStartIdx} إلى ${draft.highlightEndIdx}:")
                                Slider(
                                    value = draft.highlightStartIdx.toFloat().coerceIn(0f, maxLen),
                                    onValueChange = { v ->
                                        val s = v.toInt()
                                        draft = draft.copy(highlightStartIdx = s, highlightEndIdx = maxOf(s + 1, draft.highlightEndIdx))
                                    },
                                    valueRange = 0f..maxLen
                                )
                                Slider(
                                    value = draft.highlightEndIdx.toFloat().coerceIn(0f, maxLen),
                                    onValueChange = { v ->
                                        draft = draft.copy(highlightEndIdx = maxOf(draft.highlightStartIdx, v.toInt()))
                                    },
                                    valueRange = 0f..maxLen
                                )
                            }
                        }

                        2 -> {
                            OutlinedTextField(
                                value = draft.layerName,
                                onValueChange = { draft = draft.copy(layerName = it) },
                                label = { Text("اسم الطبقة") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text("الدوران: ${draft.rotationDeg.toInt()}°")
                            Slider(
                                value = draft.rotationDeg,
                                onValueChange = { draft = draft.copy(rotationDeg = it) },
                                valueRange = -180f..180f
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = draft.locked,
                                    onClick = { draft = draft.copy(locked = !draft.locked) },
                                    label = { Text(if (draft.locked) "مقفل (محمي)" else "قفل العنصر") },
                                    leadingIcon = { Icon(if (draft.locked) Icons.Filled.Lock else Icons.Filled.LockOpen, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                )
                                FilterChip(
                                    selected = draft.wrapTextAround,
                                    onClick = { draft = draft.copy(wrapTextAround = !draft.wrapTextAround) },
                                    label = { Text("التفاف النص حوله") },
                                    leadingIcon = { Icon(Icons.Filled.WrapText, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                )
                            }

                            HorizontalDivider()
                            Text("نقل العنصر أو النص إلى صفحة أخرى:", fontWeight = FontWeight.Bold)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                itemsIndexed(pages) { idx, pg ->
                                    val isCurrent = idx == currentPageIndex
                                    FilledTonalButton(
                                        onClick = {
                                            if (!isCurrent) {
                                                onMoveToPage(draft, idx)
                                            }
                                        },
                                        enabled = !isCurrent,
                                        modifier = Modifier.testTag("move_element_to_page_$idx")
                                    ) {
                                        Text(if (isCurrent) "الحالية (${pg.pageNumber})" else "صفحة ${pg.pageNumber}")
                                    }
                                }
                            }

                            HorizontalDivider()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onDuplicate(draft) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("تكرار")
                                }
                                OutlinedButton(
                                    onClick = { onSaveAsTemplate(draft) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Filled.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("حفظ كقالب")
                                }
                                Button(
                                    onClick = { onDelete(draft.id) },
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("حذف")
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("إلغاء")
                    }
                    Button(
                        onClick = { onSave(draft) },
                        modifier = Modifier.weight(1f).testTag("save_element_props_btn")
                    ) {
                        Text("تطبيق وحفظ")
                    }
                }
            }
        }
    }

    if (showEquationInsert) {
        BookletEquationBuilderDialog(
            initialText = draft.text,
            onDismiss = { showEquationInsert = false },
            onConfirmEquation = { updated ->
                draft = draft.copy(text = updated)
                showEquationInsert = false
            }
        )
    }
}

// ==================== 2. Scientific Equation Builder ====================

@Composable
fun BookletEquationBuilderDialog(
    initialText: String = "",
    onDismiss: () -> Unit,
    onConfirmEquation: (String) -> Unit
) {
    var rawText by remember { mutableStateOf(initialText) }
    var selectedCatIdx by remember { mutableIntStateOf(0) }
    val cats = EquationCatalog.categories

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("محرر المعادلات والرموز العلمية", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = rawText,
                    onValueChange = { rawText = it },
                    label = { Text("اكتب أو كوّن المعادلة (مثال: x^2 + \\sqrt{y})") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("equation_builder_input")
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "المعاينة: ${EquationCatalog.formatScientificInline(rawText)}",
                        modifier = Modifier.padding(10.dp),
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }

                ScrollableTabRow(selectedTabIndex = selectedCatIdx, edgePadding = 4.dp) {
                    cats.forEachIndexed { idx, cat ->
                        Tab(
                            selected = selectedCatIdx == idx,
                            onClick = { selectedCatIdx = idx },
                            text = { Text(cat.titleAr, maxLines = 1) }
                        )
                    }
                }

                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier.heightIn(max = 220.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(cats[selectedCatIdx].items) { item ->
                        FilledTonalButton(
                            onClick = { rawText += item.insertText },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                        ) {
                            Text(item.label, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 12.sp)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("إلغاء")
                    }
                    Button(
                        onClick = { onConfirmEquation(EquationCatalog.formatScientificInline(rawText)) },
                        modifier = Modifier.weight(1f).testTag("confirm_equation_btn")
                    ) {
                        Text("إدراج المعادلة")
                    }
                }
            }
        }
    }
}

// ==================== 3. Shapes + Smart Drawing Whiteboard ====================

@Composable
fun BookletShapesAndSmartInkDialog(
    onDismiss: () -> Unit,
    onInsertElement: (BookletElement) -> Unit
) {
    var tabIndex by remember { mutableIntStateOf(0) } // 0=Shapes, 1=Smart Drawing Whiteboard
    var selectedShape by remember { mutableStateOf(BookletShapeKind.ROUNDED_RECT) }
    var cornerRadius by remember { mutableFloatStateOf(12f) }
    var strokeHex by remember { mutableLongStateOf(0xFF1E3A8AL) }
    var fillHex by remember { mutableLongStateOf(0x1A1E3A8AL) }

    // Smart Whiteboard state
    val strokePoints = remember { mutableStateListOf<Pair<Float, Float>>() }
    var boardSize by remember { mutableStateOf(IntSize(600, 420)) }
    var lastRecognized by remember { mutableStateOf<SmartRecognizedShape?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth(0.94f)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("الأشكال الهندسية والرسام الذكي", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "إغلاق") }
                }

                TabRow(selectedTabIndex = tabIndex) {
                    Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text("مكتبة الأشكال") })
                    Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text("سبورة الرسام الذكي") })
                }

                if (tabIndex == 0) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        modifier = Modifier.height(220.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(BookletShapeKind.entries) { kind ->
                            val isSel = selectedShape == kind
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                border = if (isSel) BorderStroke(1.8.dp, MaterialTheme.colorScheme.primary) else null,
                                modifier = Modifier.clickable { selectedShape = kind }
                            ) {
                                Text(
                                    text = kind.titleAr,
                                    modifier = Modifier.padding(10.dp),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                    Text("درجة الانحناء: ${cornerRadius.toInt()} dp")
                    Slider(value = cornerRadius, onValueChange = { cornerRadius = it }, valueRange = 0f..40f)
                    Text("لون الإطار:", fontWeight = FontWeight.Bold)
                    ColorSwatchRow(selectedHex = strokeHex, onSelectHex = { strokeHex = it }, allowTransparent = false)
                    Text("لون التعبئة:", fontWeight = FontWeight.Bold)
                    ColorSwatchRow(selectedHex = fillHex, onSelectHex = { fillHex = it })

                    Button(
                        onClick = {
                            onInsertElement(
                                BookletElement(
                                    type = BookletElementType.SHAPE,
                                    layerName = selectedShape.titleAr,
                                    xPt = 160f,
                                    yPt = 240f,
                                    wPt = 220f,
                                    hPt = 130f,
                                    shapeKind = selectedShape,
                                    cornerRadiusDp = cornerRadius,
                                    strokeColorHex = strokeHex,
                                    fillColorHex = fillHex
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth().testTag("insert_shape_confirm_btn")
                    ) {
                        Text("إدراج الشكل في الصفحة")
                    }
                } else {
                    Text(
                        "ارسم بإصبعك دائرة أو مثلثاً أو مربعاً أو سهماً أو خطاً وسيتعرف عليه الرسام الذكي ويحوله لشكل إلكتروني دقيق:",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White,
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(230.dp)
                            .onSizeChanged { boardSize = it }
                            .pointerInput(Unit) {
                                detectDragGestures(
                                    onDragStart = { start ->
                                        strokePoints.clear()
                                        strokePoints.add(start.x to start.y)
                                        lastRecognized = null
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        strokePoints.add(change.position.x to change.position.y)
                                    },
                                    onDragEnd = {
                                        lastRecognized = SmartShapeRecognizer.recognizeStroke(
                                            strokePoints.toList(),
                                            boardSize.width.toFloat().coerceAtLeast(1f),
                                            boardSize.height.toFloat().coerceAtLeast(1f)
                                        )
                                    }
                                )
                            }
                            .testTag("smart_drawing_canvas")
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            if (strokePoints.size >= 2) {
                                val p = Path().apply {
                                    moveTo(strokePoints.first().first, strokePoints.first().second)
                                    for (i in 1 until strokePoints.size) {
                                        lineTo(strokePoints[i].first, strokePoints[i].second)
                                    }
                                }
                                drawPath(
                                    p,
                                    color = Color(strokeHex),
                                    style = Stroke(width = 5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                )
                            }
                        }
                    }

                    lastRecognized?.let { rec ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("الشكل المكتشف: ${rec.labelAr}", fontWeight = FontWeight.Bold)
                                Icon(Icons.Filled.AutoFixHigh, contentDescription = null)
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                strokePoints.clear()
                                lastRecognized = null
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("مسح السبورة")
                        }
                        Button(
                            enabled = lastRecognized != null,
                            onClick = {
                                val rec = lastRecognized ?: return@Button
                                onInsertElement(
                                    BookletElement(
                                        type = BookletElementType.SHAPE,
                                        layerName = rec.labelAr,
                                        xPt = rec.xPt,
                                        yPt = rec.yPt,
                                        wPt = rec.wPt,
                                        hPt = rec.hPt,
                                        shapeKind = rec.shapeKind,
                                        strokeColorHex = strokeHex,
                                        fillColorHex = 0x141E3A8AL,
                                        normalizedPathPoints = rec.normalizedPath
                                    )
                                )
                            },
                            modifier = Modifier.weight(1f).testTag("insert_smart_shape_btn")
                        ) {
                            Text("تحويل وإدراج")
                        }
                    }
                }
            }
        }
    }
}

// ==================== 4. Physics (16) & Chemistry (14) Vector Libraries ====================

@Composable
fun BookletPhysicsChemDialog(
    onDismiss: () -> Unit,
    onInsertSymbol: (BookletElement) -> Unit
) {
    var tab by remember { mutableIntStateOf(0) } // 0=Physics, 1=Chemistry
    var labelText by remember { mutableStateOf("") }
    var colorHex by remember { mutableLongStateOf(0xFF1E3A8AL) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth(0.94f).fillMaxHeight(0.84f)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("مكتبة رموز الفيزياء والكيمياء", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "إغلاق") }
                }

                TabRow(selectedTabIndex = tab) {
                    Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("الفيزياء (${PhysicsSymbolKind.entries.size})") })
                    Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("الكيمياء (${ChemSymbolKind.entries.size})") })
                }

                OutlinedTextField(
                    value = labelText,
                    onValueChange = { labelText = it },
                    label = { Text("نص/قيمة اختيارية تحت الرمز (مثال: R = 4Ω أو ΔH)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                ColorSwatchRow(selectedHex = colorHex, onSelectHex = { colorHex = it }, allowTransparent = false)

                if (tab == 0) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(PhysicsSymbolKind.entries) { kind ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.clickable {
                                    onInsertSymbol(
                                        BookletElement(
                                            type = BookletElementType.PHYSICS_SYMBOL,
                                            layerName = kind.titleAr,
                                            xPt = 200f, yPt = 220f, wPt = 130f, hPt = 95f,
                                            physicsSymbol = kind,
                                            strokeColorHex = colorHex,
                                            symbolLabel = labelText.ifBlank { kind.unitHint }
                                        )
                                    )
                                }
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Canvas(modifier = Modifier.size(96.dp, 54.dp)) {
                                        drawIntoCanvas { c ->
                                            BookletVectorAndExportEngine.drawPhysicsSymbolVector(
                                                c.nativeCanvas, kind, RectF(0f, 0f, size.width, size.height),
                                                colorHex.toInt(), kind.unitHint, 1.3f
                                            )
                                        }
                                    }
                                    Text(kind.titleAr, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A), textAlign = TextAlign.Center)
                                }
                            }
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(ChemSymbolKind.entries) { kind ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.clickable {
                                    onInsertSymbol(
                                        BookletElement(
                                            type = BookletElementType.CHEM_SYMBOL,
                                            layerName = kind.titleAr,
                                            xPt = 200f, yPt = 220f, wPt = 125f, hPt = 95f,
                                            chemSymbol = kind,
                                            strokeColorHex = colorHex,
                                            symbolLabel = labelText
                                        )
                                    )
                                }
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Canvas(modifier = Modifier.size(96.dp, 54.dp)) {
                                        drawIntoCanvas { c ->
                                            BookletVectorAndExportEngine.drawChemSymbolVector(
                                                c.nativeCanvas, kind, RectF(0f, 0f, size.width, size.height),
                                                colorHex.toInt(), "", 1.3f
                                            )
                                        }
                                    }
                                    Text(kind.titleAr, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A), textAlign = TextAlign.Center)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==================== 5. Image / Multi-Page PDF Cropper + Background Cleaner ====================

@Composable
fun BookletImagePdfCropDialog(
    onDismiss: () -> Unit,
    onInsertImageElement: (BookletElement) -> Unit
) {
    val context = LocalContext.current
    var sourceBmp by remember { mutableStateOf<Bitmap?>(null) }
    var pdfUri by remember { mutableStateOf<Uri?>(null) }
    var pdfPageCount by remember { mutableIntStateOf(0) }
    var pdfPageIndex by remember { mutableIntStateOf(0) }

    var leftFrac by remember { mutableFloatStateOf(0.05f) }
    var topFrac by remember { mutableFloatStateOf(0.05f) }
    var rightFrac by remember { mutableFloatStateOf(0.95f) }
    var bottomFrac by remember { mutableFloatStateOf(0.95f) }
    var cleanBg by remember { mutableStateOf(false) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pdfUri = null
            pdfPageCount = 0
            sourceBmp = OcrAndImportHelper.decodeBitmapFromUri(context, uri, 1600)
        }
    }

    val pdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pdfUri = uri
            pdfPageIndex = 0
            pdfPageCount = BookletImageAndPdfHelper.getPdfPageCount(context, uri)
            sourceBmp = BookletImageAndPdfHelper.renderPdfPageBitmap(context, uri, 0)
        }
    }

    LaunchedEffect(pdfUri, pdfPageIndex) {
        val u = pdfUri ?: return@LaunchedEffect
        sourceBmp = withContext(Dispatchers.IO) {
            BookletImageAndPdfHelper.renderPdfPageBitmap(context, u, pdfPageIndex)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth(0.95f).fillMaxHeight(0.90f)
        ) {
            Column(
                modifier = Modifier.padding(14.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("استقطاع من صورة أو PDF وتنظيف الخلفية", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "إغلاق") }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    FilledTonalButton(
                        onClick = { imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.weight(1f).testTag("pick_image_for_crop_btn")
                    ) {
                        Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("اختيار صورة")
                    }
                    FilledTonalButton(
                        onClick = { pdfPicker.launch(arrayOf("application/pdf")) },
                        modifier = Modifier.weight(1f).testTag("pick_pdf_for_crop_btn")
                    ) {
                        Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("قص من ملف PDF")
                    }
                }

                if (pdfPageCount > 1) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { if (pdfPageIndex > 0) pdfPageIndex-- }, enabled = pdfPageIndex > 0) {
                            Icon(Icons.Filled.ChevronRight, contentDescription = "السابقة")
                        }
                        Text("صفحة PDF: ${pdfPageIndex + 1} / $pdfPageCount", fontWeight = FontWeight.Bold)
                        IconButton(onClick = { if (pdfPageIndex < pdfPageCount - 1) pdfPageIndex++ }, enabled = pdfPageIndex < pdfPageCount - 1) {
                            Icon(Icons.Filled.ChevronLeft, contentDescription = "التالية")
                        }
                    }
                }

                val bmp = sourceBmp
                if (bmp != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(250.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFF1F5F9))
                    ) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "معاينة الصورة للاستقطاع",
                            contentScale = ContentScale.FillBounds,
                            modifier = Modifier.fillMaxSize()
                        )
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val l = leftFrac * size.width
                            val t = topFrac * size.height
                            val r = rightFrac * size.width
                            val b = bottomFrac * size.height
                            drawRect(
                                color = Color(0xFF2563EB),
                                topLeft = Offset(l, t),
                                size = Size((r - l).coerceAtLeast(4f), (b - t).coerceAtLeast(4f)),
                                style = Stroke(width = 4f)
                            )
                        }
                    }

                    Text("تحديد منطقة القص (يسار / يمين / أعلى / أسفل):", fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Slider(value = leftFrac, onValueChange = { leftFrac = it.coerceAtMost(rightFrac - 0.08f) }, valueRange = 0f..0.85f, modifier = Modifier.weight(1f))
                        Slider(value = rightFrac, onValueChange = { rightFrac = it.coerceAtLeast(leftFrac + 0.08f) }, valueRange = 0.15f..1f, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Slider(value = topFrac, onValueChange = { topFrac = it.coerceAtMost(bottomFrac - 0.08f) }, valueRange = 0f..0.85f, modifier = Modifier.weight(1f))
                        Slider(value = bottomFrac, onValueChange = { bottomFrac = it.coerceAtLeast(topFrac + 0.08f) }, valueRange = 0.15f..1f, modifier = Modifier.weight(1f))
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("تنظيف وتبييض خلفية الورق لإزالة الظل:", fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        Switch(checked = cleanBg, onCheckedChange = { cleanBg = it })
                    }

                    Button(
                        onClick = {
                            val cropped = BookletImageAndPdfHelper.cropBitmapNormalized(bmp, leftFrac, topFrac, rightFrac, bottomFrac)
                            val processed = if (cleanBg) BookletImageAndPdfHelper.cleanPaperBackground(cropped) else cropped
                            val (fileName, b64) = BookletImageAndPdfHelper.saveBitmapAsMediaFile(context, processed, "crop")
                            val aspect = processed.height.toFloat() / processed.width.coerceAtLeast(1)
                            val targetW = 280f
                            val targetH = (targetW * aspect).coerceIn(70f, 420f)
                            onInsertImageElement(
                                BookletElement(
                                    type = BookletElementType.IMAGE,
                                    layerName = "صورة مستقطعة",
                                    xPt = 140f, yPt = 170f, wPt = targetW, hPt = targetH,
                                    imageFileName = fileName,
                                    imageBase64Small = b64
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth().testTag("confirm_crop_insert_btn")
                    ) {
                        Text("قص وإدراج الصورة في الملزمة")
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth().height(120.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("اختر صورة من المعرض أو ملف PDF لاقتطاع شكل أو رسم توضيحي")
                        }
                    }
                }
            }
        }
    }
}

// ==================== 6. Table Editor (Equations inside Cells) & Mind Map Editor ====================

@Composable
fun BookletTableEditorDialog(
    element: BookletElement,
    onDismiss: () -> Unit,
    onSave: (BookletElement) -> Unit
) {
    var rows by remember(element.id) { mutableStateOf(element.tableRows.map { it.toMutableList() }.toMutableList()) }
    var headerBg by remember(element.id) { mutableLongStateOf(element.tableHeaderBgHex) }
    var editingCellForEq by remember { mutableStateOf<Pair<Int, Int>?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth(0.95f).fillMaxHeight(0.86f)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("محرر الجداول (يدعم المعادلات داخل الخلايا)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "إغلاق") }
                }

                ColorSwatchRow(selectedHex = headerBg, onSelectHex = { headerBg = it }, allowTransparent = false)

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilledTonalButton(onClick = {
                        val cols = rows.firstOrNull()?.size ?: 3
                        rows = (rows + listOf(MutableList(cols) { "خلية" })).toMutableList()
                    }) { Text("+ صف") }
                    FilledTonalButton(onClick = {
                        rows = rows.map { (it + "عمود").toMutableList() }.toMutableList()
                    }) { Text("+ عمود") }
                    if (rows.size > 2) {
                        OutlinedButton(onClick = { rows = rows.dropLast(1).toMutableList() }) { Text("- صف") }
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    itemsIndexed(rows) { rIdx, row ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        ) {
                            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(if (rIdx == 0) "صف الترويسة" else "صف $rIdx", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                row.forEachIndexed { cIdx, cellVal ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = cellVal,
                                            onValueChange = { nv ->
                                                val copy = rows.map { it.toMutableList() }.toMutableList()
                                                copy[rIdx][cIdx] = nv
                                                rows = copy
                                            },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(onClick = { editingCellForEq = rIdx to cIdx }) {
                                            Icon(Icons.Filled.Functions, contentDescription = "إدراج معادلة في الخلية", tint = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("إلغاء") }
                    Button(
                        onClick = {
                            onSave(
                                element.copy(
                                    tableRows = rows.map { it.toList() },
                                    tableHeaderBgHex = headerBg
                                )
                            )
                        },
                        modifier = Modifier.weight(1f).testTag("save_table_btn")
                    ) { Text("حفظ الجدول") }
                }
            }
        }
    }

    editingCellForEq?.let { (rIdx, cIdx) ->
        BookletEquationBuilderDialog(
            initialText = rows.getOrNull(rIdx)?.getOrNull(cIdx).orEmpty(),
            onDismiss = { editingCellForEq = null },
            onConfirmEquation = { eq ->
                val copy = rows.map { it.toMutableList() }.toMutableList()
                copy[rIdx][cIdx] = eq
                rows = copy
                editingCellForEq = null
            }
        )
    }
}

@Composable
fun BookletMindMapEditorDialog(
    element: BookletElement,
    onDismiss: () -> Unit,
    onSave: (BookletElement) -> Unit
) {
    var nodes by remember(element.id) { mutableStateOf(element.mindMapNodes) }
    val rootId = nodes.firstOrNull { it.parentId == null }?.id ?: nodes.firstOrNull()?.id

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("محرر الخريطة الذهنية", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                FilledTonalButton(onClick = {
                    if (rootId != null) {
                        val angleCount = nodes.count { it.parentId != null }
                        val x = if (angleCount % 2 == 0) 0.2f else 0.8f
                        val y = (0.18f + (angleCount / 2) * 0.25f).coerceIn(0.15f, 0.88f)
                        nodes = nodes + MindMapNodeData(
                            id = UUID.randomUUID().toString(),
                            parentId = rootId,
                            text = "فرع جديد ${angleCount + 1}",
                            colorHex = bookletStudioColorSwatches[(angleCount + 1) % 8],
                            xNorm = x,
                            yNorm = y
                        )
                    }
                }) {
                    Text("+ إضافة تفرع جديد")
                }

                LazyColumn(
                    modifier = Modifier.heightIn(max = 310.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    itemsIndexed(nodes) { idx, node ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedTextField(
                                value = node.text,
                                onValueChange = { txt ->
                                    nodes = nodes.mapIndexed { i, n -> if (i == idx) n.copy(text = txt) else n }
                                },
                                label = { Text(if (node.parentId == null) "الفكرة الرئيسية" else "فرع") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            if (node.parentId != null) {
                                IconButton(onClick = { nodes = nodes.filterNot { it.id == node.id } }) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "حذف فرع")
                                }
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("إلغاء") }
                    Button(
                        onClick = { onSave(element.copy(mindMapNodes = nodes)) },
                        modifier = Modifier.weight(1f).testTag("save_mindmap_btn")
                    ) { Text("حفظ الخريطة") }
                }
            }
        }
    }
}

// ==================== 7. Barcode & QR Generator ====================

@Composable
fun BookletBarcodeDialog(
    onDismiss: () -> Unit,
    onInsert: (BookletElement) -> Unit
) {
    var valueText by remember { mutableStateOf("https://rafiq.teacher/lesson1") }
    var isQr by remember { mutableStateOf(true) }
    val previewBmp = remember(valueText, isQr) {
        BookletImageAndPdfHelper.generateBarcodeBitmap(valueText, isQr)
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("إنشاء باركود أو رمز QR", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = isQr, onClick = { isQr = true }, label = { Text("رمز QR مربع") })
                    FilterChip(selected = !isQr, onClick = { isQr = false }, label = { Text("باركود أفقي") })
                }
                OutlinedTextField(
                    value = valueText,
                    onValueChange = { valueText = it },
                    label = { Text("الرابط أو النص") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (previewBmp != null) {
                    Image(
                        bitmap = previewBmp.asImageBitmap(),
                        contentDescription = "معاينة الرمز",
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .height(if (isQr) 130.dp else 74.dp)
                            .width(if (isQr) 130.dp else 220.dp)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("إلغاء") }
                    Button(
                        onClick = {
                            onInsert(
                                BookletElement(
                                    type = BookletElementType.BARCODE_QR,
                                    layerName = if (isQr) "رمز QR" else "باركود",
                                    xPt = 220f, yPt = 320f,
                                    wPt = if (isQr) 115f else 220f,
                                    hPt = if (isQr) 115f else 74f,
                                    barcodeValue = valueText,
                                    isQr = isQr
                                )
                            )
                        },
                        modifier = Modifier.weight(1f).testTag("insert_barcode_confirm_btn")
                    ) { Text("إدراج") }
                }
            }
        }
    }
}

// ==================== 8. Templates Vault (Built-in + Reusable Custom Cloud Synced) ====================

@Composable
fun BookletTemplatesVaultDialog(
    templates: List<BookletTemplateItem>,
    selectedElement: BookletElement?,
    onDismiss: () -> Unit,
    onApplyTemplate: (BookletTemplateItem) -> Unit,
    onCreateCustomFromSelected: (String, String) -> Unit,
    onDeleteCustomTemplate: (BookletTemplateItem) -> Unit
) {
    var newName by remember { mutableStateOf("") }
    var newCat by remember { mutableStateOf("قوالبي") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth(0.94f).fillMaxHeight(0.84f)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("خزينة القوالب الجاهزة والمخصصة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "إغلاق") }
                }

                if (selectedElement != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("حفظ العنصر المحدد كقالب متكرر (بالمزامنة السحابية):", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedTextField(
                                    value = newName,
                                    onValueChange = { newName = it },
                                    label = { Text("اسم القالب") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1.4f)
                                )
                                OutlinedTextField(
                                    value = newCat,
                                    onValueChange = { newCat = it },
                                    label = { Text("التصنيف") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Button(
                                onClick = {
                                    if (newName.isNotBlank()) {
                                        onCreateCustomFromSelected(newName.trim(), newCat.trim().ifBlank { "قوالبي" })
                                        newName = ""
                                    }
                                },
                                enabled = newName.isNotBlank(),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("حفظ القالب في الخزينة")
                            }
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(templates, key = { it.id }) { tpl ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(tpl.headerBgHex).copy(alpha = 0.45f),
                            border = BorderStroke(1.2.dp, Color(tpl.accentColorHex)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(tpl.name, fontWeight = FontWeight.Bold, color = Color(tpl.accentColorHex))
                                    Text("${tpl.categoryTitle} • ${tpl.elements.size} عناصر", style = MaterialTheme.typography.labelSmall)
                                }
                                if (!tpl.isBuiltIn) {
                                    IconButton(onClick = { onDeleteCustomTemplate(tpl) }) {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = "حذف القالب")
                                    }
                                }
                                Button(onClick = { onApplyTemplate(tpl) }) {
                                    Text("إدراج")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==================== 9. Layers Manager Dialog ====================

@Composable
fun BookletLayersDialog(
    elements: List<BookletElement>,
    onDismiss: () -> Unit,
    onUpdateElements: (List<BookletElement>) -> Unit,
    onSelectElement: (String) -> Unit
) {
    val sorted = remember(elements) { elements.sortedByDescending { it.zIndex } }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("نظام الطبقات (${sorted.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "إغلاق") }
                }

                LazyColumn(
                    modifier = Modifier.heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    itemsIndexed(sorted, key = { _, el -> el.id }) { idx, el ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth().clickable {
                                onSelectElement(el.id)
                                onDismiss()
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        el.layerName.ifBlank { el.type.titleAr },
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text("طبقة ${sorted.size - idx} • ${el.type.titleAr}", style = MaterialTheme.typography.labelSmall)
                                }
                                IconButton(
                                    enabled = idx > 0,
                                    onClick = {
                                        val above = sorted[idx - 1]
                                        val swapped = elements.map { item ->
                                            when (item.id) {
                                                el.id -> item.copy(zIndex = above.zIndex + 1)
                                                else -> item
                                            }
                                        }
                                        onUpdateElements(swapped)
                                    }
                                ) { Icon(Icons.Filled.ArrowUpward, contentDescription = "تقديم للأعلى") }
                                IconButton(
                                    enabled = idx < sorted.lastIndex,
                                    onClick = {
                                        val below = sorted[idx + 1]
                                        val swapped = elements.map { item ->
                                            when (item.id) {
                                                el.id -> item.copy(zIndex = below.zIndex - 1)
                                                else -> item
                                            }
                                        }
                                        onUpdateElements(swapped)
                                    }
                                ) { Icon(Icons.Filled.ArrowDownward, contentDescription = "إرجاع للخلف") }
                                IconButton(onClick = {
                                    onUpdateElements(elements.map { if (it.id == el.id) it.copy(visible = !it.visible) else it })
                                }) {
                                    Icon(if (el.visible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff, contentDescription = "إظهار/إخفاء")
                                }
                                IconButton(onClick = {
                                    onUpdateElements(elements.map { if (it.id == el.id) it.copy(locked = !it.locked) else it })
                                }) {
                                    Icon(if (el.locked) Icons.Filled.Lock else Icons.Filled.LockOpen, contentDescription = "قفل")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==================== 10. Identity, Header/Footer, Odd/Even, 6 Numbering Styles, Frames, Watermark ====================

@Composable
fun BookletIdentityAndPageSettingsDialog(
    project: BookletProject,
    currentPage: BookletPage,
    onDismiss: () -> Unit,
    onApply: (BookletProject, BookletPage) -> Unit
) {
    val context = LocalContext.current
    var draftProj by remember { mutableStateOf(project) }
    var draftId by remember { mutableStateOf(project.identity) }
    var draftPage by remember { mutableStateOf(currentPage) }

    val customFramePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val bmp = OcrAndImportHelper.decodeBitmapFromUri(context, uri, 1600)
            if (bmp != null) {
                val (fileName, _) = BookletImageAndPdfHelper.saveBitmapAsMediaFile(context, bmp, "frame")
                draftId = draftId.copy(
                    defaultFrameStyle = ExamFrameStyle.CUSTOM_PNG,
                    customFrameFileName = fileName
                )
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth(0.95f).fillMaxHeight(0.90f)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("الهوية، الرأس والتذييل، الترقيم والإطارات", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "إغلاق") }
                }

                Column(
                    modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = draftProj.title,
                        onValueChange = { draftProj = draftProj.copy(title = it) },
                        label = { Text("عنوان الملزمة") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = draftPage.chapterTitle,
                        onValueChange = { draftPage = draftPage.copy(chapterTitle = it) },
                        label = { Text("عنوان الفصل لهذه الصفحة") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("إظهار أدلة المسافات (mm) على الورقة")
                        Switch(
                            checked = draftProj.showDistanceGuides,
                            onCheckedChange = { draftProj = draftProj.copy(showDistanceGuides = it) }
                        )
                    }

                    HorizontalDivider()
                    Text("قالب الرأس والتذييل والصفحات الفردية/الزوجية:", fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = draftId.unifiedHeaderText,
                        onValueChange = { draftId = draftId.copy(unifiedHeaderText = it) },
                        label = { Text("نص رأس الصفحة") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = draftId.unifiedFooterText,
                        onValueChange = { draftId = draftId.copy(unifiedFooterText = it) },
                        label = { Text("نص تذييل الصفحة") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("ألوان مختلفة للصفحة الفردية عن الزوجية")
                        Switch(
                            checked = draftId.useDistinctOddEvenColors,
                            onCheckedChange = { draftId = draftId.copy(useDistinctOddEvenColors = it) }
                        )
                    }
                    if (draftId.useDistinctOddEvenColors) {
                        Text("لون رأس الصفحة الفردية:")
                        ColorSwatchRow(draftId.oddHeaderColorHex, { draftId = draftId.copy(oddHeaderColorHex = it) }, false)
                        Text("لون رأس الصفحة الزوجية:")
                        ColorSwatchRow(draftId.evenHeaderColorHex, { draftId = draftId.copy(evenHeaderColorHex = it) }, false)
                    } else {
                        Text("لون الرأس الموحد:")
                        ColorSwatchRow(draftId.unifiedHeaderColorHex, { draftId = draftId.copy(unifiedHeaderColorHex = it) }, false)
                    }

                    HorizontalDivider()
                    Text("نمط الترقيم التلقائي (6 أشكال):", fontWeight = FontWeight.Bold)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        BookletNumberingStyle.entries.forEach { st ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth().clickable { draftId = draftId.copy(numberingStyle = st) }
                            ) {
                                RadioButton(selected = draftId.numberingStyle == st, onClick = { draftId = draftId.copy(numberingStyle = st) })
                                Text(st.titleAr)
                            }
                        }
                    }

                    HorizontalDivider()
                    Text("إطار الصفحة:", fontWeight = FontWeight.Bold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(ExamFrameStyle.entries) { fs ->
                            FilterChip(
                                selected = draftId.defaultFrameStyle == fs,
                                onClick = { draftId = draftId.copy(defaultFrameStyle = fs) },
                                label = { Text(fs.titleAr) }
                            )
                        }
                    }
                    TextButton(onClick = {
                        customFramePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }) {
                        Icon(Icons.Filled.UploadFile, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("رفع إطار صورة مخصص (PNG)")
                    }
                    Text("لون الإطار:")
                    ColorSwatchRow(draftId.frameColorHex, { draftId = draftId.copy(frameColorHex = it) }, false)

                    HorizontalDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("تفعيل العلامة المائية (Watermark)", fontWeight = FontWeight.Bold)
                        Switch(checked = draftId.watermarkEnabled, onCheckedChange = { draftId = draftId.copy(watermarkEnabled = it) })
                    }
                    if (draftId.watermarkEnabled) {
                        OutlinedTextField(
                            value = draftId.watermarkText,
                            onValueChange = { draftId = draftId.copy(watermarkText = it) },
                            label = { Text("نص العلامة المائية") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text("شفافية العلامة المائية: ${(draftId.watermarkOpacity * 100).toInt()}%")
                        Slider(value = draftId.watermarkOpacity, onValueChange = { draftId = draftId.copy(watermarkOpacity = it) }, valueRange = 0.04f..0.40f)
                        Text("زاوية الميل: ${draftId.watermarkRotationDeg.toInt()}°")
                        Slider(value = draftId.watermarkRotationDeg, onValueChange = { draftId = draftId.copy(watermarkRotationDeg = it) }, valueRange = -60f..60f)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("إلغاء") }
                    Button(
                        onClick = { onApply(draftProj.copy(identity = draftId), draftPage) },
                        modifier = Modifier.weight(1f).testTag("apply_identity_settings_btn")
                    ) { Text("حفظ الهوية") }
                }
            }
        }
    }
}

// ==================== 11. Search, Quick Browse, Focus Mode & Export Dialogs ====================

@Composable
fun BookletSearchDialog(
    project: BookletProject,
    onDismiss: () -> Unit,
    onJumpToHit: (BookletSearchHit) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var chapterFilter by remember { mutableStateOf("") }
    val hits = remember(query, chapterFilter, project) {
        BookletStudioHelpers.searchInBooklet(project, query, chapterFilter)
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("بحث سريع داخل فصول وصفحات الملزمة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("ابحث عن كلمة أو قانون أو سؤال...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("booklet_search_input")
                )
                OutlinedTextField(
                    value = chapterFilter,
                    onValueChange = { chapterFilter = it },
                    label = { Text("تصفية حسب الفصل (اختياري)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                LazyColumn(modifier = Modifier.heightIn(max = 260.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(hits) { hit ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth().clickable {
                                onJumpToHit(hit)
                                onDismiss()
                            }
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("صفحة ${hit.pageNumber} • ${hit.chapterTitle}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                Text(hit.snippet, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
                TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) { Text("إغلاق") }
            }
        }
    }
}

@Composable
fun BookletQuickBrowseDialog(
    project: BookletProject,
    currentPageIndex: Int,
    onDismiss: () -> Unit,
    onSelectPage: (Int) -> Unit,
    onDuplicatePage: (Int) -> Unit,
    onDeletePage: (Int) -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth(0.95f).fillMaxHeight(0.86f)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("التصفح السريع للصفحات (${project.pages.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "إغلاق") }
                }

                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(project.pages.size) { idx ->
                        val pg = project.pages[idx]
                        val isCur = idx == currentPageIndex
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(if (isCur) 2.5.dp else 1.dp, if (isCur) MaterialTheme.colorScheme.primary else Color(0xFFCBD5E1)),
                            modifier = Modifier.clickable {
                                onSelectPage(idx)
                                onDismiss()
                            }
                        ) {
                            Column(modifier = Modifier.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(modifier = Modifier.height(175.dp).fillMaxWidth()) {
                                    BookletA4InteractiveCanvas(
                                        project = project,
                                        page = pg,
                                        workMode = BookletWorkMode.PREVIEW,
                                        selectedElementId = null,
                                        revisionPickMode = false,
                                        zoomScale = 1f,
                                        panOffset = Offset.Zero,
                                        onZoomPanChange = { _, _ -> },
                                        onSelectElement = {},
                                        onUpdateElement = {},
                                        onEditElementRequest = {},
                                        onToggleRevisionMark = {},
                                        readOnlyMiniPreview = true
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("ص ${pg.pageNumber}", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    Row {
                                        IconButton(onClick = { onDuplicatePage(idx) }, modifier = Modifier.size(28.dp)) {
                                            Icon(Icons.Filled.ContentCopy, contentDescription = "تكرار صفحة", modifier = Modifier.size(16.dp))
                                        }
                                        if (project.pages.size > 1) {
                                            IconButton(onClick = { onDeletePage(idx) }, modifier = Modifier.size(28.dp)) {
                                                Icon(Icons.Filled.DeleteOutline, contentDescription = "حذف صفحة", modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BookletFocusToolsDialog(
    allTools: List<Pair<String, String>>,
    favoriteIds: List<String>,
    focusEnabled: Boolean,
    onDismiss: () -> Unit,
    onSave: (Boolean, List<String>) -> Unit
) {
    var enabled by remember { mutableStateOf(focusEnabled) }
    var favs by remember { mutableStateOf(if (favoriteIds.isEmpty()) allTools.map { it.first } else favoriteIds) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("وضع التركيز الكامل (تخصيص الأدوات)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("إخفاء الأدوات غير المحددة أثناء العمل")
                    Switch(checked = enabled, onCheckedChange = { enabled = it })
                }
                LazyColumn(modifier = Modifier.heightIn(max = 260.dp)) {
                    items(allTools) { (id, label) ->
                        val checked = id in favs
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable {
                                favs = if (checked) favs - id else favs + id
                            },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(checked = checked, onCheckedChange = { c ->
                                favs = if (c) favs + id else favs - id
                            })
                            Text(label)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("إلغاء") }
                    Button(
                        onClick = { onSave(enabled, favs) },
                        modifier = Modifier.weight(1f)
                    ) { Text("تطبيق") }
                }
            }
        }
    }
}

@Composable
fun BookletExportDialog(
    project: BookletProject,
    onDismiss: () -> Unit,
    onExportPdf: (Set<Int>) -> Unit,
    onExportImages: (Set<Int>) -> Unit
) {
    var exportAll by remember { mutableStateOf(true) }
    var selectedPages by remember { mutableStateOf(project.pages.indices.toSet()) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("تصدير ومشاركة الملزمة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = exportAll, onClick = { exportAll = true }, label = { Text("كل الصفحات (${project.pages.size})") })
                    FilterChip(selected = !exportAll, onClick = { exportAll = false }, label = { Text("تحديد صفحات") })
                }
                if (!exportAll) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(project.pages.size) { idx ->
                            val pg = project.pages[idx]
                            val sel = idx in selectedPages
                            FilterChip(
                                selected = sel,
                                onClick = {
                                    selectedPages = if (sel && selectedPages.size > 1) selectedPages - idx else selectedPages + idx
                                },
                                label = { Text("ص ${pg.pageNumber}") }
                            )
                        }
                    }
                }
                val finalSet = if (exportAll) project.pages.indices.toSet() else selectedPages
                Button(
                    onClick = { onExportPdf(finalSet) },
                    modifier = Modifier.fillMaxWidth().testTag("export_booklet_pdf_btn")
                ) {
                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("تصدير PDF عالي الجودة")
                }
                FilledTonalButton(
                    onClick = { onExportImages(finalSet) },
                    modifier = Modifier.fillMaxWidth().testTag("export_booklet_images_btn")
                ) {
                    Icon(Icons.Filled.Collections, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("تصدير صور PNG عالية الدقة")
                }
                TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) { Text("إغلاق") }
            }
        }
    }
}
