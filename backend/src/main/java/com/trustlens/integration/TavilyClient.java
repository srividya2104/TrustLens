package com.trustlens.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.trustlens.dto.EvidenceDto;
import com.trustlens.entity.EvidenceType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.*;

/**
 * Client for Tavily Extract API (article extraction) and Tavily Search API (web evidence).
 * API keys stay strictly on the backend.
 */
@Component
public class TavilyClient {

    private static final Logger log = LoggerFactory.getLogger(TavilyClient.class);
    private static final String EXTRACT_URL = "https://api.tavily.com/extract";
    private static final String SEARCH_URL = "https://api.tavily.com/search";

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final String apiKey;
    private final int maxArticleChars;

    public TavilyClient(
            RestTemplate restTemplate,
            ObjectMapper objectMapper,
            @Value("${tavily.api.key:}") String apiKey,
            @Value("${trustlens.max-article-chars:20000}") int maxArticleChars) {
        this.restTemplate = restTemplate;
        this.objectMapper = objectMapper;
        this.apiKey = apiKey != null ? apiKey.trim() : "";
        this.maxArticleChars = maxArticleChars;
    }

    public boolean isConfigured() {
        return !apiKey.isBlank();
    }

    /**
     * Extracts article content from a validated public URL using Tavily Extract API.
     */
    public ExtractedArticle extractArticle(String url) {
        if (!isConfigured()) {
            return ExtractedArticle.failure(url,
                    "Tavily API key is not configured. Please paste the article text directly or set TAVILY_API_KEY.");
        }

        if (url == null || url.isBlank()) {
            return ExtractedArticle.failure(url, "Article URL cannot be empty.");
        }

        String trimmedUrl = url.trim();

        try {
            HttpHeaders headers = buildHeaders();
            Map<String, Object> body = Map.of(
                    "urls", List.of(trimmedUrl),
                    "include_images", false
            );

            ResponseEntity<String> response = restTemplate.exchange(
                    EXTRACT_URL, HttpMethod.POST, new HttpEntity<>(body, headers), String.class);

            JsonNode root = objectMapper.readTree(response.getBody());
            JsonNode results = root.path("results");

            if (!results.isArray() || results.isEmpty()) {
                return ExtractedArticle.failure(trimmedUrl,
                        "Could not extract readable content from this URL. Try pasting the article text manually.");
            }

            JsonNode first = results.get(0);
            String rawContent = first.path("raw_content").asText("").trim();
            if (rawContent.isBlank()) {
                return ExtractedArticle.failure(trimmedUrl,
                        "The URL returned empty content (it may block automated access or require login). Please paste the text manually.");
            }

            if (rawContent.length() > maxArticleChars) {
                rawContent = rawContent.substring(0, maxArticleChars);
            }

            String publisher = UrlValidator.extractDomain(trimmedUrl);
            String title = first.path("title").asText("").trim();
            if (title.isBlank()) {
                title = deriveTitle(rawContent, publisher);
            }
            String publishedDate = first.path("published_date").asText(null);
            if (publishedDate != null && publishedDate.isBlank()) {
                publishedDate = null;
            }

            return ExtractedArticle.success(trimmedUrl, title, rawContent, publisher, publishedDate);
        } catch (Exception ex) {
            log.warn("Tavily extract failed for URL {}: {}", trimmedUrl, ex.getMessage());
            return ExtractedArticle.failure(trimmedUrl,
                    "Article extraction failed due to an external service error or inaccessible page. Please paste the text directly.");
        }
    }

    /**
     * Searches the web for evidence related to a claim using Tavily Search API.
     */
    public List<EvidenceDto> search(String query) {
        if (!isConfigured() || query == null || query.isBlank()) {
            return List.of();
        }

        try {
            HttpHeaders headers = buildHeaders();
            Map<String, Object> body = Map.of(
                    "query", query.trim(),
                    "search_depth", "basic",
                    "max_results", 5
            );

            ResponseEntity<String> response = restTemplate.exchange(
                    SEARCH_URL, HttpMethod.POST, new HttpEntity<>(body, headers), String.class);

            JsonNode root = objectMapper.readTree(response.getBody());
            JsonNode results = root.path("results");
            if (!results.isArray()) {
                return List.of();
            }

            List<EvidenceDto> evidenceList = new ArrayList<>();
            for (JsonNode item : results) {
                String sourceUrl = item.path("url").asText("").trim();
                if (sourceUrl.isBlank()) {
                    continue;
                }

                String title = item.path("title").asText("Untitled Source").trim();
                String content = item.path("content").asText("").trim();
                if (content.length() > 500) {
                    content = content.substring(0, 500) + "...";
                }
                String publishedDate = item.path("published_date").asText(null);
                if (publishedDate != null && publishedDate.isBlank()) {
                    publishedDate = null;
                }
                double score = item.path("score").asDouble(0.0);
                String relevance = score >= 0.7 ? "HIGH" : (score >= 0.4 ? "MEDIUM" : "LOW");

                evidenceList.add(new EvidenceDto(
                        null,
                        UrlValidator.extractDomain(sourceUrl),
                        sourceUrl,
                        title,
                        publishedDate,
                        EvidenceType.NEUTRAL,
                        relevance,
                        content
                ));
            }
            return evidenceList;
        } catch (Exception ex) {
            log.warn("Tavily search failed: {}", ex.getMessage());
            throw new RuntimeException("Tavily Search API request failed.");
        }
    }

    private HttpHeaders buildHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(apiKey);
        return headers;
    }

    private String deriveTitle(String content, String publisher) {
        String firstLine = content.split("\\R", 2)[0].trim();
        if (firstLine.length() >= 10 && firstLine.length() <= 140) {
            return firstLine;
        }
        return "Article from " + publisher;
    }
}
