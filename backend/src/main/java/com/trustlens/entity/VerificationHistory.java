package com.trustlens.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Stores one completed verification report in the "verification_history" table.
 * Each record belongs to a single User and owns zero or more VerificationEvidence rows.
 */
@Entity
@Table(
    name = "verification_history",
    indexes = {
        @Index(name = "idx_vh_user_id", columnList = "user_id"),
        @Index(name = "idx_vh_verdict", columnList = "verdict"),
        @Index(name = "idx_vh_created_at", columnList = "created_at")
    }
)
public class VerificationHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "article_title", nullable = false, length = 512)
    private String articleTitle;

    @Column(name = "submitted_url", length = 2048)
    private String submittedUrl;

    @Column(name = "submitted_text", columnDefinition = "LONGTEXT")
    private String submittedText;

    @Column(length = 200)
    private String publisher;

    @Column(name = "publication_date", length = 100)
    private String publicationDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Verdict verdict;

    @Column(name = "credibility_score", nullable = false)
    private int credibilityScore;

    @Column(columnDefinition = "TEXT")
    private String summary;

    @Column(name = "score_explanation", columnDefinition = "TEXT")
    private String scoreExplanation;

    // Stores structured claim-level analysis as JSON to avoid unnecessary extra tables.
    @Column(name = "claims_json", columnDefinition = "LONGTEXT")
    private String claimsJson;

    @Column(columnDefinition = "TEXT")
    private String limitations;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @OneToMany(mappedBy = "verification", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<VerificationEvidence> evidenceList = new ArrayList<>();

    public VerificationHistory() {
    }

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now();
        }
    }

    public void addEvidence(VerificationEvidence evidence) {
        evidence.setVerification(this);
        this.evidenceList.add(evidence);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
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

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public String getScoreExplanation() {
        return scoreExplanation;
    }

    public void setScoreExplanation(String scoreExplanation) {
        this.scoreExplanation = scoreExplanation;
    }

    public String getClaimsJson() {
        return claimsJson;
    }

    public void setClaimsJson(String claimsJson) {
        this.claimsJson = claimsJson;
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

    public List<VerificationEvidence> getEvidenceList() {
        return evidenceList;
    }

    public void setEvidenceList(List<VerificationEvidence> evidenceList) {
        this.evidenceList = evidenceList;
    }
}
