package com.trustlens.service;

import com.trustlens.dto.ClaimResultDto;
import com.trustlens.dto.EvidenceDto;
import com.trustlens.dto.VerificationResponse;
import com.trustlens.entity.EvidenceType;
import com.trustlens.entity.Verdict;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.interactive.action.PDActionURI;
import org.apache.pdfbox.pdmodel.interactive.annotation.PDAnnotationLink;
import org.apache.pdfbox.pdmodel.interactive.annotation.PDBorderStyleDictionary;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Generates clean, readable, paginated PDF verification reports using Apache PDFBox 3.x.
 * Includes TrustLens branding, verdict badge, credibility score, claims, supporting &
 * contradicting evidence, clickable source URLs, limitations, and page numbers.
 */
@Service
public class PdfReportService {

    private static final float PAGE_WIDTH = PDRectangle.A4.getWidth();
    private static final float PAGE_HEIGHT = PDRectangle.A4.getHeight();
    private static final float MARGIN = 48f;
    private static final float CONTENT_WIDTH = PAGE_WIDTH - (2 * MARGIN);
    private static final float BOTTOM_LIMIT = 60f;
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private static final Color NAVY = new Color(15, 23, 42);
    private static final Color BLUE = new Color(37, 99, 235);
    private static final Color SLATE = new Color(71, 85, 105);
    private static final Color LIGHT_BG = new Color(241, 245, 249);
    private static final Color BORDER = new Color(203, 213, 225);

    public byte[] generateReport(VerificationResponse report) {
        try (PDDocument document = new PDDocument();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {

            PDFont fontRegular = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
            PDFont fontBold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);

            PdfWriter writer = new PdfWriter(document, fontRegular, fontBold);

            // Top TrustLens Header Banner
            writer.drawHeaderBanner();

            // Article Metadata
            writer.drawSectionTitle("Article Information");
            writer.drawKeyValue("Title", report.getArticleTitle());
            writer.drawKeyValue("Publisher", safeOrFallback(report.getPublisher(), "Unknown"));
            if (report.getSubmittedUrl() != null && !report.getSubmittedUrl().isBlank()) {
                writer.drawLinkLine("Submitted URL", report.getSubmittedUrl());
            }
            if (report.getPublicationDate() != null && !report.getPublicationDate().isBlank()) {
                writer.drawKeyValue("Publication Date", report.getPublicationDate());
            }
            writer.drawKeyValue("Verified At",
                    report.getCreatedAt() != null ? report.getCreatedAt().format(DATE_FORMAT) : "N/A");
            writer.addSpacing(8);

            // Overall Verdict & Score Box
            writer.drawVerdictBox(report.getVerdict(), report.getCredibilityScore(), report.getScoreLabel());
            writer.addSpacing(8);

            // Summary
            writer.drawSectionTitle("Verification Summary");
            writer.drawParagraph(safeOrFallback(report.getSummary(), "No summary available."), 10f, NAVY);
            writer.addSpacing(6);

            // Score Explanation
            writer.drawSectionTitle("Credibility Score Breakdown");
            writer.drawParagraph(safeOrFallback(report.getScoreExplanation(), "Score explanation unavailable."), 9.5f, SLATE);
            writer.addSpacing(6);

            // Extracted Claims
            if (report.getClaims() != null && !report.getClaims().isEmpty()) {
                writer.drawSectionTitle("Extracted Claims Analysis");
                int idx = 1;
                for (ClaimResultDto claim : report.getClaims()) {
                    writer.ensureSpace(50);
                    writer.drawParagraph(idx + ". [" + safeOrFallback(claim.getAssessment(), "UNVERIFIED") + "] "
                            + safeOrFallback(claim.getClaimText(), ""), 10f, NAVY, true);
                    if (claim.getExplanation() != null && !claim.getExplanation().isBlank()) {
                        writer.drawParagraph("   Explanation: " + claim.getExplanation(), 9f, SLATE);
                    }
                    if (!claim.getSupportingEvidence().isEmpty()) {
                        writer.drawParagraph("   Supporting: " + String.join("; ", claim.getSupportingEvidence()),
                                8.8f, new Color(22, 101, 52));
                    }
                    if (!claim.getContradictingEvidence().isEmpty()) {
                        writer.drawParagraph("   Contradicting: " + String.join("; ", claim.getContradictingEvidence()),
                                8.8f, new Color(153, 27, 27));
                    }
                    writer.addSpacing(4);
                    idx++;
                }
            }

            // Evidence Sections
            List<EvidenceDto> supporting = filterByType(report.getEvidence(), EvidenceType.SUPPORTING);
            List<EvidenceDto> contradicting = filterByType(report.getEvidence(), EvidenceType.CONTRADICTING);
            List<EvidenceDto> factChecks = filterByType(report.getEvidence(), EvidenceType.FACT_CHECK);
            List<EvidenceDto> other = filterByType(report.getEvidence(), EvidenceType.NEUTRAL);

            drawEvidenceGroup(writer, "Supporting Evidence", supporting);
            drawEvidenceGroup(writer, "Contradicting Evidence", contradicting);
            drawEvidenceGroup(writer, "Existing Fact-Check Reviews", factChecks);
            drawEvidenceGroup(writer, "Additional Related Sources", other);

            // Submitted text excerpt (when no URL was provided)
            if ((report.getSubmittedUrl() == null || report.getSubmittedUrl().isBlank())
                    && report.getSubmittedText() != null && !report.getSubmittedText().isBlank()) {
                writer.drawSectionTitle("Submitted Text Excerpt");
                String excerpt = report.getSubmittedText().length() > 1200
                        ? report.getSubmittedText().substring(0, 1200) + "..."
                        : report.getSubmittedText();
                writer.drawParagraph(excerpt, 9f, SLATE);
                writer.addSpacing(6);
            }

            // Important Limitations Disclaimer
            writer.drawSectionTitle("Important Limitations");
            String disclaimer = "TrustLens credibility scores are indicative assessments based strictly on retrieved "
                    + "external sources and are not scientifically proven probabilities.";
            if (report.getLimitations() != null && !report.getLimitations().isBlank()) {
                disclaimer += " API/Run notes: " + report.getLimitations();
            }
            writer.drawParagraph(disclaimer, 8.8f, SLATE);

            writer.closeCurrentStream();
            addPageNumbers(document, fontRegular);

            document.save(out);
            return out.toByteArray();
        } catch (IOException ex) {
            throw new RuntimeException("Failed to generate PDF verification report.", ex);
        }
    }

