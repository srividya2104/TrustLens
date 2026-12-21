package com.trustlens.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.trustlens.dto.ClaimResultDto;
import com.trustlens.dto.EvidenceDto;
import com.trustlens.entity.EvidenceType;
import com.trustlens.entity.Verdict;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestTemplate;

import java.util.*;

/**
 * Client for Google Gemini API.
 * Used for two focused tasks:
 *  1. Extracting factual claims from article content as structured JSON.
 *  2. Comparing those claims against ONLY the actual retrieved external evidence.
 */
@Component
public class GeminiClient {

    private static final Logger log = LoggerFactory.getLogger(GeminiClient.class);

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final String apiKey;
    private final String model;

    public GeminiClient(
            RestTemplate restTemplate,
            ObjectMapper objectMapper,
            @Value("${gemini.api.key:}") String apiKey,
            @Value("${gemini.model:gemini-3.8-flash}") String model) {
        this.restTemplate = restTemplate;
        this.objectMapper = objectMapper;
        this.apiKey = apiKey != null ? apiKey.trim() : "";
        this.model = model != null && !model.isBlank() ? model.trim() : "gemini-3.8-flash";
    }

    public boolean isConfigured() {
        return !apiKey.isBlank();
    }

    /**
     * Extracts up to 6 key claims from the article and marks whether each is factual and verifiable.
     */
    public List<ClaimResultDto> extractClaims(String title, String content) {
        if (!isConfigured()) {
            return List.of();
        }

        String truncatedContent = content.length() > 12000 ? content.substring(0, 12000) : content;
        String prompt = """
                You are a careful fact-checking assistant.
                Extract up to 6 important claims from the article below.
                Do NOT treat opinions, predictions, or value judgments as factual claims.
                Return ONLY valid JSON (no markdown fences) matching this exact structure:
                {
                  "claims": [
                    {
                      "claimText": "concise standalone claim statement",
                      "factual": true,
                      "verifiable": true,
                      "importance": "HIGH",
                      "suspicious": false
                    }
                  ]
                }
                Rules:
                - importance must be HIGH, MEDIUM, or LOW.
                - verifiable must be true only if factual is true and can be checked against external sources.
                - suspicious is true only if the claim sounds exaggerated, absolute, or unusually sensational.

                Article Title: %s
                Article Content:
                %s
                """.formatted(title, truncatedContent);

        String rawText = callGemini(prompt);
        return parseClaimsResponse(rawText);
    }

    /**
     * Compares extracted claims against real retrieved external evidence.
     * Any URL cited by Gemini that is not present in the retrieved evidence list is stripped out.
     */
    public AiAnalysisResult analyzeEvidence(
            String title,
            List<ClaimResultDto> claims,
            List<EvidenceDto> retrievedEvidence) {

        if (!isConfigured() || retrievedEvidence == null || retrievedEvidence.isEmpty()) {
            return null;
        }

        Set<String> allowedUrls = new HashSet<>();
        StringBuilder evidenceBlock = new StringBuilder();
        for (int i = 0; i < retrievedEvidence.size(); i++) {
            EvidenceDto ev = retrievedEvidence.get(i);
            allowedUrls.add(ev.getSourceUrl());
            evidenceBlock.append(i + 1)
                    .append(". Source: ").append(ev.getSourceName())
                    .append(" | Title: ").append(ev.getSourceTitle())
                    .append(" | Type: ").append(ev.getEvidenceType())
                    .append(" | Date: ").append(ev.getPublicationDate() != null ? ev.getPublicationDate() : "Unknown")
                    .append(" | URL: ").append(ev.getSourceUrl())
                    .append("\n   Snippet: ").append(ev.getDescription())
                    .append("\n");
        }

        StringBuilder claimsBlock = new StringBuilder();
        for (int i = 0; i < claims.size(); i++) {
            claimsBlock.append(i + 1)
                    .append(". ").append(claims.get(i).getClaimText())
                    .append(" (factual=").append(claims.get(i).isFactual()).append(")\n");
        }

        String prompt = """
                You are an impartial fact-checking analyst for TrustLens.
                Compare the extracted claims ONLY against the retrieved evidence listed below.
                CRITICAL RULES:
                - Do NOT rely on outside knowledge as proof when evidence is missing.
                - NEVER invent URLs, sources, or dates. Only cite exact URLs from the evidence list.
                - Use cautious, balanced language.
                - If evidence is weak, conflicting, or absent, use INSUFFICIENT_EVIDENCE / UNVERIFIED.
                - Do NOT mark an entire article FALSE just because one minor detail is disputed.

                Return ONLY valid JSON (no markdown fences) matching this structure:
                {
                  "suggestedVerdict": "VERIFIED | MOSTLY_TRUE | MISLEADING | FALSE | UNVERIFIED",
                  "summary": "2-3 sentence cautious explanation referencing retrieved evidence",
                  "claims": [
                    {
                      "claimText": "exact claim text",
                      "assessment": "SUPPORTED | CONTRADICTED | MIXED | INSUFFICIENT_EVIDENCE | OPINION",
                      "explanation": "short evidence-based explanation",
                      "supportingEvidence": ["brief supporting point from evidence"],
                      "contradictingEvidence": ["brief contradicting point from evidence"],
                      "sourceUrls": ["exact URL from retrieved evidence"]
                    }
                  ],
                  "evidenceClassifications": [
                    {
                      "url": "exact URL from retrieved evidence",
                      "type": "SUPPORTING | CONTRADICTING | NEUTRAL | FACT_CHECK"
                    }
                  ]
                }

                Article Title: %s

                Extracted Claims:
                %s

                Retrieved Evidence:
                %s
                """.formatted(title, claimsBlock, evidenceBlock);

        String rawText = callGemini(prompt);
        return parseAnalysisResponse(rawText, claims, allowedUrls);
    }

