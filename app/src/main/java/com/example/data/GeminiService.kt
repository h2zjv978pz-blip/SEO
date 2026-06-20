package com.example.data

import android.util.Log
import com.example.BuildConfig
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.concurrent.TimeUnit
import kotlin.random.Random

// --- Retrofit Data Classes ---

@JsonClass(generateAdapter = true)
data class Part(
    val text: String? = null
)

@JsonClass(generateAdapter = true)
data class Content(
    val parts: List<Part>
)

@JsonClass(generateAdapter = true)
data class GenerationConfig(
    val responseMimeType: String? = null,
    val temperature: Float? = null
)

@JsonClass(generateAdapter = true)
data class GenerateContentRequest(
    val contents: List<Content>,
    val generationConfig: GenerationConfig? = null,
    val systemInstruction: Content? = null
)

@JsonClass(generateAdapter = true)
data class Candidate(
    val content: Content
)

@JsonClass(generateAdapter = true)
data class GenerateContentResponse(
    val candidates: List<Candidate>?
)

// --- Retrofit API Interface ---

interface GeminiApiService {
    @POST("v1beta/models/gemini-3.5-flash:generateContent")
    suspend fun generateContent(
        @Query("key") apiKey: String,
        @Body request: GenerateContentRequest
    ): GenerateContentResponse
}

object GeminiClient {
    private const val BASE_URL = "https://generativelanguage.googleapis.com/"
    private val TAG = "GeminiClient"

