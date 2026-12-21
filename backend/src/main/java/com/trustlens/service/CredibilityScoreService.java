package com.trustlens.service;

import com.trustlens.dto.ClaimResultDto;
import com.trustlens.dto.EvidenceDto;
import com.trustlens.entity.EvidenceType;
import com.trustlens.entity.Verdict;
import com.trustlens.integration.UrlValidator;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Computes a transparent, deterministic credibility score (0-100) and cautious Verdict
 * strictly from collected evidence, independent source counts, fact-check records,
 * and claim-level assessments.
 *
 * NOTE: The score is an indicative evidence-based assessment, NOT a scientifically
 * proven probability that an article is true.
 */
@Service
public class CredibilityScoreService {

    public ScoreResult evaluate(
            List<ClaimResultDto> claims,
            List<EvidenceDto> evidenceList,
            Verdict aiSuggestedVerdict) {

        if (evidenceList == null || evidenceList.isEmpty()) {
            return new ScoreResult(
                    45,
                    Verdict.UNVERIFIED,
                    "Base score 50 adjusted to 45 because no external evidence was retrieved. "
                            + "Insufficient evidence prevents reliable verification."
            );
        }

        // Deduplicate by domain so multiple articles from the same site count as one independent source.
        Set<String> allDomains = new HashSet<>();
        Set<String> supportingDomains = new HashSet<>();
        Set<String> contradictingDomains = new HashSet<>();
        int factCheckCount = 0;
        int positiveFactChecks = 0;
        int negativeFactChecks = 0;
        int mixedFactChecks = 0;

        for (EvidenceDto ev : evidenceList) {
            String domain = UrlValidator.extractDomain(ev.getSourceUrl());
            allDomains.add(domain);

            if (ev.getEvidenceType() == EvidenceType.SUPPORTING) {
                supportingDomains.add(domain);
            } else if (ev.getEvidenceType() == EvidenceType.CONTRADICTING) {
                contradictingDomains.add(domain);
            } else if (ev.getEvidenceType() == EvidenceType.FACT_CHECK) {
                factCheckCount++;
                String ratingText = extractRatingText(ev.getDescription());
                if (isNegativeRating(ratingText)) {
                    negativeFactChecks++;
                } else if (isMixedRating(ratingText)) {
                    mixedFactChecks++;
                } else if (isPositiveRating(ratingText)) {
                    positiveFactChecks++;
                }
            }
        }

        int score = 50;
        List<String> reasons = new ArrayList<>();
        reasons.add("Starting neutral baseline: 50.");

        // 1. Source coverage bonus based on independent domains.
        int domainCount = allDomains.size();
        int coverageBonus;
        if (domainCount >= 4) {
            coverageBonus = 10;
        } else if (domainCount >= 2) {
            coverageBonus = 5;
        } else {
            coverageBonus = 2;
        }
        score += coverageBonus;
        reasons.add("Evidence coverage (" + domainCount + " unique domain(s)): +" + coverageBonus + ".");

        // 2. Independent supporting sources.
        if (!supportingDomains.isEmpty()) {
            int bonus = Math.min(25, supportingDomains.size() * 8);
            score += bonus;
            reasons.add("Supporting independent sources (" + supportingDomains.size() + "): +" + bonus + ".");
        }

        // 3. Independent contradicting sources.
        if (!contradictingDomains.isEmpty()) {
            int penalty = Math.min(40, contradictingDomains.size() * 14);
            score -= penalty;
            reasons.add("Contradicting independent sources (" + contradictingDomains.size() + "): -" + penalty + ".");
        }

        // 4. Fact-check records adjustment.
        if (factCheckCount > 0) {
            int fcDelta = 0;
            if (positiveFactChecks > 0) {
                fcDelta += Math.min(18, positiveFactChecks * 12);
            }
            if (negativeFactChecks > 0) {
                fcDelta -= Math.min(35, negativeFactChecks * 18);
            }
            if (mixedFactChecks > 0) {
                fcDelta -= Math.min(16, mixedFactChecks * 8);
            }
            score += fcDelta;
            reasons.add("Existing fact-check reviews (" + factCheckCount + " found; positive="
                    + positiveFactChecks + ", mixed=" + mixedFactChecks + ", negative="
                    + negativeFactChecks + "): " + (fcDelta >= 0 ? "+" : "") + fcDelta + ".");
        }

        // 5. Claim-level alignment (light adjustment so one minor disputed claim doesn't dominate).
        int supportedClaims = 0;
        int contradictedClaims = 0;
        int mixedClaims = 0;
        if (claims != null) {
            for (ClaimResultDto c : claims) {
                String a = c.getAssessment() != null ? c.getAssessment().toUpperCase(Locale.ROOT) : "";
                switch (a) {
                    case "SUPPORTED" -> supportedClaims++;
                    case "CONTRADICTED" -> contradictedClaims++;
                    case "MIXED" -> mixedClaims++;
                    default -> {
                    }
                }
            }
        }
        int claimDelta = Math.min(10, supportedClaims * 3)
                - Math.min(15, contradictedClaims * 5)
                - Math.min(8, mixedClaims * 2);
        if (claimDelta != 0) {
            score += claimDelta;
            reasons.add("Claim-level consistency (supported=" + supportedClaims
                    + ", contradicted=" + contradictedClaims + ", mixed=" + mixedClaims
                    + "): " + (claimDelta >= 0 ? "+" : "") + claimDelta + ".");
        }

        // Clamp to 0..100
        score = Math.max(0, Math.min(100, score));

        // Safety rule: if evidence is too thin, never pretend certainty.
        boolean insufficientEvidence = (domainCount < 2 && factCheckCount == 0)
                || (supportingDomains.isEmpty() && contradictingDomains.isEmpty() && factCheckCount == 0);

        Verdict finalVerdict;
        if (insufficientEvidence) {
            finalVerdict = Verdict.UNVERIFIED;
            if (score > 55) {
                score = 55;
            }
            reasons.add("Insufficient independent evidence found; verdict set to UNVERIFIED.");
        } else {
            finalVerdict = determineVerdict(score, aiSuggestedVerdict,
                    supportingDomains.size(), contradictingDomains.size(),
                    positiveFactChecks, negativeFactChecks);
            reasons.add("Final indicative score: " + score + "/100 (" + getScoreLabel(score)
                    + "). Note: This score reflects retrieved evidence, not a scientific probability.");
        }

        return new ScoreResult(score, finalVerdict, String.join(" ", reasons));
    }

