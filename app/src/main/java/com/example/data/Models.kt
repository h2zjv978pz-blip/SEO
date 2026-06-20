package com.example.data

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class AuditReport(
    val url: String,
    val timestamp: Long,
    val overallScore: Int,
    val performanceScore: Int,
    val contentScore: Int,
    val mobileScore: Int,
    val uxScore: Int,
    val technicalScore: Int,
    
    // Detailed analysis reviews
    val metaTitle: String,
    val metaTitleStatus: String,       // "Good", "Warning", "Critical"
    val metaTitleSuggestion: String,
    
    val metaDescription: String,
    val metaDescStatus: String,        // "Good", "Warning", "Critical"
    val metaDescSuggestion: String,
    
    val headingStructure: String,
    val headingStatus: String,         // "Good", "Warning", "Critical"
    val headingSuggestion: String,
    
    val keywordsUsed: List<String>,
    val keywordStatus: String,         // "Good", "Warning", "Critical"
    val keywordSuggestion: String,
    
    val internalLinking: String,
    val linkingStatus: String,         // "Good", "Warning", "Critical"
    val linkingSuggestion: String,
    
    val contentReadability: String,
    val readabilityStatus: String,     // "Good", "Warning", "Critical"
    val readabilitySuggestion: String,
    
    val ctaImprovements: String,
    val ctaStatus: String,             // "Good", "Warning", "Critical"
    val ctaSuggestion: String,
    
    val mobileFriendly: String,
    val mobileStatus: String,           // "Good", "Warning", "Critical"
    val mobileSuggestion: String,
    
    val pageSpeed: String,
    val speedStatus: String,           // "Good", "Warning", "Critical"
    val speedSuggestion: String,
    
    val accessibility: String,
    val accessibilityStatus: String,   // "Good", "Warning", "Critical"
    val accessibilitySuggestion: String,
    
    // Action plans
    val criticalIssues: List<String>,
    val importantImprovements: List<String>,
    val quickWins: List<String>,
    val longTermGrowth: List<String>
)

@JsonClass(generateAdapter = true)
data class CompetitorReport(
    val siteUrl: String,
    val competitorUrl: String,
    val timestamp: Long,
    val siteScore: Int,
    val competitorScore: Int,
    val strengths: List<String>,
    val weaknesses: List<String>,
    val contentGap: List<String>,
    val keywordOpportunities: List<String>,
    val roadmap: List<String>
)
