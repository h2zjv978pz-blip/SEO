package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AuditReport
import com.example.ui.viewmodel.AuditState

@OptIn(ExperimentalAnimationApi::class, ExperimentalLayoutApi::class)
@Composable
fun AuditResultScreen(
    auditState: AuditState,
    onBack: () -> Unit,
    onExportPdf: (String) -> Unit,
    pdfExportingMessage: String?,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        when (auditState) {
            is AuditState.Idle -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No audit in progress. Begin from the Home tab.")
                }
            }

            is AuditState.Loading -> {
                AuditLoadingView(stepName = auditState.step)
            }

            is AuditState.Error -> {
                AuditErrorView(message = auditState.message, onBack = onBack)
            }

            is AuditState.Success -> {
                AuditSuccessView(
                    report = auditState.report,
                    onBack = onBack,
                    onExportPdf = onExportPdf,
                    pdfExportingMessage = pdfExportingMessage
                )
            }
        }
    }
}

// --- Loading Component ---

@Composable
fun AuditLoadingView(stepName: String) {
    val infiniteTransition = rememberInfiniteTransition(label = "loadingOrbits")
    val angle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "angle"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(140.dp)
        ) {
            // Animated Canvas Rotating Ring
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawArc(
                    color = Color(0xFF6366F1).copy(alpha = 0.2f),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = Color(0xFF38BDF8),
                    startAngle = angle,
                    sweepAngle = 100f,
                    useCenter = false,
                    style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            Icon(
                imageVector = Icons.Default.AutoAwesome,
                contentDescription = "Computing",
                tint = Color(0xFF6366F1),
                modifier = Modifier
                    .size(48.dp)
                    .rotate(angle * 0.5f)
            )
        }

        Spacer(modifier = Modifier.height(32.dp))

        Text(
            text = "SEO Genius AI Crawling",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = stepName,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 24.dp)
        )

        Spacer(modifier = Modifier.height(48.dp))

        // Progress indicators checklist
        LinearProgressIndicator(
            color = Color(0xFF6366F1),
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .width(200.dp)
                .clip(CircleShape)
        )
    }
}

// --- Error Component ---

@Composable
fun AuditErrorView(message: String, onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.errorContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = "Error",
                tint = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.size(36.dp)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Audit Interrupted",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        Spacer(modifier = Modifier.height(32.dp))

        Button(
            onClick = onBack,
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("Back to Search")
        }
    }
}

// --- Success Component ---

