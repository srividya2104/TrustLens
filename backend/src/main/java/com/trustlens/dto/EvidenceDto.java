package com.trustlens.dto;

import com.trustlens.entity.EvidenceType;

public class EvidenceDto {
    private Long id;
    private String sourceName;
    private String sourceUrl;
    private String sourceTitle;
    private String publicationDate;
    private EvidenceType evidenceType;
    private String relevance;
    private String description;

    public EvidenceDto() {
    }

    public EvidenceDto(Long id, String sourceName, String sourceUrl, String sourceTitle,
                       String publicationDate, EvidenceType evidenceType, String relevance, String description) {
        this.id = id;
        this.sourceName = sourceName;
        this.sourceUrl = sourceUrl;
        this.sourceTitle = sourceTitle;
        this.publicationDate = publicationDate;
        this.evidenceType = evidenceType;
        this.relevance = relevance;
        this.description = description;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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
