package com.trustlens.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.trustlens.dto.*;
import com.trustlens.entity.EvidenceType;
import com.trustlens.entity.User;
import com.trustlens.entity.Verdict;
import com.trustlens.entity.VerificationEvidence;
import com.trustlens.entity.VerificationHistory;
import com.trustlens.exception.BadRequestException;
import com.trustlens.integration.*;
import com.trustlens.repository.VerificationHistoryRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

/**
 * Orchestrates the complete end-to-end TrustLens verification pipeline:
 *  1. Validate input (URL with SSRF checks, or article text).
 *  2. Extract article content if a URL was provided.
 *  3. Extract factual claims using Gemini AI.
 *  4. Gather real external evidence from Tavily, Google Fact Check, and NewsAPI.
 *  5. Analyze evidence with Gemini (strictly grounded in retrieved URLs).
 *  6. Compute transparent credibility score & cautious verdict in Java.
 *  7. Persist report & evidence rows in MySQL scoped to the authenticated user.
 */
@Service
public class VerificationService {

    private static final Logger log = LoggerFactory.getLogger(VerificationService.class);

    private final UrlValidator urlValidator;
    private final TavilyClient tavilyClient;
    private final GoogleFactCheckClient factCheckClient;
    private final NewsApiClient newsApiClient;
    private final GeminiClient geminiClient;
    private final CredibilityScoreService scoreService;
    private final VerificationHistoryRepository historyRepository;
    private final ObjectMapper objectMapper;
    private final int maxSubmittedTextChars;
    private final int maxClaimsToSearch;

    public VerificationService(
            UrlValidator urlValidator,
            TavilyClient tavilyClient,
            GoogleFactCheckClient factCheckClient,
            NewsApiClient newsApiClient,
            GeminiClient geminiClient,
            CredibilityScoreService scoreService,
            VerificationHistoryRepository historyRepository,
            ObjectMapper objectMapper,
            @Value("${trustlens.max-submitted-text-chars:50000}") int maxSubmittedTextChars,
            @Value("${trustlens.max-claims-to-search:3}") int maxClaimsToSearch) {
        this.urlValidator = urlValidator;
        this.tavilyClient = tavilyClient;
        this.factCheckClient = factCheckClient;
        this.newsApiClient = newsApiClient;
        this.geminiClient = geminiClient;
        this.scoreService = scoreService;
        this.historyRepository = historyRepository;
        this.objectMapper = objectMapper;
        this.maxSubmittedTextChars = maxSubmittedTextChars;
        this.maxClaimsToSearch = maxClaimsToSearch;
    }

