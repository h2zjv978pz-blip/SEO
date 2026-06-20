package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.viewmodel.AuditState
import com.example.ui.viewmodel.SaasTab
import com.example.ui.viewmodel.SaasViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainDashboardScreen(
    viewModel: SaasViewModel,
    modifier: Modifier = Modifier
) {
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val isDarkMode by viewModel.isDarkMode.collectAsStateWithLifecycle()
    val useForceMock by viewModel.useForceMock.collectAsStateWithLifecycle()
    val pdfExportMessage by viewModel.isPdfExported.collectAsStateWithLifecycle()

    val auditState by viewModel.auditState.collectAsStateWithLifecycle()
    val competitorState by viewModel.competitorState.collectAsStateWithLifecycle()
    
    val filteredHistory by viewModel.filteredAuditHistory.collectAsStateWithLifecycle()
    val scoreTrends by viewModel.scoreTrends.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "SEO Genius",
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "AI",
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF6366F1),
                            modifier = Modifier
                                .background(Color(0xFF6366F1).copy(alpha = 0.08f))
                                .padding(horizontal = 4.dp)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            NavigationBar(
                modifier = Modifier
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .testTag("saas_bottom_navigation"),
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                // Bottom Tab Items
                NavigationBarItem(
                    selected = currentTab == SaasTab.HOME,
                    onClick = { viewModel.selectTab(SaasTab.HOME) },
                    icon = { Icon(imageVector = Icons.Default.Search, contentDescription = "Home Audit") },
                    label = { Text("Audit") },
                    modifier = Modifier.testTag("nav_tab_home")
                )

                NavigationBarItem(
                    selected = currentTab == SaasTab.COMPETITORS,
                    onClick = { viewModel.selectTab(SaasTab.COMPETITORS) },
                    icon = { Icon(imageVector = Icons.Default.CompareArrows, contentDescription = "Competitor Gap") },
                    label = { Text("Competitors") },
                    modifier = Modifier.testTag("nav_tab_competitor")
                )

                NavigationBarItem(
                    selected = currentTab == SaasTab.HISTORY,
                    onClick = { viewModel.selectTab(SaasTab.HISTORY) },
                    icon = { Icon(imageVector = Icons.Default.Dataset, contentDescription = "History Logs") },
                    label = { Text("History") },
                    modifier = Modifier.testTag("nav_tab_history")
                )

                NavigationBarItem(
                    selected = currentTab == SaasTab.SETTINGS,
                    onClick = { viewModel.selectTab(SaasTab.SETTINGS) },
                    icon = { Icon(imageVector = Icons.Default.Settings, contentDescription = "Plan Settings") },
                    label = { Text("Plan") },
                    modifier = Modifier.testTag("nav_tab_settings")
                )
            }
        },
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentTab) {
                SaasTab.HOME -> {
                    // Decide if showing input Homepage or live results View
                    if (auditState is AuditState.Idle) {
                        HomeScreen(
                            auditState = auditState,
                            onAnalyze = { url -> viewModel.performWebsiteAudit(url) }
                        )
                    } else {
                        AuditResultScreen(
                            auditState = auditState,
                            onBack = { viewModel.resetAuditState() },
                            onExportPdf = { url -> viewModel.exportReportToPdf(url) },
                            pdfExportingMessage = pdfExportMessage
                        )
                    }
                }

                SaasTab.COMPETITORS -> {
                    CompetitorScreen(
                        competitorState = competitorState,
                        onCompare = { site, comp -> viewModel.performCompetitorAnalysis(site, comp) },
                        onReset = { viewModel.resetCompetitorState() }
                    )
                }

                SaasTab.HISTORY -> {
                    HistoryScreen(
                        historyList = filteredHistory,
                        scoreTrends = scoreTrends,
                        searchQuery = searchQuery,
                        onQueryChange = { query -> viewModel.updateSearchQuery(query) },
                        onSelectAudit = { report -> 
                            viewModel.selectAuditReport(report)
                        },
                        onDeleteAudit = { url -> viewModel.deleteAudit(url) },
                        onClearAll = { viewModel.clearHistory() }
                    )
                }

                SaasTab.SETTINGS -> {
                    SettingsScreen(
                        isDarkMode = isDarkMode,
                        onDarkModeToggle = { enabled -> viewModel.setDarkMode(enabled) },
                        useForceMock = useForceMock,
                        onForceMockToggle = { enabled -> viewModel.setForceMock(enabled) }
                    )
                }
            }
        }
    }
}
