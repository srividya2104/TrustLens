package com.trustlens.repository;

import com.trustlens.entity.VerificationEvidence;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface VerificationEvidenceRepository extends JpaRepository<VerificationEvidence, Long> {

    List<VerificationEvidence> findByVerificationId(Long verificationId);
}
