package com.sitecheck.app.ui.detail

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material.icons.outlined.NorthEast
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path as ComposePath
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.io.File
import java.io.FileOutputStream
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

enum class MarkupTool {
    CIRCLE,
    ARROW
}

private data class MarkupShape(
    val tool: MarkupTool,
    val startNorm: Offset,
    val endNorm: Offset
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoMarkupDialog(
    photoFilePath: String,
    onDismiss: () -> Unit,
    onSaved: (String) -> Unit
) {
    val sourceBitmap = remember(photoFilePath) {
        BitmapFactory.decodeFile(photoFilePath)
    }
    if (sourceBitmap == null) {
        onDismiss()
        return
    }

    var activeTool by remember { mutableStateOf(MarkupTool.CIRCLE) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    val shapes = remember { mutableStateListOf<MarkupShape>() }
    var activeStartNorm by remember { mutableStateOf<Offset?>(null) }
    var activeCurrentNorm by remember { mutableStateOf<Offset?>(null) }

    fun toNorm(offset: Offset): Offset {
        val w = canvasSize.width.coerceAtLeast(1).toFloat()
        val h = canvasSize.height.coerceAtLeast(1).toFloat()
        return Offset(
            x = (offset.x / w).coerceIn(0f, 1f),
            y = (offset.y / h).coerceIn(0f, 1f)
        )
    }

    fun toPx(norm: Offset): Offset {
        val w = canvasSize.width.toFloat()
        val h = canvasSize.height.toFloat()
        return Offset(norm.x * w, norm.y * h)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Annotate Photo", fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Cancel markup"
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { if (shapes.isNotEmpty()) shapes.removeAt(shapes.lastIndex) },
                            enabled = shapes.isNotEmpty()
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Undo,
                                contentDescription = "Undo last shape"
                            )
                        }
                        IconButton(
                            onClick = {
                                val updatedPath = burnAnnotationsToFile(
                                    source = sourceBitmap,
                                    originalFilePath = photoFilePath,
                                    shapes = shapes.toList()
                                )
                                onSaved(updatedPath)
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = "Save annotated photo",
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = activeTool == MarkupTool.CIRCLE,
                        onClick = { activeTool = MarkupTool.CIRCLE },
                        label = { Text("Red Circle") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Circle,
                                contentDescription = null,
                                tint = Color.Red
                            )
                        }
                    )
                    FilterChip(
                        selected = activeTool == MarkupTool.ARROW,
                        onClick = { activeTool = MarkupTool.ARROW },
                        label = { Text("Red Arrow") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.NorthEast,
                                contentDescription = null,
                                tint = Color.Red
                            )
                        }
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .onSizeChanged { canvasSize = it },
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        bitmap = sourceBitmap.asImageBitmap(),
                        contentDescription = "Defect photo for markup",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )

                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(activeTool, canvasSize) {
                                detectDragGestures(
                                    onDragStart = { start ->
                                        val norm = toNorm(start)
                                        activeStartNorm = norm
                                        activeCurrentNorm = norm
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        activeCurrentNorm = toNorm(change.position)
                                    },
                                    onDragEnd = {
                                        val s = activeStartNorm
                                        val e = activeCurrentNorm
                                        if (s != null && e != null) {
                                            shapes.add(MarkupShape(activeTool, s, e))
                                        }
                                        activeStartNorm = null
                                        activeCurrentNorm = null
                                    },
                                    onDragCancel = {
                                        activeStartNorm = null
                                        activeCurrentNorm = null
                                    }
                                )
                            }
                    ) {
                        val allToDraw = buildList {
                            addAll(shapes)
                            val s = activeStartNorm
                            val e = activeCurrentNorm
                            if (s != null && e != null) {
                                add(MarkupShape(activeTool, s, e))
                            }
                        }

                        val strokePx = 4.dp.toPx()
                        for (shape in allToDraw) {
                            val p1 = toPx(shape.startNorm)
                            val p2 = toPx(shape.endNorm)
                            when (shape.tool) {
                                MarkupTool.CIRCLE -> {
                                    val radius = hypot(p2.x - p1.x, p2.y - p1.y).coerceAtLeast(8f)
                                    drawCircle(
                                        color = Color.Red,
                                        radius = radius,
                                        center = p1,
                                        style = Stroke(width = strokePx)
                                    )
                                }
                                MarkupTool.ARROW -> {
                                    drawLine(
                                        color = Color.Red,
                                        start = p1,
                                        end = p2,
                                        strokeWidth = strokePx,
                                        cap = StrokeCap.Round
                                    )
                                    val angle = atan2(p2.y - p1.y, p2.x - p1.x)
                                    val headLen = 14.dp.toPx()
                                    val spread = 0.5f
                                    val leftHead = Offset(
                                        x = p2.x - headLen * cos(angle - spread),
                                        y = p2.y - headLen * sin(angle - spread)
                                    )
                                    val rightHead = Offset(
                                        x = p2.x - headLen * cos(angle + spread),
                                        y = p2.y - headLen * sin(angle + spread)
                                    )
                                    val headPath = ComposePath().apply {
                                        moveTo(p2.x, p2.y)
                                        lineTo(leftHead.x, leftHead.y)
                                        moveTo(p2.x, p2.y)
                                        lineTo(rightHead.x, rightHead.y)
                                    }
                                    drawPath(
                                        path = headPath,
                                        color = Color.Red,
                                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun burnAnnotationsToFile(
    source: Bitmap,
    originalFilePath: String,
    shapes: List<MarkupShape>
): String {
    if (shapes.isEmpty()) return originalFilePath

    val mutable = source.copy(Bitmap.Config.ARGB_8888, true)
    val canvas = Canvas(mutable)
    val w = mutable.width.toFloat()
    val h = mutable.height.toFloat()
    val strokeWidth = (maxOf(w, h) * 0.008f).coerceAtLeast(4f)

    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.RED
        style = Paint.Style.STROKE
        this.strokeWidth = strokeWidth
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    for (shape in shapes) {
        val x1 = shape.startNorm.x * w
        val y1 = shape.startNorm.y * h
        val x2 = shape.endNorm.x * w
        val y2 = shape.endNorm.y * h

        when (shape.tool) {
            MarkupTool.CIRCLE -> {
                val radius = hypot(x2 - x1, y2 - y1).coerceAtLeast(8f)
                canvas.drawCircle(x1, y1, radius, paint)
            }
            MarkupTool.ARROW -> {
                canvas.drawLine(x1, y1, x2, y2, paint)
                val angle = atan2(y2 - y1, x2 - x1)
                val headLen = (strokeWidth * 3.5f).coerceAtLeast(16f)
                val spread = 0.5f
                val path = Path().apply {
                    moveTo(x2, y2)
                    lineTo(
                        x2 - headLen * cos(angle - spread),
                        y2 - headLen * sin(angle - spread)
                    )
                    moveTo(x2, y2)
                    lineTo(
                        x2 - headLen * cos(angle + spread),
                        y2 - headLen * sin(angle + spread)
                    )
                }
                canvas.drawPath(path, paint)
            }
        }
    }

    val outFile = File(
        File(originalFilePath).parentFile,
        "annotated_${System.currentTimeMillis()}.jpg"
    )
    FileOutputStream(outFile).use { stream ->
        mutable.compress(Bitmap.CompressFormat.JPEG, 90, stream)
    }
    mutable.recycle()

    val oldFile = File(originalFilePath)
    if (oldFile.exists() && oldFile.name.startsWith("annotated_")) {
        oldFile.delete()
    }
    return outFile.absolutePath
}