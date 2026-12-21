package com.trustlens.service;

import com.trustlens.dto.UpdateProfileRequest;
import com.trustlens.dto.UserProfileResponse;
import com.trustlens.entity.User;
import com.trustlens.repository.UserRepository;
import com.trustlens.repository.VerificationHistoryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Manages authenticated user profile viewing and safe updates.
 */
@Service
public class UserService {

    private final UserRepository userRepository;
    private final VerificationHistoryRepository historyRepository;

    public UserService(UserRepository userRepository, VerificationHistoryRepository historyRepository) {
        this.userRepository = userRepository;
        this.historyRepository = historyRepository;
    }

    public UserProfileResponse getProfile(User user) {
        long total = historyRepository.countByUserId(user.getId());
        return new UserProfileResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getCreatedAt(),
                total
        );
    }

    @Transactional
    public UserProfileResponse updateProfile(User user, UpdateProfileRequest request) {
        // Email is intentionally not updated here to prevent unverified email changes.
        user.setName(request.getName().trim());
        User updated = userRepository.save(user);
        long total = historyRepository.countByUserId(updated.getId());
        return new UserProfileResponse(
                updated.getId(),
                updated.getName(),
                updated.getEmail(),
                updated.getCreatedAt(),
                total
        );
    }
}
