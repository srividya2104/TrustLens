package com.trustlens.integration;

/**
 * Holds metadata and text extracted from a submitted article URL.
 */
public class ExtractedArticle {
    private boolean extracted;
    private String url;
    private String title;
    private String content;
    private String publisher;
    private String publicationDate;
    private String errorMessage;

    public static ExtractedArticle success(String url, String title, String content,
                                           String publisher, String publicationDate) {
        ExtractedArticle article = new ExtractedArticle();
        article.extracted = true;
        article.url = url;
        article.title = title;
        article.content = content;
        article.publisher = publisher;
        article.publicationDate = publicationDate;
        return article;
    }

    public static ExtractedArticle failure(String url, String errorMessage) {
        ExtractedArticle article = new ExtractedArticle();
        article.extracted = false;
        article.url = url;
        article.errorMessage = errorMessage;
        return article;
    }

    public boolean isExtracted() {
        return extracted;
    }

    public String getUrl() {
        return url;
    }

    public String getTitle() {
        return title;
    }

    public String getContent() {
        return content;
    }

    public String getPublisher() {
        return publisher;
    }

    public String getPublicationDate() {
        return publicationDate;
    }

    public String getErrorMessage() {
        return errorMessage;
    }
}
