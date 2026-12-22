package com.tastetrack.service;

import com.tastetrack.model.AdminResponse;
import com.tastetrack.model.AuditActionType;
import com.tastetrack.model.AuditEntry;
import com.tastetrack.model.Comment;
import com.tastetrack.model.ComplaintStatus;
import com.tastetrack.model.ComplaintTag;
import com.tastetrack.model.FeedbackPost;
import com.tastetrack.model.MealType;
import com.tastetrack.model.Student;
import com.tastetrack.model.SupportVote;
import com.tastetrack.model.UserRole;
import com.tastetrack.model.UserSession;
import com.tastetrack.repository.AdminResponseRepository;
import com.tastetrack.repository.AuditEntryRepository;
import com.tastetrack.repository.CommentRepository;
import com.tastetrack.repository.FeedbackPostRepository;
import com.tastetrack.repository.SupportVoteRepository;
import com.tastetrack.security.AccessControlException;
import com.tastetrack.util.AppException;
import com.tastetrack.util.IdGenerator;
import com.tastetrack.util.ValidationUtil;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Core feedback community service enforcing residency, account status, duplicate-post rules,
 * support-vote rules, threaded comments, privacy labels, and recurrence reporting.
 */
public class FeedbackService {
    public static final String ANONYMOUS_PUBLIC_LABEL = "Verified Resident";

    private final AuthService authService;
    private final FeedbackPostRepository postRepo;
    private final CommentRepository commentRepo;
    private final SupportVoteRepository supportRepo;
    private final AdminResponseRepository responseRepo;
    private final AuditEntryRepository auditRepo;

    public FeedbackService(AuthService authService,
                           FeedbackPostRepository postRepo,
                           CommentRepository commentRepo,
                           SupportVoteRepository supportRepo,
                           AdminResponseRepository responseRepo,
                           AuditEntryRepository auditRepo) {
        this.authService = authService;
        this.postRepo = postRepo;
        this.commentRepo = commentRepo;
        this.supportRepo = supportRepo;
        this.responseRepo = responseRepo;
        this.auditRepo = auditRepo;
    }

    public Optional<FeedbackPost> findMyFeedbackForMeal(LocalDate mealDate, MealType mealType) {
        Student student = authService.requireApprovedStudent(null);
        return postRepo.findByAuthorDateAndMeal(student.getId(), mealDate, mealType);
    }

