package com.tastetrack.service;

import com.tastetrack.model.AccountStatus;
import com.tastetrack.model.Admin;
import com.tastetrack.model.AuditActionType;
import com.tastetrack.model.AuditEntry;
import com.tastetrack.model.ResidentRecord;
import com.tastetrack.model.Student;
import com.tastetrack.model.UserRole;
import com.tastetrack.repository.AuditEntryRepository;
import com.tastetrack.repository.ResidentRecordRepository;
import com.tastetrack.repository.StudentRepository;
import com.tastetrack.util.AppException;
import com.tastetrack.util.IdGenerator;
import com.tastetrack.util.ValidationUtil;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Manages the hostel resident register, CSV imports, and in-person student verification workflows.
 */
public class VerificationService {
    private final AuthService authService;
    private final StudentRepository studentRepo;
    private final ResidentRecordRepository residentRepo;
    private final AuditEntryRepository auditRepo;

    public VerificationService(AuthService authService,
                               StudentRepository studentRepo,
                               ResidentRecordRepository residentRepo,
                               AuditEntryRepository auditRepo) {
        this.authService = authService;
        this.studentRepo = studentRepo;
        this.residentRepo = residentRepo;
        this.auditRepo = auditRepo;
    }

    public List<Student> listStudentsForAdminHostel(AccountStatus statusFilter) {
        Admin admin = authService.requireAdminForHostel(null);
        List<Student> all = studentRepo.findByHostelId(admin.getHostelId());
        if (statusFilter == null) {
            return all;
        }
        return all.stream().filter(s -> s.getStatus() == statusFilter).toList();
    }

    public List<ResidentRecord> listResidentsForAdminHostel() {
        Admin admin = authService.requireAdminForHostel(null);
        return residentRepo.findByHostelId(admin.getHostelId());
    }

    public Optional<ResidentRecord> findMatchingResidentRecord(String studentId) {
        Admin admin = authService.requireAdminForHostel(null);
        if (studentId == null) return Optional.empty();
        return residentRepo.findByStudentId(studentId.trim().toUpperCase())
                .filter(r -> admin.getHostelId().equals(r.getHostelId()));
    }

    public synchronized ResidentRecord addOrUpdateResident(String studentId,
                                                           String fullName,
                                                           String roomNumber,
                                                           boolean activeResident) {
        Admin admin = authService.requireAdminForHostel(null);
        String validSid = ValidationUtil.validateStudentId(studentId);
        String validName = ValidationUtil.validateLength(fullName, "Resident full name", 2, 80);
        String validRoom = ValidationUtil.validateRoomNumber(roomNumber);

        Optional<ResidentRecord> existingOpt = residentRepo.findByStudentId(validSid);
        if (existingOpt.isPresent() && !admin.getHostelId().equals(existingOpt.get().getHostelId())) {
            throw new AppException("Student ID '" + validSid + "' belongs to a different hostel's register.");
        }

        boolean isUpdate = existingOpt.isPresent();
        ResidentRecord record = existingOpt.orElseGet(ResidentRecord::new);
        if (!isUpdate) {
            record.setId(IdGenerator.nextId("res"));
            record.setStudentId(validSid);
            record.setHostelId(admin.getHostelId());
        }
        record.setFullName(validName);
        record.setRoomNumber(validRoom);
        record.setActiveResident(activeResident);
        record.setUpdatedAt(Instant.now());
        residentRepo.save(record);

        recordAudit(admin, isUpdate ? AuditActionType.RESIDENT_UPDATED : AuditActionType.RESIDENT_ADDED,
                "ResidentRecord", record.getId(),
                (isUpdate ? "Updated" : "Added") + " resident " + validSid + " (Room " + validRoom
                        + ", active=" + activeResident + ")");
        return record;
    }

