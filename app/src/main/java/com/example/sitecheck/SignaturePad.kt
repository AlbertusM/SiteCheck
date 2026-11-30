package com.sitecheck.app.ui.detail

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import java.io.File
import java.io.FileOutputStream

private data class StrokeLine(
    val points: List<Offset>
)

@Composable
fun SignaturePadSection(
    inspectionId: Long,
    title: String,
    signerSubtitle: String,
    filePrefix: String,
    savedSignaturePath: String?,
    onSignatureSaved: (String) -> Unit,
    onClearSavedSignature: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val strokes = remember(filePrefix) { mutableStateListOf<StrokeLine>() }
    var currentPoints by remember(filePrefix) { mutableStateOf<List<Offset>>(emptyList()) }
    var canvasSize by remember(filePrefix) { mutableStateOf(IntSize(800, 320)) }
    var redrawTrigger by remember(filePrefix) { mutableIntStateOf(0) }
    var isEditingSignature by remember(filePrefix, savedSignaturePath) {
        mutableStateOf(savedSignaturePath == null)
    }

    val hasDrawnStrokes = strokes.isNotEmpty() || currentPoints.isNotEmpty()

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (signerSubtitle.isNotBlank()) {
                        Text(
                            text = signerSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (savedSignaturePath != null && !isEditingSignature) {
                    Text(
                        text = "PNG Saved",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            if (!isEditingSignature && savedSignaturePath != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(145.dp)
                ) {
                    AsyncImage(
                        model = File(savedSignaturePath),
                        contentDescription = "$title image",
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            strokes.clear()
                            currentPoints = emptyList()
                            isEditingSignature = true
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Re-sign")
                    }
                    OutlinedButton(
                        onClick = {
                            deleteSignatureFile(savedSignaturePath)
                            strokes.clear()
                            currentPoints = emptyList()
                            onClearSavedSignature()
                            isEditingSignature = true
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Remove")
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .background(Color.White, RoundedCornerShape(8.dp))
                        .onSizeChanged { canvasSize = it }
                        .pointerInput(filePrefix) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    currentPoints = listOf(offset)
                                    redrawTrigger++
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    currentPoints = currentPoints + change.position
                                    redrawTrigger++
                                },
                                onDragEnd = {
                                    if (currentPoints.isNotEmpty()) {
                                        strokes.add(StrokeLine(currentPoints))
                                        currentPoints = emptyList()
                                        redrawTrigger++
                                    }
                                },
                                onDragCancel = {
                                    currentPoints = emptyList()
                                    redrawTrigger++
                                }
                            )
                        }
                ) {
                    if (!hasDrawnStrokes) {
                        Text(
                            text = "Sign inside box with finger or stylus",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF64748B),
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }

                    Canvas(
                        modifier = Modifier.fillMaxSize()
                    ) {
                        @Suppress("UNUSED_EXPRESSION")
                        redrawTrigger
                        val strokeStyle = Stroke(
                            width = 6f,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                        for (line in strokes) {
                            val path = buildComposePath(line.points)
                            drawPath(
                                path = path,
                                color = Color(0xFF0F172A),
                                style = strokeStyle
                            )
                        }
                        if (currentPoints.isNotEmpty()) {
                            val activePath = buildComposePath(currentPoints)
                            drawPath(
                                path = activePath,
                                color = Color(0xFF0F172A),
                                style = strokeStyle
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            strokes.clear()
                            currentPoints = emptyList()
                            redrawTrigger++
                        },
                        enabled = hasDrawnStrokes,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Clear,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Clear")
                    }

                    Button(
                        onClick = {
                            val allLines = if (currentPoints.isNotEmpty()) {
                                strokes + StrokeLine(currentPoints)
                            } else {
                                strokes.toList()
                            }
                            val filePath = saveSignaturePng(
                                context = context,
                                inspectionId = inspectionId,
                                filePrefix = filePrefix,
                                lines = allLines,
                                width = canvasSize.width.coerceAtLeast(300),
                                height = canvasSize.height.coerceAtLeast(150)
                            )
                            strokes.clear()
                            currentPoints = emptyList()
                            isEditingSignature = false
                            onSignatureSaved(filePath)
                        },
                        enabled = hasDrawnStrokes,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save PNG")
                    }
                }
            }
        }
    }
}

private fun buildComposePath(points: List<Offset>): Path {
    val path = Path()
    if (points.isEmpty()) return path
    path.moveTo(points.first().x, points.first().y)
    for (i in 1 until points.size) {
        val prev = points[i - 1]
        val curr = points[i]
        val midX = (prev.x + curr.x) / 2f
        val midY = (prev.y + curr.y) / 2f
        path.quadraticTo(prev.x, prev.y, midX, midY)
    }
    if (points.size > 1) {
        path.lineTo(points.last().x, points.last().y)
    }
    return path
}

private fun saveSignaturePng(
    context: Context,
    inspectionId: Long,
    filePrefix: String,
    lines: List<StrokeLine>,
    width: Int,
    height: Int
): String {
    val dir = File(context.filesDir, "signatures").apply {
        if (!exists()) mkdirs()
    }
    val outFile = File(dir, "sig_${filePrefix}_${inspectionId}_${System.currentTimeMillis()}.png")

    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bitmap)
    canvas.drawColor(AndroidColor.WHITE)

    val paint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#0F172A")
        style = AndroidPaint.Style.STROKE
        strokeWidth = 6f
        strokeCap = AndroidPaint.Cap.ROUND
        strokeJoin = AndroidPaint.Join.ROUND
    }

    for (line in lines) {
        if (line.points.isEmpty()) continue
        val androidPath = AndroidPath()
        androidPath.moveTo(line.points.first().x, line.points.first().y)
        for (i in 1 until line.points.size) {
            val prev = line.points[i - 1]
            val curr = line.points[i]
            val midX = (prev.x + curr.x) / 2f
            val midY = (prev.y + curr.y) / 2f
            androidPath.quadTo(prev.x, prev.y, midX, midY)
        }
        if (line.points.size > 1) {
            androidPath.lineTo(line.points.last().x, line.points.last().y)
        }
        canvas.drawPath(androidPath, paint)
    }

    FileOutputStream(outFile).use { stream ->
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        stream.flush()
    }
    bitmap.recycle()

    return outFile.absolutePath
}

private fun deleteSignatureFile(path: String) {
    val file = File(path)
    if (file.exists()) {
        file.delete()
    }
}