    private void drawEvidenceGroup(PdfWriter writer, String heading, List<EvidenceDto> items) throws IOException {
        if (items.isEmpty()) {
            return;
        }
        writer.drawSectionTitle(heading);
        for (EvidenceDto ev : items) {
            writer.ensureSpace(45);
            String titleLine = safeOrFallback(ev.getSourceTitle(), "Untitled Source")
                    + " (" + safeOrFallback(ev.getSourceName(), "Unknown Source")
                    + (ev.getPublicationDate() != null ? ", " + ev.getPublicationDate() : "") + ")";
            writer.drawParagraph("- " + titleLine, 9.5f, NAVY, true);
            if (ev.getDescription() != null && !ev.getDescription().isBlank()) {
                writer.drawParagraph("  " + ev.getDescription(), 8.8f, SLATE);
            }
            if (ev.getSourceUrl() != null && !ev.getSourceUrl().isBlank()) {
                writer.drawLinkLine("  URL", ev.getSourceUrl());
            }
            writer.addSpacing(3);
        }
    }

    private List<EvidenceDto> filterByType(List<EvidenceDto> all, EvidenceType type) {
        if (all == null) {
            return List.of();
        }
        return all.stream().filter(e -> e.getEvidenceType() == type).toList();
    }

    private void addPageNumbers(PDDocument document, PDFont font) throws IOException {
        int totalPages = document.getNumberOfPages();
        for (int i = 0; i < totalPages; i++) {
            PDPage page = document.getPage(i);
            try (PDPageContentStream cs = new PDPageContentStream(
                    document, page, PDPageContentStream.AppendMode.APPEND, true, true)) {
                String footer = "TrustLens Verification Report  |  Page " + (i + 1) + " of " + totalPages;
                cs.beginText();
                cs.setFont(font, 8.5f);
                cs.setNonStrokingColor(SLATE);
                cs.newLineAtOffset(MARGIN, 28f);
                cs.showText(sanitize(footer));
                cs.endText();
            }
        }
    }

    private static String safeOrFallback(String val, String fallback) {
        return (val == null || val.isBlank()) ? fallback : val;
    }

