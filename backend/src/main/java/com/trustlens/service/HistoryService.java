package com.trustlens.service;

import com.trustlens.dto.*;
import com.trustlens.entity.User;
import com.trustlens.entity.Verdict;
import com.trustlens.entity.VerificationHistory;
import com.trustlens.exception.BadRequestException;
import com.trustlens.exception.ResourceNotFoundException;
import com.trustlens.repository.VerificationHistoryRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

/**
 * Handles user-specific verification history queries, dashboard stats, and deletion.
 * Every query is strictly scoped to the authenticated user's ID.
 */
@Service
public class HistoryService {

    private final VerificationHistoryRepository historyRepository;
    private final VerificationService verificationService;

    public HistoryService(VerificationHistoryRepository historyRepository, VerificationService verificationService) {
        this.historyRepository = historyRepository;
        this.verificationService = verificationService;
    }

    @Transactional(readOnly = true)
    public PageResponse<VerificationSummaryDto> getHistory(
            User user,
            String search,
            String verdictParam,
            String sortDirection,
            int page,
            int size) {

        int safePage = Math.max(0, page);
        int safeSize = Math.max(1, Math.min(50, size));
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDirection) ? Sort.Direction.ASC : Sort.Direction.DESC;
        Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by(direction, "createdAt"));

        Verdict verdictFilter = parseVerdictFilter(verdictParam);
        boolean hasSearch = search != null && !search.isBlank();

        Page<VerificationHistory> resultPage;
        if (verdictFilter != null && hasSearch) {
            resultPage = historyRepository.findByUserIdAndVerdictAndArticleTitleContainingIgnoreCase(
                    user.getId(), verdictFilter, search.trim(), pageable);
        } else if (verdictFilter != null) {
            resultPage = historyRepository.findByUserIdAndVerdict(user.getId(), verdictFilter, pageable);
        } else if (hasSearch) {
            resultPage = historyRepository.findByUserIdAndArticleTitleContainingIgnoreCase(
                    user.getId(), search.trim(), pageable);
        } else {
            resultPage = historyRepository.findByUserId(user.getId(), pageable);
        }

        List<VerificationSummaryDto> content = resultPage.getContent().stream()
                .map(this::toSummary)
                .toList();

        return new PageResponse<>(
                content,
                resultPage.getNumber(),
                resultPage.getSize(),
                resultPage.getTotalElements(),
                resultPage.getTotalPages(),
                resultPage.isLast()
        );
    }

    @Transactional(readOnly = true)
    public VerificationResponse getById(User user, Long id) {
        VerificationHistory entity = historyRepository.findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Verification report not found."));
        return verificationService.mapToResponse(entity);
    }

    @Transactional
    public void deleteById(User user, Long id) {
        VerificationHistory entity = historyRepository.findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Verification report not found."));
        historyRepository.delete(entity);
    }

    @Transactional(readOnly = true)
    public DashboardStatsResponse getDashboardStats(User user) {
        Long userId = user.getId();
        long total = historyRepository.countByUserId(userId);
        long verified = historyRepository.countByUserIdAndVerdict(userId, Verdict.VERIFIED);
        long mostlyTrue = historyRepository.countByUserIdAndVerdict(userId, Verdict.MOSTLY_TRUE);
        long misleading = historyRepository.countByUserIdAndVerdict(userId, Verdict.MISLEADING);
        long falseCount = historyRepository.countByUserIdAndVerdict(userId, Verdict.FALSE);
        long unverified = historyRepository.countByUserIdAndVerdict(userId, Verdict.UNVERIFIED);

        List<VerificationSummaryDto> recent = historyRepository.findTop5ByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(this::toSummary)
                .toList();

        return new DashboardStatsResponse(total, verified, mostlyTrue, misleading, falseCount, unverified, recent);
    }

    private VerificationSummaryDto toSummary(VerificationHistory v) {
        return new VerificationSummaryDto(
                v.getId(),
                v.getArticleTitle(),
                v.getSubmittedUrl(),
                v.getPublisher(),
                v.getVerdict(),
                v.getCredibilityScore(),
                v.getSummary(),
                v.getCreatedAt()
        );
    }

    private Verdict parseVerdictFilter(String verdictParam) {
        if (verdictParam == null || verdictParam.isBlank() || "ALL".equalsIgnoreCase(verdictParam)) {
            return null;
        }
        try {
            return Verdict.valueOf(verdictParam.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Invalid verdict filter: " + verdictParam);
        }
    }
}
