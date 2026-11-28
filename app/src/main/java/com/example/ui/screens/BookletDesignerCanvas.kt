package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.RectF
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.*
import com.example.utils.ArabicKashidaHelper
import com.example.utils.BookletFontCatalog
import com.example.utils.BookletImageAndPdfHelper
import com.example.utils.BookletStudioHelpers
import com.example.utils.BookletVectorAndExportEngine
import com.example.utils.EquationCatalog
import kotlin.math.max
import kotlin.math.min

@Composable
fun BookletA4InteractiveCanvas(
    project: BookletProject,
    page: BookletPage,
    workMode: BookletWorkMode,
    selectedElementId: String?,
    revisionPickMode: Boolean,
    zoomScale: Float,
    panOffset: Offset,
    onZoomPanChange: (Float, Offset) -> Unit,
    onSelectElement: (String?) -> Unit,
    onUpdateElement: (BookletElement) -> Unit,
    onEditElementRequest: (BookletElement) -> Unit,
    onToggleRevisionMark: (BookletElement) -> Unit,
    modifier: Modifier = Modifier,
    readOnlyMiniPreview: Boolean = false
) {
    val context = LocalContext.current
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (!readOnlyMiniPreview) {
                    Modifier.pointerInput(zoomScale, panOffset) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            do {
                                val event = awaitPointerEvent()
                                val pressedCount = event.changes.count { it.pressed }
                                if (pressedCount >= 2 || zoomScale > 1.02f) {
                                    val zoomDelta = event.calculateZoom()
                                    val panDelta = event.calculatePan()
                                    if (pressedCount >= 2) {
                                        val nextZoom = (zoomScale * zoomDelta).coerceIn(1f, 3.2f)
                                        val maxPanX = size.width * (nextZoom - 1f) * 0.55f
                                        val maxPanY = size.height * (nextZoom - 1f) * 0.55f
                                        val nextPan = Offset(
                                            (panOffset.x + panDelta.x).coerceIn(-maxPanX, maxPanX),
                                            (panOffset.y + panDelta.y).coerceIn(-maxPanY, maxPanY)
                                        )
                                        onZoomPanChange(nextZoom, if (nextZoom <= 1.01f) Offset.Zero else nextPan)
                                        event.changes.forEach { it.consume() }
                                    }
                                }
                            } while (event.changes.any { it.pressed })
                        }
                    }
                } else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        val pageBgColor = Color(page.customBgColorHex ?: 0xFFFFFFFFL)
        val availWidthDp = maxWidth
        val availHeightDp = maxHeight
        // Keep exact A4 Portrait ratio (595 : 842)
        val a4Ratio = A4_WIDTH_PT / A4_HEIGHT_PT
        val targetWidthDp = if (availHeightDp * a4Ratio <= availWidthDp) availHeightDp * a4Ratio else availWidthDp
        val scalePtToDp = targetWidthDp.value / A4_WIDTH_PT
        val ptToPx = with(density) { (scalePtToDp).dp.toPx() }

        Surface(
            color = pageBgColor,
            shape = RoundedCornerShape(if (readOnlyMiniPreview) 6.dp else 4.dp),
            shadowElevation = if (readOnlyMiniPreview) 2.dp else 8.dp,
            border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
            modifier = Modifier
                .width(targetWidthDp)
                .aspectRatio(a4Ratio)
                .graphicsLayer {
                    scaleX = zoomScale
                    scaleY = zoomScale
                    translationX = panOffset.x
                    translationY = panOffset.y
                }
                .pointerInput(readOnlyMiniPreview) {
                    if (!readOnlyMiniPreview && workMode == BookletWorkMode.EDIT) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            if (!down.isConsumed) {
                                onSelectElement(null)
                            }
                        }
                    }
                }
                .testTag(if (readOnlyMiniPreview) "booklet_mini_page_${page.pageNumber}" else "booklet_a4_canvas")
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                val identity = project.identity

                // 1. Page Watermark
                if (identity.watermarkEnabled && identity.watermarkText.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .rotate(identity.watermarkRotationDeg),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = identity.watermarkText,
                            fontSize = (34f * scalePtToDp).coerceAtLeast(10f).sp,
                            fontWeight = FontWeight.Black,
                            color = Color(identity.unifiedHeaderColorHex).copy(alpha = identity.watermarkOpacity.coerceIn(0.04f, 0.40f))
                        )
                    }
                }

                // 2. Page Frame
                val effectiveFrame = page.frameStyleOverride ?: identity.defaultFrameStyle
                BookletPageFrameOverlay(
                    style = effectiveFrame,
                    identity = identity,
                    scalePtToDp = scalePtToDp
                )

                // 3. Header & Footer + 6 Page Numbering Styles
                val isOdd = page.pageNumber % 2 != 0
                val headerColor = Color(
                    if (identity.useDistinctOddEvenColors) {
                        if (isOdd) identity.oddHeaderColorHex else identity.evenHeaderColorHex
                    } else identity.unifiedHeaderColorHex
                )
                val footerColor = Color(
                    if (identity.useDistinctOddEvenColors) {
                        if (isOdd) identity.oddFooterColorHex else identity.evenFooterColorHex
                    } else identity.unifiedFooterColorHex
                )

                if (identity.showHeader && !page.isCoverPage) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                top = (20f * scalePtToDp).dp,
                                start = (34f * scalePtToDp).dp,
                                end = (34f * scalePtToDp).dp
                            ),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = page.chapterTitle,
                            fontSize = (10f * scalePtToDp).coerceAtLeast(6f).sp,
                            fontWeight = FontWeight.Bold,
                            color = headerColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = identity.unifiedHeaderText,
                            fontSize = (10f * scalePtToDp).coerceAtLeast(6f).sp,
                            fontWeight = FontWeight.Bold,
                            color = headerColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    HorizontalDivider(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                top = (44f * scalePtToDp).dp,
                                start = (32f * scalePtToDp).dp,
                                end = (32f * scalePtToDp).dp
                            ),
                        thickness = (1f * scalePtToDp).coerceAtLeast(0.5f).dp,
                        color = headerColor.copy(alpha = 0.45f)
                    )
                }

                if ((identity.showFooter || identity.showPageNumbers) && !page.isCoverPage) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(
                                bottom = (18f * scalePtToDp).dp,
                                start = (34f * scalePtToDp).dp,
                                end = (34f * scalePtToDp).dp
                            )
                    ) {
                        HorizontalDivider(
                            thickness = (1f * scalePtToDp).coerceAtLeast(0.5f).dp,
                            color = footerColor.copy(alpha = 0.40f)
                        )
                        Spacer(Modifier.height((4f * scalePtToDp).coerceAtLeast(2f).dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (identity.showPageNumbers) {
                                val numLabel = BookletStudioHelpers.formatPageNumber(page.pageNumber, identity.numberingStyle)
                                if (identity.numberingStyle == BookletNumberingStyle.CIRCULAR_BADGE) {
                                    Box(
                                        modifier = Modifier
                                            .size((22f * scalePtToDp).coerceAtLeast(12f).dp)
                                            .clip(CircleShape)
                                            .background(footerColor),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = numLabel,
                                            fontSize = (10f * scalePtToDp).coerceAtLeast(6f).sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                } else {
                                    Text(
                                        text = numLabel,
                                        fontSize = (11f * scalePtToDp).coerceAtLeast(6f).sp,
                                        fontWeight = FontWeight.Bold,
                                        color = footerColor
                                    )
                                }
                            } else {
                                Spacer(Modifier.width(1.dp))
                            }
                            if (identity.showFooter) {
                                Text(
                                    text = identity.unifiedFooterText,
                                    fontSize = (10f * scalePtToDp).coerceAtLeast(6f).sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = footerColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // 4. Built-in Cover / Table of Contents Content
                if (page.isCoverPage && page.elements.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding((48f * scalePtToDp).dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = project.title,
                            fontSize = (24f * scalePtToDp).coerceAtLeast(11f).sp,
                            fontWeight = FontWeight.Black,
                            color = headerColor,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height((12f * scalePtToDp).dp))
                        Text(
                            text = "${project.subjectName} — ${project.gradeTitle}",
                            fontSize = (15f * scalePtToDp).coerceAtLeast(8f).sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF334155),
                            textAlign = TextAlign.Center
                        )
                    }
                } else if (page.isTocPage) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(
                                top = (68f * scalePtToDp).dp,
                                start = (42f * scalePtToDp).dp,
                                end = (42f * scalePtToDp).dp
                            ),
                        verticalArrangement = Arrangement.spacedBy((8f * scalePtToDp).dp)
                    ) {
                        Text(
                            text = "فهرس موضوعات الملزمة",
                            fontSize = (17f * scalePtToDp).coerceAtLeast(9f).sp,
                            fontWeight = FontWeight.Black,
                            color = headerColor,
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center
                        )
                        val chapters = project.pages.filter { !it.isCoverPage && !it.isTocPage }
                            .groupBy { it.chapterTitle }
                        chapters.forEach { (ch, pgs) ->
                            val firstPg = pgs.minOfOrNull { it.pageNumber } ?: 1
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "ص ${BookletStudioHelpers.formatPageNumber(firstPg, identity.numberingStyle)}",
                                    fontSize = (12f * scalePtToDp).coerceAtLeast(7f).sp,
                                    fontWeight = FontWeight.Bold,
                                    color = headerColor
                                )
                                Text(
                                    text = ch,
                                    fontSize = (12.5f * scalePtToDp).coerceAtLeast(7f).sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF1E293B)
                                )
                            }
                        }
                    }
                }

                // 5. Render Page Elements sorted by zIndex
                val visibleEls = remember(page.elements) {
                    page.elements.filter { it.visible }.sortedBy { it.zIndex }
                }
                val wrappingObstacles = remember(visibleEls) {
                    visibleEls.filter { it.wrapTextAround }
                }

                visibleEls.forEach { el ->
                    key(el.id) {
                        val isSelected = !readOnlyMiniPreview && selectedElementId == el.id && workMode != BookletWorkMode.PREVIEW
                        val wrapPad = remember(el, wrappingObstacles) {
                            computeWrapTextPaddingPt(el, wrappingObstacles)
                        }
                        BookletElementBoxOnCanvas(
                            element = el,
                            scalePtToDp = scalePtToDp,
                            ptToPx = ptToPx,
                            workMode = workMode,
                            isSelected = isSelected,
                            revisionPickMode = revisionPickMode,
                            readOnlyMiniPreview = readOnlyMiniPreview,
                            wrapPadLeftPt = wrapPad.first,
                            wrapPadRightPt = wrapPad.second,
                            onSelect = {
                                if (revisionPickMode) {
                                    onToggleRevisionMark(el)
                                } else {
                                    onSelectElement(el.id)
                                    if (workMode == BookletWorkMode.WRITE) {
                                        onEditElementRequest(el)
                                    }
                                }
                            },
                            onDoubleTapOrEdit = { onEditElementRequest(el) },
                            onUpdateElement = onUpdateElement
                        )
                    }
                }

                // 6. Live Distance & Measurement Guides (in mm)
                if (!readOnlyMiniPreview &&
                    workMode == BookletWorkMode.EDIT &&
                    project.showDistanceGuides &&
                    selectedElementId != null
                ) {
                    val selectedEl = visibleEls.firstOrNull { it.id == selectedElementId }
                    if (selectedEl != null) {
                        val guides = BookletStudioHelpers.computeDistanceGuides(selectedEl, visibleEls)
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                            guides.forEach { g ->
                                drawLine(
                                    color = Color(0xFFEF4444),
                                    start = Offset(g.x1Pt * ptToPx, g.y1Pt * ptToPx),
                                    end = Offset(g.x2Pt * ptToPx, g.y2Pt * ptToPx),
                                    strokeWidth = 2.2f,
                                    pathEffect = dash
                                )
                            }
                        }
                        guides.forEach { g ->
                            val midXPt = (g.x1Pt + g.x2Pt) / 2f
                            val midYPt = (g.y1Pt + g.y2Pt) / 2f
                            Box(
                                modifier = Modifier
                                    .offset(
                                        x = (midXPt * scalePtToDp - 18f).coerceAtLeast(2f).dp,
                                        y = (midYPt * scalePtToDp - 9f).coerceAtLeast(2f).dp
                                    )
                                    .background(Color(0xFFDC2626), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = g.labelText,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun computeWrapTextPaddingPt(
    el: BookletElement,
    obstacles: List<BookletElement>
): Pair<Float, Float> {
    if (el.type != BookletElementType.TEXT && el.type != BookletElementType.EQUATION_BOX) {
        return 0f to 0f
    }
    var padLeft = 0f
    var padRight = 0f
    val elTop = el.yPt
    val elBot = el.yPt + el.hPt
    val elLeft = el.xPt
    val elRight = el.xPt + el.wPt
    obstacles.forEach { obs ->
        if (obs.id == el.id) return@forEach
        val vOverlap = min(elBot, obs.yPt + obs.hPt) - max(elTop, obs.yPt)
        if (vOverlap > 8f) {
            val hOverlap = min(elRight, obs.xPt + obs.wPt) - max(elLeft, obs.xPt)
            if (hOverlap > 4f) {
                val obsMid = obs.xPt + obs.wPt / 2f
                val elMid = el.xPt + el.wPt / 2f
                if (obsMid <= elMid) {
                    padLeft = max(padLeft, (obs.xPt + obs.wPt - elLeft + 10f).coerceAtMost(el.wPt * 0.55f))
                } else {
                    padRight = max(padRight, (elRight - obs.xPt + 10f).coerceAtMost(el.wPt * 0.55f))
                }
            }
        }
    }
    return padLeft to padRight
}

@Composable
private fun BookletPageFrameOverlay(
    style: ExamFrameStyle,
    identity: BookletIdentityTemplate,
    scalePtToDp: Float
) {
    val context = LocalContext.current
    if (style == ExamFrameStyle.NONE) return
    if (style == ExamFrameStyle.CUSTOM_PNG && identity.customFrameFileName.isNotBlank()) {
        val bmp = remember(identity.customFrameFileName) {
            val f = BookletImageAndPdfHelper.mediaFile(context, identity.customFrameFileName)
            if (f.exists()) runCatching { BitmapFactory.decodeFile(f.absolutePath) }.getOrNull() else null
        }
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = "إطار الصفحة المخصص",
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize()
            )
            return
        }
    }
    val frameColor = Color(identity.frameColorHex)
    Canvas(modifier = Modifier.fillMaxSize()) {
        val m1 = 16f * scalePtToDp.dp.toPx() / scalePtToDp.coerceAtLeast(0.1f) * scalePtToDp
        val m2 = 22f * scalePtToDp.dp.toPx() / scalePtToDp.coerceAtLeast(0.1f) * scalePtToDp
        when (style) {
            ExamFrameStyle.CLASSIC_DOUBLE -> {
                drawRect(
                    color = frameColor,
                    topLeft = Offset(m1, m1),
                    size = androidx.compose.ui.geometry.Size(size.width - m1 * 2f, size.height - m1 * 2f),
                    style = Stroke(width = (2.2f * scalePtToDp).coerceAtLeast(1f))
                )
                drawRect(
                    color = frameColor.copy(alpha = 0.7f),
                    topLeft = Offset(m2, m2),
                    size = androidx.compose.ui.geometry.Size(size.width - m2 * 2f, size.height - m2 * 2f),
                    style = Stroke(width = (1.1f * scalePtToDp).coerceAtLeast(0.6f))
                )
            }
            ExamFrameStyle.ROYAL_ORNAMENT -> {
                drawRoundRect(
                    color = frameColor,
                    topLeft = Offset(m1, m1),
                    size = androidx.compose.ui.geometry.Size(size.width - m1 * 2f, size.height - m1 * 2f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(14f * scalePtToDp, 14f * scalePtToDp),
                    style = Stroke(width = (2.2f * scalePtToDp).coerceAtLeast(1f))
                )
                drawRoundRect(
                    color = frameColor.copy(alpha = 0.7f),
                    topLeft = Offset(m2, m2),
                    size = androidx.compose.ui.geometry.Size(size.width - m2 * 2f, size.height - m2 * 2f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(10f * scalePtToDp, 10f * scalePtToDp),
                    style = Stroke(width = (1f * scalePtToDp).coerceAtLeast(0.6f))
                )
            }
            ExamFrameStyle.MODERN_MINIMAL -> {
                val strokeW = (3f * scalePtToDp).coerceAtLeast(1.2f)
                drawLine(frameColor, Offset(m1, m1), Offset(size.width - m1, m1), strokeWidth = strokeW)
                drawLine(frameColor, Offset(m1, size.height - m1), Offset(size.width - m1, size.height - m1), strokeWidth = strokeW)
            }
            else -> Unit
        }
    }
}

@Composable
private fun BookletElementBoxOnCanvas(
    element: BookletElement,
    scalePtToDp: Float,
    ptToPx: Float,
    workMode: BookletWorkMode,
    isSelected: Boolean,
    revisionPickMode: Boolean,
    readOnlyMiniPreview: Boolean,
    wrapPadLeftPt: Float,
    wrapPadRightPt: Float,
    onSelect: () -> Unit,
    onDoubleTapOrEdit: () -> Unit,
    onUpdateElement: (BookletElement) -> Unit
) {
    val context = LocalContext.current
    val latestEl by rememberUpdatedState(element)
    val canDrag = !readOnlyMiniPreview && workMode == BookletWorkMode.EDIT && !element.locked && !revisionPickMode

    val boxX = (element.xPt * scalePtToDp).dp
    val boxY = (element.yPt * scalePtToDp).dp
    val boxW = (element.wPt * scalePtToDp).dp
    val boxH = (element.hPt * scalePtToDp).dp

    Box(
        modifier = Modifier
            .offset(x = boxX, y = boxY)
            .size(width = boxW, height = boxH)
            .rotate(element.rotationDeg)
            .alpha(element.opacity.coerceIn(0.15f, 1f))
            .then(
                if (revisionPickMode && element.selectedForRevision) {
                    Modifier.border(2.dp, Color(0xFF16A34A), RoundedCornerShape(8.dp))
                } else if (isSelected) {
                    Modifier.border(
                        1.8.dp,
                        if (element.locked) Color(0xFFF59E0B) else Color(0xFF2563EB),
                        RoundedCornerShape(6.dp)
                    )
                } else Modifier
            )
            .then(
                if (!readOnlyMiniPreview && workMode != BookletWorkMode.PREVIEW) {
                    Modifier.clickable { onSelect() }
                } else Modifier
            )
            .then(
                if (canDrag) {
                    Modifier.pointerInput(element.id) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            val cur = latestEl
                            val dxPt = dragAmount.x / ptToPx
                            val dyPt = dragAmount.y / ptToPx
                            val nx = (cur.xPt + dxPt).coerceIn(8f, A4_WIDTH_PT - cur.wPt - 8f)
                            val ny = (cur.yPt + dyPt).coerceIn(14f, A4_HEIGHT_PT - cur.hPt - 14f)
                            onUpdateElement(cur.copy(xPt = nx, yPt = ny))
                        }
                    }
                } else Modifier
            )
    ) {
        // Optional Card Fill & Border for non-shape elements
        val shapeRound = RoundedCornerShape((element.cornerRadiusDp * scalePtToDp).dp)
        val hasBg = element.type != BookletElementType.SHAPE &&
            element.type != BookletElementType.INK_DRAWING &&
            ((element.bgColorHex ushr 24) and 0xFF) > 0
        val hasBorder = element.type != BookletElementType.SHAPE &&
            element.type != BookletElementType.INK_DRAWING &&
            element.borderWidthDp > 0f &&
            ((element.borderColorHex ushr 24) and 0xFF) > 0

        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(shapeRound)
                .then(if (hasBg) Modifier.background(Color(element.bgColorHex), shapeRound) else Modifier)
                .then(
                    if (hasBorder) {
                        Modifier.border((element.borderWidthDp * scalePtToDp).coerceAtLeast(0.6f).dp, Color(element.borderColorHex), shapeRound)
                    } else Modifier
                )
        ) {
            when (element.type) {
                BookletElementType.TEXT, BookletElementType.EQUATION_BOX -> {
                    val fontFamily = remember(element.fontId, element.customFontFileName, element.fontWeightLevel) {
                        BookletFontCatalog.resolveComposeFontFamily(
                            context, element.fontId, element.customFontFileName, element.fontWeightLevel
                        )
                    }
                    val formattedText = remember(element.text, element.enableKashidaStretch) {
                        val eq = EquationCatalog.formatScientificInline(element.text)
                        if (element.enableKashidaStretch) ArabicKashidaHelper.applyKashidaJustification(eq) else eq
                    }
                    val annotated = remember(
                        formattedText,
                        element.highlightColorHex,
                        element.highlightFullLine,
                        element.highlightStartIdx,
                        element.highlightEndIdx
                    ) {
                        buildAnnotatedString {
                            append(formattedText)
                            val hlAlpha = ((element.highlightColorHex ushr 24) and 0xFF)
                            if (hlAlpha > 0 && formattedText.isNotEmpty()) {
                                val hlColor = Color(element.highlightColorHex)
                                if (element.highlightFullLine) {
                                    addStyle(SpanStyle(background = hlColor), 0, formattedText.length)
                                } else {
                                    val s = element.highlightStartIdx.coerceIn(0, formattedText.length)
                                    val e = element.highlightEndIdx.coerceIn(s, formattedText.length)
                                    if (e > s) addStyle(SpanStyle(background = hlColor), s, e)
                                }
                            }
                        }
                    }
                    val dir = if (element.textDir == BookletTextDir.RTL) LayoutDirection.Rtl else LayoutDirection.Ltr
                    val textAlign = when (element.align) {
                        ExamTextAlign.RIGHT -> TextAlign.Right
                        ExamTextAlign.CENTER -> TextAlign.Center
                        ExamTextAlign.LEFT -> TextAlign.Left
                    }
                    CompositionLocalProvider(LocalLayoutDirection provides dir) {
                        Text(
                            text = annotated,
                            fontFamily = fontFamily,
                            fontWeight = BookletFontCatalog.composeWeightFromLevel(element.fontWeightLevel),
                            fontSize = (element.fontSizeSp * scalePtToDp).coerceAtLeast(5.5f).sp,
                            letterSpacing = (element.letterSpacingSp * scalePtToDp).sp,
                            lineHeight = (element.fontSizeSp * element.lineHeightMult * scalePtToDp).coerceAtLeast(7f).sp,
                            color = Color(element.textColorHex),
                            textAlign = textAlign,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(
                                    start = ((6f + if (dir == LayoutDirection.Ltr) wrapPadLeftPt else wrapPadRightPt) * scalePtToDp).dp,
                                    end = ((6f + if (dir == LayoutDirection.Ltr) wrapPadRightPt else wrapPadLeftPt) * scalePtToDp).dp,
                                    top = (4f * scalePtToDp).dp,
                                    bottom = (4f * scalePtToDp).dp
                                )
                        )
                    }
                }

                BookletElementType.SHAPE, BookletElementType.INK_DRAWING -> {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawIntoCanvas { canvas ->
                            BookletVectorAndExportEngine.drawShapeVector(
                                canvas.nativeCanvas,
                                element,
                                RectF(0f, 0f, size.width, size.height),
                                scalePtToDp.coerceAtLeast(0.4f)
                            )
                        }
                    }
                }

                BookletElementType.PHYSICS_SYMBOL -> {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawIntoCanvas { canvas ->
                            BookletVectorAndExportEngine.drawPhysicsSymbolVector(
                                canvas.nativeCanvas,
                                element.physicsSymbol,
                                RectF(0f, 0f, size.width, size.height),
                                element.strokeColorHex.toInt(),
                                element.symbolLabel,
                                scalePtToDp.coerceAtLeast(0.4f)
                            )
                        }
                    }
                }

                BookletElementType.CHEM_SYMBOL -> {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawIntoCanvas { canvas ->
                            BookletVectorAndExportEngine.drawChemSymbolVector(
                                canvas.nativeCanvas,
                                element.chemSymbol,
                                RectF(0f, 0f, size.width, size.height),
                                element.strokeColorHex.toInt(),
                                element.symbolLabel,
                                scalePtToDp.coerceAtLeast(0.4f)
                            )
                        }
                    }
                }

                BookletElementType.IMAGE -> {
                    val bmp = remember(element.imageFileName, element.imageBase64Small) {
                        val file = if (element.imageFileName.isNotBlank()) {
                            BookletImageAndPdfHelper.mediaFile(context, element.imageFileName)
                        } else null
                        when {
                            file != null && file.exists() -> runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
                            element.imageBase64Small.isNotBlank() -> runCatching {
                                val b = android.util.Base64.decode(element.imageBase64Small, android.util.Base64.DEFAULT)
                                BitmapFactory.decodeByteArray(b, 0, b.size)
                            }.getOrNull()
                            else -> null
                        }
                    }
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = element.layerName.ifBlank { "صورة مضافة" },
                            contentScale = ContentScale.FillBounds,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0xFFF1F5F9)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.Image, contentDescription = null, tint = Color(0xFF94A3B8))
                        }
                    }
                }

                BookletElementType.BARCODE_QR -> {
                    val codeBmp: Bitmap? = remember(element.barcodeValue, element.isQr) {
                        BookletImageAndPdfHelper.generateBarcodeBitmap(element.barcodeValue, element.isQr)
                    }
                    if (codeBmp != null) {
                        Image(
                            bitmap = codeBmp.asImageBitmap(),
                            contentDescription = if (element.isQr) "رمز QR" else "باركود",
                            contentScale = ContentScale.FillBounds,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                BookletElementType.TABLE -> {
                    BookletTableElementContent(element = element, scalePtToDp = scalePtToDp)
                }

                BookletElementType.MIND_MAP -> {
                    BookletMindMapContent(element = element, scalePtToDp = scalePtToDp)
                }
            }
        }

        // Revision Extractor Badge OR Lock Indicator
        if (revisionPickMode && !readOnlyMiniPreview) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(2.dp)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(if (element.selectedForRevision) Color(0xFF16A34A) else Color(0xFF64748B)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (element.selectedForRevision) Icons.Filled.Check else Icons.Filled.Add,
                    contentDescription = "تحديد للمراجعة",
                    tint = Color.White,
                    modifier = Modifier.size(12.dp)
                )
            }
        } else if (isSelected && element.locked && !readOnlyMiniPreview) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(2.dp)
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFF59E0B)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Lock, contentDescription = "عنصر مقفل", tint = Color.White, modifier = Modifier.size(10.dp))
            }
        }

        // 8 Resize Handles (4 Corners + 4 Edges) when selected and unlocked in EDIT mode
        if (isSelected && canDrag) {
            val handleSize = 11.dp
            // Bottom-Right (shrink/expand width+height)
            ResizeHandleDot(
                modifier = Modifier.align(Alignment.BottomEnd),
                size = handleSize,
                onDragDeltaPx = { dx, dy ->
                    val cur = latestEl
                    val nw = (cur.wPt + dx / ptToPx).coerceIn(36f, A4_WIDTH_PT - cur.xPt - 8f)
                    val nh = (cur.hPt + dy / ptToPx).coerceIn(24f, A4_HEIGHT_PT - cur.yPt - 12f)
                    onUpdateElement(cur.copy(wPt = nw, hPt = nh))
                }
            )
            // Bottom-Left
            ResizeHandleDot(
                modifier = Modifier.align(Alignment.BottomStart),
                size = handleSize,
                onDragDeltaPx = { dx, dy ->
                    val cur = latestEl
                    val dPtX = dx / ptToPx
                    val nx = (cur.xPt + dPtX).coerceIn(8f, cur.xPt + cur.wPt - 36f)
                    val nw = cur.wPt - (nx - cur.xPt)
                    val nh = (cur.hPt + dy / ptToPx).coerceIn(24f, A4_HEIGHT_PT - cur.yPt - 12f)
                    onUpdateElement(cur.copy(xPt = nx, wPt = nw, hPt = nh))
                }
            )
            // Top-Right
            ResizeHandleDot(
                modifier = Modifier.align(Alignment.TopEnd),
                size = handleSize,
                onDragDeltaPx = { dx, dy ->
                    val cur = latestEl
                    val dPtY = dy / ptToPx
                    val ny = (cur.yPt + dPtY).coerceIn(14f, cur.yPt + cur.hPt - 24f)
                    val nh = cur.hPt - (ny - cur.yPt)
                    val nw = (cur.wPt + dx / ptToPx).coerceIn(36f, A4_WIDTH_PT - cur.xPt - 8f)
                    onUpdateElement(cur.copy(yPt = ny, hPt = nh, wPt = nw))
                }
            )
            // Top-Left
            ResizeHandleDot(
                modifier = Modifier.align(Alignment.TopStart),
                size = handleSize,
                onDragDeltaPx = { dx, dy ->
                    val cur = latestEl
                    val nx = (cur.xPt + dx / ptToPx).coerceIn(8f, cur.xPt + cur.wPt - 36f)
                    val ny = (cur.yPt + dy / ptToPx).coerceIn(14f, cur.yPt + cur.hPt - 24f)
                    val nw = cur.wPt - (nx - cur.xPt)
                    val nh = cur.hPt - (ny - cur.yPt)
                    onUpdateElement(cur.copy(xPt = nx, yPt = ny, wPt = nw, hPt = nh))
                }
            )
            // Right-Edge Stretch
            ResizeHandleDot(
                modifier = Modifier.align(Alignment.CenterEnd),
                size = handleSize,
                onDragDeltaPx = { dx, _ ->
                    val cur = latestEl
                    val nw = (cur.wPt + dx / ptToPx).coerceIn(36f, A4_WIDTH_PT - cur.xPt - 8f)
                    onUpdateElement(cur.copy(wPt = nw))
                }
            )
            // Left-Edge Stretch
            ResizeHandleDot(
                modifier = Modifier.align(Alignment.CenterStart),
                size = handleSize,
                onDragDeltaPx = { dx, _ ->
                    val cur = latestEl
                    val nx = (cur.xPt + dx / ptToPx).coerceIn(8f, cur.xPt + cur.wPt - 36f)
                    onUpdateElement(cur.copy(xPt = nx, wPt = cur.wPt - (nx - cur.xPt)))
                }
            )
            // Bottom-Edge Stretch
            ResizeHandleDot(
                modifier = Modifier.align(Alignment.BottomCenter),
                size = handleSize,
                onDragDeltaPx = { _, dy ->
                    val cur = latestEl
                    val nh = (cur.hPt + dy / ptToPx).coerceIn(24f, A4_HEIGHT_PT - cur.yPt - 12f)
                    onUpdateElement(cur.copy(hPt = nh))
                }
            )
            // Top-Edge Stretch
            ResizeHandleDot(
                modifier = Modifier.align(Alignment.TopCenter),
                size = handleSize,
                onDragDeltaPx = { _, dy ->
                    val cur = latestEl
                    val ny = (cur.yPt + dy / ptToPx).coerceIn(14f, cur.yPt + cur.hPt - 24f)
                    onUpdateElement(cur.copy(yPt = ny, hPt = cur.hPt - (ny - cur.yPt)))
                }
            )
        }
    }
}

