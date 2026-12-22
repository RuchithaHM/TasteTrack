package com.tastetrack.service;

import com.tastetrack.model.AccountStatus;
import com.tastetrack.model.Admin;
import com.tastetrack.model.AuditActionType;
import com.tastetrack.model.AuditEntry;
import com.tastetrack.model.Hostel;
import com.tastetrack.model.Student;
import com.tastetrack.model.UserRole;
import com.tastetrack.model.UserSession;
import com.tastetrack.repository.AdminRepository;
import com.tastetrack.repository.AuditEntryRepository;
import com.tastetrack.repository.HostelRepository;
import com.tastetrack.repository.StudentRepository;
import com.tastetrack.security.AccessControlException;
import com.tastetrack.security.LoginRateLimiter;
import com.tastetrack.security.PasswordHasher;
import com.tastetrack.util.AppException;
import com.tastetrack.util.IdGenerator;
import com.tastetrack.util.ValidationUtil;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Handles first-run administrator setup, student registration, authentication,
 * rate limiting, session state, and profile/privacy settings.
 */
public class AuthService {
    private static final String GENERIC_LOGIN_ERROR = "Invalid credentials. Please check your ID/username and password.";

    private final HostelRepository hostelRepo;
    private final StudentRepository studentRepo;
    private final AdminRepository adminRepo;
    private final AuditEntryRepository auditRepo;
    private final LoginRateLimiter rateLimiter;

    private final ThreadLocal<UserSession> scopedSession = new ThreadLocal<>();
    private UserSession currentSession;

    public <T> T runWithSession(UserSession session, java.util.function.Supplier<T> action) {
        UserSession prev = scopedSession.get();
        if (session == null) {
            scopedSession.remove();
        } else {
            scopedSession.set(session);
        }
        try {
            return action.get();
        } finally {
            if (prev == null) {
                scopedSession.remove();
            } else {
                scopedSession.set(prev);
            }
        }
    }

    public AuthService(HostelRepository hostelRepo,
                       StudentRepository studentRepo,
                       AdminRepository adminRepo,
                       AuditEntryRepository auditRepo,
                       LoginRateLimiter rateLimiter) {
        this.hostelRepo = hostelRepo;
        this.studentRepo = studentRepo;
        this.adminRepo = adminRepo;
        this.auditRepo = auditRepo;
        this.rateLimiter = rateLimiter;
    }

    public boolean needsFirstRunSetup() {
        return adminRepo.count() == 0;
    }

    public List<Hostel> listHostels() {
        return hostelRepo.findAll();
    }

    public Optional<Hostel> findHostelById(String hostelId) {
        return hostelRepo.findById(hostelId);
    }

    public synchronized Admin createInitialAdmin(String username,
                                                 String fullName,
                                                 String hostelCode,
                                                 String hostelName,
                                                 String hostelLocation,
                                                 char[] password,
                                                 char[] confirmPassword) {
        if (adminRepo.count() > 0) {
            throw new AccessControlException("Initial administrator already exists. Public admin registration is disabled.");
        }
        String validUsername = ValidationUtil.validateUsername(username);
        String validName = ValidationUtil.validateLength(fullName, "Full name", 2, 80);
        String validCode = ValidationUtil.validateLength(hostelCode, "Hostel code", 2, 16).toUpperCase();
        String validHostelName = ValidationUtil.validateLength(hostelName, "Hostel name", 3, 80);
        String validLocation = ValidationUtil.validateOptionalLength(hostelLocation, "Hostel location", 100);
        ValidationUtil.validatePassword(password, confirmPassword);

        Hostel hostel = hostelRepo.findByCode(validCode).orElseGet(() -> {
            Hostel created = new Hostel(IdGenerator.nextId("hst"), validCode, validHostelName, validLocation);
            return hostelRepo.save(created);
        });

        PasswordHasher.HashedPassword hashed = PasswordHasher.hash(password);
        Admin admin = new Admin();
        admin.setId(IdGenerator.nextId("adm"));
        admin.setUsername(validUsername);
        admin.setFullName(validName);
        admin.setHostelId(hostel.getId());
        admin.setPasswordSalt(hashed.saltBase64());
        admin.setPasswordHash(hashed.hashBase64());
        admin.setCreatedAt(Instant.now());
        adminRepo.save(admin);

        recordAudit(hostel.getId(), AuditActionType.FIRST_RUN_ADMIN_CREATED, UserRole.ADMIN,
                admin.getId(), admin.getFullName(), "Admin", admin.getId(),
                "Initial administrator created for " + hostel.getName());
        return admin;
    }

