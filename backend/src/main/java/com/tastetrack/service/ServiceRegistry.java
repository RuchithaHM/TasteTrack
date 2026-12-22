package com.tastetrack.service;

import com.tastetrack.reporting.ReportService;
import com.tastetrack.repository.AdminRepository;
import com.tastetrack.repository.AdminResponseRepository;
import com.tastetrack.repository.AuditEntryRepository;
import com.tastetrack.repository.CommentRepository;
import com.tastetrack.repository.ConfigRepository;
import com.tastetrack.repository.FeedbackPostRepository;
import com.tastetrack.repository.HostelRepository;
import com.tastetrack.repository.MealMenuRepository;
import com.tastetrack.repository.ResidentRecordRepository;
import com.tastetrack.repository.StudentRepository;
import com.tastetrack.repository.SupportVoteRepository;
import com.tastetrack.repository.file.FileAdminRepository;
import com.tastetrack.repository.file.FileAdminResponseRepository;
import com.tastetrack.repository.file.FileAuditEntryRepository;
import com.tastetrack.repository.file.FileCommentRepository;
import com.tastetrack.repository.file.FileConfigRepository;
import com.tastetrack.repository.file.FileFeedbackPostRepository;
import com.tastetrack.repository.file.FileHostelRepository;
import com.tastetrack.repository.file.FileMealMenuRepository;
import com.tastetrack.repository.file.FileResidentRecordRepository;
import com.tastetrack.repository.file.FileStudentRepository;
import com.tastetrack.repository.file.FileSupportVoteRepository;
import com.tastetrack.security.LoginRateLimiter;
import com.tastetrack.util.BackupManager;

import java.nio.file.Path;

/**
 * Dependency container wiring file repositories, security helpers, services, and reporting.
 */
public class ServiceRegistry {
    private final Path dataDir;
    private final HostelRepository hostelRepo;
    private final StudentRepository studentRepo;
    private final AdminRepository adminRepo;
    private final ResidentRecordRepository residentRepo;
    private final MealMenuRepository menuRepo;
    private final FeedbackPostRepository postRepo;
    private final CommentRepository commentRepo;
    private final SupportVoteRepository supportRepo;
    private final AdminResponseRepository responseRepo;
    private final AuditEntryRepository auditRepo;
    private final ConfigRepository configRepo;

    private final LoginRateLimiter rateLimiter;
    private final BackupManager backupManager;
    private final AuthService authService;
    private final VerificationService verificationService;
    private final MenuService menuService;
    private final FeedbackService feedbackService;
    private final ModerationService moderationService;
    private final ReportService reportService;
    private final DemoDataSeeder demoDataSeeder;

    public ServiceRegistry(Path dataDir) {
        this.dataDir = dataDir;
        this.hostelRepo = new FileHostelRepository(dataDir);
        this.studentRepo = new FileStudentRepository(dataDir);
        this.adminRepo = new FileAdminRepository(dataDir);
        this.residentRepo = new FileResidentRecordRepository(dataDir);
        this.menuRepo = new FileMealMenuRepository(dataDir);
        this.postRepo = new FileFeedbackPostRepository(dataDir);
        this.commentRepo = new FileCommentRepository(dataDir);
        this.supportRepo = new FileSupportVoteRepository(dataDir);
        this.responseRepo = new FileAdminResponseRepository(dataDir);
        this.auditRepo = new FileAuditEntryRepository(dataDir);
        this.configRepo = new FileConfigRepository(dataDir);

        this.rateLimiter = new LoginRateLimiter();
        this.backupManager = new BackupManager(dataDir);

        this.authService = new AuthService(hostelRepo, studentRepo, adminRepo, auditRepo, rateLimiter);
        this.verificationService = new VerificationService(authService, studentRepo, residentRepo, auditRepo);
        this.menuService = new MenuService(authService, menuRepo, auditRepo);
        this.feedbackService = new FeedbackService(authService, postRepo, commentRepo, supportRepo, responseRepo, auditRepo);
        this.moderationService = new ModerationService(authService, postRepo, commentRepo, responseRepo, studentRepo, auditRepo, configRepo);
        this.reportService = new ReportService(authService, studentRepo, postRepo, supportRepo, responseRepo);
        this.demoDataSeeder = new DemoDataSeeder(
                hostelRepo, adminRepo, studentRepo, residentRepo, menuRepo, postRepo, commentRepo, supportRepo, responseRepo, auditRepo);
    }

    public void reloadAllFromDisk() {
        reloadIfFileRepo(hostelRepo);
        reloadIfFileRepo(studentRepo);
        reloadIfFileRepo(adminRepo);
        reloadIfFileRepo(residentRepo);
        reloadIfFileRepo(menuRepo);
        reloadIfFileRepo(postRepo);
        reloadIfFileRepo(commentRepo);
        reloadIfFileRepo(supportRepo);
        reloadIfFileRepo(responseRepo);
        reloadIfFileRepo(auditRepo);
    }

    private void reloadIfFileRepo(Object repo) {
        if (repo instanceof com.tastetrack.repository.file.FileRepositoryBase<?> base) {
            base.reloadFromDisk();
        }
    }

    public Path getDataDir() {
        return dataDir;
    }

    public BackupManager getBackupManager() {
        return backupManager;
    }

    public AuthService getAuthService() {
        return authService;
    }

    public VerificationService getVerificationService() {
        return verificationService;
    }

    public MenuService getMenuService() {
        return menuService;
    }

    public FeedbackService getFeedbackService() {
        return feedbackService;
    }

    public ModerationService getModerationService() {
        return moderationService;
    }

    public ReportService getReportService() {
        return reportService;
    }

    public DemoDataSeeder getDemoDataSeeder() {
        return demoDataSeeder;
    }

    public HostelRepository getHostelRepo() {
        return hostelRepo;
    }

    public StudentRepository getStudentRepo() {
        return studentRepo;
    }

    public AdminRepository getAdminRepo() {
        return adminRepo;
    }

    public ResidentRecordRepository getResidentRepo() {
        return residentRepo;
    }

    public MealMenuRepository getMenuRepo() {
        return menuRepo;
    }

    public FeedbackPostRepository getPostRepo() {
        return postRepo;
    }

    public CommentRepository getCommentRepo() {
        return commentRepo;
    }

    public SupportVoteRepository getSupportRepo() {
        return supportRepo;
    }

    public AdminResponseRepository getResponseRepo() {
        return responseRepo;
    }

    public AuditEntryRepository getAuditRepo() {
        return auditRepo;
    }

    public ConfigRepository getConfigRepo() {
        return configRepo;
    }
}
