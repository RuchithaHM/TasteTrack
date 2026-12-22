package com.tastetrack.reporting;

import com.tastetrack.model.AccountStatus;
import com.tastetrack.model.ComplaintStatus;
import com.tastetrack.model.ComplaintTag;
import com.tastetrack.model.FeedbackPost;
import com.tastetrack.model.UserSession;
import com.tastetrack.repository.AdminResponseRepository;
import com.tastetrack.repository.FeedbackPostRepository;
import com.tastetrack.repository.StudentRepository;
import com.tastetrack.repository.SupportVoteRepository;
import com.tastetrack.service.AuthService;
import com.tastetrack.util.AppException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.temporal.WeekFields;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * Generates hostel food-quality reports strictly from original FeedbackPost ratings.
 * Comments and support votes never alter food rating averages, and empty datasets
 * never divide by zero.
 */
public class ReportService {
    private final AuthService authService;
    private final StudentRepository studentRepo;
    private final FeedbackPostRepository postRepo;
    private final SupportVoteRepository supportRepo;
    private final AdminResponseRepository responseRepo;

    public ReportService(AuthService authService,
                         StudentRepository studentRepo,
                         FeedbackPostRepository postRepo,
                         SupportVoteRepository supportRepo,
                         AdminResponseRepository responseRepo) {
        this.authService = authService;
        this.studentRepo = studentRepo;
        this.postRepo = postRepo;
        this.supportRepo = supportRepo;
        this.responseRepo = responseRepo;
    }

    public ReportSummary buildHostelReport(ReportFilter filter) {
        UserSession session = authService.requireSession();
        if (session.isStudent()) {
            authService.requireApprovedStudent(session.getHostelId());
        } else {
            authService.requireAdminForHostel(session.getHostelId());
        }
        return buildReportForHostel(session.getHostelId(), filter == null ? ReportFilter.all() : filter);
    }

    /**
     * Pure aggregation method used by both the UI and automated tests.
     */
    public ReportSummary buildReportForHostel(String hostelId, ReportFilter filter) {
        ReportFilter effective = filter == null ? ReportFilter.all() : filter;

        int approvedStudents = studentRepo.findByHostelIdAndStatus(hostelId, AccountStatus.APPROVED).size();
        int pendingStudents = studentRepo.findByHostelIdAndStatus(hostelId, AccountStatus.PENDING).size();

        List<FeedbackPost> filteredPosts = postRepo.findByHostelId(hostelId).stream()
                .filter(p -> effective.fromDate() == null || !p.getMealDate().isBefore(effective.fromDate()))
                .filter(p -> effective.toDate() == null || !p.getMealDate().isAfter(effective.toDate()))
                .filter(p -> effective.mealType() == null || p.getMealType() == effective.mealType())
                .toList();

        int n = filteredPosts.size();
        double tasteAvg = 0.0;
        double qualityAvg = 0.0;
        double quantityAvg = 0.0;
        double hygieneAvg = 0.0;
        double overallAvg = 0.0;

        if (n > 0) {
            long tasteSum = 0;
            long qualitySum = 0;
            long quantitySum = 0;
            long hygieneSum = 0;
            long overallSum = 0;
            for (FeedbackPost p : filteredPosts) {
                tasteSum += p.getTasteRating();
                qualitySum += p.getQualityRating();
                quantitySum += p.getQuantityRating();
                hygieneSum += p.getHygieneRating();
                overallSum += p.getOverallRating();
            }
            tasteAvg = (double) tasteSum / n;
            qualityAvg = (double) qualitySum / n;
            quantityAvg = (double) quantitySum / n;
            hygieneAvg = (double) hygieneSum / n;
            overallAvg = (double) overallSum / n;
        }

        CategoryAverages categoryAverages = new CategoryAverages(
                tasteAvg, qualityAvg, quantityAvg, hygieneAvg, overallAvg, n);

        // Count admin responses belonging to the filtered posts
        var filteredPostIds = filteredPosts.stream().map(FeedbackPost::getId).collect(java.util.stream.Collectors.toSet());
        int responseCount = (int) responseRepo.findByHostelId(hostelId).stream()
                .filter(r -> filteredPostIds.contains(r.getPostId()))
                .count();

        // Support counts (kept strictly separate from rating averages)
        List<PostSummaryRow> supportedRows = new ArrayList<>();
        Map<ComplaintTag, Integer> tagCountsMap = new EnumMap<>(ComplaintTag.class);
        int openCount = 0;
        int resolvedCount = 0;

        Map<LocalDate, List<FeedbackPost>> byDate = new TreeMap<>();
        Map<String, List<FeedbackPost>> byWeek = new TreeMap<>();
        WeekFields weekFields = WeekFields.ISO;

        for (FeedbackPost p : filteredPosts) {
            int supportCount = supportRepo.findByPostId(p.getId()).size();
            supportedRows.add(new PostSummaryRow(
                    p.getId(), p.getMealDate(), p.getMealType(), p.getTitle(),
                    p.getOverallRating(), supportCount, p.getStatus()
            ));

            for (ComplaintTag tag : p.getTags()) {
                tagCountsMap.merge(tag, 1, Integer::sum);
            }
            if (p.getStatus() == ComplaintStatus.RESOLVED) {
                resolvedCount++;
            } else {
                openCount++;
            }

            byDate.computeIfAbsent(p.getMealDate(), k -> new ArrayList<>()).add(p);
            int week = p.getMealDate().get(weekFields.weekOfWeekBasedYear());
            int year = p.getMealDate().get(weekFields.weekBasedYear());
            String weekKey = String.format("%d-W%02d", year, week);
            byWeek.computeIfAbsent(weekKey, k -> new ArrayList<>()).add(p);
        }

        supportedRows.sort(Comparator.comparingInt(PostSummaryRow::supportCount).reversed()
                .thenComparing(PostSummaryRow::mealDate, Comparator.reverseOrder()));
        List<PostSummaryRow> topSupported = supportedRows.stream().limit(5).toList();

        List<TagCount> topTags = tagCountsMap.entrySet().stream()
                .map(e -> new TagCount(e.getKey(), e.getValue()))
                .sorted(Comparator.comparingInt(TagCount::count).reversed())
                .toList();

        List<TrendPoint> dailyTrends = byDate.entrySet().stream()
                .map(e -> new TrendPoint(
                        e.getKey().toString(),
                        e.getValue().stream().mapToInt(FeedbackPost::getOverallRating).average().orElse(0.0),
                        e.getValue().size()))
                .toList();

        List<TrendPoint> weeklyTrends = byWeek.entrySet().stream()
                .map(e -> new TrendPoint(
                        e.getKey(),
                        e.getValue().stream().mapToInt(FeedbackPost::getOverallRating).average().orElse(0.0),
                        e.getValue().size()))
                .toList();

        return new ReportSummary(
                approvedStudents,
                pendingStudents,
                n,
                overallAvg,
                responseCount,
                categoryAverages,
                topSupported,
                topTags,
                openCount,
                resolvedCount,
                dailyTrends,
                weeklyTrends
        );
    }

