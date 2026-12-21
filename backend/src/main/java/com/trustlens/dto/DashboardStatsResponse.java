package com.trustlens.dto;

import java.util.List;

public class DashboardStatsResponse {
    private long totalAnalyzed;
    private long verifiedCount;
    private long mostlyTrueCount;
    private long misleadingCount;
    private long falseCount;
    private long unverifiedCount;
    private List<VerificationSummaryDto> recentActivity;

    public DashboardStatsResponse() {
    }

    public DashboardStatsResponse(long totalAnalyzed, long verifiedCount, long mostlyTrueCount,
                                  long misleadingCount, long falseCount, long unverifiedCount,
                                  List<VerificationSummaryDto> recentActivity) {
        this.totalAnalyzed = totalAnalyzed;
        this.verifiedCount = verifiedCount;
        this.mostlyTrueCount = mostlyTrueCount;
        this.misleadingCount = misleadingCount;
        this.falseCount = falseCount;
        this.unverifiedCount = unverifiedCount;
        this.recentActivity = recentActivity;
    }

    public long getTotalAnalyzed() {
        return totalAnalyzed;
    }

    public long getVerifiedCount() {
        return verifiedCount;
    }

    public long getMostlyTrueCount() {
        return mostlyTrueCount;
    }

    public long getMisleadingCount() {
        return misleadingCount;
    }

    public long getFalseCount() {
        return falseCount;
    }

    public long getUnverifiedCount() {
        return unverifiedCount;
    }

    public List<VerificationSummaryDto> getRecentActivity() {
        return recentActivity;
    }
}
