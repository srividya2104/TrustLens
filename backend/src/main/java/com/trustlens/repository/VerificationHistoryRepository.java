package com.trustlens.repository;

import com.trustlens.entity.Verdict;
import com.trustlens.entity.VerificationHistory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface VerificationHistoryRepository extends JpaRepository<VerificationHistory, Long> {

    Page<VerificationHistory> findByUserId(Long userId, Pageable pageable);

    Page<VerificationHistory> findByUserIdAndVerdict(Long userId, Verdict verdict, Pageable pageable);

    Page<VerificationHistory> findByUserIdAndArticleTitleContainingIgnoreCase(
            Long userId, String search, Pageable pageable);

    Page<VerificationHistory> findByUserIdAndVerdictAndArticleTitleContainingIgnoreCase(
            Long userId, Verdict verdict, String search, Pageable pageable);

    Optional<VerificationHistory> findByIdAndUserId(Long id, Long userId);

    long countByUserId(Long userId);

    long countByUserIdAndVerdict(Long userId, Verdict verdict);

    List<VerificationHistory> findTop5ByUserIdOrderByCreatedAtDesc(Long userId);
}