    /**
     * Converts Unicode punctuation / unsupported symbols to safe WinAnsi/ASCII characters
     * so PDFBox Helvetica never throws an encoding exception.
     */
    static String sanitize(String input) {
        if (input == null) {
            return "";
        }
        String replaced = input
                .replace('\u2018', '\'').replace('\u2019', '\'')
                .replace('\u201C', '"').replace('\u201D', '"')
                .replace('\u2013', '-').replace('\u2014', '-')
                .replace("\u2026", "...")
                .replace("\u2022", "-")
                .replace('\r', ' ').replace('\n', ' ').replace('\t', ' ');

        StringBuilder sb = new StringBuilder(replaced.length());
        for (char c : replaced.toCharArray()) {
            if (c >= 32 && c <= 126) {
                sb.append(c);
            } else if (c >= 160 && c <= 255) {
                sb.append(c);
            } else {
                sb.append(' ');
            }
        }
        return sb.toString().replaceAll("\\s{2,}", " ").trim();
    }

    private static Color verdictColor(Verdict verdict) {
        if (verdict == null) {
            return SLATE;
        }
        return switch (verdict) {
            case VERIFIED -> new Color(22, 163, 74);
            case MOSTLY_TRUE -> new Color(13, 148, 136);
            case MISLEADING -> new Color(217, 119, 6);
            case FALSE -> new Color(220, 38, 38);
            case UNVERIFIED -> new Color(100, 116, 139);
        };
    }

    /**
     * Helper managing pages, cursor Y-position, text wrapping, and clickable links.
     */
    private static class PdfWriter {
        private final PDDocument document;
        private final PDFont fontRegular;
        private final PDFont fontBold;
        private PDPage currentPage;
        private PDPageContentStream cs;
        private float y;

        PdfWriter(PDDocument document, PDFont fontRegular, PDFont fontBold) throws IOException {
            this.document = document;
            this.fontRegular = fontRegular;
            this.fontBold = fontBold;
            startNewPage();
        }

        void startNewPage() throws IOException {
            closeCurrentStream();
            currentPage = new PDPage(PDRectangle.A4);
            document.addPage(currentPage);
            cs = new PDPageContentStream(document, currentPage);
            y = PAGE_HEIGHT - MARGIN;
        }

        void closeCurrentStream() throws IOException {
            if (cs != null) {
                cs.close();
                cs = null;
            }
        }

        void ensureSpace(float needed) throws IOException {
            if (y - needed < BOTTOM_LIMIT) {
                startNewPage();
            }
        }

        void addSpacing(float pts) {
            y -= pts;
        }

        void drawHeaderBanner() throws IOException {
            float barHeight = 56f;
            cs.setNonStrokingColor(NAVY);
            cs.addRect(0, PAGE_HEIGHT - barHeight, PAGE_WIDTH, barHeight);
            cs.fill();

            cs.beginText();
            cs.setFont(fontBold, 20f);
            cs.setNonStrokingColor(Color.WHITE);
            cs.newLineAtOffset(MARGIN, PAGE_HEIGHT - 34f);
            cs.showText("TrustLens");
            cs.endText();

            cs.beginText();
            cs.setFont(fontRegular, 10f);
            cs.setNonStrokingColor(new Color(191, 219, 254));
            cs.newLineAtOffset(MARGIN + 110f, PAGE_HEIGHT - 32f);
            cs.showText("AI-Powered Fake News & Content Verification Report");
            cs.endText();

            y = PAGE_HEIGHT - barHeight - 24f;
        }

        void drawSectionTitle(String title) throws IOException {
            ensureSpace(28);
            cs.beginText();
            cs.setFont(fontBold, 12f);
            cs.setNonStrokingColor(BLUE);
            cs.newLineAtOffset(MARGIN, y);
            cs.showText(sanitize(title));
            cs.endText();
            y -= 6f;

            cs.setStrokingColor(BORDER);
            cs.setLineWidth(0.75f);
            cs.moveTo(MARGIN, y);
            cs.lineTo(MARGIN + CONTENT_WIDTH, y);
            cs.stroke();
            y -= 13f;
        }

