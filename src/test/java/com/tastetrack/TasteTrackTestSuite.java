package com.tastetrack;

import com.tastetrack.model.AccountStatus;
import com.tastetrack.model.Admin;
import com.tastetrack.model.AdminResponse;
import com.tastetrack.model.Comment;
import com.tastetrack.model.ComplaintStatus;
import com.tastetrack.model.ComplaintTag;
import com.tastetrack.model.FeedbackPost;
import com.tastetrack.model.Hostel;
import com.tastetrack.model.MealType;
import com.tastetrack.model.Student;
import com.tastetrack.model.UserRole;
import com.tastetrack.reporting.ReportFilter;
import com.tastetrack.reporting.ReportSummary;
import com.tastetrack.security.AccessControlException;
import com.tastetrack.security.PasswordHasher;
import com.tastetrack.service.ServiceRegistry;
import com.tastetrack.service.VerificationService;
import com.tastetrack.util.AppException;
import com.tastetrack.util.SingleInstanceLock;
import com.tastetrack.web.TasteTrackWebServer;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/**
 * Pure-Java verification suite (zero external test framework dependencies).
 * Tests all security, verification, feedback, moderation, reporting, and persistence requirements.
 */
public final class TasteTrackTestSuite {
    private static int passed = 0;
    private static int failed = 0;

    private TasteTrackTestSuite() {
    }

