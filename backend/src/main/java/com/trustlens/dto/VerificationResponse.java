package com.trustlens.dto;

import com.trustlens.entity.Verdict;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Full verification report returned to the Results Page and REST API consumers.
 */
public class VerificationResponse {
    private Long id;
    private String articleTitle;
    private String submittedUrl;
    private String submittedText;
    private String publisher;
    private String publicationDate;
    private Verdict verdict;
    private int credibilityScore;
    private String scoreLabel;
    private String scoreExplanation;
    private String summary;
    private String limitations;
    private LocalDateTime createdAt;
    private List<ClaimResultDto> claims = new ArrayList<>();
    private List<EvidenceDto> evidence = new ArrayList<>();

    public VerificationResponse() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getArticleTitle() {
        return articleTitle;
    }

    public void setArticleTitle(String articleTitle) {
        this.articleTitle = articleTitle;
    }

    public String getSubmittedUrl() {
        return submittedUrl;
    }

    public void setSubmittedUrl(String submittedUrl) {
        this.submittedUrl = submittedUrl;
    }

    public String getSubmittedText() {
        return submittedText;
    }

    public void setSubmittedText(String submittedText) {
        this.submittedText = submittedText;
    }

    public String getPublisher() {
        return publisher;
    }

    public void setPublisher(String publisher) {
        this.publisher = publisher;
    }

    public String getPublicationDate() {
        return publicationDate;
    }

    public void setPublicationDate(String publicationDate) {
        this.publicationDate = publicationDate;
    }

    public Verdict getVerdict() {
        return verdict;
    }

    public void setVerdict(Verdict verdict) {
        this.verdict = verdict;
    }

    public int getCredibilityScore() {
        return credibilityScore;
    }

    public void setCredibilityScore(int credibilityScore) {
        this.credibilityScore = credibilityScore;
    }

    public String getScoreLabel() {
        return scoreLabel;
    }

    public void setScoreLabel(String scoreLabel) {
        this.scoreLabel = scoreLabel;
    }

    public String getScoreExplanation() {
        return scoreExplanation;
    }

    public void setScoreExplanation(String scoreExplanation) {
        this.scoreExplanation = scoreExplanation;
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public String getLimitations() {
        return limitations;
    }

    public void setLimitations(String limitations) {
        this.limitations = limitations;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public List<ClaimResultDto> getClaims() {
        return claims;
    }

    public void setClaims(List<ClaimResultDto> claims) {
        this.claims = claims != null ? claims : new ArrayList<>();
    }

    public List<EvidenceDto> getEvidence() {
        return evidence;
    }

    public void setEvidence(List<EvidenceDto> evidence) {
        this.evidence = evidence != null ? evidence : new ArrayList<>();
    }
}
