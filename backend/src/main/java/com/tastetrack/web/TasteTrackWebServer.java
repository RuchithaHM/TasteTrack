package com.tastetrack.web;

import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import com.tastetrack.model.AccountStatus;
import com.tastetrack.model.Admin;
import com.tastetrack.model.AdminResponse;
import com.tastetrack.model.AppConfig;
import com.tastetrack.model.AuditEntry;
import com.tastetrack.model.Comment;
import com.tastetrack.model.ComplaintStatus;
import com.tastetrack.model.ComplaintTag;
import com.tastetrack.model.FeedbackPost;
import com.tastetrack.model.Hostel;
import com.tastetrack.model.MealMenu;
import com.tastetrack.model.MealType;
import com.tastetrack.model.ResidentRecord;
import com.tastetrack.model.Student;
import com.tastetrack.model.UserRole;
import com.tastetrack.model.UserSession;
import com.tastetrack.reporting.PostSummaryRow;
import com.tastetrack.reporting.ReportFilter;
import com.tastetrack.reporting.ReportSummary;
import com.tastetrack.reporting.TagCount;
import com.tastetrack.reporting.TrendPoint;
import com.tastetrack.security.AccessControlException;
import com.tastetrack.service.FeedbackService;
import com.tastetrack.service.ModerationService;
import com.tastetrack.service.ServiceRegistry;
import com.tastetrack.service.VerificationService;
import com.tastetrack.util.AppException;
import com.tastetrack.util.ValidationUtil;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Pure-Java HTTP server powering TasteTrack's responsive SaaS web UI
 * on top of the existing ServiceRegistry and local file storage.
 */
public class TasteTrackWebServer {
    private static final String SESSION_COOKIE = "tastetrack_sid";

    private final ServiceRegistry services;
    private final String host;
    private final int port;
    private final Path frontendDir;
    private final Map<String, UserSession> webSessions = new ConcurrentHashMap<>();
    private ExecutorService executor;
    private HttpServer server;

    public TasteTrackWebServer(ServiceRegistry services, int port) {
        this(services, "127.0.0.1", port);
    }

    public TasteTrackWebServer(ServiceRegistry services, String host, int port) {
        this.services = services;
        this.host = (host == null || host.isBlank()) ? "127.0.0.1" : host;
        this.port = port;
        this.frontendDir = resolveFrontendDir();
    }

    private static Path resolveFrontendDir() {
        String env = System.getenv("TASTETRACK_FRONTEND_DIR");
        if (env != null && !env.isBlank()) {
            Path p = Path.of(env.trim()).toAbsolutePath().normalize();
            if (Files.isDirectory(p) && Files.isRegularFile(p.resolve("index.html"))) {
                return p;
            }
        }
        for (String candidate : List.of("frontend", "../frontend")) {
            Path p = Path.of(candidate).toAbsolutePath().normalize();
            if (Files.isDirectory(p) && Files.isRegularFile(p.resolve("index.html"))) {
                return p;
            }
        }
        return null;
    }

