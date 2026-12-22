package com.tastetrack.reporting;

import java.util.List;

public record ReportSummary(
        int approvedStudentsCount,
        int pendingVerificationCount,
        int totalFeedbackPosts,
        double overallAverageRating,
        int adminResponseCount,
        CategoryAverages categoryAverages,
        List<PostSummaryRow> mostSupportedConcerns,
        List<TagCount> topComplaintTags,
        int openComplaintCount,
        int resolvedComplaintCount,
        List<TrendPoint> dailyTrends,
        List<TrendPoint> weeklyTrends
) {
}
