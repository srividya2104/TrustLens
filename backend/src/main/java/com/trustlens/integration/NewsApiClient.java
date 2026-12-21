package com.trustlens.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.trustlens.dto.EvidenceDto;
import com.trustlens.entity.EvidenceType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;

/**
 * Client for NewsAPI (https://newsapi.org/v2/everything).
 * Finds related news articles from different publishers for cross-checking.
 */
@Component
public class NewsApiClient {

    private static final Logger log = LoggerFactory.getLogger(NewsApiClient.class);
    private static final String BASE_URL = "https://newsapi.org/v2/everything";

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final String apiKey;

    public NewsApiClient(
            RestTemplate restTemplate,
            ObjectMapper objectMapper,
            @Value("${news.api.key:}") String apiKey) {
        this.restTemplate = restTemplate;
        this.objectMapper = objectMapper;
        this.apiKey = apiKey != null ? apiKey.trim() : "";
    }

    public boolean isConfigured() {
        return !apiKey.isBlank();
    }

    public List<EvidenceDto> searchArticles(String query) {
        if (!isConfigured() || query == null || query.isBlank()) {
            return List.of();
        }

        // Keep NewsAPI query concise so it matches relevant articles effectively.
        String trimmedQuery = query.trim();
        if (trimmedQuery.length() > 140) {
            trimmedQuery = trimmedQuery.substring(0, 140);
        }

        try {
            URI uri = UriComponentsBuilder.fromHttpUrl(BASE_URL)
                    .queryParam("q", trimmedQuery)
                    .queryParam("pageSize", 5)
                    .queryParam("sortBy", "relevancy")
                    .queryParam("language", "en")
                    .build()
                    .encode()
                    .toUri();

            HttpHeaders headers = new HttpHeaders();
            headers.set("X-Api-Key", apiKey);

            ResponseEntity<String> response = restTemplate.exchange(
                    uri, HttpMethod.GET, new HttpEntity<>(headers), String.class);

            JsonNode root = objectMapper.readTree(response.getBody());
            JsonNode articles = root.path("articles");
            if (!articles.isArray()) {
                return List.of();
            }

            List<EvidenceDto> results = new ArrayList<>();
            for (JsonNode article : articles) {
                String url = article.path("url").asText("").trim();
                if (url.isBlank() || url.contains("removed.com")) {
                    continue;
                }

                String sourceName = article.path("source").path("name").asText("").trim();
                if (sourceName.isBlank()) {
                    sourceName = UrlValidator.extractDomain(url);
                }
                String title = article.path("title").asText("Untitled Article").trim();
                String description = article.path("description").asText("").trim();
                if (description.length() > 450) {
                    description = description.substring(0, 450) + "...";
                }
                String publishedAt = article.path("publishedAt").asText(null);
                if (publishedAt != null && publishedAt.isBlank()) {
                    publishedAt = null;
                }

                results.add(new EvidenceDto(
                        null,
                        sourceName,
                        url,
                        title,
                        publishedAt,
                        EvidenceType.NEUTRAL,
                        "MEDIUM",
                        description
                ));
            }
            return results;
        } catch (Exception ex) {
            log.warn("NewsAPI search failed: {}", ex.getMessage());
            throw new RuntimeException("NewsAPI request failed.");
        }
    }
}