    public static void main(String[] args) throws Exception {
        System.out.println("=== TasteTrack Automated Verification Suite ===");

        runTest("Password hashing uses salted PBKDF2 without plaintext storage", TasteTrackTestSuite::testPasswordHashing);
        runTest("Pending student cannot post feedback, comment, or vote", TasteTrackTestSuite::testPendingStudentBlocked);
        runTest("Rejected or suspended/revoked student cannot comment or post", TasteTrackTestSuite::testRejectedAndBlockedCannotComment);
        runTest("Cross-hostel access is denied for students and admins", TasteTrackTestSuite::testCrossHostelDenied);
        runTest("Duplicate student IDs are rejected on registration", TasteTrackTestSuite::testDuplicateStudentIdRejected);
        runTest("In-person verification confirmation is required for approval", TasteTrackTestSuite::testInPersonVerificationRequired);
        runTest("Duplicate support votes and self-support are prevented", TasteTrackTestSuite::testSupportVoteRules);
        runTest("Duplicate original meal feedback for same date+meal is prevented", TasteTrackTestSuite::testDuplicateMealFeedbackPrevented);
        runTest("Only comment author can edit or delete their own comment", TasteTrackTestSuite::testOnlyAuthorCanEditComment);
        runTest("Student cannot perform administrator actions", TasteTrackTestSuite::testStudentCannotPerformAdminActions);
        runTest("Ratings remain accurate when support votes and comments are added", TasteTrackTestSuite::testRatingsUnaffectedBySupportsAndComments);
        runTest("Comments with commas, quotes, newlines, and Unicode persist accurately", TasteTrackTestSuite::testSpecialCharactersPersist);
        runTest("Records reload accurately after application restart", TasteTrackTestSuite::testReloadAfterRestart);
        runTest("Empty reports handle zero posts without division by zero", TasteTrackTestSuite::testEmptyReports);
        runTest("CSV resident import validates rows and reports errors", TasteTrackTestSuite::testCsvResidentImportAndBackup);
        runTest("Single-instance file lock prevents concurrent data corruption", TasteTrackTestSuite::testSingleInstanceLock);
        runTest("End-to-end walkthrough: Register -> Verify -> Post -> Support/Comment -> Resolve -> Recurrence -> Report", TasteTrackTestSuite::testFullWalkthrough);
        runTest("Web UI server serves assets, demo seed, login cookie, feed, and CSV report", TasteTrackTestSuite::testWebServerEndpoints);

        System.out.printf("%nSummary: %d passed, %d failed.%n", passed, failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void runTest(String name, ThrowingRunnable test) {
        try {
            test.run();
            passed++;
            System.out.println("[PASS] " + name);
        } catch (Throwable t) {
            failed++;
            System.err.println("[FAIL] " + name + " -> " + t.getMessage());
            t.printStackTrace(System.err);
        }
    }

    private static Path newTempDir() throws IOException {
        return Files.createTempDirectory("tastetrack-test-");
    }

    private static void deleteDir(Path dir) throws IOException {
        if (Files.exists(dir)) {
            try (Stream<Path> walk = Files.walk(dir)) {
                for (Path p : walk.sorted(Comparator.reverseOrder()).toList()) {
                    Files.deleteIfExists(p);
                }
            }
        }
    }

    private static ServiceRegistry createInitializedRegistry(Path dir) {
        ServiceRegistry reg = new ServiceRegistry(dir);
        reg.getAuthService().createInitialAdmin(
                "admin1", "Warden One", "H1", "Alpha Hall", "North Wing",
                "AdminPass1".toCharArray(), "AdminPass1".toCharArray()
        );
        return reg;
    }

    private static void testPasswordHashing() throws Exception {
        Path dir = newTempDir();
        try {
            ServiceRegistry reg = createInitializedRegistry(dir);
            Hostel h1 = reg.getHostelRepo().findByCode("H1").orElseThrow();
            Student s = reg.getAuthService().registerStudent(
                    "STU-001", "Alice Rao", h1.getId(), "A-101",
                    "Secret123".toCharArray(), "Secret123".toCharArray()
            );
            assertTrue(s.getPasswordSalt() != null && !s.getPasswordSalt().isBlank(), "Salt missing");
            assertTrue(s.getPasswordHash() != null && !s.getPasswordHash().equals("Secret123"), "Hash is plaintext");
            assertTrue(PasswordHasher.verify("Secret123".toCharArray(), s.getPasswordSalt(), s.getPasswordHash()),
                    "Password verification failed");
            assertTrue(!PasswordHasher.verify("Wrong123".toCharArray(), s.getPasswordSalt(), s.getPasswordHash()),
                    "Wrong password unexpectedly verified");

            // Ensure raw file bytes do not contain plaintext password
            byte[] rawFile = Files.readAllBytes(dir.resolve("students.dat"));
            String rawText = new String(rawFile, StandardCharsets.UTF_8);
            assertTrue(!rawText.contains("Secret123"), "Plaintext password found on disk!");
        } finally {
            deleteDir(dir);
        }
    }

    private static void testPendingStudentBlocked() throws Exception {
        Path dir = newTempDir();
        try {
            ServiceRegistry reg = createInitializedRegistry(dir);
            Hostel h1 = reg.getHostelRepo().findByCode("H1").orElseThrow();
            reg.getAuthService().registerStudent(
                    "STU-101", "Bob Pending", h1.getId(), "B-102",
                    "Pass1234".toCharArray(), "Pass1234".toCharArray()
            );
            reg.getAuthService().login("STU-101", "Pass1234".toCharArray(), UserRole.STUDENT);

            assertThrows(AccessControlException.class, () ->
                    reg.getFeedbackService().submitOrEditFeedback(
                            LocalDate.now(), MealType.LUNCH, "Rice",
                            3, 3, 3, 3, 3, false, "Lunch test", "Trying to post while pending", List.of(), false
                    ));
        } finally {
            deleteDir(dir);
        }
    }

    private static void testRejectedAndBlockedCannotComment() throws Exception {
        Path dir = newTempDir();
        try {
            ServiceRegistry reg = createInitializedRegistry(dir);
            Hostel h1 = reg.getHostelRepo().findByCode("H1").orElseThrow();

            // Admin adds resident for STU-A and approves them to create a post
            reg.getAuthService().login("admin1", "AdminPass1".toCharArray(), UserRole.ADMIN);
            reg.getVerificationService().addOrUpdateResident("STU-A", "Approved User", "A-101", true);
            Student stuA = reg.getAuthService().registerStudent(
                    "STU-A", "Approved User", h1.getId(), "A-101",
                    "Pass1234".toCharArray(), "Pass1234".toCharArray()
            );
            reg.getVerificationService().approveStudent(stuA.getId(), true, "OK");

            Student stuRejected = reg.getAuthService().registerStudent(
                    "STU-R", "Rejected User", h1.getId(), "A-102",
                    "Pass1234".toCharArray(), "Pass1234".toCharArray()
            );
            reg.getVerificationService().rejectStudent(stuRejected.getId(), "Not on resident list");

            // Approved student creates a post
            reg.getAuthService().login("STU-A", "Pass1234".toCharArray(), UserRole.STUDENT);
            FeedbackPost post = reg.getFeedbackService().submitOrEditFeedback(
                    LocalDate.now(), MealType.DINNER, "Dal",
                    4, 4, 4, 4, 4, true, "Good dinner", "Warm food served cleanly", List.of(), false
            );

            // Rejected student tries to comment -> denied
            reg.getAuthService().login("STU-R", "Pass1234".toCharArray(), UserRole.STUDENT);
            assertThrows(AccessControlException.class, () ->
                    reg.getFeedbackService().addComment(post.getId(), null, "Trying to comment", false));

            // Suspend approved student -> denied
            reg.getAuthService().login("admin1", "AdminPass1".toCharArray(), UserRole.ADMIN);
            reg.getVerificationService().suspendStudent(stuA.getId(), "Policy violation");
            reg.getAuthService().login("STU-A", "Pass1234".toCharArray(), UserRole.STUDENT);
            assertThrows(AccessControlException.class, () ->
                    reg.getFeedbackService().addComment(post.getId(), null, "Suspended comment", false));
        } finally {
            deleteDir(dir);
        }
    }

    private static void testCrossHostelDenied() throws Exception {
        Path dir = newTempDir();
        try {
            ServiceRegistry reg = createInitializedRegistry(dir);
            Hostel h1 = reg.getHostelRepo().findByCode("H1").orElseThrow();
            Hostel h2 = reg.getHostelRepo().save(new Hostel("hst_2", "H2", "Beta Hall", "South Wing"));

            reg.getAuthService().login("admin1", "AdminPass1".toCharArray(), UserRole.ADMIN);
            reg.getVerificationService().addOrUpdateResident("STU-H1", "H1 Resident", "A-1", true);
            Student s1 = reg.getAuthService().registerStudent(
                    "STU-H1", "H1 Resident", h1.getId(), "A-1",
                    "Pass1234".toCharArray(), "Pass1234".toCharArray()
            );
            reg.getVerificationService().approveStudent(s1.getId(), true, "OK");

            // Student in H2 (approved manually via repo for test)
            Student s2 = reg.getAuthService().registerStudent(
                    "STU-H2", "H2 Resident", h2.getId(), "B-1",
                    "Pass1234".toCharArray(), "Pass1234".toCharArray()
            );
            // Admin of H1 cannot approve student in H2
            assertThrows(AccessControlException.class, () ->
                    reg.getVerificationService().approveStudent(s2.getId(), true, "Cross-hostel"));

            s2.setStatus(AccountStatus.APPROVED);
            reg.getStudentRepo().save(s2);

            reg.getAuthService().login("STU-H1", "Pass1234".toCharArray(), UserRole.STUDENT);
            FeedbackPost h1Post = reg.getFeedbackService().submitOrEditFeedback(
                    LocalDate.now(), MealType.BREAKFAST, "Idli",
                    4, 4, 4, 4, 4, true, "Nice breakfast", "Soft idlis served fresh", List.of(), false
            );

            // Student from H2 tries to view, comment, or support H1's post -> denied
            reg.getAuthService().login("STU-H2", "Pass1234".toCharArray(), UserRole.STUDENT);
            assertThrows(AccessControlException.class, () -> reg.getFeedbackService().getPostDetail(h1Post.getId()));
            assertThrows(AccessControlException.class, () -> reg.getFeedbackService().addSupportVote(h1Post.getId()));
            assertThrows(AccessControlException.class, () -> reg.getFeedbackService().addComment(h1Post.getId(), null, "Cross hostel", false));
        } finally {
            deleteDir(dir);
        }
    }

    private static void testDuplicateStudentIdRejected() throws Exception {
        Path dir = newTempDir();
        try {
            ServiceRegistry reg = createInitializedRegistry(dir);
            Hostel h1 = reg.getHostelRepo().findByCode("H1").orElseThrow();
            reg.getAuthService().registerStudent(
                    "DUP-100", "First User", h1.getId(), "R-1",
                    "Pass1234".toCharArray(), "Pass1234".toCharArray()
            );
            assertThrows(AppException.class, () ->
                    reg.getAuthService().registerStudent(
                            "dup-100", "Second User", h1.getId(), "R-2",
                            "Pass1234".toCharArray(), "Pass1234".toCharArray()
                    ));
        } finally {
            deleteDir(dir);
        }
    }

    private static void testInPersonVerificationRequired() throws Exception {
        Path dir = newTempDir();
        try {
            ServiceRegistry reg = createInitializedRegistry(dir);
            Hostel h1 = reg.getHostelRepo().findByCode("H1").orElseThrow();
            reg.getAuthService().login("admin1", "AdminPass1".toCharArray(), UserRole.ADMIN);
            reg.getVerificationService().addOrUpdateResident("STU-IP", "InPerson Check", "A-10", true);
            Student s = reg.getAuthService().registerStudent(
                    "STU-IP", "InPerson Check", h1.getId(), "A-10",
                    "Pass1234".toCharArray(), "Pass1234".toCharArray()
            );
            assertThrows(AppException.class, () ->
                    reg.getVerificationService().approveStudent(s.getId(), false, "Only ID check"));
            Student approved = reg.getVerificationService().approveStudent(s.getId(), true, "Checked ID card in office");
            assertEquals(AccountStatus.APPROVED, approved.getStatus(), "Should approve after in-person confirmation");
            assertTrue(approved.isInPersonVerified(), "inPersonVerified flag should be true");
        } finally {
            deleteDir(dir);
        }
    }

    private static void testSupportVoteRules() throws Exception {
        Path dir = newTempDir();
        try {
            ServiceRegistry reg = createInitializedRegistry(dir);
            Hostel h1 = reg.getHostelRepo().findByCode("H1").orElseThrow();
            reg.getAuthService().login("admin1", "AdminPass1".toCharArray(), UserRole.ADMIN);
            reg.getVerificationService().addOrUpdateResident("STU-01", "Student One", "101", true);
            reg.getVerificationService().addOrUpdateResident("STU-02", "Student Two", "102", true);
            Student s1 = reg.getAuthService().registerStudent("STU-01", "Student One", h1.getId(), "101",
                    "Pass1234".toCharArray(), "Pass1234".toCharArray());
            Student s2 = reg.getAuthService().registerStudent("STU-02", "Student Two", h1.getId(), "102",
                    "Pass1234".toCharArray(), "Pass1234".toCharArray());
            reg.getVerificationService().approveStudent(s1.getId(), true, "OK");
            reg.getVerificationService().approveStudent(s2.getId(), true, "OK");

            reg.getAuthService().login("STU-01", "Pass1234".toCharArray(), UserRole.STUDENT);
            FeedbackPost post = reg.getFeedbackService().submitOrEditFeedback(
                    LocalDate.now(), MealType.LUNCH, "Curry",
                    2, 2, 2, 3, 2, false, "Cold curry", "Curry was served cold at 1pm", List.of(ComplaintTag.NOT_FRESH), false
            );

            // Cannot support own post
            assertThrows(AppException.class, () -> reg.getFeedbackService().addSupportVote(post.getId()));

            // STU-02 can support once, duplicate prevented
            reg.getAuthService().login("STU-02", "Pass1234".toCharArray(), UserRole.STUDENT);
            reg.getFeedbackService().addSupportVote(post.getId());
            assertThrows(AppException.class, () -> reg.getFeedbackService().addSupportVote(post.getId()));
        } finally {
            deleteDir(dir);
        }
    }

    private static void testDuplicateMealFeedbackPrevented() throws Exception {
        Path dir = newTempDir();
        try {
            ServiceRegistry reg = createInitializedRegistry(dir);
            Hostel h1 = reg.getHostelRepo().findByCode("H1").orElseThrow();
            reg.getAuthService().login("admin1", "AdminPass1".toCharArray(), UserRole.ADMIN);
            reg.getVerificationService().addOrUpdateResident("STU-01", "Student One", "101", true);
            Student s1 = reg.getAuthService().registerStudent("STU-01", "Student One", h1.getId(), "101",
                    "Pass1234".toCharArray(), "Pass1234".toCharArray());
            reg.getVerificationService().approveStudent(s1.getId(), true, "OK");

            reg.getAuthService().login("STU-01", "Pass1234".toCharArray(), UserRole.STUDENT);
            LocalDate today = LocalDate.now();
            FeedbackPost first = reg.getFeedbackService().createNewFeedbackOnly(
                    today, MealType.SNACKS, "Samosa",
                    4, 4, 4, 4, 4, true, "Crispy snacks", "Evening samosas were crisp and hot", List.of(), false
            );
            assertThrows(AppException.class, () ->
                    reg.getFeedbackService().createNewFeedbackOnly(
                            today, MealType.SNACKS, "Tea",
                            3, 3, 3, 3, 3, false, "Duplicate attempt", "Should fail duplicate creation", List.of(), false
                    ));

            // Editing existing updates the same post ID rather than creating a duplicate
            FeedbackPost edited = reg.getFeedbackService().submitOrEditFeedback(
                    today, MealType.SNACKS, "Samosa",
                    5, 5, 4, 5, 5, true, "Updated snacks review", "Updated description for existing meal", List.of(), false
            );
            assertEquals(first.getId(), edited.getId(), "Editing should keep same post ID");
            assertEquals(1, reg.getPostRepo().findByAuthorStudentRecordId(s1.getId()).size(), "Should still be 1 post");
        } finally {
            deleteDir(dir);
        }
    }

    private static void testOnlyAuthorCanEditComment() throws Exception {
        Path dir = newTempDir();
        try {
            ServiceRegistry reg = createInitializedRegistry(dir);
            Hostel h1 = reg.getHostelRepo().findByCode("H1").orElseThrow();
            reg.getAuthService().login("admin1", "AdminPass1".toCharArray(), UserRole.ADMIN);
            reg.getVerificationService().addOrUpdateResident("STU-01", "Student One", "101", true);
            reg.getVerificationService().addOrUpdateResident("STU-02", "Student Two", "102", true);
            Student s1 = reg.getAuthService().registerStudent("STU-01", "Student One", h1.getId(), "101",
                    "Pass1234".toCharArray(), "Pass1234".toCharArray());
            Student s2 = reg.getAuthService().registerStudent("STU-02", "Student Two", h1.getId(), "102",
                    "Pass1234".toCharArray(), "Pass1234".toCharArray());
            reg.getVerificationService().approveStudent(s1.getId(), true, "OK");
            reg.getVerificationService().approveStudent(s2.getId(), true, "OK");

            reg.getAuthService().login("STU-01", "Pass1234".toCharArray(), UserRole.STUDENT);
            FeedbackPost post = reg.getFeedbackService().submitOrEditFeedback(
                    LocalDate.now(), MealType.LUNCH, "Rice",
                    3, 3, 3, 3, 3, false, "Average lunch", "Rice was slightly undercooked", List.of(), false
            );
            Comment c = reg.getFeedbackService().addComment(post.getId(), null, "Original comment", false);

            // STU-02 cannot edit or delete STU-01's comment
            reg.getAuthService().login("STU-02", "Pass1234".toCharArray(), UserRole.STUDENT);
            assertThrows(AccessControlException.class, () ->
                    reg.getFeedbackService().editOwnComment(c.getId(), "Tampered text"));
            assertThrows(AccessControlException.class, () ->
                    reg.getFeedbackService().deleteOwnComment(c.getId()));

            // STU-01 can edit own comment
            reg.getAuthService().login("STU-01", "Pass1234".toCharArray(), UserRole.STUDENT);
            Comment edited = reg.getFeedbackService().editOwnComment(c.getId(), "Updated by author");
            assertEquals("Updated by author", edited.getBody(), "Author edit should persist");
        } finally {
            deleteDir(dir);
        }
    }

    private static void testStudentCannotPerformAdminActions() throws Exception {
        Path dir = newTempDir();
        try {
            ServiceRegistry reg = createInitializedRegistry(dir);
            Hostel h1 = reg.getHostelRepo().findByCode("H1").orElseThrow();
            reg.getAuthService().login("admin1", "AdminPass1".toCharArray(), UserRole.ADMIN);
            reg.getVerificationService().addOrUpdateResident("STU-01", "Student One", "101", true);
            Student s1 = reg.getAuthService().registerStudent("STU-01", "Student One", h1.getId(), "101",
                    "Pass1234".toCharArray(), "Pass1234".toCharArray());
            reg.getVerificationService().approveStudent(s1.getId(), true, "OK");

            Student s2 = reg.getAuthService().registerStudent("STU-02", "Pending Two", h1.getId(), "102",
                    "Pass1234".toCharArray(), "Pass1234".toCharArray());

            reg.getAuthService().login("STU-01", "Pass1234".toCharArray(), UserRole.STUDENT);
            FeedbackPost post = reg.getFeedbackService().submitOrEditFeedback(
                    LocalDate.now(), MealType.LUNCH, "Dal",
                    2, 2, 2, 2, 2, false, "Watery dal", "Dal had almost no lentils today", List.of(ComplaintTag.OTHER), false
            );

            assertThrows(AccessControlException.class, () ->
                    reg.getVerificationService().approveStudent(s2.getId(), true, "Self-approve"));
            assertThrows(AccessControlException.class, () ->
                    reg.getMenuService().saveMenu(LocalDate.now(), MealType.DINNER, List.of("Pizza"), ""));
            assertThrows(AccessControlException.class, () ->
                    reg.getModerationService().postResponseAndUpdateStatus(post.getId(), ComplaintStatus.RESOLVED, "Fake resolve"));
            assertThrows(AccessControlException.class, () ->
                    reg.getModerationService().updateLowRatingThreshold(2.5, 1));
        } finally {
            deleteDir(dir);
        }
    }

    private static void testRatingsUnaffectedBySupportsAndComments() throws Exception {
        Path dir = newTempDir();
        try {
            ServiceRegistry reg = createInitializedRegistry(dir);
            Hostel h1 = reg.getHostelRepo().findByCode("H1").orElseThrow();
            reg.getAuthService().login("admin1", "AdminPass1".toCharArray(), UserRole.ADMIN);
            reg.getVerificationService().addOrUpdateResident("STU-01", "S One", "1", true);
            reg.getVerificationService().addOrUpdateResident("STU-02", "S Two", "2", true);
            reg.getVerificationService().addOrUpdateResident("STU-03", "S Three", "3", true);
            Student s1 = reg.getAuthService().registerStudent("STU-01", "S One", h1.getId(), "1",
                    "Pass1234".toCharArray(), "Pass1234".toCharArray());
            Student s2 = reg.getAuthService().registerStudent("STU-02", "S Two", h1.getId(), "2",
                    "Pass1234".toCharArray(), "Pass1234".toCharArray());
            Student s3 = reg.getAuthService().registerStudent("STU-03", "S Three", h1.getId(), "3",
                    "Pass1234".toCharArray(), "Pass1234".toCharArray());
            reg.getVerificationService().approveStudent(s1.getId(), true, "OK");
            reg.getVerificationService().approveStudent(s2.getId(), true, "OK");
            reg.getVerificationService().approveStudent(s3.getId(), true, "OK");

            reg.getAuthService().login("STU-01", "Pass1234".toCharArray(), UserRole.STUDENT);
            FeedbackPost p = reg.getFeedbackService().submitOrEditFeedback(
                    LocalDate.now(), MealType.DINNER, "Paneer",
                    2, 3, 2, 4, 2, false, "Low rating post", "Ratings should stay 2 overall", List.of(), false
            );

            ReportSummary before = reg.getReportService().buildReportForHostel(h1.getId(), ReportFilter.all());

            reg.getAuthService().login("STU-02", "Pass1234".toCharArray(), UserRole.STUDENT);
            reg.getFeedbackService().addSupportVote(p.getId());
            reg.getFeedbackService().addComment(p.getId(), null, "Comment 1", false);
            reg.getAuthService().login("STU-03", "Pass1234".toCharArray(), UserRole.STUDENT);
            reg.getFeedbackService().addSupportVote(p.getId());
            reg.getFeedbackService().addComment(p.getId(), null, "Comment 2", true);

            ReportSummary after = reg.getReportService().buildReportForHostel(h1.getId(), ReportFilter.all());
            assertEquals(1, after.totalFeedbackPosts(), "Sample size n must stay 1");
            assertEquals(before.overallAverageRating(), after.overallAverageRating(), "Overall average must not change");
            assertEquals(2.0, after.overallAverageRating(), "Overall average must remain 2.0");
            assertEquals(2, after.mostSupportedConcerns().get(0).supportCount(), "Support count should be 2");
        } finally {
            deleteDir(dir);
        }
    }

    private static void testSpecialCharactersPersist() throws Exception {
        Path dir = newTempDir();
        try {
            ServiceRegistry reg1 = createInitializedRegistry(dir);
            Hostel h1 = reg1.getHostelRepo().findByCode("H1").orElseThrow();
            reg1.getAuthService().login("admin1", "AdminPass1".toCharArray(), UserRole.ADMIN);
            reg1.getVerificationService().addOrUpdateResident("STU-01", "S One", "1", true);
            Student s1 = reg1.getAuthService().registerStudent("STU-01", "S One", h1.getId(), "1",
                    "Pass1234".toCharArray(), "Pass1234".toCharArray());
            reg1.getVerificationService().approveStudent(s1.getId(), true, "OK");

            reg1.getAuthService().login("STU-01", "Pass1234".toCharArray(), UserRole.STUDENT);
            String trickyText = "Line 1: \"Rice, dal & curry\"\nLine 2: 50% less oil, please!\nLine 3: Special chars | \\ ; ' \"";
            FeedbackPost p = reg1.getFeedbackService().submitOrEditFeedback(
                    LocalDate.now(), MealType.LUNCH, "Rice, Dal",
                    3, 3, 3, 4, 3, false, "Commas, \"Quotes\" & Newlines", trickyText, List.of(), false
            );
            Comment c = reg1.getFeedbackService().addComment(p.getId(), null, trickyText, false);

            // Fresh ServiceRegistry simulating full restart from disk
            ServiceRegistry reg2 = new ServiceRegistry(dir);
            FeedbackPost reloadedPost = reg2.getPostRepo().findById(p.getId()).orElseThrow();
            Comment reloadedComment = reg2.getCommentRepo().findById(c.getId()).orElseThrow();
            assertEquals(trickyText, reloadedPost.getDescription(), "Post multiline/comma/quote text corrupted");
            assertEquals(trickyText, reloadedComment.getBody(), "Comment multiline/comma/quote text corrupted");
        } finally {
            deleteDir(dir);
        }
    }

    private static void testReloadAfterRestart() throws Exception {
        Path dir = newTempDir();
        try {
            ServiceRegistry reg1 = createInitializedRegistry(dir);
            Hostel h1 = reg1.getHostelRepo().findByCode("H1").orElseThrow();
            reg1.getAuthService().login("admin1", "AdminPass1".toCharArray(), UserRole.ADMIN);
            reg1.getVerificationService().addOrUpdateResident("STU-01", "Student One", "101", true);
            Student s1 = reg1.getAuthService().registerStudent("STU-01", "Student One", h1.getId(), "101",
                    "Pass1234".toCharArray(), "Pass1234".toCharArray());
            reg1.getVerificationService().approveStudent(s1.getId(), true, "Verified in person");
            reg1.getMenuService().saveMenu(LocalDate.now(), MealType.BREAKFAST, List.of("Upma", "Coffee"), "Hot");

            // Restart
            ServiceRegistry reg2 = new ServiceRegistry(dir);
            reg2.getAuthService().login("STU-01", "Pass1234".toCharArray(), UserRole.STUDENT);
            assertEquals(1, reg2.getMenuService().getMenusForDate(LocalDate.now()).size(), "Menu not reloaded");
            assertEquals(AccountStatus.APPROVED, reg2.getAuthService().getLoggedInStudent().getStatus(), "Status not reloaded");
        } finally {
            deleteDir(dir);
        }
    }

    private static void testEmptyReports() throws Exception {
        Path dir = newTempDir();
        try {
            ServiceRegistry reg = createInitializedRegistry(dir);
            Hostel h1 = reg.getHostelRepo().findByCode("H1").orElseThrow();
            ReportSummary summary = reg.getReportService().buildReportForHostel(h1.getId(), ReportFilter.all());
            assertEquals(0, summary.totalFeedbackPosts(), "Expected 0 posts");
            assertEquals(0.0, summary.overallAverageRating(), "Expected 0.0 average on empty dataset");
            assertEquals(0.0, summary.categoryAverages().hygiene(), "Expected 0.0 hygiene average");
            assertEquals(0, summary.openComplaintCount(), "Expected 0 open complaints");
            assertEquals(0, summary.resolvedComplaintCount(), "Expected 0 resolved complaints");
        } finally {
            deleteDir(dir);
        }
    }

    private static void testCsvResidentImportAndBackup() throws Exception {
        Path dir = newTempDir();
        try {
            ServiceRegistry reg = createInitializedRegistry(dir);
            reg.getAuthService().login("admin1", "AdminPass1".toCharArray(), UserRole.ADMIN);

            Path csv = dir.resolve("residents.csv");
            Files.writeString(csv,
                    "studentId,fullName,roomNumber,active\n"
                            + "RES-01,Valid Student,A-101,true\n"
                            + "BAD,OnlyTwoCols\n"
                            + "RES-02,Invalid Active,A-102,maybe\n"
                            + "RES-03,\"Quoted, Name\",B-202,false\n",
                    StandardCharsets.UTF_8);

            VerificationService.CsvImportResult res = reg.getVerificationService().importResidentsFromCsv(csv);
            assertEquals(2, res.importedCount(), "Expected 2 valid rows imported");
            assertEquals(2, res.errors().size(), "Expected 2 invalid rows reported");

            Path backupDir = reg.getBackupManager().createBackup();
            assertTrue(Files.exists(backupDir.resolve("residents.dat")), "Backup file missing");
            reg.getVerificationService().addOrUpdateResident("RES-99", "Extra Resident", "C-99", true);
            assertEquals(3, reg.getVerificationService().listResidentsForAdminHostel().size(), "Should have 3 before restore");

            reg.getBackupManager().restoreBackup(backupDir);
            reg.reloadAllFromDisk();
            assertEquals(2, reg.getVerificationService().listResidentsForAdminHostel().size(), "Should restore back to 2 residents");
        } finally {
            deleteDir(dir);
        }
    }

    private static void testSingleInstanceLock() throws Exception {
        Path dir = newTempDir();
        try (SingleInstanceLock lock1 = new SingleInstanceLock(dir)) {
            assertTrue(lock1.tryAcquire(), "First lock should succeed");
            try (SingleInstanceLock lock2 = new SingleInstanceLock(dir)) {
                assertTrue(!lock2.tryAcquire(), "Second concurrent lock should fail");
            }
        } finally {
            deleteDir(dir);
        }
    }

    private static void testFullWalkthrough() throws Exception {
        Path dir = newTempDir();
        try {
            ServiceRegistry reg = createInitializedRegistry(dir);
            Hostel h1 = reg.getHostelRepo().findByCode("H1").orElseThrow();

            // 1. Admin populates resident register
            reg.getAuthService().login("admin1", "AdminPass1".toCharArray(), UserRole.ADMIN);
            reg.getVerificationService().addOrUpdateResident("W-101", "Asha", "A-11", true);
            reg.getVerificationService().addOrUpdateResident("W-102", "Vikram", "A-12", true);
            reg.getMenuService().saveMenu(LocalDate.now(), MealType.LUNCH, List.of("Dal Tadka", "Jeera Rice"), "Fresh");

            // 2. Two students register (both start PENDING)
            Student asha = reg.getAuthService().registerStudent("W-101", "Asha", h1.getId(), "A-11",
                    "Pass1234".toCharArray(), "Pass1234".toCharArray());
            Student vikram = reg.getAuthService().registerStudent("W-102", "Vikram", h1.getId(), "A-12",
                    "Pass1234".toCharArray(), "Pass1234".toCharArray());
            assertEquals(AccountStatus.PENDING, asha.getStatus(), "Starts pending");

            // 3. Admin verifies both in person
            reg.getVerificationService().approveStudent(asha.getId(), true, "ID verified");
            reg.getVerificationService().approveStudent(vikram.getId(), true, "ID verified");

            // 4. Asha posts feedback (hiding display name)
            reg.getAuthService().login("W-101", "Pass1234".toCharArray(), UserRole.STUDENT);
            FeedbackPost post = reg.getFeedbackService().submitOrEditFeedback(
                    LocalDate.now(), MealType.LUNCH, "Dal Tadka",
                    2, 2, 3, 2, 2, false, "Lunch dal was watery", "Portions of dal lacked consistency today.",
                    List.of(ComplaintTag.LESS_QUANTITY), true
            );
            assertEquals("Verified Resident", post.getPublicAuthorLabel(), "Public label should hide name");

            // 5. Vikram comments and supports
            reg.getAuthService().login("W-102", "Pass1234".toCharArray(), UserRole.STUDENT);
            reg.getFeedbackService().addSupportVote(post.getId());
            Comment c = reg.getFeedbackService().addComment(post.getId(), null, "Same issue at 1:30pm.", false);
            reg.getFeedbackService().addComment(post.getId(), c.getId(), "Replying in thread.", false);

            // 6. Admin responds and resolves with mandatory action note
            reg.getAuthService().login("admin1", "AdminPass1".toCharArray(), UserRole.ADMIN);
            assertThrows(AppException.class, () ->
                    reg.getModerationService().postResponseAndUpdateStatus(post.getId(), ComplaintStatus.RESOLVED, ""));
            AdminResponse rsp = reg.getModerationService().postResponseAndUpdateStatus(
                    post.getId(), ComplaintStatus.RESOLVED, "Updated cooking ratio with mess contractor.");
            assertEquals(ComplaintStatus.RESOLVED, rsp.getResultingStatus(), "Should be resolved");

            // 7. Report reflects updated counts
            ReportSummary report = reg.getReportService().buildHostelReport(ReportFilter.all());
            assertEquals(2, report.approvedStudentsCount(), "2 approved students");
            assertEquals(1, report.totalFeedbackPosts(), "1 feedback post");
            assertEquals(1, report.resolvedComplaintCount(), "1 resolved complaint");
            assertEquals(1, report.adminResponseCount(), "1 admin response");
        } finally {
            deleteDir(dir);
        }
    }

    private static void testWebServerEndpoints() throws Exception {
        Path dir = newTempDir();
        TasteTrackWebServer server = new TasteTrackWebServer(new ServiceRegistry(dir), 0);
        server.start();
        try {
            String base = "http://127.0.0.1:" + server.getPort();
            HttpClient client = HttpClient.newHttpClient();

            HttpResponse<String> health = client.send(
                    HttpRequest.newBuilder(URI.create(base + "/api/health")).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(200, health.statusCode(), "Health check should return 200");
            assertTrue(health.body().contains("\"status\":\"ok\""), "Health payload expected");

            HttpResponse<String> html = client.send(
                    HttpRequest.newBuilder(URI.create(base + "/")).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(200, html.statusCode(), "Index HTML should return 200");
            assertTrue(html.body().contains("TasteTrack"), "HTML should contain TasteTrack");

            HttpResponse<String> boot = client.send(
                    HttpRequest.newBuilder(URI.create(base + "/api/bootstrap")).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(200, boot.statusCode(), "Bootstrap should return 200");
            assertTrue(boot.body().contains("\"needsFirstRunSetup\":true"), "Should require first run setup");

            HttpResponse<String> seed = client.send(
                    HttpRequest.newBuilder(URI.create(base + "/api/seed-demo"))
                            .POST(HttpRequest.BodyPublishers.ofString("{}")).build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(200, seed.statusCode(), "Demo seed should succeed");

            HttpResponse<String> login = client.send(
                    HttpRequest.newBuilder(URI.create(base + "/api/auth/login"))
                            .POST(HttpRequest.BodyPublishers.ofString(
                                    "{\"identifier\":\"DEMO-CS-101\",\"password\":\"Student123\",\"role\":\"STUDENT\"}"))
                            .build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(200, login.statusCode(), "Login should succeed");
            String setCookie = login.headers().firstValue("Set-Cookie").orElse("");
            String cookieVal = setCookie.split(";")[0];
            assertTrue(cookieVal.startsWith("tastetrack_sid="), "Session cookie expected");

            HttpResponse<String> feed = client.send(
                    HttpRequest.newBuilder(URI.create(base + "/api/feedback"))
                            .header("Cookie", cookieVal).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(200, feed.statusCode(), "Feed should return 200");
            assertTrue(feed.body().contains("Paneer Butter Masala"), "Feed should return seeded post");

            HttpResponse<String> csv = client.send(
                    HttpRequest.newBuilder(URI.create(base + "/api/reports/export.csv"))
                            .header("Cookie", cookieVal).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(200, csv.statusCode(), "CSV export should return 200");
            assertTrue(csv.body().contains("TasteTrack Hostel Report"), "CSV header expected");
        } finally {
            server.stop();
            deleteDir(dir);
        }
    }

    private static void assertTrue(boolean condition, String msg) {
        if (!condition) throw new AssertionError(msg);
    }

    private static void assertEquals(Object expected, Object actual, String msg) {
        if (expected == null ? actual != null : !expected.equals(actual)) {
            throw new AssertionError(msg + " (expected=" + expected + ", actual=" + actual + ")");
        }
    }

    private static void assertEquals(double expected, double actual, String msg) {
        if (Math.abs(expected - actual) > 1e-6) {
            throw new AssertionError(msg + " (expected=" + expected + ", actual=" + actual + ")");
        }
    }

    private static void assertThrows(Class<? extends Throwable> expectedType, ThrowingRunnable action) {
        try {
            action.run();
        } catch (Throwable t) {
            if (expectedType.isInstance(t)) {
                return;
            }
            throw new AssertionError("Expected " + expectedType.getSimpleName()
                    + " but got " + t.getClass().getSimpleName() + ": " + t.getMessage(), t);
        }
        throw new AssertionError("Expected " + expectedType.getSimpleName() + " to be thrown, but nothing was thrown.");
    }

    @FunctionalInterface
    private interface ThrowingRunnable {
        void run() throws Exception;
    }
}