    public synchronized FeedbackPost submitOrEditFeedback(LocalDate mealDate,
                                                          MealType mealType,
                                                          String selectedDish,
                                                          int tasteRating,
                                                          int qualityRating,
                                                          int quantityRating,
                                                          int hygieneRating,
                                                          int overallRating,
                                                          boolean positiveFeedback,
                                                          String title,
                                                          String description,
                                                          List<ComplaintTag> tags,
                                                          boolean hideDisplayName) {
        Student student = authService.requireApprovedStudent(null);
        if (mealDate == null || mealType == null) {
            throw new AppException("Meal date and meal slot are required.");
        }
        ValidationUtil.validateRating(tasteRating, "Taste");
        ValidationUtil.validateRating(qualityRating, "Quality / Freshness");
        ValidationUtil.validateRating(quantityRating, "Quantity");
        ValidationUtil.validateRating(hygieneRating, "Hygiene");
        ValidationUtil.validateRating(overallRating, "Overall Satisfaction");

        String validTitle = ValidationUtil.validateLength(title, "Feedback title", 4, 100);
        String validDesc = ValidationUtil.validateLength(description, "Written description", 10, 1500);
        String validDish = ValidationUtil.validateOptionalLength(selectedDish, "Selected dish", 80);

        List<ComplaintTag> cleanTags = tags == null ? new ArrayList<>() : new ArrayList<>(tags);
        Optional<FeedbackPost> existingOpt = postRepo.findByAuthorDateAndMeal(student.getId(), mealDate, mealType);

        Instant now = Instant.now();
        boolean isEdit = existingOpt.isPresent();
        FeedbackPost post = existingOpt.orElseGet(FeedbackPost::new);
        if (!isEdit) {
            post.setId(IdGenerator.nextId("fbk"));
            post.setHostelId(student.getHostelId());
            post.setAuthorStudentRecordId(student.getId());
            post.setMealDate(mealDate);
            post.setMealType(mealType);
            post.setStatus(ComplaintStatus.OPEN);
            post.setCreatedAt(now);
        }

        post.setHideDisplayName(hideDisplayName);
        post.setPublicAuthorLabel(hideDisplayName ? ANONYMOUS_PUBLIC_LABEL : student.getFullName());
        post.setSelectedDish(validDish.isEmpty() ? null : validDish);
        post.setTasteRating(tasteRating);
        post.setQualityRating(qualityRating);
        post.setQuantityRating(quantityRating);
        post.setHygieneRating(hygieneRating);
        post.setOverallRating(overallRating);
        post.setPositiveFeedback(positiveFeedback);
        post.setTitle(validTitle);
        post.setDescription(validDesc);
        post.setTags(cleanTags);
        post.setUpdatedAt(now);
        postRepo.save(post);

        recordAudit(student.getHostelId(),
                isEdit ? AuditActionType.FEEDBACK_EDITED : AuditActionType.FEEDBACK_CREATED,
                UserRole.STUDENT, student.getId(), student.getFullName(),
                "FeedbackPost", post.getId(),
                (isEdit ? "Edited" : "Submitted") + " feedback for " + mealDate + " " + mealType.getDisplayLabel());
        return post;
    }

    /**
     * Prevents creating duplicate feedback posts for the same student + date + meal.
     */
    public synchronized FeedbackPost createNewFeedbackOnly(LocalDate mealDate,
                                                           MealType mealType,
                                                           String selectedDish,
                                                           int tasteRating,
                                                           int qualityRating,
                                                           int quantityRating,
                                                           int hygieneRating,
                                                           int overallRating,
                                                           boolean positiveFeedback,
                                                           String title,
                                                           String description,
                                                           List<ComplaintTag> tags,
                                                           boolean hideDisplayName) {
        Student student = authService.requireApprovedStudent(null);
        if (postRepo.findByAuthorDateAndMeal(student.getId(), mealDate, mealType).isPresent()) {
            throw new AppException("You have already submitted feedback for " + mealDate + " "
                    + mealType.getDisplayLabel() + ". Edit your existing submission instead.");
        }
        return submitOrEditFeedback(mealDate, mealType, selectedDish, tasteRating, qualityRating,
                quantityRating, hygieneRating, overallRating, positiveFeedback, title, description, tags, hideDisplayName);
    }

    public List<PostView> listHostelFeed(String searchQuery,
                                         MealType mealFilter,
                                         ComplaintStatus statusFilter,
                                         ComplaintTag tagFilter,
                                         LocalDate dateFilter,
                                         String sortBy) {
        UserSession session = authService.requireSession();
        if (session.isStudent()) {
            authService.requireApprovedStudent(session.getHostelId());
        } else {
            authService.requireAdminForHostel(session.getHostelId());
        }

        List<FeedbackPost> posts = postRepo.findByHostelId(session.getHostelId());
        String q = searchQuery == null ? "" : searchQuery.trim().toLowerCase();

        List<PostView> views = new ArrayList<>();
        for (FeedbackPost post : posts) {
            if (mealFilter != null && post.getMealType() != mealFilter) continue;
            if (statusFilter != null && post.getStatus() != statusFilter) continue;
            if (tagFilter != null && !post.getTags().contains(tagFilter)) continue;
            if (dateFilter != null && !dateFilter.equals(post.getMealDate())) continue;
            if (!q.isEmpty()) {
                String haystack = (post.getTitle() + " " + post.getDescription() + " "
                        + (post.getSelectedDish() == null ? "" : post.getSelectedDish()) + " "
                        + post.getPublicAuthorLabel()).toLowerCase();
                if (!haystack.contains(q)) continue;
            }
            views.add(toPostView(post, session));
        }

        Comparator<PostView> comparator = switch (sortBy == null ? "NEWEST" : sortBy) {
            case "MOST_SUPPORTED" -> Comparator.comparingInt(PostView::supportCount).reversed()
                    .thenComparing(v -> v.post().getCreatedAt(), Comparator.reverseOrder());
            case "LOWEST_RATED" -> Comparator.comparingInt((PostView v) -> v.post().getOverallRating())
                    .thenComparing(v -> v.post().getCreatedAt(), Comparator.reverseOrder());
            case "HIGHEST_RATED" -> Comparator.comparingInt((PostView v) -> v.post().getOverallRating()).reversed()
                    .thenComparing(v -> v.post().getCreatedAt(), Comparator.reverseOrder());
            default -> Comparator.comparing((PostView v) -> v.post().getCreatedAt()).reversed();
        };
        views.sort(comparator);
        return views;
    }

