package com.example.ui.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

sealed interface AuditState {
    object Idle : AuditState
    data class Loading(val step: String) : AuditState
    data class Success(val report: AuditReport) : AuditState
    data class Error(val message: String) : AuditState
}

sealed interface CompetitorState {
    object Idle : CompetitorState
    object Loading : CompetitorState
    data class Success(val report: CompetitorReport) : CompetitorState
    data class Error(val message: String) : CompetitorState
}

enum class SaasTab {
    HOME, COMPETITORS, HISTORY, SETTINGS
}

class SaasViewModel(application: Application) : AndroidViewModel(application) {
    private val TAG = "SaasViewModel"
    
    private val database = SaaSAppDatabase.getDatabase(application)
    private val repository = SaasRepository(database.saasDao())

    // UI Navigation Tab
    private val _currentTab = MutableStateFlow(SaasTab.HOME)
    val currentTab: StateFlow<SaasTab> = _currentTab.asStateFlow()

    // Preferences & Settings States
    private val _isDarkMode = MutableStateFlow(true) // Premium dark vibe default
    val isDarkMode: StateFlow<Boolean> = _isDarkMode.asStateFlow()

    private val _useForceMock = MutableStateFlow(false) // Toggle to force mock fallback
    val useForceMock: StateFlow<Boolean> = _useForceMock.asStateFlow()

    private val _isPdfExported = MutableStateFlow<String?>(null) // Simulation of PDF exports
    val isPdfExported: StateFlow<String?> = _isPdfExported.asStateFlow()

    // Live Auditing Engine states
    private val _auditState = MutableStateFlow<AuditState>(AuditState.Idle)
    val auditState: StateFlow<AuditState> = _auditState.asStateFlow()

    // Competitor Analysis states
    private val _competitorState = MutableStateFlow<CompetitorState>(CompetitorState.Idle)
    val competitorState: StateFlow<CompetitorState> = _competitorState.asStateFlow()

    // Search query for scan history
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    // Audit and Competitor History
    val auditHistory: StateFlow<List<AuditReport>> = repository.allParsedAudits
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val competitorHistory: StateFlow<List<CompetitorReport>> = repository.allParsedCompetitors
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Filtered audit history list matching search query
    val filteredAuditHistory: StateFlow<List<AuditReport>> = combine(auditHistory, _searchQuery) { history, query ->
        if (query.isBlank()) {
            history
        } else {
            history.filter { it.url.contains(query, ignoreCase = true) }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Score trend list to feed the custom drawing charts (e.g. past 10 scores)
    val scoreTrends: StateFlow<List<Int>> = auditHistory.map { list ->
        list.reversed().map { it.overallScore }.takeLast(8)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())


    fun selectTab(tab: SaasTab) {
        _currentTab.value = tab
    }

    fun selectAuditReport(report: AuditReport) {
        _auditState.value = AuditState.Success(report)
        _currentTab.value = SaasTab.HOME
    }

    fun setDarkMode(enabled: Boolean) {
        _isDarkMode.value = enabled
    }

    fun setForceMock(enabled: Boolean) {
        _useForceMock.value = enabled
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    /**
     * Runs pre-audit checks and kicks off the asynchronous Gemini SEO audit
     */
    fun performWebsiteAudit(url: String) {
        if (url.isBlank()) {
            _auditState.value = AuditState.Error("Please enter a valid website URL.")
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            _auditState.value = AuditState.Loading("Crawling website file structures...")
            delay(1500)
            
            _auditState.value = AuditState.Loading("Analyzing responsive layouts...")
            delay(1500)
            
            _auditState.value = AuditState.Loading("Auditing mobile responsiveness & speed specs...")
            delay(1500)
            
            _auditState.value = AuditState.Loading("Consulting SEO Genius AI engine...")
            delay(1000)

            try {
                val report = GeminiClient.auditWebsite(url, forceMock = _useForceMock.value)
                // Persistence
                repository.saveAuditReport(report)
                _auditState.value = AuditState.Success(report)
            } catch (e: Exception) {
                Log.e(TAG, "Error performing audit: ${e.message}")
                _auditState.value = AuditState.Error("Audit failed. Check connection or try dynamic mock fallback.")
            }
        }
    }

    fun resetAuditState() {
        _auditState.value = AuditState.Idle
    }

    /**
     * Triggers comparative side-by-side competitor audit
     */
    fun performCompetitorAnalysis(siteUrl: String, competitorUrl: String) {
        if (siteUrl.isBlank() || competitorUrl.isBlank()) {
            _competitorState.value = CompetitorState.Error("Please enter both URLs to compare.")
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            _competitorState.value = CompetitorState.Loading
            delay(3000) // Simulating deep calculations

            try {
                val report = GeminiClient.auditCompetitor(siteUrl, competitorUrl, forceMock = _useForceMock.value)
                repository.saveCompetitorReport(report)
                _competitorState.value = CompetitorState.Success(report)
            } catch (e: Exception) {
                Log.e(TAG, "Competitor audit error: ${e.message}")
                _competitorState.value = CompetitorState.Error("Analysis failed. Try mock fallback.")
            }
        }
    }

    fun resetCompetitorState() {
        _competitorState.value = CompetitorState.Idle
    }

    /**
     * Simulations for high-fidelity SaaS report exporting
     */
    fun exportReportToPdf(url: String) {
        viewModelScope.launch {
            _isPdfExported.value = "Exporting PDF report for $url..."
            delay(2000)
            _isPdfExported.value = "SUCCESS: SEO_Report_${url.replace("/", "_")}.pdf downloaded!"
            delay(3000)
            _isPdfExported.value = null
        }
    }

    fun deleteAudit(url: String) {
        viewModelScope.launch {
            repository.deleteAuditReport(url)
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            // Delete audits and items
            auditHistory.value.forEach {
                repository.deleteAuditReport(it.url)
            }
        }
    }
}