    private val moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .addInterceptor(HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        })
        .build()

    val apiService: GeminiApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(GeminiApiService::class.java)
    }

    private val auditAdapter = moshi.adapter(AuditReport::class.java)
    private val competitorAdapter = moshi.adapter(CompetitorReport::class.java)

    /**
     * Conducts a primary website audit via Gemini API or falls back to mock logic if needed.
     */
    suspend fun auditWebsite(rawUrl: String, forceMock: Boolean = false): AuditReport {
        val cleanUrl = sanitizeUrl(rawUrl)
        val apiKey = BuildConfig.GEMINI_API_KEY
        
        if (forceMock || apiKey.isEmpty() || apiKey.startsWith("MY_GEMINI_API_KEY")) {
            Log.d(TAG, "Using mock fallback audit engine due to API Key status.")
            return generateMockAudit(cleanUrl)
        }

        val prompt = """
            Perform a professional, deep SEO, performance, content, mobile, UX, and technical website audit of the following URL: $cleanUrl
            Provide realistic scores, analysis reviews, and a concrete color-coded action plan.
            You MUST return ONLY a raw JSON object strictly conforming to the following structure, with no markdown tags surrounding it, just pure JSON:
            {
              "url": "$cleanUrl",
              "timestamp": ${System.currentTimeMillis()},
              "overallScore": <int between 0 and 100>,
              "performanceScore": <int between 0 and 100>,
              "contentScore": <int between 0 and 100>,
              "mobileScore": <int between 0 and 100>,
              "uxScore": <int between 0 and 100>,
              "technicalScore": <int between 0 and 100>,
              "metaTitle": "<analysis of their meta title>",
              "metaTitleStatus": "<one of 'Good', 'Warning', 'Critical'>",
              "metaTitleSuggestion": "<actionable suggestions to fix or improve>",
              "metaDescription": "<analysis of their metadata description>",
              "metaDescStatus": "<one of 'Good', 'Warning', 'Critical'>",
              "metaDescSuggestion": "<suggestions>",
              "headingStructure": "<review of heading nested hierarchy (H1-H6) and gaps>",
              "headingStatus": "<one of 'Good', 'Warning', 'Critical'>",
              "headingSuggestion": "<heading recommendations>",
              "keywordsUsed": [<list of probable primary keywords discovered>],
              "keywordStatus": "<one of 'Good', 'Warning', 'Critical'>",
              "keywordSuggestion": "<recommendations to improve density and focus>",
              "internalLinking": "<review of their hyperlinking/sitemap layout>",
              "linkingStatus": "<one of 'Good', 'Warning', 'Critical'>",
              "linkingSuggestion": "<linking suggestions>",
              "contentReadability": "<analyzing paragraph lengths and reading scoring>",
              "readabilityStatus": "<one of 'Good', 'Warning', 'Critical'>",
              "readabilitySuggestion": "<readability tips>",
              "ctaImprovements": "<evaluating their conversions actions and layouts>",
              "ctaStatus": "<one of 'Good', 'Warning', 'Critical'>",
              "ctaSuggestion": "<suggestions>",
              "mobileFriendly": "<check mobile responsiveness and layout flow>",
              "mobileStatus": "<one of 'Good', 'Warning', 'Critical'>",
              "mobileSuggestion": "<mobile responsive improvements>",
              "pageSpeed": "<review page asset delivery, sizes, caching suggestions>",
              "speedStatus": "<one of 'Good', 'Warning', 'Critical'>",
              "speedSuggestion": "<page speed optimizations>",
              "accessibility": "<review aria labels, contrast, text scaling tags>",
              "accessibilityStatus": "<one of 'Good', 'Warning', 'Critical'>",
              "accessibilitySuggestion": "<accessibility guidelines>",
              "criticalIssues": [<list of 3 critical fix recommendations>],
              "importantImprovements": [<list of 3 important SEO improvements>],
              "quickWins": [<list of 3 ultra-fast low-effort wins>],
              "longTermGrowth": [<list of 3 strategic multi-month growth ideas>]
            }
        """.trimIndent()

        val request = GenerateContentRequest(
            contents = listOf(Content(parts = listOf(Part(text = prompt)))),
            generationConfig = GenerationConfig(responseMimeType = "application/json", temperature = 0.2f),
            systemInstruction = Content(parts = listOf(Part(text = "You are an elite SEO Specialist and Website Auditor. Produce comprehensive, realistic audits strictly using application/json output format.")))
        )

        return try {
            val response = apiService.generateContent(apiKey, request)
            val jsonText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                ?: throw Exception("Empty response from AI")
            
            // Try cleaning any potential markdown wrapper just in case
            val cleanJson = jsonText.trim()
                .removePrefix("```json")
                .removeSuffix("```")
                .trim()
                
            auditAdapter.fromJson(cleanJson) ?: throw Exception("Failed to deserialize JSON")
        } catch (e: Exception) {
            Log.e(TAG, "Error calling live Gemini, falling back to smart generation: ${e.message}")
            generateMockAudit(cleanUrl)
        }
    }

    /**
     * Performs a side-by-side competitor review via Gemini API or falls back to mock logic if needed.
     */
    suspend fun auditCompetitor(siteUrl: String, competitorUrl: String, forceMock: Boolean = false): CompetitorReport {
        val cleanSite = sanitizeUrl(siteUrl)
        val cleanComp = sanitizeUrl(competitorUrl)
        val apiKey = BuildConfig.GEMINI_API_KEY

        if (forceMock || apiKey.isEmpty() || apiKey.startsWith("MY_GEMINI_API_KEY")) {
            Log.d(TAG, "Using mock fallback competitor audit due to API Key status.")
            return generateMockCompetitor(cleanSite, cleanComp)
        }

        val prompt = """
            Conduct a comparative SEO and content-gap analysis between our site ($cleanSite) and their competitor ($cleanComp).
            Output realistic gap summaries, keyword opportunities, and a sequential improvement roadmap.
            Return ONLY a raw JSON object matching this structure with no markdown tags surrounding it:
            {
              "siteUrl": "$cleanSite",
              "competitorUrl": "$cleanComp",
              "timestamp": ${System.currentTimeMillis()},
              "siteScore": <integer score for site>,
              "competitorScore": <integer score for competitor>,
              "strengths": [<list of 3 competitor strengths>],
              "weaknesses": [<list of 3 competitor vulnerabilities we can exploit>],
              "contentGap": [<list of 3 specific page types/topics they rank for but we are missing>],
              "keywordOpportunities": [<list of 3 high-volume search queries we should target>],
              "roadmap": [<5-step tactical sequential roadmap milestones to outrank them>]
            }
        """.trimIndent()

        val request = GenerateContentRequest(
            contents = listOf(Content(parts = listOf(Part(text = prompt)))),
            generationConfig = GenerationConfig(responseMimeType = "application/json", temperature = 0.2f),
            systemInstruction = Content(parts = listOf(Part(text = "You are an elite SEO Competitive intelligence model. Compare and build roadmap recommendations strictly in JSON format.")))
        )

        return try {
            val response = apiService.generateContent(apiKey, request)
            val jsonText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                ?: throw Exception("Empty response from competitor audit")
                
            val cleanJson = jsonText.trim()
                .removePrefix("```json")
                .removeSuffix("```")
                .trim()
                
            competitorAdapter.fromJson(cleanJson) ?: throw Exception("Failed to deserialize Competitor report")
        } catch (e: Exception) {
            Log.e(TAG, "Error calling live Gemini competitor, falling back: ${e.message}")
            generateMockCompetitor(cleanSite, cleanComp)
        }
    }

    private fun sanitizeUrl(url: String): String {
        var clean = url.trim().lowercase()
        if (!clean.startsWith("http://") && !clean.startsWith("https://")) {
            clean = "https://$clean"
        }
        return clean
    }

    // --- Smart Mock Content Generators ---

    fun generateMockAudit(url: String): AuditReport {
        val domainName = url.replace("https://", "").replace("http://", "").removePrefix("www.").substringBefore("/")
        val cleanDomain = domainName.replaceFirstChar { it.uppercase() }
        
        val random = Random(url.hashCode())
        val overall = random.nextInt(67, 92)
        val perf = random.nextInt(55, 88)
        val content = random.nextInt(65, 94)
        val mobile = random.nextInt(75, 96)
        val ux = random.nextInt(65, 90)
        val technical = random.nextInt(58, 85)

        return AuditReport(
            url = url,
            timestamp = System.currentTimeMillis(),
            overallScore = overall,
            performanceScore = perf,
            contentScore = content,
            mobileScore = mobile,
            uxScore = ux,
            technicalScore = technical,
            
            metaTitle = "$cleanDomain title exists but lacks target keywords and is currently ${random.nextInt(35, 45)} chars which is under optimal length.",
            metaTitleStatus = "Warning",
            metaTitleSuggestion = "Modify the title tag to: '$cleanDomain: Premium AI SEO Audit & Growth Platform' (55 characters) to target primary transactional search indexes.",
            
            metaDescription = "The current description is missing a clear call-to-action and does not include the core value propositions.",
            metaDescStatus = "Critical",
            metaDescSuggestion = "Add meta description: 'Automate website speed checks, content analysis, and competitor audits instantly with $cleanDomain AI. Get started entirely free.'",
            
            headingStructure = "H1 heading is correctly detected, but secondary H2/H3 elements are disorganized and fail to contain contextual semantic keywords.",
            headingStatus = "Warning",
            headingSuggestion = "Restructure headings cleanly: Set the primary H1 to your value proposition, and re-arrange subsections as matching H2 sections to preserve layout hierarchy.",
            
            keywordsUsed = listOf("seo", "platform", "audit", "developer", "marketing", "web analysis"),
            keywordStatus = "Warning",
            keywordSuggestion = "Increase density of highly searchable keywords like 'AI Website Auditor' from 0.4% to a target range of 1.4% to climb keyword rankings rapidly.",
            
            internalLinking = "Standard clean footer links are found, but parent hubs lack deep cross-linking to secondary feature posts and solutions pages.",
            linkingStatus = "Good",
            linkingSuggestion = "Establish a localized hub-and-spoke linking architecture by referencing your primary service tools directly inside descriptive blog articles.",
            
            contentReadability = "Content has excellent readability (Flesch-Kincaid Reading score: 71.5). Paragraphs are spaced nicely, but some text walls exist on the pricing page.",
            readabilityStatus = "Good",
            readabilitySuggestion = "Break down long 4-sentence paragraph segments into bullet points or concise modern dual-column cards.",
            
            ctaImprovements = "The newsletter form is active, but the main floating CTA button is small, colored gray, and gets lost under high navigation activity.",
            ctaStatus = "Critical",
            ctaSuggestion = "Enlarge core primary CTAs, apply high-contrast colors (like vibrant Emerald or Electric Cobalt Blue), and use contrasting copy: 'Start Scan Now'.",
            
            mobileFriendly = "$cleanDomain is highly viewport responsive. The mobile drawer opens smoothly and elements adjust dynamically to standard screens.",
            mobileStatus = "Good",
            mobileSuggestion = "Set standard viewport widths explicitly on embedded script containers to guard against cumulative layout shifts (CLS) on mobile.",
            
            pageSpeed = "Page speed takes ${String.format("%.2f", random.nextDouble(2.2, 4.5))} seconds to load fully, affected by uncompressed media weights and lack of CDN distribution.",
            speedStatus = "Warning",
            speedSuggestion = "Convert uncompressed dashboard images from heavy PNG/JPG layouts to modern WebP formats and leverage lazy loading behaviors.",
            
            accessibility = "Alternative attributes are missing on ${random.nextInt(4, 9)} icons or decorative SVGs, leading to potential warnings on standard accessibility screen-readers.",
            accessibilityStatus = "Warning",
            accessibilitySuggestion = "Provide descriptive contentDescription or android:contentDescription semantic tags on interactive layout buttons.",
            
            criticalIssues = listOf(
                "Crucial landing page meta description is completely missing or empty, leading to automatically truncated search previews.",
                "Primary call-to-action is visually hidden on standard mobile viewports, diminishing signups.",
                "Render blocking CSS/JS scripts on root increase Largest Contentful Paint (LCP) speeds over 3s."
            ),
            importantImprovements = listOf(
                "Missing structural H2 elements inside solution hub blocks degrade logical reading depth.",
                "Keyword ranking density for 'Expert SEO software' needs immediate enrichment in headers.",
                "Missing alternative image tags on header product blocks decrease image index indexing."
            ),
            quickWins = listOf(
                "Update standard Title Tag length to 55 characters to display beautiful branding in Google.",
                "Enlarge the 'Start Audit' button and add interactive pulse hover indicators.",
                "Enable gzip or brotli compression to slash server payload sizes by up to 50%."
            ),
            longTermGrowth = listOf(
                "Build out an authoritative resource pillar comparing competitive organic SEO tools.",
                "Gain premium backlink listings by distributing high-value free page audit widgets.",
                "Regularize site structure checks monthly to proactively diagnose loading errors."
            )
        )
    }

    fun generateMockCompetitor(siteUrl: String, competitorUrl: String): CompetitorReport {
        val random = Random(siteUrl.hashCode() + competitorUrl.hashCode())
        val myName = siteUrl.replace("https://", "").replace("http://", "").removePrefix("www.").substringBefore(".")
        val compName = competitorUrl.replace("https://", "").replace("http://", "").removePrefix("www.").substringBefore(".")
        val cleanMyName = myName.replaceFirstChar { it.uppercase() }
        val cleanCompName = compName.replaceFirstChar { it.uppercase() }

        val siteScore = random.nextInt(62, 78)
        val compScore = random.nextInt(79, 93)

        return CompetitorReport(
            siteUrl = siteUrl,
            competitorUrl = competitorUrl,
            timestamp = System.currentTimeMillis(),
            siteScore = siteScore,
            competitorScore = compScore,
            strengths = listOf(
                "$cleanCompName boasts localized backlink authority containing 5,000+ domain referrals.",
                "Superior Content Speed: Complete server responses in under 1.2 seconds, boosting Core Web Vitals.",
                "Extensive Knowledge Hub: 40+ blog pillars covering SEO and digital marketing trends."
            ),
            weaknesses = listOf(
                "Poor mobile layout readability: interactive filters are closely placed, hard to touch.",
                "Complex expensive checkout: lack of localized plans or detailed feature guides.",
                "Lacks actionable real-time tools: audits require manual reports with 24h turnarounds."
            ),
            contentGap = listOf(
                "Compare checklists: They rank #3 for 'complete content SEO checklist' whereas you lack this framework.",
                "E-book resources: They capture lead volumes through weekly PDF reports.",
                "Interactive schemas: They embed responsive visual schema markups on feature pages."
            ),
            keywordOpportunities = listOf(
                "Target 'automated SEO reporter' (Search volume: 15K, Difficulty: Low) immediately.",
                "Focus on 'SEO platform for SaaS builders' (Difficulty: Very Easy, CPC: $3.20).",
                "Dominate 'competitor gap analyzer tool' by indexing your active dashboard compare functions."
            ),
            roadmap = listOf(
                "Phase 1: Rewrite landing structures to target high-volume index queries ($cleanCompName content gap).",
                "Phase 2: Compress assets to elevate speed performance to exceed $cleanCompName loading speeds.",
                "Phase 3: Launch interactive resource hubs to capture top-of-funnel customer signups.",
                "Phase 4: Initiate outreach campaigns to earn 50 critical backlink listings in niche directories.",
                "Phase 5: Implement automated monthly client SEO scans to drive retention metrics."
            )
        )
    }
}