    /**
     * Parses claim-extraction JSON returned by Gemini (package-visible for unit testing).
     */
    public List<ClaimResultDto> parseClaimsResponse(String rawText) {
        if (rawText == null || rawText.isBlank()) {
            return List.of();
        }
        try {
            String cleaned = stripCodeFences(rawText);
            JsonNode root = objectMapper.readTree(cleaned);
            JsonNode claimsNode = root.path("claims");
            if (!claimsNode.isArray()) {
                return List.of();
            }

            List<ClaimResultDto> parsed = new ArrayList<>();
            for (JsonNode node : claimsNode) {
                String text = node.path("claimText").asText("").trim();
                if (text.isBlank()) {
                    continue;
                }
                ClaimResultDto dto = new ClaimResultDto();
                dto.setClaimText(text);
                boolean factual = node.path("factual").asBoolean(true);
                dto.setFactual(factual);
                dto.setVerifiable(factual && node.path("verifiable").asBoolean(false));
                String importance = node.path("importance").asText("MEDIUM").toUpperCase(Locale.ROOT);
                if (!List.of("HIGH", "MEDIUM", "LOW").contains(importance)) {
                    importance = "MEDIUM";
                }
                dto.setImportance(importance);
                dto.setSuspicious(node.path("suspicious").asBoolean(false));
                dto.setAssessment(factual ? "INSUFFICIENT_EVIDENCE" : "OPINION");
                dto.setExplanation(factual
                        ? "Awaiting or insufficient external evidence for this claim."
                        : "Opinion or subjective statement; not evaluated as a factual claim.");
                parsed.add(dto);
                if (parsed.size() >= 6) {
                    break;
                }
            }
            return parsed;
        } catch (Exception ex) {
            log.warn("Failed to parse Gemini claims JSON: {}", ex.getMessage());
            return List.of();
        }
    }

    /**
     * Parses evidence-analysis JSON and filters out any URL not in allowedUrls.
     */
    public AiAnalysisResult parseAnalysisResponse(
            String rawText,
            List<ClaimResultDto> originalClaims,
            Set<String> allowedUrls) {
        if (rawText == null || rawText.isBlank()) {
            return null;
        }
        try {
            String cleaned = stripCodeFences(rawText);
            JsonNode root = objectMapper.readTree(cleaned);

            Verdict verdict = parseVerdict(root.path("suggestedVerdict").asText("UNVERIFIED"));
            String summary = root.path("summary").asText("").trim();

            List<ClaimResultDto> updatedClaims = new ArrayList<>();
            JsonNode claimsNode = root.path("claims");
            if (claimsNode.isArray() && !claimsNode.isEmpty()) {
                for (int i = 0; i < claimsNode.size(); i++) {
                    JsonNode cn = claimsNode.get(i);
                    ClaimResultDto base = i < originalClaims.size() ? originalClaims.get(i) : new ClaimResultDto();
                    String claimText = cn.path("claimText").asText(base.getClaimText()).trim();
                    if (claimText.isBlank()) {
                        continue;
                    }
                    base.setClaimText(claimText);
                    base.setAssessment(cn.path("assessment").asText("INSUFFICIENT_EVIDENCE").toUpperCase(Locale.ROOT));
                    base.setExplanation(cn.path("explanation").asText("").trim());
                    base.setSupportingEvidence(readStringList(cn.path("supportingEvidence")));
                    base.setContradictingEvidence(readStringList(cn.path("contradictingEvidence")));

                    // Strictly allow only URLs that actually came from external retrieval.
                    List<String> validUrls = new ArrayList<>();
                    for (String u : readStringList(cn.path("sourceUrls"))) {
                        if (allowedUrls.contains(u)) {
                            validUrls.add(u);
                        }
                    }
                    base.setSourceUrls(validUrls);
                    updatedClaims.add(base);
                }
            } else {
                updatedClaims.addAll(originalClaims);
            }

            Map<String, EvidenceType> classifications = new HashMap<>();
            JsonNode classNode = root.path("evidenceClassifications");
            if (classNode.isArray()) {
                for (JsonNode item : classNode) {
                    String url = item.path("url").asText("").trim();
                    String typeStr = item.path("type").asText("NEUTRAL").trim().toUpperCase(Locale.ROOT);
                    if (allowedUrls.contains(url)) {
                        try {
                            classifications.put(url, EvidenceType.valueOf(typeStr));
                        } catch (IllegalArgumentException ignored) {
                            classifications.put(url, EvidenceType.NEUTRAL);
                        }
                    }
                }
            }

            return new AiAnalysisResult(verdict, summary, updatedClaims, classifications);
        } catch (Exception ex) {
            log.warn("Failed to parse Gemini evidence analysis JSON: {}", ex.getMessage());
            return null;
        }
    }

