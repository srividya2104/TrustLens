package com.trustlens.dto;

import java.util.ArrayList;
import java.util.List;

/**
 * Represents a single extracted claim and its evidence-based assessment.
 */
public class ClaimResultDto {
    private String claimText;
    private boolean factual;
    private boolean verifiable;
    private String importance; // HIGH, MEDIUM, LOW
    private boolean suspicious;
    private String assessment; // SUPPORTED, CONTRADICTED, MIXED, INSUFFICIENT_EVIDENCE, OPINION
    private String explanation;
    private List<String> supportingEvidence = new ArrayList<>();
    private List<String> contradictingEvidence = new ArrayList<>();
    private List<String> sourceUrls = new ArrayList<>();

    public ClaimResultDto() {
    }

    public String getClaimText() {
        return claimText;
    }

    public void setClaimText(String claimText) {
        this.claimText = claimText;
    }

    public boolean isFactual() {
        return factual;
    }

    public void setFactual(boolean factual) {
        this.factual = factual;
    }

    public boolean isVerifiable() {
        return verifiable;
    }

    public void setVerifiable(boolean verifiable) {
        this.verifiable = verifiable;
    }

    public String getImportance() {
        return importance;
    }

    public void setImportance(String importance) {
        this.importance = importance;
    }

    public boolean isSuspicious() {
        return suspicious;
    }

    public void setSuspicious(boolean suspicious) {
        this.suspicious = suspicious;
    }

    public String getAssessment() {
        return assessment;
    }

    public void setAssessment(String assessment) {
        this.assessment = assessment;
    }

    public String getExplanation() {
        return explanation;
    }

    public void setExplanation(String explanation) {
        this.explanation = explanation;
    }

    public List<String> getSupportingEvidence() {
        return supportingEvidence;
    }

    public void setSupportingEvidence(List<String> supportingEvidence) {
        this.supportingEvidence = supportingEvidence != null ? supportingEvidence : new ArrayList<>();
    }

    public List<String> getContradictingEvidence() {
        return contradictingEvidence;
    }

    public void setContradictingEvidence(List<String> contradictingEvidence) {
        this.contradictingEvidence = contradictingEvidence != null ? contradictingEvidence : new ArrayList<>();
    }

    public List<String> getSourceUrls() {
        return sourceUrls;
    }

    public void setSourceUrls(List<String> sourceUrls) {
        this.sourceUrls = sourceUrls != null ? sourceUrls : new ArrayList<>();
    }
}
