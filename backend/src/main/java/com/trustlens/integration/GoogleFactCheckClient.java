package com.trustlens.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.trustlens.dto.EvidenceDto;
import com.trustlens.entity.EvidenceType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;

/**
 * Client for Google Fact Check Tools API.
 * Searches existing published fact-check reviews for a given claim.
 */
@Component
public class GoogleFactCheckClient {

    private static final Logger log = LoggerFactory.getLogger(GoogleFactCheckClient.class);
    private static final String BASE_URL = "https://factchecktools.googleapis.com/v1alpha1/claims:search";

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final String apiKey;

    public GoogleFactCheckClient(
            RestTemplate restTemplate,
            ObjectMapper objectMapper,
            @Value("${google.factcheck.api.key:}") String apiKey) {
        this.restTemplate = restTemplate;
        this.objectMapper = objectMapper;
        this.apiKey = apiKey != null ? apiKey.trim() : "";
    }

    public boolean isConfigured() {
        return !apiKey.isBlank();
    }

    public List<EvidenceDto> searchFactChecks(String query) {
        if (!isConfigured() || query == null || query.isBlank()) {
            return List.of();
        }

        try {
            URI uri = UriComponentsBuilder.fromHttpUrl(BASE_URL)
                    .queryParam("query", query.trim())
                    .queryParam("key", apiKey)
                    .queryParam("pageSize", 5)
                    .build()
                    .encode()
                    .toUri();

            String response = restTemplate.getForObject(uri, String.class);
            if (response == null || response.isBlank()) {
                return List.of();
            }

            JsonNode root = objectMapper.readTree(response);
            JsonNode claims = root.path("claims");
            if (!claims.isArray()) {
                return List.of();
            }

            List<EvidenceDto> results = new ArrayList<>();
            for (JsonNode claimNode : claims) {
                String claimText = claimNode.path("text").asText("").trim();
                JsonNode reviews = claimNode.path("claimReview");
                if (!reviews.isArray()) {
                    continue;
                }

                for (JsonNode review : reviews) {
                    String reviewUrl = review.path("url").asText("").trim();
                    if (reviewUrl.isBlank()) {
                        continue;
                    }

                    String publisherName = review.path("publisher").path("name").asText("").trim();
                    if (publisherName.isBlank()) {
                        publisherName = UrlValidator.extractDomain(reviewUrl);
                    }
                    String title = review.path("title").asText(claimText.isBlank() ? "Fact-Check Review" : claimText).trim();
                    String rating = review.path("textualRating").asText("Reviewed").trim();
                    String reviewDate = review.path("reviewDate").asText(null);
                    if (reviewDate != null && reviewDate.isBlank()) {
                        reviewDate = null;
                    }

                    String description = "Fact-check rating: " + rating
                            + (claimText.isBlank() ? "" : " | Reviewed claim: " + claimText);

                    results.add(new EvidenceDto(
                            null,
                            publisherName,
                            reviewUrl,
                            title,
                            reviewDate,
                            EvidenceType.FACT_CHECK,
                            "HIGH",
                            description
                    ));
                }
            }
            return results;
        } catch (Exception ex) {
            log.warn("Google Fact Check API failed: {}", ex.getMessage());
            throw new RuntimeException("Google Fact Check Tools API request failed.");
        }
    }
}
