package com.trustlens.dto;

import com.trustlens.entity.Verdict;
import java.time.LocalDateTime;

/**
 * Lightweight record returned in paginated history lists and dashboard recent activity.
 */
public class VerificationSummaryDto {
    private Long id;
    private String articleTitle;
    private String submittedUrl;
    private String publisher;
    private Verdict verdict;
    private int credibilityScore;
    private String summary;
    private LocalDateTime createdAt;

    public VerificationSummaryDto() {
    }

    public VerificationSummaryDto(Long id, String articleTitle, String submittedUrl, String publisher,
                                  Verdict verdict, int credibilityScore, String summary, LocalDateTime createdAt) {
        this.id = id;
        this.articleTitle = articleTitle;
        this.submittedUrl = submittedUrl;
        this.publisher = publisher;
        this.verdict = verdict;
        this.credibilityScore = credibilityScore;
        this.summary = summary;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public String getArticleTitle() {
        return articleTitle;
    }

    public String getSubmittedUrl() {
        return submittedUrl;
    }

    public String getPublisher() {
        return publisher;
    }

    public Verdict getVerdict() {
        return verdict;
    }

    public int getCredibilityScore() {
        return credibilityScore;
    }

    public String getSummary() {
        return summary;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