    public List<PostView> listMyFeedback() {
        Student student = authService.requireApprovedStudent(null);
        return postRepo.findByAuthorStudentRecordId(student.getId()).stream()
                .map(p -> toPostView(p, authService.getCurrentSession()))
                .sorted(Comparator.comparing((PostView v) -> v.post().getMealDate()).reversed())
                .toList();
    }

    public List<Comment> listMyComments() {
        Student student = authService.requireApprovedStudent(null);
        return commentRepo.findByAuthorStudentRecordId(student.getId()).stream()
                .sorted(Comparator.comparing(Comment::getCreatedAt).reversed())
                .toList();
    }

    public PostDetail getPostDetail(String postId) {
        UserSession session = authService.requireSession();
        FeedbackPost post = postRepo.findById(postId)
                .orElseThrow(() -> new AppException("Feedback post not found."));
        if (session.isStudent()) {
            authService.requireApprovedStudent(post.getHostelId());
        } else {
            authService.requireAdminForHostel(post.getHostelId());
        }

        List<Comment> comments = commentRepo.findByPostId(postId).stream()
                .sorted(Comparator.comparing(Comment::getCreatedAt))
                .toList();
        List<AdminResponse> responses = responseRepo.findByPostId(postId).stream()
                .sorted(Comparator.comparing(AdminResponse::getCreatedAt))
                .toList();
        return new PostDetail(toPostView(post, session), comments, responses);
    }

    public synchronized Comment addComment(String postId, String parentCommentId, String body, boolean hideDisplayName) {
        FeedbackPost post = postRepo.findById(postId)
                .orElseThrow(() -> new AppException("Feedback post not found."));
        Student student = authService.requireApprovedStudent(post.getHostelId());
        String validBody = ValidationUtil.validateLength(body, "Comment", 2, 800);

        if (parentCommentId != null && !parentCommentId.isBlank()) {
            Comment parent = commentRepo.findById(parentCommentId)
                    .orElseThrow(() -> new AppException("Parent comment not found."));
            if (!postId.equals(parent.getPostId())) {
                throw new AppException("Parent comment belongs to a different post.");
            }
        }

        Instant now = Instant.now();
        Comment comment = new Comment();
        comment.setId(IdGenerator.nextId("cmt"));
        comment.setPostId(postId);
        comment.setHostelId(post.getHostelId());
        comment.setParentCommentId(parentCommentId == null || parentCommentId.isBlank() ? null : parentCommentId);
        comment.setAuthorStudentRecordId(student.getId());
        comment.setHideDisplayName(hideDisplayName);
        comment.setPublicAuthorLabel(hideDisplayName ? ANONYMOUS_PUBLIC_LABEL : student.getFullName());
        comment.setBody(validBody);
        comment.setCreatedAt(now);
        comment.setUpdatedAt(now);
        commentRepo.save(comment);

        recordAudit(post.getHostelId(), AuditActionType.COMMENT_ADDED, UserRole.STUDENT,
                student.getId(), student.getFullName(), "Comment", comment.getId(),
                "Commented on post " + postId);
        return comment;
    }