@Composable
private fun ResizeHandleDot(
    modifier: Modifier,
    size: Dp,
    onDragDeltaPx: (Float, Float) -> Unit
) {
    val latestCallback by rememberUpdatedState(onDragDeltaPx)
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Color(0xFF2563EB))
            .border(1.5.dp, Color.White, CircleShape)
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    latestCallback(dragAmount.x, dragAmount.y)
                }
            }
    )
}

@Composable
private fun BookletTableElementContent(
    element: BookletElement,
    scalePtToDp: Float
) {
    val rows = element.tableRows
    if (rows.isEmpty()) return
    val colCount = rows.maxOfOrNull { it.size }?.coerceAtLeast(1) ?: 1
    val borderCol = Color(element.tableBorderHex)
    val headerBg = Color(element.tableHeaderBgHex)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .border(1.dp, borderCol)
    ) {
        rows.forEachIndexed { rIdx, row ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(if (rIdx == 0) headerBg else Color.White)
            ) {
                // RTL visual order: render right-to-left
                for (visualIdx in 0 until colCount) {
                    val cIdx = colCount - 1 - visualIdx
                    val cellText = EquationCatalog.formatScientificInline(row.getOrNull(cIdx).orEmpty())
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .weight(1f)
                            .border(0.6.dp, borderCol)
                            .padding(horizontal = (3f * scalePtToDp).dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = cellText,
                            fontSize = (10.5f * scalePtToDp).coerceAtLeast(6f).sp,
                            fontWeight = if (rIdx == 0) FontWeight.Bold else FontWeight.Medium,
                            color = if (rIdx == 0) Color.White else Color(0xFF0F172A),
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BookletMindMapContent(
    element: BookletElement,
    scalePtToDp: Float
) {
    val nodes = element.mindMapNodes
    if (nodes.isEmpty()) return
    val byId = remember(nodes) { nodes.associateBy { it.id } }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val wDp = maxWidth.value
        val hDp = maxHeight.value
        Canvas(modifier = Modifier.fillMaxSize()) {
            nodes.forEach { node ->
                val parent = node.parentId?.let { byId[it] } ?: return@forEach
                val sx = parent.xNorm * size.width
                val sy = parent.yNorm * size.height
                val ex = node.xNorm * size.width
                val ey = node.yNorm * size.height
                val path = androidx.compose.ui.graphics.Path().apply {
                    moveTo(sx, sy)
                    cubicTo((sx + ex) / 2f, sy, (sx + ex) / 2f, ey, ex, ey)
                }
                drawPath(
                    path = path,
                    color = Color(node.colorHex),
                    style = Stroke(width = (2.2f * scalePtToDp).coerceAtLeast(1f))
                )
            }
        }
        nodes.forEach { node ->
            val isRoot = node.parentId == null
            val pillW = (if (isRoot) 104f else 82f) * scalePtToDp
            val pillH = (if (isRoot) 32f else 25f) * scalePtToDp
            Box(
                modifier = Modifier
                    .offset(
                        x = (node.xNorm * wDp - pillW / 2f).coerceIn(0f, (wDp - pillW).coerceAtLeast(0f)).dp,
                        y = (node.yNorm * hDp - pillH / 2f).coerceIn(0f, (hDp - pillH).coerceAtLeast(0f)).dp
                    )
                    .size(width = pillW.dp, height = pillH.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(node.colorHex))
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = node.text,
                    fontSize = (9.5f * scalePtToDp).coerceAtLeast(5.5f).sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun BookletComparePagesView(
    project: BookletProject,
    leftPageIndex: Int,
    rightPageIndex: Int,
    onSelectLeftIndex: (Int) -> Unit,
    onSelectRightIndex: (Int) -> Unit,
    onCloseCompare: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "مقارنة صفحتين جنباً إلى جنب (الأحجام والألوان والتنسيق)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                FilledTonalButton(
                    onClick = onCloseCompare,
                    modifier = Modifier.testTag("close_compare_pages_btn")
                ) {
                    Text("إنهاء المقارنة")
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                Triple("الصفحة الأولى", leftPageIndex, onSelectLeftIndex),
                Triple("الصفحة الثانية", rightPageIndex, onSelectRightIndex)
            ).forEach { (label, idx, onPick) ->
                val page = project.pages.getOrElse(idx) { project.pages.first() }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IconButton(
                            onClick = { onPick((idx - 1).coerceAtLeast(0)) },
                            enabled = idx > 0
                        ) {
                            Icon(Icons.Filled.ChevronRight, contentDescription = "السابقة")
                        }
                        Text(
                            "$label (${page.pageNumber})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(
                            onClick = { onPick((idx + 1).coerceAtMost(project.pages.lastIndex)) },
                            enabled = idx < project.pages.lastIndex
                        ) {
                            Icon(Icons.Filled.ChevronLeft, contentDescription = "التالية")
                        }
                    }
                    BookletA4InteractiveCanvas(
                        project = project,
                        page = page,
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
                        readOnlyMiniPreview = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
