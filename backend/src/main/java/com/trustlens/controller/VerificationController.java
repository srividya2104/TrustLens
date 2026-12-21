package com.trustlens.controller;

import com.trustlens.dto.AnalyzeRequest;
import com.trustlens.dto.PageResponse;
import com.trustlens.dto.VerificationResponse;
import com.trustlens.dto.VerificationSummaryDto;
import com.trustlens.entity.User;
import com.trustlens.service.AuthService;
import com.trustlens.service.HistoryService;
import com.trustlens.service.PdfReportService;
import com.trustlens.service.VerificationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Protected REST endpoints for news verification, history, deletion, and PDF report downloads.
 */
@RestController
@RequestMapping("/api/verification")
public class VerificationController {

    private final VerificationService verificationService;
    private final HistoryService historyService;
    private final PdfReportService pdfReportService;
    private final AuthService authService;

    public VerificationController(
            VerificationService verificationService,
            HistoryService historyService,
            PdfReportService pdfReportService,
            AuthService authService) {
        this.verificationService = verificationService;
        this.historyService = historyService;
        this.pdfReportService = pdfReportService;
        this.authService = authService;
    }

    @PostMapping("/analyze")
    public ResponseEntity<VerificationResponse> analyze(
            Authentication authentication,
            @Valid @RequestBody AnalyzeRequest request) {
        User user = authService.getUserByEmail(authentication.getName());
        VerificationResponse response = verificationService.analyze(user, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/history")
    public ResponseEntity<PageResponse<VerificationSummaryDto>> getHistory(
            Authentication authentication,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String verdict,
            @RequestParam(defaultValue = "desc") String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        User user = authService.getUserByEmail(authentication.getName());
        return ResponseEntity.ok(historyService.getHistory(user, search, verdict, sort, page, size));
    }

    @GetMapping("/history/{id}")
    public ResponseEntity<VerificationResponse> getHistoryById(
            Authentication authentication,
            @PathVariable Long id) {
        User user = authService.getUserByEmail(authentication.getName());
        return ResponseEntity.ok(historyService.getById(user, id));
    }

    @GetMapping("/{id}")
    public ResponseEntity<VerificationResponse> getById(
            Authentication authentication,
            @PathVariable Long id) {
        User user = authService.getUserByEmail(authentication.getName());
        return ResponseEntity.ok(historyService.getById(user, id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> deleteById(
            Authentication authentication,
            @PathVariable Long id) {
        User user = authService.getUserByEmail(authentication.getName());
        historyService.deleteById(user, id);
        return ResponseEntity.ok(Map.of("message", "Verification report deleted successfully."));
    }

    @GetMapping("/{id}/report")
    public ResponseEntity<byte[]> downloadPdfReport(
            Authentication authentication,
            @PathVariable Long id) {
        User user = authService.getUserByEmail(authentication.getName());
        VerificationResponse report = historyService.getById(user, id);
        byte[] pdfBytes = pdfReportService.generateReport(report);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDispositionFormData("attachment", "trustlens-report-" + id + ".pdf");
        headers.setContentLength(pdfBytes.length);

        return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
    }
}