    public synchronized Student registerStudent(String studentId,
                                                String fullName,
                                                String hostelId,
                                                String roomNumber,
                                                char[] password,
                                                char[] confirmPassword) {
        String validSid = ValidationUtil.validateStudentId(studentId);
        String validName = ValidationUtil.validateLength(fullName, "Full name", 2, 80);
        String validRoom = ValidationUtil.validateRoomNumber(roomNumber);
        ValidationUtil.requireNonBlank(hostelId, "Hostel");
        Hostel hostel = hostelRepo.findById(hostelId)
                .orElseThrow(() -> new AppException("Selected hostel does not exist."));
        ValidationUtil.validatePassword(password, confirmPassword);

        if (studentRepo.findByStudentId(validSid).isPresent()) {
            throw new AppException("An account with Student ID '" + validSid + "' already exists.");
        }

        PasswordHasher.HashedPassword hashed = PasswordHasher.hash(password);
        Instant now = Instant.now();

        Student student = new Student();
        student.setId(IdGenerator.nextId("stu"));
        student.setStudentId(validSid);
        student.setFullName(validName);
        student.setHostelId(hostel.getId());
        student.setRoomNumber(validRoom);
        student.setPasswordSalt(hashed.saltBase64());
        student.setPasswordHash(hashed.hashBase64());
        student.setStatus(AccountStatus.PENDING);
        student.setStatusReason("Awaiting hostel administrator verification.");
        student.setInPersonVerified(false);
        student.setHideDisplayNameByDefault(false);
        student.setCreatedAt(now);
        student.setUpdatedAt(now);
        studentRepo.save(student);

        recordAudit(hostel.getId(), AuditActionType.STUDENT_REGISTERED, UserRole.STUDENT,
                student.getId(), student.getFullName(), "Student", student.getId(),
                "Student registered with ID " + validSid + " in room " + validRoom);
        return student;
    }

    public synchronized UserSession login(String identifier, char[] password, UserRole expectedRole) {
        String cleanId = ValidationUtil.requireNonBlank(identifier,
                expectedRole == UserRole.ADMIN ? "Admin username" : "Student ID");
        if (password == null || password.length == 0) {
            throw new AppException("Password is required.");
        }

        String rateKey = expectedRole.name() + ":" + cleanId.toLowerCase();
        if (rateLimiter.isLocked(rateKey)) {
            long secs = rateLimiter.getRemainingLockSeconds(rateKey);
            throw new AppException("Too many failed login attempts. Please wait " + secs + " seconds and try again.");
        }

        if (expectedRole == UserRole.ADMIN) {
            Optional<Admin> adminOpt = adminRepo.findByUsername(cleanId);
            if (adminOpt.isEmpty() || !PasswordHasher.verify(password, adminOpt.get().getPasswordSalt(), adminOpt.get().getPasswordHash())) {
                rateLimiter.recordFailure(rateKey);
                throw new AppException(GENERIC_LOGIN_ERROR);
            }
            Admin admin = adminOpt.get();
            rateLimiter.recordSuccess(rateKey);
            currentSession = new UserSession(
                    admin.getId(),
                    admin.getUsername(),
                    admin.getFullName(),
                    UserRole.ADMIN,
                    admin.getHostelId(),
                    Instant.now()
            );
            return currentSession;
        } else {
            Optional<Student> studentOpt = studentRepo.findByStudentId(cleanId);
            if (studentOpt.isEmpty() || !PasswordHasher.verify(password, studentOpt.get().getPasswordSalt(), studentOpt.get().getPasswordHash())) {
                rateLimiter.recordFailure(rateKey);
                throw new AppException(GENERIC_LOGIN_ERROR);
            }
            Student student = studentOpt.get();
            rateLimiter.recordSuccess(rateKey);
            currentSession = new UserSession(
                    student.getId(),
                    student.getStudentId(),
                    student.getFullName(),
                    UserRole.STUDENT,
                    student.getHostelId(),
                    Instant.now()
            );
            return currentSession;
        }
    }