    @Transactional
    public VerificationResponse analyze(User user, AnalyzeRequest request) {
        boolean hasUrl = request.getUrl() != null && !request.getUrl().isBlank();
        boolean hasText = request.getText() != null && !request.getText().isBlank();

        if (!hasUrl && !hasText) {
            throw new BadRequestException("Please provide either an article URL or article text to verify.");
        }

        List<String> limitations = new ArrayList<>();
        String submittedUrl = null;
        String articleTitle;
        String articleContent;
        String publisher;
        String publicationDate = null;

        if (hasUrl) {
            String safeUrl = urlValidator.validateAndNormalize(request.getUrl());
            submittedUrl = safeUrl;

            ExtractedArticle extracted = tavilyClient.extractArticle(safeUrl);
            if (!extracted.isExtracted()) {
                throw new BadRequestException(extracted.getErrorMessage());
            }

            articleTitle = (request.getTitle() != null && !request.getTitle().isBlank())
                    ? request.getTitle().trim()
                    : extracted.getTitle();
            articleContent = extracted.getContent();
            publisher = extracted.getPublisher();
            publicationDate = extracted.getPublicationDate();
        } else {
            articleContent = request.getText().trim();
            if (articleContent.length() < 20) {
                throw new BadRequestException("Please enter at least 20 characters of text to analyze.");
            }
            if (articleContent.length() > maxSubmittedTextChars) {
                articleContent = articleContent.substring(0, maxSubmittedTextChars);
                limitations.add("Submitted text was truncated to " + maxSubmittedTextChars + " characters.");
            }
            articleTitle = (request.getTitle() != null && !request.getTitle().isBlank())
                    ? request.getTitle().trim()
                    : deriveTitleFromText(articleContent);
            publisher = "User-Submitted Text";
        }

        // Step 1: Extract claims via Gemini AI
        List<ClaimResultDto> claims = new ArrayList<>();
        if (geminiClient.isConfigured()) {
            try {
                claims.addAll(geminiClient.extractClaims(articleTitle, articleContent));
                if (claims.isEmpty()) {
                    limitations.add("Gemini AI could not extract structured factual claims from this content.");
                }
            } catch (Exception ex) {
                log.warn("Claim extraction failed: {}", ex.getMessage());
                limitations.add("Gemini AI claim extraction was unavailable; falling back to article title/snippet search.");
            }
        } else {
            limitations.add("GEMINI_API_KEY is not configured. AI claim extraction and evidence comparison were skipped.");
        }

        // Build search queries from top verifiable factual claims (fallback to article title).
        List<String> searchQueries = buildSearchQueries(articleTitle, claims);

        // Step 2: Gather external evidence from Tavily, Google Fact Check, and NewsAPI
        List<EvidenceDto> rawEvidence = collectEvidence(searchQueries, limitations);
        List<EvidenceDto> deduplicatedEvidence = deduplicateEvidence(rawEvidence);

        // Step 3: Compare claims against ONLY the real retrieved evidence via Gemini
        Verdict aiSuggestedVerdict = Verdict.UNVERIFIED;
        String summary;

        if (!deduplicatedEvidence.isEmpty() && geminiClient.isConfigured()) {
            try {
                GeminiClient.AiAnalysisResult analysis = geminiClient.analyzeEvidence(
                        articleTitle,
                        claims.isEmpty() ? List.of(fallbackClaim(articleTitle)) : claims,
                        deduplicatedEvidence
                );

                if (analysis != null) {
                    aiSuggestedVerdict = analysis.suggestedVerdict();
                    summary = analysis.summary();
                    if (!analysis.claims().isEmpty()) {
                        claims = analysis.claims();
                    }
                    // Apply Gemini's evidence classification ONLY while preserving FACT_CHECK type
                    Map<String, EvidenceType> classMap = analysis.evidenceClassifications();
                    for (EvidenceDto ev : deduplicatedEvidence) {
                        if (ev.getEvidenceType() != EvidenceType.FACT_CHECK && classMap.containsKey(ev.getSourceUrl())) {
                            ev.setEvidenceType(classMap.get(ev.getSourceUrl()));
                        }
                    }
                } else {
                    summary = "External sources were retrieved, but the AI evidence comparison response could not be parsed. Please review the sources manually.";
                    limitations.add("AI evidence analysis returned an unreadable response.");
                }
            } catch (Exception ex) {
                log.warn("AI evidence analysis failed: {}", ex.getMessage());
                summary = "External sources were retrieved, but Gemini AI analysis was unavailable. Review the retrieved sources below before drawing conclusions.";
                limitations.add("Gemini AI evidence comparison failed during this request.");
            }
        } else if (deduplicatedEvidence.isEmpty()) {
            summary = "Insufficient external evidence was retrieved to verify this content. Treat the claims as UNVERIFIED until corroborated by reliable sources.";
        } else {
            summary = "External evidence sources were collected, but GEMINI_API_KEY is not configured to perform automated claim-by-claim comparison. Review the source links below directly.";
        }

        // Step 4: Calculate transparent credibility score and final verdict in Java
        CredibilityScoreService.ScoreResult scoreResult = scoreService.evaluate(
                claims, deduplicatedEvidence, aiSuggestedVerdict);

        // Step 5: Save to MySQL
        VerificationHistory entity = new VerificationHistory();
        entity.setUser(user);
        entity.setArticleTitle(truncate(articleTitle, 512));
        entity.setSubmittedUrl(submittedUrl);
        entity.setSubmittedText(truncate(articleContent, maxSubmittedTextChars));
        entity.setPublisher(truncate(publisher, 200));
        entity.setPublicationDate(publicationDate);
        entity.setVerdict(scoreResult.verdict());
        entity.setCredibilityScore(scoreResult.score());
        entity.setSummary(summary);
        entity.setScoreExplanation(scoreResult.explanation());
        entity.setClaimsJson(serializeClaims(claims));
        entity.setLimitations(limitations.isEmpty() ? null : String.join(" | ", limitations));

        for (EvidenceDto evDto : deduplicatedEvidence) {
            VerificationEvidence evEntity = new VerificationEvidence();
            evEntity.setSourceName(truncate(evDto.getSourceName(), 200));
            evEntity.setSourceUrl(truncate(evDto.getSourceUrl(), 2048));
            evEntity.setSourceTitle(truncate(evDto.getSourceTitle(), 512));
            evEntity.setPublicationDate(evDto.getPublicationDate());
            evEntity.setEvidenceType(evDto.getEvidenceType() != null ? evDto.getEvidenceType() : EvidenceType.NEUTRAL);
            evEntity.setRelevance(evDto.getRelevance());
            evEntity.setDescription(evDto.getDescription());
            entity.addEvidence(evEntity);
        }

        VerificationHistory saved = historyRepository.save(entity);
        return mapToResponse(saved);
    }

