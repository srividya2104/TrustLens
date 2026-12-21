package com.trustlens.dto;

import jakarta.validation.constraints.Size;

/**
 * Request body for POST /api/verification/analyze.
 * Users can submit either an article URL or plain article text (or title + text).
 */
public class AnalyzeRequest {

    @Size(max = 2048, message = "URL must not exceed 2048 characters")
    private String url;

    @Size(max = 50000, message = "Article text must not exceed 50,000 characters")
    private String text;

    @Size(max = 300, message = "Title must not exceed 300 characters")
    private String title;

    public AnalyzeRequest() {
    }

    public AnalyzeRequest(String url, String text, String title) {
        this.url = url;
        this.text = text;
        this.title = title;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }
}
