package com.trustlens.service;

import com.trustlens.dto.ClaimResultDto;
import com.trustlens.dto.EvidenceDto;
import com.trustlens.entity.EvidenceType;
import com.trustlens.entity.Verdict;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CredibilityScoreServiceTest {

    private final CredibilityScoreService service = new CredibilityScoreService();

    @Test
    void evaluate_emptyEvidenceReturnsUnverified() {
        CredibilityScoreService.ScoreResult result = service.evaluate(List.of(), List.of(), Verdict.VERIFIED);

        assertEquals(Verdict.UNVERIFIED, result.verdict());
        assertTrue(result.score() <= 55);
    }

    @Test
    void evaluate_multipleSupportingSourcesAndFactCheckReturnsVerified() {
        List<EvidenceDto> evidence = List.of(
                new EvidenceDto(null, "reuters.com", "https://reuters.com/a", "Report A", "2026-01-01",
                        EvidenceType.SUPPORTING, "HIGH", "Confirms event."),
                new EvidenceDto(null, "apnews.com", "https://apnews.com/b", "Report B", "2026-01-02",
                        EvidenceType.SUPPORTING, "HIGH", "Independently confirms."),
                new EvidenceDto(null, "FactCheck.org", "https://factcheck.org/c", "Review", "2026-01-02",
                        EvidenceType.FACT_CHECK, "HIGH", "Fact-check rating: True | Reviewed claim")
        );
        ClaimResultDto claim = new ClaimResultDto();
        claim.setAssessment("SUPPORTED");

        CredibilityScoreService.ScoreResult result = service.evaluate(List.of(claim), evidence, Verdict.VERIFIED);

        assertEquals(Verdict.VERIFIED, result.verdict());
        assertTrue(result.score() >= 80);
    }

    @Test
    void evaluate_contradictingSourcesAndFalseFactCheckReturnsFalse() {
        List<EvidenceDto> evidence = List.of(
                new EvidenceDto(null, "reuters.com", "https://reuters.com/x", "Debunk", "2026-01-01",
                        EvidenceType.CONTRADICTING, "HIGH", "Contradicts claim."),
                new EvidenceDto(null, "bbc.com", "https://bbc.com/y", "Clarification", "2026-01-02",
                        EvidenceType.CONTRADICTING, "HIGH", "No such event occurred."),
                new EvidenceDto(null, "Snopes", "https://snopes.com/z", "Debunked", "2026-01-02",
                        EvidenceType.FACT_CHECK, "HIGH", "Fact-check rating: False | Viral claim")
        );
        ClaimResultDto claim = new ClaimResultDto();
        claim.setAssessment("CONTRADICTED");

        CredibilityScoreService.ScoreResult result = service.evaluate(List.of(claim), evidence, Verdict.FALSE);

        assertEquals(Verdict.FALSE, result.verdict());
        assertTrue(result.score() <= 30);
    }

    @Test
    void evaluate_duplicateDomainsAreNotDoubleCounted() {
        List<EvidenceDto> duplicates = List.of(
                new EvidenceDto(null, "same-site.com", "https://same-site.com/1", "A", null,
                        EvidenceType.SUPPORTING, "HIGH", "First copy"),
                new EvidenceDto(null, "same-site.com", "https://same-site.com/2", "B", null,
                        EvidenceType.SUPPORTING, "HIGH", "Second copy from same site")
        );

        CredibilityScoreService.ScoreResult result = service.evaluate(List.of(), duplicates, Verdict.VERIFIED);
        // Only 1 unique domain and no fact check -> must remain UNVERIFIED
        assertEquals(Verdict.UNVERIFIED, result.verdict());
    }
}