    public synchronized void logout() {
        currentSession = null;
    }

    public synchronized UserSession getCurrentSession() {
        UserSession scoped = scopedSession.get();
        return scoped != null ? scoped : currentSession;
    }

    public synchronized Student getLoggedInStudent() {
        UserSession session = requireSession(UserRole.STUDENT);
        return studentRepo.findById(session.getUserRecordId())
                .orElseThrow(() -> new AccessControlException("Student record not found."));
    }

    public synchronized Admin getLoggedInAdmin() {
        UserSession session = requireSession(UserRole.ADMIN);
        return adminRepo.findById(session.getUserRecordId())
                .orElseThrow(() -> new AccessControlException("Administrator record not found."));
    }

    public synchronized UserSession requireSession() {
        UserSession session = getCurrentSession();
        if (session == null) {
            throw new AccessControlException("You must sign in to perform this action.");
        }
        return session;
    }

    public synchronized UserSession requireSession(UserRole role) {
        UserSession session = requireSession();
        if (session.getRole() != role) {
            throw new AccessControlException("Access denied: requires " + role.getDisplayLabel() + " privileges.");
        }
        return session;
    }

    /**
     * Enforces that the current user is an APPROVED student belonging to the given hostel.
     */
    public synchronized Student requireApprovedStudent(String targetHostelId) {
        Student student = getLoggedInStudent();
        if (student.getStatus() != AccountStatus.APPROVED) {
            throw new AccessControlException("Community features require an approved account. Current status: "
                    + student.getStatus().getDisplayLabel() + ".");
        }
        if (targetHostelId != null && !targetHostelId.equals(student.getHostelId())) {
            throw new AccessControlException("Cross-hostel access is not permitted.");
        }
        return student;
    }

    /**
     * Enforces that the current user is an ADMIN assigned to the given hostel.
     */
    public synchronized Admin requireAdminForHostel(String targetHostelId) {
        Admin admin = getLoggedInAdmin();
        if (targetHostelId != null && !targetHostelId.equals(admin.getHostelId())) {
            throw new AccessControlException("Administrators can only manage their assigned hostel.");
        }
        return admin;
    }

    public synchronized void updateStudentPrivacyPreference(boolean hideDisplayNameByDefault) {
        Student student = getLoggedInStudent();
        student.setHideDisplayNameByDefault(hideDisplayNameByDefault);
        student.setUpdatedAt(Instant.now());
        studentRepo.save(student);
    }

    public synchronized void changePassword(char[] currentPassword, char[] newPassword, char[] confirmPassword) {
        UserSession session = requireSession();
        ValidationUtil.validatePassword(newPassword, confirmPassword);
        if (session.isStudent()) {
            Student student = getLoggedInStudent();
            if (!PasswordHasher.verify(currentPassword, student.getPasswordSalt(), student.getPasswordHash())) {
                throw new AppException("Current password is incorrect.");
            }
            PasswordHasher.HashedPassword hashed = PasswordHasher.hash(newPassword);
            student.setPasswordSalt(hashed.saltBase64());
            student.setPasswordHash(hashed.hashBase64());
            student.setUpdatedAt(Instant.now());
            studentRepo.save(student);
        } else {
            Admin admin = getLoggedInAdmin();
            if (!PasswordHasher.verify(currentPassword, admin.getPasswordSalt(), admin.getPasswordHash())) {
                throw new AppException("Current password is incorrect.");
            }
            PasswordHasher.HashedPassword hashed = PasswordHasher.hash(newPassword);
            admin.setPasswordSalt(hashed.saltBase64());
            admin.setPasswordHash(hashed.hashBase64());
            adminRepo.save(admin);
        }
    }

    private void recordAudit(String hostelId, AuditActionType actionType, UserRole role,
                             String actorId, String actorName, String targetType, String targetId, String details) {
        AuditEntry entry = new AuditEntry();
        entry.setId(IdGenerator.nextId("aud"));
        entry.setHostelId(hostelId);
        entry.setActionType(actionType);
        entry.setActorRole(role);
        entry.setActorId(actorId);
        entry.setActorName(actorName);
        entry.setTargetEntityType(targetType);
        entry.setTargetEntityId(targetId);
        entry.setDetails(details);
        entry.setTimestamp(Instant.now());
        auditRepo.save(entry);
    }
}