@Composable
fun AuditSuccessView(
    report: AuditReport,
    onBack: () -> Unit,
    onExportPdf: (String) -> Unit,
    pdfExportingMessage: String?
) {
    var selectedTab by remember { mutableStateOf(0) } // 0: Core Issues, 1: Technical & SEO, 2: UX & Speed

    Column(modifier = Modifier.fillMaxSize()) {
        // Upper topbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onBack) {
                Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back")
            }

            Text(
                text = report.url,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
                textAlign = TextAlign.Center
            )

            Button(
                onClick = { onExportPdf(report.url) },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.testTag("export_pdf_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.FileDownload,
                    contentDescription = "PDF",
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Export PDF", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        // Display overlay toast when exporting PDF
        AnimatedVisibility(
            visible = pdfExportingMessage != null,
            enter = fadeIn() + slideInVertically(),
            exit = fadeOut() + slideOutVertically()
        ) {
            pdfExportingMessage?.let {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF312E81))
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = it,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // Scrollable content
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            // Score summary panel
            item {
                ScoreSummaryPanel(report = report)
                Spacer(modifier = Modifier.height(20.dp))
            }

            // Sub score cards
            item {
                SubScorePanel(report = report)
                Spacer(modifier = Modifier.height(24.dp))
            }

            // Document Navigation tab Row
            item {
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = Color.Transparent,
                    contentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(bottom = 16.dp)
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("Priority Plan", fontWeight = FontWeight.Bold, fontSize = 13.sp) }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("SEO & Content", fontWeight = FontWeight.Bold, fontSize = 13.sp) }
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        text = { Text("Speed & UX", fontWeight = FontWeight.Bold, fontSize = 13.sp) }
                    )
                }
            }

            // Tab Content
            when (selectedTab) {
                0 -> {
                    item {
                        ActionPlanSection(
                            title = "Critical Issues to Address",
                            issues = report.criticalIssues,
                            tint = Color(0xFFEF4444),
                            icon = Icons.Default.Error
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                    }
                    item {
                        ActionPlanSection(
                            title = "Important Improvements",
                            issues = report.importantImprovements,
                            tint = Color(0xFFF59E0B),
                            icon = Icons.Default.Warning
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                    }
                    item {
                        ActionPlanSection(
                            title = "Quick Wins Available",
                            issues = report.quickWins,
                            tint = Color(0xFF10B981),
                            icon = Icons.Default.AddTask
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                    }
                    item {
                        ActionPlanSection(
                            title = "Long-Term Growth Scope",
                            issues = report.longTermGrowth,
                            tint = Color(0xFF3B82F6),
                            icon = Icons.Default.Timeline
                        )
                    }
                }

                1 -> {
                    item {
                        DetailedMetricCard(
                            title = "Meta Title Tag",
                            status = report.metaTitleStatus,
                            analysis = report.metaTitle,
                            suggestion = report.metaTitleSuggestion
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                    item {
                        DetailedMetricCard(
                            title = "Meta Description Tag",
                            status = report.metaDescStatus,
                            analysis = report.metaDescription,
                            suggestion = report.metaDescSuggestion
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                    item {
                        DetailedMetricCard(
                            title = "Heading Hierarchical Structure",
                            status = report.headingStatus,
                            analysis = report.headingStructure,
                            suggestion = report.headingSuggestion
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                    item {
                        DetailedMetricCard(
                            title = "Primary Key Phrases Used",
                            status = report.keywordStatus,
                            analysis = "Identified keywords: " + report.keywordsUsed.joinToString(", "),
                            suggestion = report.keywordSuggestion
                        )
                    }
                }

                2 -> {
                    item {
                        DetailedMetricCard(
                            title = "Page Load Speed",
                            status = report.speedStatus,
                            analysis = report.pageSpeed,
                            suggestion = report.speedSuggestion
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                    item {
                        DetailedMetricCard(
                            title = "Mobile Responsiveness",
                            status = report.mobileStatus,
                            analysis = report.mobileFriendly,
                            suggestion = report.mobileSuggestion
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                    item {
                        DetailedMetricCard(
                            title = "Contrast & Accessibility",
                            status = report.accessibilityStatus,
                            analysis = report.accessibility,
                            suggestion = report.accessibilitySuggestion
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                    item {
                        DetailedMetricCard(
                            title = "CTAs & Conversions",
                            status = report.ctaStatus,
                            analysis = report.contentReadability,
                            suggestion = report.ctaSuggestion
                        )
                    }
                }
            }
        }
    }
}

// --- Supplementary Layout Components ---

@Composable
fun ScoreSummaryPanel(report: AuditReport) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Circular Score Dial
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(100.dp)
            ) {
                val animatedProgress = remember { Animatable(0f) }
                LaunchedEffect(report.overallScore) {
                    animatedProgress.animateTo(
                        targetValue = report.overallScore / 100f,
                        animationSpec = tween(1200, easing = FastOutSlowInEasing)
                    )
                }

                val indicatorColor = when {
                    report.overallScore >= 80 -> Color(0xFF10B981) // Green
                    report.overallScore >= 60 -> Color(0xFFF59E0B) // Orange
                    else -> Color(0xFFEF4444)                      // Red
                }

                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawArc(
                        color = Color.Gray.copy(alpha = 0.2f),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = indicatorColor,
                        startAngle = -90f,
                        sweepAngle = animatedProgress.value * 360f,
                        useCenter = false,
                        style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${(animatedProgress.value * 100).toInt()}",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Score",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.width(20.dp))

            Column {
                Text(
                    text = "Overall Audit Status",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                     text = when {
                         report.overallScore >= 80 -> "Well Optimized"
                         report.overallScore >= 60 -> "Needs Improvements"
                         else -> "Critical SEO Gaps"
                     },
                     style = MaterialTheme.typography.titleLarge,
                     fontWeight = FontWeight.ExtraBold,
                     color = when {
                         report.overallScore >= 80 -> Color(0xFF10B981)
                         report.overallScore >= 60 -> Color(0xFFF59E0B)
                         else -> Color(0xFFEF4444)
                     }
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Scanned ${android.text.format.DateFormat.format("MMM dd yyyy, h:mm a", report.timestamp)}",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
            }
        }
    }
}

@Composable
fun SubScorePanel(report: AuditReport) {
    val subScores = listOf(
        SubscoreData("Performance", report.performanceScore, Color(0xFF34D399)),
        SubscoreData("Content SEO", report.contentScore, Color(0xFFA78BFA)),
        SubscoreData("Mobile Ready", report.mobileScore, Color(0xFFFBBF24)),
        SubscoreData("UX Flow", report.uxScore, Color(0xFFEC4899)),
        SubscoreData("Technical", report.technicalScore, Color(0xFF38BDF8))
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f))
            .padding(16.dp)
    ) {
        Text(
            text = "EVALUATION BREAKDOWN",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            letterSpacing = 1.sp,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        subScores.forEach { item ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.width(96.dp)
                )

                Spacer(modifier = Modifier.width(8.dp))

                Box(modifier = Modifier.weight(1f)) {
                    val progressAnim = remember { Animatable(0f) }
                    LaunchedEffect(item.score) {
                        progressAnim.animateTo(
                            item.score / 100f,
                            animationSpec = tween(1200, delayMillis = 200, easing = LinearOutSlowInEasing)
                        )
                    }

                    LinearProgressIndicator(
                        progress = { progressAnim.value },
                        color = item.color,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Text(
                    text = "${item.score}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = item.color,
                    modifier = Modifier.width(28.dp),
                    textAlign = TextAlign.End
                )
            }
        }
    }
}

data class SubscoreData(val title: String, val score: Int, val color: Color)

@Composable
fun ActionPlanSection(
    title: String,
    issues: List<String>,
    tint: Color,
    icon: ImageVector
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = tint.copy(alpha = 0.04f)
        ),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.15f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                     imageVector = icon,
                     contentDescription = "Alert",
                     tint = tint,
                     modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = tint,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            issues.forEachIndexed { idx, issue ->
                Row(
                    modifier = Modifier.padding(vertical = 4.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = "${idx + 1}.",
                        fontWeight = FontWeight.Bold,
                        color = tint,
                        fontSize = 13.sp,
                        modifier = Modifier.width(18.dp)
                    )
                    Text(
                        text = issue,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    }
}

@Composable
fun DetailedMetricCard(
    title: String,
    status: String,
    analysis: String,
    suggestion: String
) {
    val statusColor = when (status) {
        "Good" -> Color(0xFF10B981)
        "Warning" -> Color(0xFFF59E0B)
        else -> Color(0xFFEF4444)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header: Title + Status tag
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(statusColor.copy(alpha = 0.15f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = status,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = statusColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Analysis details
            Text(
                text = "ANALYSIS",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = analysis,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Suggestion block
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(statusColor.copy(alpha = 0.05f))
                    .border(1.dp, statusColor.copy(alpha = 0.15f), RoundedCornerShape(10.dp))
                    .padding(12.dp)
            ) {
                Column {
                    Text(
                        text = "GENIUS RECOMMENDATION",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = statusColor
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = suggestion,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
