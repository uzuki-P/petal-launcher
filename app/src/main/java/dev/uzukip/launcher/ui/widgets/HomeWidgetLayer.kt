package dev.uzukip.launcher.ui.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.view.ViewGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import dev.uzukip.launcher.diagnostics.CrashLogStore
import dev.uzukip.launcher.model.HomeWidgetItem
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun HomeWidgetCanvas(
    widgets: List<HomeWidgetItem>,
    editingWidgetId: Int?,
    getOrCreateHostView: (Int, AppWidgetProviderInfo) -> PetalAppWidgetHostView?,
    onEnterEditMode: (Int) -> Unit,
    onExitEditMode: () -> Unit,
    onUpdateWidget: (HomeWidgetItem) -> Unit,
    onRemoveWidget: (Int) -> Unit,
    onConfigureWidget: (Int, AppWidgetProviderInfo) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val appWidgetManager = remember(context) { AppWidgetManager.getInstance(context) }
    val sortedWidgets = remember(widgets) { widgets.sortedBy { it.zIndex } }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val canvasWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val canvasHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
        val cellWidthPx = canvasWidthPx / HomeWidgetItem.GRID_COLUMNS
        val cellHeightPx = canvasHeightPx / HomeWidgetItem.GRID_ROWS

        sortedWidgets.forEach { widget ->
            key(widget.appWidgetId) {
                val providerInfo = remember(appWidgetManager) {
                    runCatching { appWidgetManager.getAppWidgetInfo(widget.appWidgetId) }
                        .onFailure { err ->
                            CrashLogStore.log("Widgets", "getAppWidgetInfo failed for ${widget.appWidgetId}", err)
                        }
                        .getOrNull()
                }
                if (providerInfo != null) {
                    PlacedWidgetBox(
                        widget = widget,
                        providerInfo = providerInfo,
                        isEditing = editingWidgetId == widget.appWidgetId,
                        cellWidthPx = cellWidthPx,
                        cellHeightPx = cellHeightPx,
                        getOrCreateHostView = getOrCreateHostView,
                        onLongPress = { onEnterEditMode(widget.appWidgetId) },
                        onCommitWidget = onUpdateWidget,
                        onRemove = { onRemoveWidget(widget.appWidgetId) },
                        onConfigure = if (providerInfo.configure != null) {
                            { onConfigureWidget(widget.appWidgetId, providerInfo) }
                        } else {
                            null
                        },
                        onDone = onExitEditMode
                    )
                }
            }
        }
    }
}