    private String callGemini(String prompt) {
        String fallbackModel = "gemini-3.6-flash".equalsIgnoreCase(model)
                ? "gemini-3.5-flash-lite"
                : "gemini-3.6-flash";

        try {
            return invokeGeminiModel(model, prompt);
        } catch (HttpStatusCodeException ex) {
            int code = ex.getStatusCode().value();
            if (code == HttpStatus.SERVICE_UNAVAILABLE.value()
                    || code == HttpStatus.TOO_MANY_REQUESTS.value()) {
                log.warn("Gemini model {} returned HTTP {}. Retrying once with fallback model {}.",
                        model, code, fallbackModel);
                try {
                    return invokeGeminiModel(fallbackModel, prompt);
                } catch (Exception retryEx) {
                    log.warn("Gemini fallback model {} also failed: {}", fallbackModel, retryEx.getMessage());
                    throw new RuntimeException("Gemini AI API request failed.");
                }
            }
            log.warn("Gemini API call failed: {}", ex.getMessage());
            throw new RuntimeException("Gemini AI API request failed.");
        } catch (Exception ex) {
            log.warn("Gemini API call failed: {}", ex.getMessage());
            throw new RuntimeException("Gemini AI API request failed.");
        }
    }

    private String invokeGeminiModel(String targetModel, String prompt) throws Exception {
        String endpoint = "https://generativelanguage.googleapis.com/v1beta/models/"
                + targetModel + ":generateContent?key=" + apiKey;

        Map<String, Object> body = Map.of(
                "contents", List.of(
                        Map.of("parts", List.of(Map.of("text", prompt)))
                ),
                "generationConfig", Map.of(
                        "temperature", 0.2,
                        "responseMimeType", "application/json"
                )
        );

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        ResponseEntity<String> response = restTemplate.exchange(
                endpoint, HttpMethod.POST, new HttpEntity<>(body, headers), String.class);

        JsonNode root = objectMapper.readTree(response.getBody());
        JsonNode textNode = root.path("candidates").path(0).path("content").path("parts").path(0).path("text");
        if (textNode.isMissingNode() || textNode.asText().isBlank()) {
            throw new RuntimeException("Gemini returned an empty response.");
        }
        return textNode.asText();
    }

    private String stripCodeFences(String text) {
        String trimmed = text.trim();
        if (trimmed.startsWith("```")) {
            int firstNewline = trimmed.indexOf('\n');
            if (firstNewline > 0) {
                trimmed = trimmed.substring(firstNewline + 1);
            }
            if (trimmed.endsWith("```")) {
                trimmed = trimmed.substring(0, trimmed.length() - 3);
            }
        }
        return trimmed.trim();
    }

    private List<String> readStringList(JsonNode arrayNode) {
        List<String> list = new ArrayList<>();
        if (arrayNode != null && arrayNode.isArray()) {
            for (JsonNode n : arrayNode) {
                String val = n.asText("").trim();
                if (!val.isBlank()) {
                    list.add(val);
                }
            }
        }
        return list;
    }

    private Verdict parseVerdict(String raw) {
        if (raw == null) {
            return Verdict.UNVERIFIED;
        }
        String normalized = raw.trim().toUpperCase(Locale.ROOT).replace(" ", "_");
        try {
            return Verdict.valueOf(normalized);
        } catch (IllegalArgumentException ex) {
            return Verdict.UNVERIFIED;
        }
    }

    public record AiAnalysisResult(
            Verdict suggestedVerdict,
            String summary,
            List<ClaimResultDto> claims,
            Map<String, EvidenceType> evidenceClassifications
    ) {
    }
}