    public void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress(host, port), 0);
        server.createContext("/api/", this::handleApi);
        server.createContext("/", this::handleStatic);
        executor = Executors.newFixedThreadPool(8, r -> {
            Thread t = new Thread(r, "tastetrack-web-worker");
            t.setDaemon(true);
            return t;
        });
        server.setExecutor(executor);
        server.start();
    }

    public void stop() {
        if (server != null) {
            server.stop(0);
        }
        if (executor != null) {
            executor.shutdownNow();
        }
    }

    public int getPort() {
        return server != null ? server.getAddress().getPort() : port;
    }

    private void handleStatic(HttpExchange ex) throws IOException {
        String path = ex.getRequestURI().getPath();
        if (path == null || path.equals("/") || path.isEmpty()) {
            path = "/index.html";
        }
        if (path.contains("..") || path.contains("\\")) {
            sendText(ex, 403, "Forbidden", "text/plain; charset=utf-8");
            return;
        }
        if (frontendDir != null) {
            String rel = path.startsWith("/") ? path.substring(1) : path;
            Path target = frontendDir.resolve(rel).normalize();
            if (!target.startsWith(frontendDir)) {
                sendText(ex, 403, "Forbidden", "text/plain; charset=utf-8");
                return;
            }
            if (Files.isRegularFile(target)) {
                sendBytes(ex, 200, Files.readAllBytes(target), contentType(path));
                return;
            }
            Path indexFile = frontendDir.resolve("index.html");
            if (Files.isRegularFile(indexFile)) {
                sendBytes(ex, 200, Files.readAllBytes(indexFile), "text/html; charset=utf-8");
                return;
            }
        }
        String resourcePath = "/web" + path;
        try (InputStream in = TasteTrackWebServer.class.getResourceAsStream(resourcePath)) {
            if (in == null) {
                // Fallback to index.html for SPA routes
                try (InputStream idx = TasteTrackWebServer.class.getResourceAsStream("/web/index.html")) {
                    if (idx == null) {
                        sendText(ex, 404, "Web assets not found", "text/plain; charset=utf-8");
                        return;
                    }
                    byte[] bytes = idx.readAllBytes();
                    sendBytes(ex, 200, bytes, "text/html; charset=utf-8");
                    return;
                }
            }
            byte[] bytes = in.readAllBytes();
            sendBytes(ex, 200, bytes, contentType(path));
        }
    }

    private void handleApi(HttpExchange ex) throws IOException {
        applyCorsHeaders(ex);
        String method = ex.getRequestMethod().toUpperCase();
        if ("OPTIONS".equals(method)) {
            ex.sendResponseHeaders(204, -1);
            ex.close();
            return;
        }
        String path = ex.getRequestURI().getPath();
        Map<String, String> query = parseQuery(ex.getRequestURI().getRawQuery());
        String token = extractSessionToken(ex);
        UserSession session = token != null ? webSessions.get(token) : null;

        try {
            Object result = services.getAuthService().runWithSession(session, () -> {
                try {
                    return dispatch(method, path, query, ex, token);
                } catch (IOException ioe) {
                    throw new AppException("I/O error: " + ioe.getMessage(), ioe);
                }
            });

            if (result instanceof CsvDownload csv) {
                Headers h = ex.getResponseHeaders();
                h.set("Content-Disposition", "attachment; filename=\"tastetrack-report.csv\"");
                h.set("Cache-Control", "no-store");
                sendBytes(ex, 200, csv.content().getBytes(StandardCharsets.UTF_8), "text/csv; charset=utf-8");
            } else if (result != null) {
                ex.getResponseHeaders().set("Cache-Control", "no-store");
                sendJson(ex, 200, result);
            }
        } catch (AccessControlException ace) {
            sendJson(ex, 403, Map.of("error", ace.getMessage()));
        } catch (AppException ae) {
            sendJson(ex, 400, Map.of("error", ae.getMessage()));
        } catch (IllegalArgumentException iae) {
            sendJson(ex, 400, Map.of("error", iae.getMessage()));
        } catch (Exception e) {
            sendJson(ex, 500, Map.of("error", "Unexpected server error: " + e.getMessage()));
        }
    }

    private Object dispatch(String method, String path, Map<String, String> query,
                            HttpExchange ex, String token) throws IOException {
        return switch (path) {
            case "/api/health" -> Map.of("status", "ok");
            case "/api/bootstrap" -> handleBootstrap();
            case "/api/setup-admin" -> {
                requirePost(method);
                Map<String, Object> body = readJsonBody(ex);
                Admin admin = services.getAuthService().createInitialAdmin(
                        JsonUtil.str(body, "username"),
                        JsonUtil.str(body, "fullName"),
                        JsonUtil.str(body, "hostelCode"),
                        JsonUtil.str(body, "hostelName"),
                        JsonUtil.str(body, "hostelLocation"),
                        JsonUtil.str(body, "password").toCharArray(),
                        JsonUtil.str(body, "confirmPassword").toCharArray()
                );
                yield Map.of("ok", true, "username", admin.getUsername(), "fullName", admin.getFullName());
            }
            case "/api/seed-demo" -> {
                requirePost(method);
                services.getDemoDataSeeder().seedFictionalDemoData();
                yield Map.of("ok", true);
            }
            case "/api/auth/register" -> {
                requirePost(method);
                Map<String, Object> body = readJsonBody(ex);
                Student s = services.getAuthService().registerStudent(
                        JsonUtil.str(body, "studentId"),
                        JsonUtil.str(body, "fullName"),
                        JsonUtil.str(body, "hostelId"),
                        JsonUtil.str(body, "roomNumber"),
                        JsonUtil.str(body, "password").toCharArray(),
                        JsonUtil.str(body, "confirmPassword").toCharArray()
                );
                yield serializeStudent(s, true);
            }
            case "/api/auth/login" -> {
                requirePost(method);
                Map<String, Object> body = readJsonBody(ex);
                String roleStr = JsonUtil.str(body, "role");
                UserRole role = "ADMIN".equalsIgnoreCase(roleStr) ? UserRole.ADMIN : UserRole.STUDENT;
                UserSession loggedIn = services.getAuthService().login(
                        JsonUtil.str(body, "identifier"),
                        JsonUtil.str(body, "password").toCharArray(),
                        role
                );
                String newToken = UUID.randomUUID().toString();
                webSessions.put(newToken, loggedIn);
                ex.getResponseHeaders().add("Set-Cookie",
                        SESSION_COOKIE + "=" + newToken + "; Path=/; HttpOnly; SameSite=Lax");
                Map<String, Object> payload = new LinkedHashMap<>(
                        services.getAuthService().runWithSession(loggedIn, this::handleBootstrap));
                payload.put("sessionToken", newToken);
                yield payload;
            }
            case "/api/auth/logout" -> {
                requirePost(method);
                if (token != null) webSessions.remove(token);
                ex.getResponseHeaders().add("Set-Cookie",
                        SESSION_COOKIE + "=; Path=/; HttpOnly; Max-Age=0; SameSite=Lax");
                yield Map.of("ok", true);
            }
            case "/api/auth/privacy" -> {
                requirePost(method);
                Map<String, Object> body = readJsonBody(ex);
                services.getAuthService().updateStudentPrivacyPreference(JsonUtil.bool(body, "hideDisplayName", false));
                yield Map.of("ok", true);
            }
            case "/api/auth/password" -> {
                requirePost(method);
                Map<String, Object> body = readJsonBody(ex);
                services.getAuthService().changePassword(
                        JsonUtil.str(body, "currentPassword").toCharArray(),
                        JsonUtil.str(body, "newPassword").toCharArray(),
                        JsonUtil.str(body, "confirmPassword").toCharArray()
                );
                yield Map.of("ok", true);
            }
            case "/api/menus" -> {
                if ("GET".equals(method)) {
                    LocalDate date = query.containsKey("date") && !query.get("date").isBlank()
                            ? ValidationUtil.parseDate(query.get("date"), "Date")
                            : LocalDate.now();
                    List<MealMenu> menus = services.getMenuService().getMenusForDate(date);
                    yield Map.of("date", date.toString(), "menus", menus.stream().map(this::serializeMenu).toList());
                } else {
                    requirePost(method);
                    Map<String, Object> body = readJsonBody(ex);
                    LocalDate date = ValidationUtil.parseDate(JsonUtil.str(body, "date"), "Date");
                    MealType meal = MealType.valueOf(JsonUtil.str(body, "mealType"));
                    List<String> dishes = JsonUtil.strList(body, "dishes");
                    String notes = JsonUtil.str(body, "notes");
                    MealMenu saved = services.getMenuService().saveMenu(date, meal, dishes, notes);
                    yield serializeMenu(saved);
                }
            }
            case "/api/feedback" -> {
                if ("GET".equals(method)) {
                    String q = query.getOrDefault("q", "");
                    MealType meal = parseEnumOrNull(MealType.class, query.get("meal"));
                    ComplaintStatus status = parseEnumOrNull(ComplaintStatus.class, query.get("status"));
                    ComplaintTag tag = parseEnumOrNull(ComplaintTag.class, query.get("tag"));
                    LocalDate date = parseDateOrNull(query.get("date"));
                    String sort = query.getOrDefault("sort", "NEWEST");
                    List<FeedbackService.PostView> list = services.getFeedbackService()
                            .listHostelFeed(q, meal, status, tag, date, sort);
                    yield Map.of("posts", list.stream().map(this::serializePostView).toList());
                } else {
                    requirePost(method);
                    Map<String, Object> body = readJsonBody(ex);
                    LocalDate date = ValidationUtil.parseDate(JsonUtil.str(body, "mealDate"), "Meal date");
                    MealType meal = MealType.valueOf(JsonUtil.str(body, "mealType"));
                    List<ComplaintTag> tags = new ArrayList<>();
                    for (String t : JsonUtil.strList(body, "tags")) {
                        tags.add(ComplaintTag.valueOf(t));
                    }
                    FeedbackPost post = services.getFeedbackService().submitOrEditFeedback(
                            date,
                            meal,
                            JsonUtil.str(body, "selectedDish"),
                            JsonUtil.integer(body, "tasteRating", 3),
                            JsonUtil.integer(body, "qualityRating", 3),
                            JsonUtil.integer(body, "quantityRating", 3),
                            JsonUtil.integer(body, "hygieneRating", 3),
                            JsonUtil.integer(body, "overallRating", 3),
                            JsonUtil.bool(body, "positiveFeedback", false),
                            JsonUtil.str(body, "title"),
                            JsonUtil.str(body, "description"),
                            tags,
                            JsonUtil.bool(body, "hideDisplayName", false)
                    );
                    yield serializePost(post);
                }
            }
            case "/api/feedback/existing" -> {
                LocalDate date = ValidationUtil.parseDate(query.get("date"), "Meal date");
                MealType meal = MealType.valueOf(query.get("meal"));
                Optional<FeedbackPost> postOpt = services.getFeedbackService().findMyFeedbackForMeal(date, meal);
                Optional<MealMenu> menuOpt = services.getMenuService().getMenuForDateAndMeal(date, meal);
                Map<String, Object> out = new LinkedHashMap<>();
                out.put("existingPost", postOpt.map(this::serializePost).orElse(null));
                out.put("menu", menuOpt.map(this::serializeMenu).orElse(null));
                yield out;
            }
            case "/api/feedback/my" -> {
                List<FeedbackService.PostView> posts = services.getFeedbackService().listMyFeedback();
                List<Comment> comments = services.getFeedbackService().listMyComments();
                yield Map.of(
                        "posts", posts.stream().map(this::serializePostView).toList(),
                        "comments", comments.stream().map(c -> serializeComment(c, services.getAuthService().getCurrentSession())).toList()
                );
            }
            case "/api/feedback/detail" -> {
                String id = query.get("id");
                FeedbackService.PostDetail detail = services.getFeedbackService().getPostDetail(id);
                UserSession cur = services.getAuthService().getCurrentSession();
                yield Map.of(
                        "post", serializePostView(detail.postView()),
                        "comments", detail.comments().stream().map(c -> serializeComment(c, cur)).toList(),
                        "adminResponses", detail.adminResponses().stream().map(this::serializeAdminResponse).toList()
                );
            }
            case "/api/feedback/support" -> {
                requirePost(method);
                Map<String, Object> body = readJsonBody(ex);
                boolean added = services.getFeedbackService().toggleSupport(JsonUtil.str(body, "postId"));
                yield Map.of("supported", added);
            }
            case "/api/feedback/recur" -> {
                requirePost(method);
                Map<String, Object> body = readJsonBody(ex);
                FeedbackPost post = services.getFeedbackService().reportRecurrence(
                        JsonUtil.str(body, "postId"),
                        JsonUtil.str(body, "note")
                );
                yield serializePost(post);
            }
            case "/api/comments" -> {
                requirePost(method);
                Map<String, Object> body = readJsonBody(ex);
                Comment c = services.getFeedbackService().addComment(
                        JsonUtil.str(body, "postId"),
                        JsonUtil.str(body, "parentCommentId"),
                        JsonUtil.str(body, "body"),
                        JsonUtil.bool(body, "hideDisplayName", false)
                );
                yield serializeComment(c, services.getAuthService().getCurrentSession());
            }
            case "/api/comments/edit" -> {
                requirePost(method);
                Map<String, Object> body = readJsonBody(ex);
                Comment c = services.getFeedbackService().editOwnComment(
                        JsonUtil.str(body, "commentId"),
                        JsonUtil.str(body, "body")
                );
                yield serializeComment(c, services.getAuthService().getCurrentSession());
            }
            case "/api/comments/delete" -> {
                requirePost(method);
                Map<String, Object> body = readJsonBody(ex);
                services.getFeedbackService().deleteOwnComment(JsonUtil.str(body, "commentId"));
                yield Map.of("ok", true);
            }
            case "/api/comments/report" -> {
                requirePost(method);
                Map<String, Object> body = readJsonBody(ex);
                services.getFeedbackService().reportComment(
                        JsonUtil.str(body, "commentId"),
                        JsonUtil.str(body, "reason")
                );
                yield Map.of("ok", true);
            }
            case "/api/reports" -> {
                ReportFilter filter = buildReportFilter(query);
                ReportSummary summary = services.getReportService().buildHostelReport(filter);
                UserSession cur = services.getAuthService().requireSession();
                Map<String, Object> out = new LinkedHashMap<>(serializeReport(summary));
                out.put("mealAverages", computeMealAverages(cur.getHostelId(), filter));
                if (cur.isAdmin()) {
                    out.put("lowRatedAlerts", services.getModerationService().getLowRatedMealAlerts().stream()
                            .map(a -> Map.of(
                                    "date", a.date().toString(),
                                    "mealType", a.mealType().name(),
                                    "mealLabel", a.mealType().getDisplayLabel(),
                                    "averageOverall", a.averageOverall(),
                                    "sampleSize", a.sampleSize()
                            )).toList());
                } else {
                    out.put("lowRatedAlerts", List.of());
                }
                yield out;
            }
            case "/api/reports/export.csv" -> {
                ReportFilter filter = buildReportFilter(query);
                ReportSummary summary = services.getReportService().buildHostelReport(filter);
                Path tmp = Files.createTempFile("tastetrack-web-report-", ".csv");
                try {
                    services.getReportService().exportReportCsv(tmp, summary, filter);
                    String csvText = Files.readString(tmp, StandardCharsets.UTF_8);
                    yield new CsvDownload(csvText);
                } finally {
                    Files.deleteIfExists(tmp);
                }
            }
            case "/api/admin/students" -> {
                AccountStatus status = parseEnumOrNull(AccountStatus.class, query.get("status"));
                List<Student> students = services.getVerificationService().listStudentsForAdminHostel(status);
                List<Map<String, Object>> rows = new ArrayList<>();
                for (Student s : students) {
                    Optional<ResidentRecord> reg = services.getVerificationService().findMatchingResidentRecord(s.getStudentId());
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("student", serializeStudent(s, true));
                    row.put("residentMatch", reg.map(this::serializeResident).orElse(null));
                    rows.add(row);
                }
                yield Map.of("students", rows);
            }
            case "/api/admin/students/action" -> {
                requirePost(method);
                Map<String, Object> body = readJsonBody(ex);
                String action = JsonUtil.str(body, "action").toUpperCase();
                String id = JsonUtil.str(body, "studentRecordId");
                String note = JsonUtil.str(body, "reason");
                Student updated = switch (action) {
                    case "APPROVE" -> services.getVerificationService().approveStudent(
                            id, JsonUtil.bool(body, "inPersonConfirmed", false), note);
                    case "REJECT" -> services.getVerificationService().rejectStudent(id, note);
                    case "SUSPEND" -> services.getVerificationService().suspendStudent(id, note);
                    case "REVOKE" -> services.getVerificationService().revokeStudentAccess(id, note);
                    default -> throw new AppException("Unknown verification action: " + action);
                };
                yield serializeStudent(updated, true);
            }
            case "/api/admin/residents" -> {
                if ("GET".equals(method)) {
                    List<ResidentRecord> list = services.getVerificationService().listResidentsForAdminHostel();
                    yield Map.of("residents", list.stream().map(this::serializeResident).toList());
                } else {
                    requirePost(method);
                    Map<String, Object> body = readJsonBody(ex);
                    ResidentRecord rec = services.getVerificationService().addOrUpdateResident(
                            JsonUtil.str(body, "studentId"),
                            JsonUtil.str(body, "fullName"),
                            JsonUtil.str(body, "roomNumber"),
                            JsonUtil.bool(body, "activeResident", true)
                    );
                    yield serializeResident(rec);
                }
            }
            case "/api/admin/residents/import-csv" -> {
                requirePost(method);
                Map<String, Object> body = readJsonBody(ex);
                String csvText = JsonUtil.str(body, "csvText");
                Path tmp = Files.createTempFile("tastetrack-import-", ".csv");
                try {
                    Files.writeString(tmp, csvText, StandardCharsets.UTF_8);
                    VerificationService.CsvImportResult res = services.getVerificationService().importResidentsFromCsv(tmp);
                    yield Map.of("importedCount", res.importedCount(), "errors", res.errors());
                } finally {
                    Files.deleteIfExists(tmp);
                }
            }
            case "/api/admin/moderation/respond" -> {
                requirePost(method);
                Map<String, Object> body = readJsonBody(ex);
                ComplaintStatus targetStatus = ComplaintStatus.valueOf(JsonUtil.str(body, "status"));
                AdminResponse rsp = services.getModerationService().postResponseAndUpdateStatus(
                        JsonUtil.str(body, "postId"),
                        targetStatus,
                        JsonUtil.str(body, "message")
                );
                yield serializeAdminResponse(rsp);
            }
            case "/api/admin/moderation/comments" -> {
                List<Comment> list = services.getModerationService().listReportedCommentsForAdmin();
                UserSession cur = services.getAuthService().getCurrentSession();
                yield Map.of("comments", list.stream().map(c -> {
                    Map<String, Object> m = new LinkedHashMap<>(serializeComment(c, cur));
                    services.getPostRepo().findById(c.getPostId())
                            .ifPresent(p -> m.put("postTitle", p.getTitle()));
                    return m;
                }).toList());
            }
            case "/api/admin/moderation/comment-action" -> {
                requirePost(method);
                Map<String, Object> body = readJsonBody(ex);
                String action = JsonUtil.str(body, "action").toUpperCase();
                String commentId = JsonUtil.str(body, "commentId");
                String reason = JsonUtil.str(body, "reason");
                Comment c = "HIDE".equals(action)
                        ? services.getModerationService().hideComment(commentId, reason)
                        : services.getModerationService().unhideComment(commentId, reason);
                yield serializeComment(c, services.getAuthService().getCurrentSession());
            }
            case "/api/admin/moderation/author" -> {
                String postId = query.get("postId");
                FeedbackPost post = services.getPostRepo().findById(postId)
                        .orElseThrow(() -> new AppException("Feedback post not found."));
                Optional<Student> author = services.getModerationService().resolveAuthorForAdmin(post);
                yield author.map(s -> serializeStudent(s, true))
                        .orElseThrow(() -> new AppException("Author student record not found."));
            }
            case "/api/admin/audit" -> {
                List<AuditEntry> entries = services.getModerationService().listAuditLogForAdmin();
                yield Map.of("entries", entries.stream().map(this::serializeAudit).toList());
            }
            case "/api/admin/settings" -> {
                services.getAuthService().requireAdminForHostel(null);
                if ("GET".equals(method)) {
                    AppConfig cfg = services.getModerationService().getConfig();
                    List<String> backups = services.getBackupManager().listBackups().stream()
                            .map(p -> p.getFileName().toString())
                            .toList();
                    yield Map.of(
                            "lowRatedMealThreshold", cfg.getLowRatedMealThreshold(),
                            "minSampleSizeForMealAlert", cfg.getMinSampleSizeForMealAlert(),
                            "backups", backups,
                            "dataDir", services.getDataDir().toAbsolutePath().toString()
                    );
                } else {
                    requirePost(method);
                    Map<String, Object> body = readJsonBody(ex);
                    String op = JsonUtil.str(body, "operation");
                    if ("BACKUP".equalsIgnoreCase(op)) {
                        Path snap = services.getBackupManager().createBackup();
                        yield Map.of("ok", true, "backupName", snap.getFileName().toString());
                    } else if ("RESTORE".equalsIgnoreCase(op)) {
                        String name = JsonUtil.str(body, "backupName");
                        Path snap = services.getBackupManager().listBackups().stream()
                                .filter(p -> p.getFileName().toString().equals(name))
                                .findFirst()
                                .orElseThrow(() -> new AppException("Selected backup snapshot not found."));
                        services.getBackupManager().restoreBackup(snap);
                        services.reloadAllFromDisk();
                        yield Map.of("ok", true);
                    } else {
                        AppConfig cfg = services.getModerationService().updateLowRatingThreshold(
                                JsonUtil.dbl(body, "lowRatedMealThreshold", 3.0),
                                JsonUtil.integer(body, "minSampleSizeForMealAlert", 1)
                        );
                        yield Map.of(
                                "ok", true,
                                "lowRatedMealThreshold", cfg.getLowRatedMealThreshold(),
                                "minSampleSizeForMealAlert", cfg.getMinSampleSizeForMealAlert()
                        );
                    }
                }
            }
            default -> {
                sendJson(ex, 404, Map.of("error", "Unknown API endpoint: " + path));
                yield null;
            }
        };
    }

    private Map<String, Object> handleBootstrap() {
        boolean needsSetup = services.getAuthService().needsFirstRunSetup();
        List<Map<String, Object>> hostels = services.getAuthService().listHostels().stream()
                .map(this::serializeHostel)
                .toList();
        UserSession session = services.getAuthService().getCurrentSession();

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("needsFirstRunSetup", needsSetup);
        res.put("hostels", hostels);
        if (session == null) {
            res.put("session", null);
            res.put("student", null);
            res.put("hostelName", null);
        } else {
            String hostelName = services.getAuthService().findHostelById(session.getHostelId())
                    .map(Hostel::getName)
                    .orElse("Hostel");
            Map<String, Object> sessMap = new LinkedHashMap<>();
            sessMap.put("userRecordId", session.getUserRecordId());
            sessMap.put("loginIdentifier", session.getLoginIdentifier());
            sessMap.put("displayName", session.getDisplayName());
            sessMap.put("role", session.getRole().name());
            sessMap.put("roleLabel", session.getRole().getDisplayLabel());
            sessMap.put("hostelId", session.getHostelId());
            sessMap.put("hostelName", hostelName);
            res.put("session", sessMap);
            res.put("hostelName", hostelName);
            if (session.isStudent()) {
                Student st = services.getAuthService().getLoggedInStudent();
                res.put("student", serializeStudent(st, true));
            } else {
                res.put("student", null);
            }
        }
        return res;
    }

    private List<Map<String, Object>> computeMealAverages(String hostelId, ReportFilter filter) {
        List<FeedbackPost> posts = services.getPostRepo().findByHostelId(hostelId).stream()
                .filter(p -> filter.fromDate() == null || !p.getMealDate().isBefore(filter.fromDate()))
                .filter(p -> filter.toDate() == null || !p.getMealDate().isAfter(filter.toDate()))
                .toList();
        List<Map<String, Object>> out = new ArrayList<>();
        for (MealType m : MealType.values()) {
            List<FeedbackPost> group = posts.stream().filter(p -> p.getMealType() == m).toList();
            double avg = group.isEmpty() ? 0.0
                    : group.stream().mapToInt(FeedbackPost::getOverallRating).average().orElse(0.0);
            out.add(Map.of(
                    "mealType", m.name(),
                    "mealLabel", m.getDisplayLabel(),
                    "averageOverall", avg,
                    "sampleSize", group.size()
            ));
        }
        return out;
    }

    private ReportFilter buildReportFilter(Map<String, String> query) {
        LocalDate from = parseDateOrNull(query.get("from"));
        LocalDate to = parseDateOrNull(query.get("to"));
        MealType meal = parseEnumOrNull(MealType.class, query.get("meal"));
        return new ReportFilter(from, to, meal);
    }

    private Map<String, Object> serializeHostel(Hostel h) {
        return Map.of("id", h.getId(), "code", h.getCode(), "name", h.getName(), "location", h.getLocation());
    }

    private Map<String, Object> serializeStudent(Student s, boolean includePrivate) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", s.getId());
        m.put("fullName", s.getFullName());
        m.put("hostelId", s.getHostelId());
        m.put("status", s.getStatus().name());
        m.put("statusLabel", s.getStatus().getDisplayLabel());
        m.put("statusReason", s.getStatusReason() == null ? "" : s.getStatusReason());
        m.put("inPersonVerified", s.isInPersonVerified());
        m.put("verifiedByAdminName", s.getVerifiedByAdminName() == null ? "" : s.getVerifiedByAdminName());
        m.put("verifiedAt", s.getVerifiedAt() == null ? "" : s.getVerifiedAt().toString());
        m.put("hideDisplayNameByDefault", s.isHideDisplayNameByDefault());
        m.put("createdAt", s.getCreatedAt() == null ? "" : s.getCreatedAt().toString());
        if (includePrivate) {
            m.put("studentId", s.getStudentId());
            m.put("roomNumber", s.getRoomNumber());
        }
        return m;
    }

    private Map<String, Object> serializeResident(ResidentRecord r) {
        return Map.of(
                "id", r.getId(),
                "studentId", r.getStudentId(),
                "fullName", r.getFullName(),
                "hostelId", r.getHostelId(),
                "roomNumber", r.getRoomNumber(),
                "activeResident", r.isActiveResident(),
                "updatedAt", r.getUpdatedAt() == null ? "" : r.getUpdatedAt().toString()
        );
    }

    private Map<String, Object> serializeMenu(MealMenu menu) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", menu.getId());
        m.put("date", menu.getDate().toString());
        m.put("mealType", menu.getMealType().name());
        m.put("mealLabel", menu.getMealType().getDisplayLabel());
        m.put("dishes", menu.getDishes());
        m.put("notes", menu.getNotes() == null ? "" : menu.getNotes());
        return m;
    }

    private Map<String, Object> serializePost(FeedbackPost p) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", p.getId());
        m.put("hostelId", p.getHostelId());
        m.put("hideDisplayName", p.isHideDisplayName());
        m.put("publicAuthorLabel", p.getPublicAuthorLabel());
        m.put("mealDate", p.getMealDate().toString());
        m.put("mealType", p.getMealType().name());
        m.put("mealLabel", p.getMealType().getDisplayLabel());
        m.put("selectedDish", p.getSelectedDish() == null ? "" : p.getSelectedDish());
        m.put("tasteRating", p.getTasteRating());
        m.put("qualityRating", p.getQualityRating());
        m.put("quantityRating", p.getQuantityRating());
        m.put("hygieneRating", p.getHygieneRating());
        m.put("overallRating", p.getOverallRating());
        m.put("compositeAverage", p.getCompositeAverage());
        m.put("positiveFeedback", p.isPositiveFeedback());
        m.put("title", p.getTitle());
        m.put("description", p.getDescription());
        m.put("tags", p.getTags().stream().map(t -> Map.of("code", t.name(), "label", t.getDisplayLabel())).toList());
        m.put("status", p.getStatus().name());
        m.put("statusLabel", p.getStatus().getDisplayLabel());
        m.put("recurrenceNote", p.getRecurrenceNote() == null ? "" : p.getRecurrenceNote());
        m.put("createdAt", p.getCreatedAt() == null ? "" : p.getCreatedAt().toString());
        m.put("updatedAt", p.getUpdatedAt() == null ? "" : p.getUpdatedAt().toString());
        return m;
    }

    private Map<String, Object> serializePostView(FeedbackService.PostView pv) {
        Map<String, Object> m = new LinkedHashMap<>(serializePost(pv.post()));
        m.put("supportCount", pv.supportCount());
        m.put("commentCount", pv.commentCount());
        m.put("hasAdminResponse", pv.hasAdminResponse());
        m.put("supportedByCurrentUser", pv.supportedByCurrentUser());
        m.put("authoredByCurrentUser", pv.authoredByCurrentUser());
        return m;
    }

    private Map<String, Object> serializeComment(Comment c, UserSession session) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", c.getId());
        m.put("postId", c.getPostId());
        m.put("parentCommentId", c.getParentCommentId());
        m.put("hideDisplayName", c.isHideDisplayName());
        m.put("publicAuthorLabel", c.getPublicAuthorLabel());
        m.put("body", c.isHiddenByModerator()
                ? "[Content hidden by hostel moderator. Reason: " + c.getModerationReason() + "]"
                : c.getBody());
        m.put("rawBody", session != null && session.isAdmin() ? c.getBody() : null);
        m.put("deleted", c.isDeleted());
        m.put("reported", c.isReported());
        m.put("reportReason", c.getReportReason() == null ? "" : c.getReportReason());
        m.put("hiddenByModerator", c.isHiddenByModerator());
        m.put("moderationReason", c.getModerationReason() == null ? "" : c.getModerationReason());
        m.put("authoredByCurrentUser", session != null && session.isStudent()
                && session.getUserRecordId().equals(c.getAuthorStudentRecordId()));
        m.put("createdAt", c.getCreatedAt() == null ? "" : c.getCreatedAt().toString());
        m.put("updatedAt", c.getUpdatedAt() == null ? "" : c.getUpdatedAt().toString());
        return m;
    }

    private Map<String, Object> serializeAdminResponse(AdminResponse r) {
        return Map.of(
                "id", r.getId(),
                "postId", r.getPostId(),
                "adminName", r.getAdminName(),
                "resultingStatus", r.getResultingStatus().name(),
                "resultingStatusLabel", r.getResultingStatus().getDisplayLabel(),
                "message", r.getMessage(),
                "createdAt", r.getCreatedAt() == null ? "" : r.getCreatedAt().toString()
        );
    }

    private Map<String, Object> serializeAudit(AuditEntry a) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", a.getId());
        m.put("actionType", a.getActionType().name());
        m.put("actionLabel", a.getActionType().getDisplayLabel());
        m.put("actorName", a.getActorName() == null ? "" : a.getActorName());
        m.put("actorRole", a.getActorRole() == null ? "" : a.getActorRole().getDisplayLabel());
        m.put("targetEntityType", a.getTargetEntityType() == null ? "" : a.getTargetEntityType());
        m.put("details", a.getDetails() == null ? "" : a.getDetails());
        m.put("timestamp", a.getTimestamp() == null ? "" : a.getTimestamp().toString());
        return m;
    }

    private Map<String, Object> serializeReport(ReportSummary s) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("approvedStudentsCount", s.approvedStudentsCount());
        m.put("pendingVerificationCount", s.pendingVerificationCount());
        m.put("totalFeedbackPosts", s.totalFeedbackPosts());
        m.put("overallAverageRating", s.overallAverageRating());
        m.put("adminResponseCount", s.adminResponseCount());
        m.put("openComplaintCount", s.openComplaintCount());
        m.put("resolvedComplaintCount", s.resolvedComplaintCount());
        m.put("categoryAverages", Map.of(
                "taste", s.categoryAverages().taste(),
                "quality", s.categoryAverages().quality(),
                "quantity", s.categoryAverages().quantity(),
                "hygiene", s.categoryAverages().hygiene(),
                "overall", s.categoryAverages().overall(),
                "sampleSize", s.categoryAverages().sampleSize()
        ));
        m.put("mostSupportedConcerns", s.mostSupportedConcerns().stream().map((PostSummaryRow r) -> Map.of(
                "postId", r.postId(),
                "mealDate", r.mealDate().toString(),
                "mealType", r.mealType().name(),
                "mealLabel", r.mealType().getDisplayLabel(),
                "title", r.title(),
                "overallRating", r.overallRating(),
                "supportCount", r.supportCount(),
                "status", r.status().name(),
                "statusLabel", r.status().getDisplayLabel()
        )).toList());
        m.put("topComplaintTags", s.topComplaintTags().stream().map((TagCount t) -> Map.of(
                "code", t.tag().name(),
                "label", t.tag().getDisplayLabel(),
                "count", t.count()
        )).toList());
        m.put("dailyTrends", s.dailyTrends().stream().map(this::serializeTrend).toList());
        m.put("weeklyTrends", s.weeklyTrends().stream().map(this::serializeTrend).toList());
        return m;
    }

    private Map<String, Object> serializeTrend(TrendPoint t) {
        return Map.of("label", t.label(), "averageOverall", t.averageOverall(), "sampleSize", t.sampleSize());
    }

    private static void requirePost(String method) {
        if (!"POST".equalsIgnoreCase(method)) {
            throw new AppException("HTTP POST is required for this endpoint.");
        }
    }

    private static Map<String, Object> readJsonBody(HttpExchange ex) throws IOException {
        try (InputStream in = ex.getRequestBody()) {
            String raw = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            return JsonUtil.parseObject(raw);
        }
    }

    private static void applyCorsHeaders(HttpExchange ex) {
        Headers h = ex.getResponseHeaders();
        String origin = ex.getRequestHeaders().getFirst("Origin");
        if (origin != null && !origin.isBlank()) {
            h.set("Access-Control-Allow-Origin", origin);
            h.set("Access-Control-Allow-Credentials", "true");
            h.set("Vary", "Origin");
        } else {
            h.set("Access-Control-Allow-Origin", "*");
        }
        h.set("Access-Control-Allow-Headers", "Content-Type, Authorization");
        h.set("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
    }

    private static String extractSessionToken(HttpExchange ex) {
        String auth = ex.getRequestHeaders().getFirst("Authorization");
        if (auth != null && auth.regionMatches(true, 0, "Bearer ", 0, 7)) {
            String bearer = auth.substring(7).trim();
            if (!bearer.isEmpty()) return bearer;
        }
        List<String> cookies = ex.getRequestHeaders().get("Cookie");
        if (cookies == null) return null;
        for (String header : cookies) {
            for (String part : header.split(";")) {
                String trimmed = part.trim();
                if (trimmed.startsWith(SESSION_COOKIE + "=")) {
                    String val = trimmed.substring((SESSION_COOKIE + "=").length()).trim();
                    if (!val.isEmpty()) return val;
                }
            }
        }
        return null;
    }

    private static Map<String, String> parseQuery(String rawQuery) {
        Map<String, String> map = new LinkedHashMap<>();
        if (rawQuery == null || rawQuery.isBlank()) return map;
        for (String pair : rawQuery.split("&")) {
            int eq = pair.indexOf('=');
            if (eq > 0) {
                String k = URLDecoder.decode(pair.substring(0, eq), StandardCharsets.UTF_8);
                String v = URLDecoder.decode(pair.substring(eq + 1), StandardCharsets.UTF_8);
                map.put(k, v);
            }
        }
        return map;
    }

    private static <E extends Enum<E>> E parseEnumOrNull(Class<E> type, String val) {
        if (val == null || val.isBlank() || "ALL".equalsIgnoreCase(val)) return null;
        return Enum.valueOf(type, val.trim().toUpperCase());
    }

    private static LocalDate parseDateOrNull(String val) {
        if (val == null || val.isBlank()) return null;
        return ValidationUtil.parseDate(val, "Date");
    }

    private static String contentType(String path) {
        if (path.endsWith(".html")) return "text/html; charset=utf-8";
        if (path.endsWith(".css")) return "text/css; charset=utf-8";
        if (path.endsWith(".js")) return "application/javascript; charset=utf-8";
        if (path.endsWith(".svg")) return "image/svg+xml";
        if (path.endsWith(".png")) return "image/png";
        if (path.endsWith(".jpg") || path.endsWith(".jpeg")) return "image/jpeg";
        if (path.endsWith(".webp")) return "image/webp";
        if (path.endsWith(".json")) return "application/json; charset=utf-8";
        return "application/octet-stream";
    }

    private static void sendJson(HttpExchange ex, int status, Object payload) throws IOException {
        byte[] bytes = JsonUtil.stringify(payload).getBytes(StandardCharsets.UTF_8);
        sendBytes(ex, status, bytes, "application/json; charset=utf-8");
    }

    private static void sendText(HttpExchange ex, int status, String text, String contentType) throws IOException {
        sendBytes(ex, status, text.getBytes(StandardCharsets.UTF_8), contentType);
    }

    private static void sendBytes(HttpExchange ex, int status, byte[] bytes, String contentType) throws IOException {
        ex.getResponseHeaders().set("Content-Type", contentType);
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    private record CsvDownload(String content) {
    }
}
