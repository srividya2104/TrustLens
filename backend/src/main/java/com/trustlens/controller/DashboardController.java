package com.trustlens.controller;

import com.trustlens.dto.DashboardStatsResponse;
import com.trustlens.entity.User;
import com.trustlens.service.AuthService;
import com.trustlens.service.HistoryService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Returns aggregated verification statistics and recent activity for the logged-in user.
 */
@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final HistoryService historyService;
    private final AuthService authService;

    public DashboardController(HistoryService historyService, AuthService authService) {
        this.historyService = historyService;
        this.authService = authService;
    }

    @GetMapping("/stats")
    public ResponseEntity<DashboardStatsResponse> getStats(Authentication authentication) {
        User user = authService.getUserByEmail(authentication.getName());
        return ResponseEntity.ok(historyService.getDashboardStats(user));
    }
}
