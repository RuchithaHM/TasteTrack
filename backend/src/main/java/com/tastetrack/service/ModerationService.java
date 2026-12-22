package com.tastetrack.service;

import com.tastetrack.model.Admin;
import com.tastetrack.model.AdminResponse;
import com.tastetrack.model.AppConfig;
import com.tastetrack.model.AuditActionType;
import com.tastetrack.model.AuditEntry;
import com.tastetrack.model.Comment;
import com.tastetrack.model.ComplaintStatus;
import com.tastetrack.model.FeedbackPost;
import com.tastetrack.model.MealType;
import com.tastetrack.model.Student;
import com.tastetrack.model.UserRole;
import com.tastetrack.repository.AdminResponseRepository;
import com.tastetrack.repository.AuditEntryRepository;
import com.tastetrack.repository.CommentRepository;
import com.tastetrack.repository.ConfigRepository;
import com.tastetrack.repository.FeedbackPostRepository;
import com.tastetrack.repository.StudentRepository;
import com.tastetrack.util.AppException;
import com.tastetrack.util.IdGenerator;
import com.tastetrack.util.ValidationUtil;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Administrative moderation, status transitions, low-rated meal flagging,
 * identity inspection (admin-only), and audit log access.
 */
public class ModerationService {
    private final AuthService authService;
    private final FeedbackPostRepository postRepo;
    private final CommentRepository commentRepo;
    private final AdminResponseRepository responseRepo;
    private final StudentRepository studentRepo;
    private final AuditEntryRepository auditRepo;
    private final ConfigRepository configRepo;

    public ModerationService(AuthService authService,
                             FeedbackPostRepository postRepo,
                             CommentRepository commentRepo,
                             AdminResponseRepository responseRepo,
                             StudentRepository studentRepo,
                             AuditEntryRepository auditRepo,
                             ConfigRepository configRepo) {
        this.authService = authService;
        this.postRepo = postRepo;
        this.commentRepo = commentRepo;
        this.responseRepo = responseRepo;
        this.studentRepo = studentRepo;
        this.auditRepo = auditRepo;
        this.configRepo = configRepo;
    }

    public AppConfig getConfig() {
        return configRepo.load();
    }

    public synchronized AppConfig updateLowRatingThreshold(double threshold, int minSampleSize) {
        Admin admin = authService.requireAdminForHostel(null);
        if (threshold < 1.0 || threshold > 5.0) {
            throw new AppException("Low-rated meal threshold must be between 1.0 and 5.0.");
        }
        if (minSampleSize < 1 || minSampleSize > 100) {
            throw new AppException("Minimum sample size must be between 1 and 100.");
        }
        AppConfig cfg = configRepo.load();
        cfg.setLowRatedMealThreshold(threshold);
        cfg.setMinSampleSizeForMealAlert(minSampleSize);
        configRepo.save(cfg);

        recordAudit(admin, AuditActionType.CONFIG_UPDATED, "AppConfig", "global",
                "Updated low-rated meal threshold to " + String.format("%.2f", threshold)
                        + " (min n=" + minSampleSize + ")");
        return cfg;
    }

    public synchronized AdminResponse postResponseAndUpdateStatus(String postId,
                                                                    ComplaintStatus newStatus,
                                                                    String message) {
        FeedbackPost post = postRepo.findById(postId)
                .orElseThrow(() -> new AppException("Feedback post not found."));
        Admin admin = authService.requireAdminForHostel(post.getHostelId());
        if (newStatus == null) {
            throw new AppException("Target status is required.");
        }
        validateTransition(post.getStatus(), newStatus);

        String validMessage = ValidationUtil.validateLength(message, "Administrative action note", 5, 1000);

        Instant now = Instant.now();
        ComplaintStatus previous = post.getStatus();
        post.setStatus(newStatus);
        post.setUpdatedAt(now);
        postRepo.save(post);

        AdminResponse response = new AdminResponse();
        response.setId(IdGenerator.nextId("rsp"));
        response.setPostId(post.getId());
        response.setHostelId(post.getHostelId());
        response.setAdminId(admin.getId());
        response.setAdminName(admin.getFullName());
        response.setResultingStatus(newStatus);
        response.setMessage(validMessage);
        response.setCreatedAt(now);
        responseRepo.save(response);

        recordAudit(admin, AuditActionType.ADMIN_RESPONSE_POSTED, "FeedbackPost", post.getId(),
                "Posted official response (" + previous.name() + " -> " + newStatus.name() + "): " + validMessage);
        return response;
    }

    private void validateTransition(ComplaintStatus current, ComplaintStatus target) {
        if (current == target) {
            return; // Adding a follow-up official note under the same status is valid
        }
        boolean allowed = switch (current) {
            case OPEN -> target == ComplaintStatus.ACKNOWLEDGED
                    || target == ComplaintStatus.IN_PROGRESS
                    || target == ComplaintStatus.RESOLVED;
            case REOPENED -> target == ComplaintStatus.ACKNOWLEDGED
                    || target == ComplaintStatus.IN_PROGRESS
                    || target == ComplaintStatus.RESOLVED;
            case ACKNOWLEDGED -> target == ComplaintStatus.IN_PROGRESS
                    || target == ComplaintStatus.RESOLVED;
            case IN_PROGRESS -> target == ComplaintStatus.RESOLVED
                    || target == ComplaintStatus.ACKNOWLEDGED;
            case RESOLVED -> target == ComplaintStatus.REOPENED
                    || target == ComplaintStatus.IN_PROGRESS;
        };
        if (!allowed) {
            throw new AppException("Invalid status transition from " + current.getDisplayLabel()
                    + " to " + target.getDisplayLabel() + ".");
        }
    }