    /**
     * Converts a persisted VerificationHistory entity into a complete VerificationResponse DTO.
     */
    public VerificationResponse mapToResponse(VerificationHistory entity) {
        VerificationResponse response = new VerificationResponse();
        response.setId(entity.getId());
        response.setArticleTitle(entity.getArticleTitle());
        response.setSubmittedUrl(entity.getSubmittedUrl());
        response.setSubmittedText(entity.getSubmittedText());
        response.setPublisher(entity.getPublisher());
        response.setPublicationDate(entity.getPublicationDate());
        response.setVerdict(entity.getVerdict());
        response.setCredibilityScore(entity.getCredibilityScore());
        response.setScoreLabel(scoreService.getScoreLabel(entity.getCredibilityScore()));
        response.setScoreExplanation(entity.getScoreExplanation());
        response.setSummary(entity.getSummary());
        response.setLimitations(entity.getLimitations());
        response.setCreatedAt(entity.getCreatedAt());
        response.setClaims(deserializeClaims(entity.getClaimsJson()));

        List<EvidenceDto> evidenceDtos = new ArrayList<>();
        if (entity.getEvidenceList() != null) {
            for (VerificationEvidence ev : entity.getEvidenceList()) {
                evidenceDtos.add(new EvidenceDto(
                        ev.getId(),
                        ev.getSourceName(),
                        ev.getSourceUrl(),
                        ev.getSourceTitle(),
                        ev.getPublicationDate(),
                        ev.getEvidenceType(),
                        ev.getRelevance(),
                        ev.getDescription()
                ));
            }
        }
        response.setEvidence(evidenceDtos);
        return response;
    }

    private List<String> buildSearchQueries(String title, List<ClaimResultDto> claims) {
        List<String> queries = new ArrayList<>();
        for (ClaimResultDto claim : claims) {
            if (claim.isFactual() && claim.isVerifiable() && queries.size() < maxClaimsToSearch) {
                queries.add(claim.getClaimText());
            }
        }
        if (queries.isEmpty() && title != null && !title.isBlank()) {
            queries.add(title);
        }
        return queries;
    }

    private List<EvidenceDto> collectEvidence(List<String> queries, List<String> limitations) {
        List<EvidenceDto> allEvidence = new ArrayList<>();

        if (!tavilyClient.isConfigured()) {
            limitations.add("TAVILY_API_KEY is not configured; web search evidence was skipped.");
        }
        if (!factCheckClient.isConfigured()) {
            limitations.add("GOOGLE_FACT_CHECK_API_KEY is not configured; existing fact-check lookup was skipped.");
        }
        if (!newsApiClient.isConfigured()) {
            limitations.add("NEWS_API_KEY is not configured; NewsAPI publisher cross-check was skipped.");
        }

        boolean tavilyFailed = false;
        boolean factCheckFailed = false;
        boolean newsFailed = false;

        for (String query : queries) {
            if (tavilyClient.isConfigured() && !tavilyFailed) {
                try {
                    allEvidence.addAll(tavilyClient.search(query));
                } catch (Exception ex) {
                    tavilyFailed = true;
                    limitations.add("Tavily Search API was temporarily unavailable.");
                }
            }
            if (factCheckClient.isConfigured() && !factCheckFailed) {
                try {
                    allEvidence.addAll(factCheckClient.searchFactChecks(query));
                } catch (Exception ex) {
                    factCheckFailed = true;
                    limitations.add("Google Fact Check Tools API was temporarily unavailable.");
                }
            }
            if (newsApiClient.isConfigured() && !newsFailed) {
                try {
                    allEvidence.addAll(newsApiClient.searchArticles(query));
                } catch (Exception ex) {
                    newsFailed = true;
                    limitations.add("NewsAPI was temporarily unavailable.");
                }
            }
        }
        return allEvidence;
    }

    private List<EvidenceDto> deduplicateEvidence(List<EvidenceDto> items) {
        Map<String, EvidenceDto> unique = new LinkedHashMap<>();
        for (EvidenceDto item : items) {
            if (item.getSourceUrl() == null || item.getSourceUrl().isBlank()) {
                continue;
            }
            String key = item.getSourceUrl().trim().toLowerCase(Locale.ROOT);
            // Prefer FACT_CHECK entries over generic results if the same URL appears twice.
            if (!unique.containsKey(key) || item.getEvidenceType() == EvidenceType.FACT_CHECK) {
                unique.put(key, item);
            }
            if (unique.size() >= 18) {
                break;
            }
        }
        return new ArrayList<>(unique.values());
    }

    private ClaimResultDto fallbackClaim(String title) {
        ClaimResultDto dto = new ClaimResultDto();
        dto.setClaimText(title);
        dto.setFactual(true);
        dto.setVerifiable(true);
        dto.setImportance("HIGH");
        dto.setAssessment("INSUFFICIENT_EVIDENCE");
        return dto;
    }

    private String deriveTitleFromText(String text) {
        String firstLine = text.split("\\R", 2)[0].trim();
        if (firstLine.length() > 100) {
            return firstLine.substring(0, 97) + "...";
        }
        return firstLine.isBlank() ? "Submitted News Text" : firstLine;
    }

    private String serializeClaims(List<ClaimResultDto> claims) {
        try {
            return objectMapper.writeValueAsString(claims);
        } catch (Exception ex) {
            return "[]";
        }
    }

    private List<ClaimResultDto> deserializeClaims(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<>() {
            });
        } catch (Exception ex) {
            return List.of();
        }
    }

    private String truncate(String value, int maxLen) {
        if (value == null) {
            return null;
        }
        return value.length() > maxLen ? value.substring(0, maxLen) : value;
    }
}