        void drawVerdictBox(Verdict verdict, int score, String scoreLabel) throws IOException {
            ensureSpace(58);
            float boxHeight = 46f;
            cs.setNonStrokingColor(LIGHT_BG);
            cs.addRect(MARGIN, y - boxHeight, CONTENT_WIDTH, boxHeight);
            cs.fill();

            Color vColor = verdictColor(verdict);
            cs.setNonStrokingColor(vColor);
            cs.addRect(MARGIN, y - boxHeight, 6f, boxHeight);
            cs.fill();

            String vText = "OVERALL VERDICT: " + (verdict != null ? verdict.name().replace('_', ' ') : "UNVERIFIED");
            cs.beginText();
            cs.setFont(fontBold, 12f);
            cs.setNonStrokingColor(vColor);
            cs.newLineAtOffset(MARGIN + 18f, y - 20f);
            cs.showText(sanitize(vText));
            cs.endText();

            String sText = "Indicative Credibility Score: " + score + " / 100 (" + safeOrFallback(scoreLabel, "") + ")";
            cs.beginText();
            cs.setFont(fontRegular, 10f);
            cs.setNonStrokingColor(NAVY);
            cs.newLineAtOffset(MARGIN + 18f, y - 36f);
            cs.showText(sanitize(sText));
            cs.endText();

            y -= (boxHeight + 8f);
        }

        void drawKeyValue(String label, String value) throws IOException {
            String full = label + ": " + safeOrFallback(value, "N/A");
            drawParagraph(full, 9.8f, NAVY);
        }

        void drawLinkLine(String label, String url) throws IOException {
            String cleanUrl = url.trim();
            String display = sanitize(label + ": " + (cleanUrl.length() > 95 ? cleanUrl.substring(0, 92) + "..." : cleanUrl));
            ensureSpace(16);

            cs.beginText();
            cs.setFont(fontRegular, 8.8f);
            cs.setNonStrokingColor(BLUE);
            cs.newLineAtOffset(MARGIN, y);
            cs.showText(display);
            cs.endText();

            if (cleanUrl.startsWith("http://") || cleanUrl.startsWith("https://")) {
                float textWidth = fontRegular.getStringWidth(display) / 1000f * 8.8f;
                PDAnnotationLink link = new PDAnnotationLink();
                PDBorderStyleDictionary border = new PDBorderStyleDictionary();
                border.setWidth(0f);
                link.setBorderStyle(border);
                link.setRectangle(new PDRectangle(MARGIN, y - 2f, Math.min(textWidth, CONTENT_WIDTH), 11f));
                PDActionURI action = new PDActionURI();
                action.setURI(cleanUrl);
                link.setAction(action);
                currentPage.getAnnotations().add(link);
            }

            y -= 13f;
        }

        void drawParagraph(String text, float fontSize, Color color) throws IOException {
            drawParagraph(text, fontSize, color, false);
        }

        void drawParagraph(String text, float fontSize, Color color, boolean bold) throws IOException {
            PDFont font = bold ? fontBold : fontRegular;
            List<String> lines = wrapText(sanitize(text), font, fontSize, CONTENT_WIDTH);
            float lineHeight = fontSize * 1.4f;

            for (String line : lines) {
                ensureSpace(lineHeight + 2f);
                cs.beginText();
                cs.setFont(font, fontSize);
                cs.setNonStrokingColor(color);
                cs.newLineAtOffset(MARGIN, y);
                cs.showText(line);
                cs.endText();
                y -= lineHeight;
            }
        }

        List<String> wrapText(String text, PDFont font, float fontSize, float maxWidth) throws IOException {
            List<String> lines = new ArrayList<>();
            if (text.isBlank()) {
                return lines;
            }

            String[] words = text.split(" ");
            StringBuilder currentLine = new StringBuilder();

            for (String word : words) {
                String candidate = currentLine.isEmpty() ? word : currentLine + " " + word;
                float width = font.getStringWidth(candidate) / 1000f * fontSize;
                if (width <= maxWidth) {
                    currentLine = new StringBuilder(candidate);
                } else {
                    if (!currentLine.isEmpty()) {
                        lines.add(currentLine.toString());
                        currentLine = new StringBuilder(word);
                    } else {
                        // Very long single token (e.g. URL) — split cleanly
                        lines.add(word.length() > 80 ? word.substring(0, 80) : word);
                        currentLine = new StringBuilder();
                    }
                }
            }
            if (!currentLine.isEmpty()) {
                lines.add(currentLine.toString());
            }
            return lines;
        }
    }
}