    public List<Comment> listReportedCommentsForAdmin() {
        Admin admin = authService.requireAdminForHostel(null);
        return commentRepo.findByHostelId(admin.getHostelId()).stream()
                .filter(c -> c.isReported() || c.isHiddenByModerator())
                .sorted(Comparator.comparing(Comment::getUpdatedAt).reversed())
                .toList();
    }

    public synchronized Comment hideComment(String commentId, String moderationReason) {
        Comment comment = commentRepo.findById(commentId)
                .orElseThrow(() -> new AppException("Comment not found."));
        Admin admin = authService.requireAdminForHostel(comment.getHostelId());
        String validReason = ValidationUtil.validateLength(moderationReason, "Moderation reason", 5, 300);

        comment.setHiddenByModerator(true);
        comment.setModerationReason(validReason);
        comment.setUpdatedAt(Instant.now());
        commentRepo.save(comment);

        recordAudit(admin, AuditActionType.COMMENT_HIDDEN, "Comment", comment.getId(),
                "Hidden comment on post " + comment.getPostId() + ": " + validReason);
        return comment;
    }

    public synchronized Comment unhideComment(String commentId, String note) {
        Comment comment = commentRepo.findById(commentId)
                .orElseThrow(() -> new AppException("Comment not found."));
        Admin admin = authService.requireAdminForHostel(comment.getHostelId());

        comment.setHiddenByModerator(false);
        comment.setReported(false);
        comment.setModerationReason(null);
        comment.setUpdatedAt(Instant.now());
        commentRepo.save(comment);

        recordAudit(admin, AuditActionType.COMMENT_UNHIDDEN, "Comment", comment.getId(),
                "Restored comment on post " + comment.getPostId()
                        + (note != null && !note.isBlank() ? (": " + note.trim()) : ""));
        return comment;
    }

    /**
     * Authorized hostel admins can inspect the real identity behind a "Verified Resident" post.
     */
    public Optional<Student> resolveAuthorForAdmin(FeedbackPost post) {
        Admin admin = authService.requireAdminForHostel(post.getHostelId());
        return studentRepo.findById(post.getAuthorStudentRecordId())
                .filter(s -> admin.getHostelId().equals(s.getHostelId()));
    }

    public List<LowRatedMealAlert> getLowRatedMealAlerts() {
        Admin admin = authService.requireAdminForHostel(null);
        AppConfig cfg = configRepo.load();
        List<FeedbackPost> posts = postRepo.findByHostelId(admin.getHostelId());

        Map<MealKey, List<FeedbackPost>> grouped = new LinkedHashMap<>();
        for (FeedbackPost p : posts) {
            grouped.computeIfAbsent(new MealKey(p.getMealDate(), p.getMealType()), k -> new ArrayList<>()).add(p);
        }

        List<LowRatedMealAlert> alerts = new ArrayList<>();
        for (Map.Entry<MealKey, List<FeedbackPost>> entry : grouped.entrySet()) {
            List<FeedbackPost> group = entry.getValue();
            if (group.size() < cfg.getMinSampleSizeForMealAlert()) {
                continue;
            }
            double avg = group.stream().mapToInt(FeedbackPost::getOverallRating).average().orElse(0.0);
            if (avg <= cfg.getLowRatedMealThreshold()) {
                alerts.add(new LowRatedMealAlert(entry.getKey().date(), entry.getKey().mealType(), avg, group.size()));
            }
        }
        alerts.sort(Comparator.comparing(LowRatedMealAlert::date).reversed()
                .thenComparing(LowRatedMealAlert::mealType));
        return alerts;
    }

    public List<AuditEntry> listAuditLogForAdmin() {
        Admin admin = authService.requireAdminForHostel(null);
        return auditRepo.findByHostelId(admin.getHostelId()).stream()
                .sorted(Comparator.comparing(AuditEntry::getTimestamp).reversed())
                .toList();
    }

    private void recordAudit(Admin admin, AuditActionType action, String targetType, String targetId, String details) {
        AuditEntry entry = new AuditEntry();
        entry.setId(IdGenerator.nextId("aud"));
        entry.setHostelId(admin.getHostelId());
        entry.setActionType(action);
        entry.setActorRole(UserRole.ADMIN);
        entry.setActorId(admin.getId());
        entry.setActorName(admin.getFullName());
        entry.setTargetEntityType(targetType);
        entry.setTargetEntityId(targetId);
        entry.setDetails(details);
        entry.setTimestamp(Instant.now());
        auditRepo.save(entry);
    }

    private record MealKey(LocalDate date, MealType mealType) {
    }

    public record LowRatedMealAlert(LocalDate date, MealType mealType, double averageOverall, int sampleSize) {
    }
}