    public synchronized CsvImportResult importResidentsFromCsv(Path csvFile) {
        Admin admin = authService.requireAdminForHostel(null);
        if (csvFile == null || !Files.isRegularFile(csvFile)) {
            throw new AppException("Selected CSV file does not exist.");
        }
        List<String> lines;
        try {
            lines = Files.readAllLines(csvFile, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new AppException("Unable to read CSV file: " + e.getMessage(), e);
        }

        int importedCount = 0;
        List<String> errors = new ArrayList<>();

        for (int i = 0; i < lines.size(); i++) {
            String raw = lines.get(i).trim();
            if (raw.isEmpty()) {
                continue;
            }
            if (i == 0 && raw.toLowerCase().contains("student") && raw.toLowerCase().contains("name")) {
                continue; // skip header row
            }
            List<String> cols = parseCsvRow(raw);
            int rowNum = i + 1;
            if (cols.size() < 4) {
                errors.add("Row " + rowNum + ": expected at least 4 columns (studentId, fullName, roomNumber, active[, hostelCode]).");
                continue;
            }
            try {
                String sid = ValidationUtil.validateStudentId(cols.get(0));
                String name = ValidationUtil.validateLength(cols.get(1), "Full name", 2, 80);
                String room = ValidationUtil.validateRoomNumber(cols.get(2));
                String activeRaw = cols.get(3).trim().toLowerCase();
                if (!activeRaw.equals("true") && !activeRaw.equals("false")
                        && !activeRaw.equals("active") && !activeRaw.equals("inactive")
                        && !activeRaw.equals("yes") && !activeRaw.equals("no")) {
                    throw new AppException("Active status must be true/false or active/inactive.");
                }
                boolean active = activeRaw.equals("true") || activeRaw.equals("active") || activeRaw.equals("yes");

                Optional<ResidentRecord> existingOpt = residentRepo.findByStudentId(sid);
                if (existingOpt.isPresent() && !admin.getHostelId().equals(existingOpt.get().getHostelId())) {
                    errors.add("Row " + rowNum + ": Student ID " + sid + " is registered in another hostel.");
                    continue;
                }
                ResidentRecord rec = existingOpt.orElseGet(ResidentRecord::new);
                if (rec.getId() == null) {
                    rec.setId(IdGenerator.nextId("res"));
                    rec.setStudentId(sid);
                    rec.setHostelId(admin.getHostelId());
                }
                rec.setFullName(name);
                rec.setRoomNumber(room);
                rec.setActiveResident(active);
                rec.setUpdatedAt(Instant.now());
                residentRepo.save(rec);
                importedCount++;
            } catch (AppException ex) {
                errors.add("Row " + rowNum + ": " + ex.getMessage());
            }
        }

        recordAudit(admin, AuditActionType.RESIDENT_IMPORTED, "ResidentRegister", admin.getHostelId(),
                "Imported " + importedCount + " resident records with " + errors.size() + " row error(s).");
        return new CsvImportResult(importedCount, errors);
    }

    public synchronized Student approveStudent(String studentRecordId, boolean inPersonConfirmed, String note) {
        Student student = findStudentInAdminHostel(studentRecordId);
        Admin admin = authService.requireAdminForHostel(student.getHostelId());

        if (!inPersonConfirmed) {
            throw new AppException("In-person verification confirmation is required. Student ID alone is not sufficient.");
        }
        ResidentRecord resident = residentRepo.findByStudentId(student.getStudentId())
                .filter(r -> admin.getHostelId().equals(r.getHostelId()))
                .orElseThrow(() -> new AppException("No matching resident register record found for Student ID "
                        + student.getStudentId() + " in this hostel."));

        if (!resident.isActiveResident()) {
            throw new AppException("Resident register entry for " + student.getStudentId()
                    + " is marked INACTIVE. Activate residency before approving.");
        }

        Instant now = Instant.now();
        student.setStatus(AccountStatus.APPROVED);
        student.setInPersonVerified(true);
        student.setVerifiedByAdminId(admin.getId());
        student.setVerifiedByAdminName(admin.getFullName());
        student.setVerifiedAt(now);
        student.setStatusReason((note == null || note.isBlank())
                ? "Verified against hostel register and in-person ID check."
                : note.trim());
        student.setUpdatedAt(now);
        studentRepo.save(student);

        recordAudit(admin, AuditActionType.STUDENT_APPROVED, "Student", student.getId(),
                "Approved student " + student.getStudentId() + " (" + student.getFullName()
                        + ") after in-person verification.");
        return student;
    }

    public synchronized Student rejectStudent(String studentRecordId, String reason) {
        Student student = findStudentInAdminHostel(studentRecordId);
        Admin admin = authService.requireAdminForHostel(student.getHostelId());
        String validReason = ValidationUtil.validateLength(reason, "Rejection reason", 5, 300);

        Instant now = Instant.now();
        student.setStatus(AccountStatus.REJECTED);
        student.setStatusReason(validReason);
        student.setVerifiedByAdminId(admin.getId());
        student.setVerifiedByAdminName(admin.getFullName());
        student.setVerifiedAt(now);
        student.setUpdatedAt(now);
        studentRepo.save(student);

        recordAudit(admin, AuditActionType.STUDENT_REJECTED, "Student", student.getId(),
                "Rejected student " + student.getStudentId() + ": " + validReason);
        return student;
    }

    public synchronized Student suspendStudent(String studentRecordId, String reason) {
        Student student = findStudentInAdminHostel(studentRecordId);
        Admin admin = authService.requireAdminForHostel(student.getHostelId());
        String validReason = ValidationUtil.validateLength(reason, "Suspension reason", 5, 300);

        student.setStatus(AccountStatus.SUSPENDED);
        student.setStatusReason(validReason);
        student.setUpdatedAt(Instant.now());
        studentRepo.save(student);

        recordAudit(admin, AuditActionType.STUDENT_SUSPENDED, "Student", student.getId(),
                "Suspended student " + student.getStudentId() + ": " + validReason);
        return student;
    }

    public synchronized Student revokeStudentAccess(String studentRecordId, String reason) {
        Student student = findStudentInAdminHostel(studentRecordId);
        Admin admin = authService.requireAdminForHostel(student.getHostelId());
        String validReason = ValidationUtil.validateLength(reason, "Revocation reason", 5, 300);

        Instant now = Instant.now();
        student.setStatus(AccountStatus.REVOKED);
        student.setStatusReason(validReason);
        student.setUpdatedAt(now);
        studentRepo.save(student);

        residentRepo.findByStudentId(student.getStudentId())
                .filter(r -> admin.getHostelId().equals(r.getHostelId()))
                .ifPresent(r -> {
                    r.setActiveResident(false);
                    r.setUpdatedAt(now);
                    residentRepo.save(r);
                });

        recordAudit(admin, AuditActionType.STUDENT_REVOKED, "Student", student.getId(),
                "Revoked access for student " + student.getStudentId() + ": " + validReason);
        return student;
    }

    private Student findStudentInAdminHostel(String studentRecordId) {
        Admin admin = authService.requireAdminForHostel(null);
        Student student = studentRepo.findById(studentRecordId)
                .orElseThrow(() -> new AppException("Student account not found."));
        if (!admin.getHostelId().equals(student.getHostelId())) {
            throw new com.tastetrack.security.AccessControlException(
                    "Administrators cannot manage students from another hostel.");
        }
        return student;
    }

    private static List<String> parseCsvRow(String line) {
        List<String> result = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (ch == '"') {
                if (inQuotes && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    current.append('"');
                    i++;
                } else {
                    inQuotes = !inQuotes;
                }
            } else if (ch == ',' && !inQuotes) {
                result.add(current.toString().trim());
                current.setLength(0);
            } else {
                current.append(ch);
            }
        }
        result.add(current.toString().trim());
        return result;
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

    public record CsvImportResult(int importedCount, List<String> errors) {
    }
}
