package com.trustlens.service;

import com.trustlens.dto.DashboardStatsResponse;
import com.trustlens.dto.PageResponse;
import com.trustlens.dto.VerificationSummaryDto;
import com.trustlens.entity.User;
import com.trustlens.entity.Verdict;
import com.trustlens.entity.VerificationHistory;
import com.trustlens.exception.ResourceNotFoundException;
import com.trustlens.repository.VerificationHistoryRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HistoryServiceTest {

    @Mock
    private VerificationHistoryRepository historyRepository;

    @Mock
    private VerificationService verificationService;

    @InjectMocks
    private HistoryService historyService;

    @Test
    void getHistory_returnsPagedUserRecords() {
        User user = new User("Asha", "asha@example.com", "pw");
        user.setId(42L);

        VerificationHistory vh = new VerificationHistory();
        vh.setId(1L);
        vh.setArticleTitle("Sample News");
        vh.setVerdict(Verdict.UNVERIFIED);
        vh.setCredibilityScore(45);

        Page<VerificationHistory> page = new PageImpl<>(List.of(vh));
        when(historyRepository.findByUserId(eq(42L), any(Pageable.class))).thenReturn(page);

        PageResponse<VerificationSummaryDto> response = historyService.getHistory(user, null, null, "desc", 0, 10);

        assertEquals(1, response.getTotalElements());
        assertEquals("Sample News", response.getContent().get(0).getArticleTitle());
    }

    @Test
    void getById_otherUsersRecordThrowsNotFound() {
        User user = new User("Asha", "asha@example.com", "pw");
        user.setId(42L);

        when(historyRepository.findByIdAndUserId(99L, 42L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> historyService.getById(user, 99L));
    }

    @Test
    void getDashboardStats_returnsAggregatedCounts() {
        User user = new User("Asha", "asha@example.com", "pw");
        user.setId(42L);

        when(historyRepository.countByUserId(42L)).thenReturn(5L);
        when(historyRepository.countByUserIdAndVerdict(42L, Verdict.VERIFIED)).thenReturn(2L);
        when(historyRepository.countByUserIdAndVerdict(42L, Verdict.MOSTLY_TRUE)).thenReturn(1L);
        when(historyRepository.countByUserIdAndVerdict(42L, Verdict.MISLEADING)).thenReturn(1L);
        when(historyRepository.countByUserIdAndVerdict(42L, Verdict.FALSE)).thenReturn(0L);
        when(historyRepository.countByUserIdAndVerdict(42L, Verdict.UNVERIFIED)).thenReturn(1L);
        when(historyRepository.findTop5ByUserIdOrderByCreatedAtDesc(42L)).thenReturn(List.of());

        DashboardStatsResponse stats = historyService.getDashboardStats(user);

        assertEquals(5L, stats.getTotalAnalyzed());
        assertEquals(2L, stats.getVerifiedCount());
        assertEquals(1L, stats.getUnverifiedCount());
    }
}