@Composable
private fun PlacedWidgetBox(
    widget: HomeWidgetItem,
    providerInfo: AppWidgetProviderInfo,
    isEditing: Boolean,
    cellWidthPx: Float,
    cellHeightPx: Float,
    getOrCreateHostView: (Int, AppWidgetProviderInfo) -> PetalAppWidgetHostView?,
    onLongPress: () -> Unit,
    onCommitWidget: (HomeWidgetItem) -> Unit,
    onRemove: () -> Unit,
    onConfigure: (() -> Unit)?,
    onDone: () -> Unit
) {
    val density = LocalDensity.current
    val scheme = MaterialTheme.colorScheme
    var draft by remember(widget.appWidgetId) { mutableStateOf(widget.clamped()) }
    LaunchedEffect(widget, isEditing) {
        if (!isEditing) draft = widget.clamped()
    }

    val latestCommit by rememberUpdatedState(onCommitWidget)
    val latestOnLongPress by rememberUpdatedState(onLongPress)

    val xPx = draft.col * cellWidthPx + with(density) { draft.offsetXDp.dp.toPx() }
    val yPx = draft.row * cellHeightPx + with(density) { draft.offsetYDp.dp.toPx() }
    val wPx = draft.colSpan * cellWidthPx
    val hPx = draft.rowSpan * cellHeightPx

    val widthDp = with(density) { wPx.toDp() }
    val heightDp = with(density) { hPx.toDp() }
    val widthDpInt = widthDp.value.roundToInt().coerceAtLeast(32)
    val heightDpInt = heightDp.value.roundToInt().coerceAtLeast(32)

    val hostView = remember(widget.appWidgetId, providerInfo) {
        getOrCreateHostView(widget.appWidgetId, providerInfo)
    } ?: return

    LaunchedEffect(hostView, widthDpInt, heightDpInt) {
        updateWidgetHostSize(hostView, widthDpInt, heightDpInt)
    }

    val horizontalDirection = if (isEditing && LocalLayoutDirection.current == LayoutDirection.Rtl) -1f else 1f
    Box(
        modifier = Modifier
            .zIndex(if (isEditing) 100f else (1f + (widget.zIndex - HomeWidgetItem.MIN_Z_INDEX) * 0.01f))
            .offset { IntOffset(xPx.roundToInt(), yPx.roundToInt()) }
            .size(width = widthDp, height = heightDp)
    ) {
        // Hosted Android AppWidget view
        AndroidView(
            factory = {
                (hostView.parent as? ViewGroup)?.removeView(hostView)
                hostView.layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                hostView
            },
            update = { view ->
                view.editMode = isEditing
                view.onLongPress = { latestOnLongPress() }
            },
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(16.dp))
        )

        if (isEditing) {
            // Move gesture overlay over the widget body
            val snapToGrid = draft.snapToGrid
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(scheme.primary.copy(alpha = 0.14f), RoundedCornerShape(18.dp))
                    .border(2.dp, scheme.primary, RoundedCornerShape(18.dp))
                    .pointerInput(cellWidthPx, cellHeightPx, snapToGrid, horizontalDirection) {
                        var dragCols = 0f
                        var dragRows = 0f
                        val maxOffsetDp = HomeWidgetItem.MAX_FINE_OFFSET_DP
                        val maxOffsetPx = maxOffsetDp.dp.toPx()
                        detectDragGestures(
                            onDragStart = {
                                if (snapToGrid) {
                                    dragCols = 0f
                                    dragRows = 0f
                                } else {
                                    dragCols = draft.col + draft.offsetXDp.dp.toPx() / cellWidthPx
                                    dragRows = draft.row + draft.offsetYDp.dp.toPx() / cellHeightPx
                                }
                            },
                            onDragEnd = { latestCommit(draft) },
                            onDragCancel = { latestCommit(draft) },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                val current = draft
                                val maxCol = HomeWidgetItem.GRID_COLUMNS - current.colSpan
                                val maxRow = HomeWidgetItem.GRID_ROWS - current.rowSpan
                                dragCols += dragAmount.x * horizontalDirection / cellWidthPx
                                dragRows += dragAmount.y / cellHeightPx
                                if (snapToGrid) {
                                    val deltaCols = dragCols.toInt()
                                    val deltaRows = dragRows.toInt()
                                    if (deltaCols != 0 || deltaRows != 0) {
                                        dragCols -= deltaCols
                                        dragRows -= deltaRows
                                        draft = current.copy(
                                            col = (current.col + deltaCols).coerceIn(0, maxCol),
                                            row = (current.row + deltaRows).coerceIn(0, maxRow)
                                        )
                                    }
                                } else {
                                    dragCols = dragCols.coerceIn(0f, maxCol.toFloat())
                                    dragRows = dragRows.coerceIn(0f, maxRow.toFloat())
                                    val col = fineDragCell(dragCols, current.col, maxOffsetPx / cellWidthPx)
                                    val row = fineDragCell(dragRows, current.row, maxOffsetPx / cellHeightPx)
                                    draft = current.copy(
                                        col = col,
                                        row = row,
                                        offsetXDp = ((dragCols - col) * cellWidthPx).toDp().value
                                            .coerceIn(-maxOffsetDp, maxOffsetDp),
                                        offsetYDp = ((dragRows - row) * cellHeightPx).toDp().value
                                            .coerceIn(-maxOffsetDp, maxOffsetDp)
                                    )
                                }
                            }
                        )
                    }
            )

            // Left edge resize handle
            EdgeResizeHandle(
                horizontal = false,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = (-10).dp),
                onResizeDelta = { dx, _ ->
                    val deltaCols = (dx / cellWidthPx).toInt()
                    if (deltaCols != 0) {
                        val right = draft.col + draft.colSpan
                        val newCol = (draft.col + deltaCols).coerceIn(0, right - HomeWidgetItem.MIN_COL_SPAN)
                        val newSpan = right - newCol
                        draft = draft.copy(col = newCol, colSpan = newSpan)
                        deltaCols * cellWidthPx
                    } else 0f
                },
                onCommit = { latestCommit(draft) }
            )

            // Right edge resize handle
            EdgeResizeHandle(
                horizontal = false,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .offset(x = 10.dp),
                onResizeDelta = { dx, _ ->
                    val deltaCols = (dx / cellWidthPx).toInt()
                    if (deltaCols != 0) {
                        val newSpan = (draft.colSpan + deltaCols).coerceIn(
                            HomeWidgetItem.MIN_COL_SPAN,
                            HomeWidgetItem.GRID_COLUMNS - draft.col
                        )
                        draft = draft.copy(colSpan = newSpan)
                        deltaCols * cellWidthPx
                    } else 0f
                },
                onCommit = { latestCommit(draft) }
            )

            // Top edge resize handle
            EdgeResizeHandle(
                horizontal = true,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-10).dp),
                onResizeDelta = { _, dy ->
                    val deltaRows = (dy / cellHeightPx).toInt()
                    if (deltaRows != 0) {
                        val bottom = draft.row + draft.rowSpan
                        val newRow = (draft.row + deltaRows).coerceIn(0, bottom - HomeWidgetItem.MIN_ROW_SPAN)
                        val newSpan = bottom - newRow
                        draft = draft.copy(row = newRow, rowSpan = newSpan)
                        deltaRows * cellHeightPx
                    } else 0f
                },
                onCommit = { latestCommit(draft) }
            )

            // Bottom edge resize handle
            EdgeResizeHandle(
                horizontal = true,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .offset(y = 10.dp),
                onResizeDelta = { _, dy ->
                    val deltaRows = (dy / cellHeightPx).toInt()
                    if (deltaRows != 0) {
                        val newSpan = (draft.rowSpan + deltaRows).coerceIn(
                            HomeWidgetItem.MIN_ROW_SPAN,
                            HomeWidgetItem.GRID_ROWS - draft.row
                        )
                        draft = draft.copy(rowSpan = newSpan)
                        deltaRows * cellHeightPx
                    } else 0f
                },
                onCommit = { latestCommit(draft) }
            )
        }
    }

    if (isEditing) {
        var showFineControls by remember { mutableStateOf(false) }

        fun commitEdit(updated: HomeWidgetItem) {
            draft = updated.clamped()
            latestCommit(draft)
        }

        FloatingWidgetControls(
            widgetCenterXPx = xPx + wPx / 2f,
            widgetTopPx = yPx,
            widgetBottomPx = yPx + hPx
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = scheme.surfaceContainerHigh,
                contentColor = scheme.onSurface,
                tonalElevation = 6.dp,
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "${draft.colSpan}×${draft.rowSpan}",
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.primary,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                    FilledTonalIconToggleButton(
                        checked = showFineControls,
                        onCheckedChange = { showFineControls = it },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Layers,
                            contentDescription = "Fine position & elevation",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    if (onConfigure != null) {
                        IconButton(
                            onClick = onConfigure,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                Icons.Outlined.Tune,
                                contentDescription = "Configure widget",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = onRemove,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            Icons.Outlined.Delete,
                            contentDescription = "Remove widget",
                            tint = scheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onDone,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Check,
                            contentDescription = "Done editing widget",
                            tint = scheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            if (showFineControls) {
                FineWidgetControls(
                    widget = draft,
                    onNudge = { dx, dy ->
                        commitEdit(
                            draft.copy(
                                offsetXDp = draft.offsetXDp + dx * horizontalDirection,
                                offsetYDp = draft.offsetYDp + dy
                            )
                        )
                    },
                    onReset = { commitEdit(draft.copy(offsetXDp = 0f, offsetYDp = 0f)) },
                    onChangeLayer = { commitEdit(draft.copy(zIndex = draft.zIndex + it)) },
                    onToggleSnap = { commitEdit(draft.copy(snapToGrid = !draft.snapToGrid)) }
                )
            }
        }
    }
}

private fun fineDragCell(position: Float, currentCell: Int, maxOffset: Float): Int {
    val cell = currentCell + (position - currentCell).toInt()
    // A wide cell can exceed the allowed fine offset before the next grid line.
    return if (abs(position - cell) <= maxOffset) cell else position.roundToInt()
}

@Composable
private fun FloatingWidgetControls(
    widgetCenterXPx: Float,
    widgetTopPx: Float,
    widgetBottomPx: Float,
    content: @Composable () -> Unit
) {
    Layout(content = content, modifier = Modifier.fillMaxSize().zIndex(101f)) { measurables, constraints ->
        val childConstraints = constraints.copy(minWidth = 0, minHeight = 0)
        val toolbar = measurables[0].measure(childConstraints)
        val remainingHeight = constraints.maxHeight - toolbar.height
        val panelGap = 6.dp.roundToPx().coerceAtMost(remainingHeight)
        val panel = measurables.getOrNull(1)?.measure(
            childConstraints.copy(maxHeight = remainingHeight - panelGap)
        )
        val panelHeight = if (panel == null) 0 else panel.height + panelGap
        val controlsHeight = toolbar.height + panelHeight
        val widgetGap = 12.dp.roundToPx()
        val spaceAbove = widgetTopPx - widgetGap
        val spaceBelow = constraints.maxHeight - widgetBottomPx - widgetGap
        val above = spaceAbove >= controlsHeight || (spaceBelow < controlsHeight && spaceAbove >= spaceBelow)
        val top = if (above) spaceAbove - controlsHeight else widgetBottomPx + widgetGap
        val y = top.roundToInt().coerceIn(0, constraints.maxHeight - controlsHeight)

        fun xFor(width: Int): Int = (widgetCenterXPx - width / 2f).roundToInt()
            .coerceIn(0, constraints.maxWidth - width)

        layout(constraints.maxWidth, constraints.maxHeight) {
            toolbar.placeRelative(xFor(toolbar.width), y + if (above) panelHeight else 0)
            if (panel != null) {
                panel.placeRelative(xFor(panel.width), if (above) y else y + toolbar.height + panelGap)
            }
        }
    }
}

@Composable
private fun FineWidgetControls(
    widget: HomeWidgetItem,
    onNudge: (Float, Float) -> Unit,
    onReset: () -> Unit,
    onChangeLayer: (Int) -> Unit,
    onToggleSnap: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = scheme.surfaceContainerHigh,
        contentColor = scheme.onSurface,
        tonalElevation = 6.dp,
        shadowElevation = 8.dp
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                WidgetControlButton(Icons.Rounded.ChevronLeft, "Nudge left", { onNudge(-2f, 0f) })
                WidgetControlButton(Icons.Rounded.KeyboardArrowUp, "Nudge up", { onNudge(0f, -2f) })
                WidgetControlButton(Icons.Rounded.KeyboardArrowDown, "Nudge down", { onNudge(0f, 2f) })
                WidgetControlButton(Icons.Rounded.ChevronRight, "Nudge right", { onNudge(2f, 0f) })
                WidgetControlButton(
                    Icons.Rounded.RestartAlt, "Reset fine position", onReset,
                    enabled = widget.offsetXDp != 0f || widget.offsetYDp != 0f
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                WidgetControlButton(
                    Icons.Rounded.Remove, "Send backward", { onChangeLayer(-1) },
                    enabled = widget.zIndex > HomeWidgetItem.MIN_Z_INDEX
                )
                Text("Layer ${widget.zIndex}", style = MaterialTheme.typography.labelLarge)
                WidgetControlButton(
                    Icons.Rounded.Add, "Bring forward", { onChangeLayer(1) },
                    enabled = widget.zIndex < HomeWidgetItem.MAX_Z_INDEX
                )
            }
            FilterChip(
                selected = widget.snapToGrid,
                onClick = onToggleSnap,
                label = { Text(if (widget.snapToGrid) "Grid snap: On" else "Grid snap: Off") }
            )
        }
    }
}

