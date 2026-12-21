package com.trustlens.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.trustlens.dto.ClaimResultDto;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class GeminiClientTest {

    private final GeminiClient geminiClient = new GeminiClient(new RestTemplate(), new ObjectMapper(), "", "gemini-2.0-flash");

    @Test
    void parseClaimsResponse_stripsMarkdownFencesAndParsesClaims() {
        String json = """
                ```json
                {
                  "claims": [
                    {
                      "claimText": "ISRO launched a new weather satellite in 2026.",
                      "factual": true,
                      "verifiable": true,
                      "importance": "HIGH",
                      "suspicious": false
                    },
                    {
                      "claimText": "This is the most exciting mission ever.",
                      "factual": false,
                      "verifiable": true,
                      "importance": "LOW",
                      "suspicious": false
                    }
                  ]
                }
                ```
                """;

        List<ClaimResultDto> claims = geminiClient.parseClaimsResponse(json);

        assertEquals(2, claims.size());
        assertTrue(claims.get(0).isVerifiable());
        assertFalse(claims.get(1).isVerifiable());
        assertEquals("OPINION", claims.get(1).getAssessment());
    }

    @Test
    void parseClaimsResponse_malformedJsonReturnsEmptyList() {
        assertTrue(geminiClient.parseClaimsResponse("{not valid json").isEmpty());
    }

    @Test
    void parseAnalysisResponse_filtersOutUnretrievedUrls() {
        String aiJson = """
                {
                  "suggestedVerdict": "MOSTLY_TRUE",
                  "summary": "Supported by retrieved source.",
                  "claims": [
                    {
                      "claimText": "Claim 1",
                      "assessment": "SUPPORTED",
                      "explanation": "Matched.",
                      "supportingEvidence": ["Confirmed"],
                      "contradictingEvidence": [],
                      "sourceUrls": ["https://real-source.com/article", "https://hallucinated-url.example/fake"]
                    }
                  ],
                  "evidenceClassifications": [
                    {"url": "https://real-source.com/article", "type": "SUPPORTING"},
                    {"url": "https://hallucinated-url.example/fake", "type": "SUPPORTING"}
                  ]
                }
                """;

        ClaimResultDto original = new ClaimResultDto();
        original.setClaimText("Claim 1");

        GeminiClient.AiAnalysisResult result = geminiClient.parseAnalysisResponse(
                aiJson, List.of(original), Set.of("https://real-source.com/article"));

        assertNotNull(result);
        assertEquals(List.of("https://real-source.com/article"), result.claims().get(0).getSourceUrls());
        assertFalse(result.evidenceClassifications().containsKey("https://hallucinated-url.example/fake"));
    }
}