    public synchronized Comment editOwnComment(String commentId, String newBody) {
        Comment comment = commentRepo.findById(commentId)
                .orElseThrow(() -> new AppException("Comment not found."));
        Student student = authService.requireApprovedStudent(comment.getHostelId());
        if (!student.getId().equals(comment.getAuthorStudentRecordId())) {
            throw new AccessControlException("Only the author can edit this comment.");
        }
        if (comment.isDeleted() || comment.isHiddenByModerator()) {
            throw new AppException("Deleted or moderated comments cannot be edited.");
        }
        String validBody = ValidationUtil.validateLength(newBody, "Comment", 2, 800);
        comment.setBody(validBody);
        comment.setUpdatedAt(Instant.now());
        commentRepo.save(comment);

        recordAudit(comment.getHostelId(), AuditActionType.COMMENT_EDITED, UserRole.STUDENT,
                student.getId(), student.getFullName(), "Comment", comment.getId(),
                "Edited comment on post " + comment.getPostId());
        return comment;
    }

    public synchronized void deleteOwnComment(String commentId) {
        Comment comment = commentRepo.findById(commentId)
                .orElseThrow(() -> new AppException("Comment not found."));
        Student student = authService.requireApprovedStudent(comment.getHostelId());
        if (!student.getId().equals(comment.getAuthorStudentRecordId())) {
            throw new AccessControlException("Only the author can delete this comment.");
        }
        comment.setDeleted(true);
        comment.setBody("[Deleted by author]");
        comment.setUpdatedAt(Instant.now());
        commentRepo.save(comment);

        recordAudit(comment.getHostelId(), AuditActionType.COMMENT_DELETED, UserRole.STUDENT,
                student.getId(), student.getFullName(), "Comment", comment.getId(),
                "Deleted comment on post " + comment.getPostId());
    }

    public synchronized void reportComment(String commentId, String reason) {
        Comment comment = commentRepo.findById(commentId)
                .orElseThrow(() -> new AppException("Comment not found."));
        Student student = authService.requireApprovedStudent(comment.getHostelId());
        String validReason = ValidationUtil.validateLength(reason, "Report reason", 5, 300);
        if (student.getId().equals(comment.getAuthorStudentRecordId())) {
            throw new AppException("You cannot report your own comment.");
        }
        comment.setReported(true);
        comment.setReportReason(validReason);
        comment.setReportedByStudentRecordId(student.getId());
        comment.setUpdatedAt(Instant.now());
        commentRepo.save(comment);

        recordAudit(comment.getHostelId(), AuditActionType.COMMENT_REPORTED, UserRole.STUDENT,
                student.getId(), student.getFullName(), "Comment", comment.getId(),
                "Reported comment: " + validReason);
    }

    public synchronized boolean toggleSupport(String postId) {
        FeedbackPost post = postRepo.findById(postId)
                .orElseThrow(() -> new AppException("Feedback post not found."));
        Student student = authService.requireApprovedStudent(post.getHostelId());
        if (student.getId().equals(post.getAuthorStudentRecordId())) {
            throw new AppException("Students cannot add support votes to their own feedback post.");
        }
        Optional<SupportVote> existing = supportRepo.findByPostAndStudent(postId, student.getId());
        if (existing.isPresent()) {
            supportRepo.deleteById(existing.get().getId());
            recordAudit(post.getHostelId(), AuditActionType.SUPPORT_REMOVED, UserRole.STUDENT,
                    student.getId(), student.getFullName(), "FeedbackPost", postId,
                    "Removed support vote from post " + postId);
            return false;
        } else {
            addSupportVoteInternal(post, student);
            return true;
        }
    }