@Composable
private fun WidgetControlButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true
) {
    IconButton(onClick = onClick, enabled = enabled, modifier = Modifier.size(40.dp)) {
        Icon(icon, contentDescription = label, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun EdgeResizeHandle(
    horizontal: Boolean,
    modifier: Modifier = Modifier,
    onResizeDelta: (dx: Float, dy: Float) -> Float,
    onCommit: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val latestResize by rememberUpdatedState(onResizeDelta)
    val latestCommit by rememberUpdatedState(onCommit)

    Box(
        modifier = modifier
            .size(36.dp)
            .pointerInput(horizontal) {
                var accX = 0f
                var accY = 0f
                detectDragGestures(
                    onDragStart = {
                        accX = 0f
                        accY = 0f
                    },
                    onDragEnd = { latestCommit() },
                    onDragCancel = { latestCommit() },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        accX += dragAmount.x
                        accY += dragAmount.y
                        val consumed = latestResize(accX, accY)
                        if (consumed != 0f) {
                            if (horizontal) accY -= consumed else accX -= consumed
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .then(
                    if (horizontal) Modifier.width(28.dp).height(8.dp)
                    else Modifier.width(8.dp).height(28.dp)
                )
                .background(scheme.primary, CircleShape)
                .border(1.5.dp, Color.White.copy(alpha = 0.85f), CircleShape)
        )
    }
}

private fun updateWidgetHostSize(
    hostView: PetalAppWidgetHostView,
    widthDp: Int,
    heightDp: Int
) {
    runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            hostView.updateAppWidgetSize(
                Bundle(),
                listOf(SizeF(widthDp.toFloat(), heightDp.toFloat()))
            )
        } else {
            @Suppress("DEPRECATION")
            hostView.updateAppWidgetSize(Bundle(), widthDp, heightDp, widthDp, heightDp)
        }
    }
}
