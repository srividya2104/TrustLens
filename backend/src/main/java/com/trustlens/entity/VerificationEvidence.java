package com.trustlens.entity;

import jakarta.persistence.*;

/**
 * Stores one retrieved external evidence source linked to a VerificationHistory record.
 */
@Entity
@Table(
    name = "verification_evidence",
    indexes = {
        @Index(name = "idx_ve_verification_id", columnList = "verification_id"),
        @Index(name = "idx_ve_type", columnList = "evidence_type")
    }
)
public class VerificationEvidence {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "verification_id", nullable = false)
    private VerificationHistory verification;

    @Column(name = "source_name", nullable = false, length = 200)
    private String sourceName;

    @Column(name = "source_url", nullable = false, length = 2048)
    private String sourceUrl;

    @Column(name = "source_title", length = 512)
    private String sourceTitle;

    @Column(name = "publication_date", length = 100)
    private String publicationDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "evidence_type", nullable = false, length = 25)
    private EvidenceType evidenceType;

    @Column(length = 30)
    private String relevance;

    @Column(columnDefinition = "TEXT")
    private String description;

    public VerificationEvidence() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public VerificationHistory getVerification() {
        return verification;
    }

    public void setVerification(VerificationHistory verification) {
        this.verification = verification;
    }

    public String getSourceName() {
        return sourceName;
    }

    public void setSourceName(String sourceName) {
        this.sourceName = sourceName;
    }

    public String getSourceUrl() {
        return sourceUrl;
    }

    public void setSourceUrl(String sourceUrl) {
        this.sourceUrl = sourceUrl;
    }

    public String getSourceTitle() {
        return sourceTitle;
    }

    public void setSourceTitle(String sourceTitle) {
        this.sourceTitle = sourceTitle;
    }

    public String getPublicationDate() {
        return publicationDate;
    }

    public void setPublicationDate(String publicationDate) {
        this.publicationDate = publicationDate;
    }

    public EvidenceType getEvidenceType() {
        return evidenceType;
    }

    public void setEvidenceType(EvidenceType evidenceType) {
        this.evidenceType = evidenceType;
    }

    public String getRelevance() {
        return relevance;
    }

    public void setRelevance(String relevance) {
        this.relevance = relevance;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