    public synchronized SupportVote addSupportVote(String postId) {
        FeedbackPost post = postRepo.findById(postId)
                .orElseThrow(() -> new AppException("Feedback post not found."));
        Student student = authService.requireApprovedStudent(post.getHostelId());
        if (student.getId().equals(post.getAuthorStudentRecordId())) {
            throw new AppException("Students cannot add support votes to their own feedback post.");
        }
        if (supportRepo.findByPostAndStudent(postId, student.getId()).isPresent()) {
            throw new AppException("You have already supported this feedback post.");
        }
        return addSupportVoteInternal(post, student);
    }

    public synchronized FeedbackPost reportRecurrence(String postId, String recurrenceNote) {
        FeedbackPost post = postRepo.findById(postId)
                .orElseThrow(() -> new AppException("Feedback post not found."));
        Student student = authService.requireApprovedStudent(post.getHostelId());
        if (post.getStatus() != ComplaintStatus.RESOLVED) {
            throw new AppException("Only resolved complaints can be marked as recurred.");
        }
        String validNote = ValidationUtil.validateLength(recurrenceNote, "Recurrence details", 5, 400);
        post.setStatus(ComplaintStatus.REOPENED);
        post.setRecurrenceNote(validNote);
        post.setUpdatedAt(Instant.now());
        postRepo.save(post);

        recordAudit(post.getHostelId(), AuditActionType.ISSUE_REOPENED, UserRole.STUDENT,
                student.getId(), student.getFullName(), "FeedbackPost", postId,
                "Reported issue recurrence: " + validNote);
        return post;
    }

    private SupportVote addSupportVoteInternal(FeedbackPost post, Student student) {
        SupportVote vote = new SupportVote(
                IdGenerator.nextId("sup"),
                post.getId(),
                post.getHostelId(),
                student.getId(),
                Instant.now()
        );
        supportRepo.save(vote);
        recordAudit(post.getHostelId(), AuditActionType.SUPPORT_ADDED, UserRole.STUDENT,
                student.getId(), student.getFullName(), "FeedbackPost", post.getId(),
                "Added support vote to post " + post.getId());
        return vote;
    }

    private PostView toPostView(FeedbackPost post, UserSession session) {
        int supportCount = supportRepo.findByPostId(post.getId()).size();
        int commentCount = (int) commentRepo.findByPostId(post.getId()).stream()
                .filter(c -> !c.isDeleted())
                .count();
        List<AdminResponse> responses = responseRepo.findByPostId(post.getId());
        boolean supportedByMe = session.isStudent()
                && supportRepo.findByPostAndStudent(post.getId(), session.getUserRecordId()).isPresent();
        boolean authoredByMe = session.isStudent()
                && session.getUserRecordId().equals(post.getAuthorStudentRecordId());
        return new PostView(post, supportCount, commentCount, !responses.isEmpty(), supportedByMe, authoredByMe);
    }

    private void recordAudit(String hostelId, AuditActionType action, UserRole role,
                             String actorId, String actorName, String targetType, String targetId, String details) {
        AuditEntry entry = new AuditEntry();
        entry.setId(IdGenerator.nextId("aud"));
        entry.setHostelId(hostelId);
        entry.setActionType(action);
        entry.setActorRole(role);
        entry.setActorId(actorId);
        entry.setActorName(actorName);
        entry.setTargetEntityType(targetType);
        entry.setTargetEntityId(targetId);
        entry.setDetails(details);
        entry.setTimestamp(Instant.now());
        auditRepo.save(entry);
    }

    public record PostView(
            FeedbackPost post,
            int supportCount,
            int commentCount,
            boolean hasAdminResponse,
            boolean supportedByCurrentUser,
            boolean authoredByCurrentUser
    ) {
    }

    public record PostDetail(
            PostView postView,
            List<Comment> comments,
            List<AdminResponse> adminResponses
    ) {
    }
}
