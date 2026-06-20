package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AuditReport

@Composable
fun HistoryScreen(
    historyList: List<AuditReport>,
    scoreTrends: List<Int>,
    searchQuery: String,
    onQueryChange: (String) -> Unit,
    onSelectAudit: (AuditReport) -> Unit,
    onDeleteAudit: (String) -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
    ) {
        // Search & Filter Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onQueryChange,
            placeholder = { Text("Search previous audits...") },
            singleLine = true,
            leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = "Search") },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(imageVector = Icons.Default.Clear, contentDescription = "Clear")
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("history_search_input"),
            shape = RoundedCornerShape(12.dp)
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (historyList.isEmpty()) {
            EmptyHistoryState()
        } else {
            // Trend graph section
            if (scoreTrends.size >= 2) {
                Text(
                    text = "SEO SCORE PERFORMANCE TREND",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                    letterSpacing = 1.sp,
                    modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
                )

                TrendChart(scores = scoreTrends)
                Spacer(modifier = Modifier.height(20.dp))
            }

            // List tools header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Saved Audits (${historyList.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                TextButton(
                    onClick = { showDeleteConfirm = true },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Icon(imageVector = Icons.Default.DeleteSweep, contentDescription = "Clear all", modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Clear All", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // History lazy column
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(historyList, key = { it.url }) { audit ->
                    HistoryAuditCard(
                        audit = audit,
                        onTap = { onSelectAudit(audit) },
                        onDelete = { onDeleteAudit(audit.url) }
                    )
                }
            }
        }
    }

    // Confirmation dialog
    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Wipe Audited Scans?") },
            text = { Text("This will permanently delete all saved SEO scans and history logs from your device database.") },
            confirmButton = {
                Button(
                    onClick = {
                        onClearAll()
                        showDeleteConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Clear Database")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun TrendChart(scores: List<Int>) {
    val chartColor = Color(0xFF38BDF8)
    val chartGradient = Brush.verticalGradient(
        colors = listOf(
            chartColor.copy(alpha = 0.35f),
            Color.Transparent
        )
    )
    val gridColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.08f)
    val bgColor = MaterialTheme.colorScheme.background

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(110.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.15f))
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 12.dp, horizontal = 20.dp)
        ) {
            val width = size.width
            val height = size.height

            val maxVal = 100f
            val minVal = 0f

            val sizeX = scores.size
            val sizeY = maxVal - minVal

            val points = scores.mapIndexed { index, score ->
                val x = if (sizeX > 1) {
                    index * (width / (sizeX - 1))
                } else {
                    width / 2
                }
                
                val relativeScore = (score - minVal) / sizeY
                val y = height - (relativeScore * height)
                Offset(x, y)
            }

            // Draw Y Grid lines
            for (i in 1..3) {
                val yGrid = height * (i / 4f)
                drawLine(
                    color = gridColor,
                    start = Offset(0f, yGrid),
                    end = Offset(width, yGrid),
                    strokeWidth = 1.dp.toPx()
                )
            }

            if (points.isNotEmpty()) {
                val fillPath = Path()
                fillPath.moveTo(points.first().x, height)
                
                val strokePath = Path()
                strokePath.moveTo(points.first().x, points.first().y)

                for (i in 1 until points.size) {
                    val pAction = points[i]
                    val pPrev = points[i - 1]
                    
                    // Control points for bezier curvatures
                    val controlX = (pAction.x + pPrev.x) / 2
                    
                    strokePath.cubicTo(
                        controlX, pPrev.y,
                        controlX, pAction.y,
                        pAction.x, pAction.y
                    )
                    
                    fillPath.cubicTo(
                        controlX, pPrev.y,
                        controlX, pAction.y,
                        pAction.x, pAction.y
                    )
                }

                fillPath.lineTo(points.last().x, height)
                fillPath.close()

                // Draw filled gradient area
                drawPath(path = fillPath, brush = chartGradient)

                // Draw solid spline border
                drawPath(
                    path = strokePath,
                    color = chartColor,
                    style = Stroke(width = 2.5.dp.toPx())
                )

                // Draw point circles
                points.forEachIndexed { idx, p ->
                    drawCircle(
                        color = bgColor,
                        radius = 4.dp.toPx(),
                        center = p
                    )
                    drawCircle(
                        color = chartColor,
                        radius = 2.5.dp.toPx(),
                        center = p
                    )
                }
            }
        }
    }
}

@Composable
fun EmptyHistoryState() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Dataset,
                contentDescription = "Empty",
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.size(32.dp)
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "No Scans Recorded Yet",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Initiate an analysis from the Home panel. Your results will automatically persist in the history drawer.",
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f),
            modifier = Modifier.padding(horizontal = 12.dp)
        )
    }
}

@Composable
fun HistoryAuditCard(
    audit: AuditReport,
    onTap: () -> Unit,
    onDelete: () -> Unit
) {
    val scoreColor = when {
        audit.overallScore >= 80 -> Color(0xFF10B981)
        audit.overallScore >= 60 -> Color(0xFFF59E0B)
        else -> Color(0xFFEF4444)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onTap() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Rounded score bullet
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(scoreColor.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = audit.overallScore.toString(),
                    color = scoreColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Body content
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = audit.url,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                     text = android.text.format.DateFormat.format("MMM dd yyyy, h:mm a", audit.timestamp).toString(),
                     fontSize = 11.sp,
                     color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
            }

            // Delete trigger button
            IconButton(onClick = onDelete) {
                Icon(
                     imageVector = Icons.Default.DeleteOutline,
                     contentDescription = "Delete",
                     tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                     modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