    public void exportReportCsv(Path targetFile, ReportSummary summary, ReportFilter filter) {
        if (targetFile == null) {
            throw new AppException("Target CSV file is required.");
        }
        StringBuilder sb = new StringBuilder();
        sb.append("TasteTrack Hostel Report\n");
        sb.append("Filter From,").append(filter != null && filter.fromDate() != null ? filter.fromDate() : "All").append('\n');
        sb.append("Filter To,").append(filter != null && filter.toDate() != null ? filter.toDate() : "All").append('\n');
        sb.append("Filter Meal,").append(filter != null && filter.mealType() != null ? filter.mealType().getDisplayLabel() : "All").append('\n');
        sb.append('\n');
        sb.append("Metric,Value\n");
        sb.append("Approved Students,").append(summary.approvedStudentsCount()).append('\n');
        sb.append("Pending Verification Requests,").append(summary.pendingVerificationCount()).append('\n');
        sb.append("Total Feedback Posts (n),").append(summary.totalFeedbackPosts()).append('\n');
        sb.append("Overall Average Rating,").append(fmt(summary.overallAverageRating())).append('\n');
        sb.append("Taste Average,").append(fmt(summary.categoryAverages().taste())).append('\n');
        sb.append("Quality Average,").append(fmt(summary.categoryAverages().quality())).append('\n');
        sb.append("Quantity Average,").append(fmt(summary.categoryAverages().quantity())).append('\n');
        sb.append("Hygiene Average,").append(fmt(summary.categoryAverages().hygiene())).append('\n');
        sb.append("Admin Response Count,").append(summary.adminResponseCount()).append('\n');
        sb.append("Open/Active Complaints,").append(summary.openComplaintCount()).append('\n');
        sb.append("Resolved Complaints,").append(summary.resolvedComplaintCount()).append('\n');
        sb.append('\n');
        sb.append("Top Complaint Tags,Count\n");
        for (TagCount tc : summary.topComplaintTags()) {
            sb.append(csvEscape(tc.tag().getDisplayLabel())).append(',').append(tc.count()).append('\n');
        }
        sb.append('\n');
        sb.append("Most Supported Concerns\n");
        sb.append("Post ID,Meal Date,Meal,Title,Overall Rating,Support Votes,Status\n");
        for (PostSummaryRow row : summary.mostSupportedConcerns()) {
            sb.append(csvEscape(row.postId())).append(',')
                    .append(row.mealDate()).append(',')
                    .append(csvEscape(row.mealType().getDisplayLabel())).append(',')
                    .append(csvEscape(row.title())).append(',')
                    .append(row.overallRating()).append(',')
                    .append(row.supportCount()).append(',')
                    .append(csvEscape(row.status().getDisplayLabel())).append('\n');
        }
        try {
            Files.writeString(targetFile, sb.toString(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new AppException("Failed to export report CSV: " + e.getMessage(), e);
        }
    }

    private static String fmt(double val) {
        return String.format(Locale.US, "%.2f", val);
    }

    private static String csvEscape(String value) {
        if (value == null) return "";
        String escaped = value.replace("\"", "\"\"");
        return "\"" + escaped + "\"";
    }
}