    public String getScoreLabel(int score) {
        if (score <= 30) {
            return "Low credibility";
        } else if (score <= 60) {
            return "Needs verification";
        }
        return "Higher credibility";
    }

    private Verdict determineVerdict(
            int score,
            Verdict aiSuggested,
            int supportingDomains,
            int contradictingDomains,
            int positiveFactChecks,
            int negativeFactChecks) {

        if (score <= 28 && (contradictingDomains > 0 || negativeFactChecks > 0)) {
            return Verdict.FALSE;
        }
        if (score <= 48 && (contradictingDomains > 0 || negativeFactChecks > 0)) {
            return Verdict.MISLEADING;
        }
        if (score >= 80 && contradictingDomains == 0 && negativeFactChecks == 0
                && (supportingDomains >= 2 || positiveFactChecks > 0)) {
            return Verdict.VERIFIED;
        }
        if (score >= 64 && (supportingDomains > 0 || positiveFactChecks > 0)
                && supportingDomains >= contradictingDomains) {
            return Verdict.MOSTLY_TRUE;
        }
        if (aiSuggested == Verdict.MISLEADING && contradictingDomains > 0) {
            return Verdict.MISLEADING;
        }
        if (aiSuggested == Verdict.FALSE && negativeFactChecks > 0) {
            return Verdict.FALSE;
        }
        return Verdict.UNVERIFIED;
    }

    private String extractRatingText(String description) {
        if (description == null) {
            return "";
        }
        String lower = description.toLowerCase(Locale.ROOT);
        int pipeIdx = lower.indexOf('|');
        return pipeIdx > 0 ? lower.substring(0, pipeIdx) : lower;
    }

    private boolean isNegativeRating(String text) {
        return text.contains("false") || text.contains("fake") || text.contains("incorrect")
                || text.contains("fabricated") || text.contains("hoax") || text.contains("pants on fire")
                || text.contains("altered") || text.contains("debunked");
    }

    private boolean isMixedRating(String text) {
        return text.contains("misleading") || text.contains("half true") || text.contains("mixed")
                || text.contains("partly") || text.contains("missing context") || text.contains("unproven")
                || text.contains("out of context") || text.contains("exaggerated");
    }

    private boolean isPositiveRating(String text) {
        return !isNegativeRating(text) && !isMixedRating(text)
                && (text.contains("true") || text.contains("correct")
                || text.contains("accurate") || text.contains("verified"));
    }

    public record ScoreResult(int score, Verdict verdict, String explanation) {
    }
}
