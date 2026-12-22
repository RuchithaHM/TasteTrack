package com.tastetrack.repository.file;

import com.tastetrack.model.AccountStatus;
import com.tastetrack.model.Student;
import com.tastetrack.repository.StudentRepository;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

public class FileStudentRepository extends FileRepositoryBase<Student> implements StudentRepository {
    public FileStudentRepository(Path dataDir) {
        super(dataDir.resolve("students.dat"));
    }

    @Override
    protected String getId(Student entity) {
        return entity.getId();
    }

    @Override
    protected List<String> serialize(Student s) {
        return List.of(
                str(s.getId()),
                str(s.getStudentId()),
                str(s.getFullName()),
                str(s.getHostelId()),
                str(s.getRoomNumber()),
                str(s.getPasswordSalt()),
                str(s.getPasswordHash()),
                s.getStatus().name(),
                str(s.getStatusReason()),
                str(s.getVerifiedByAdminId()),
                str(s.getVerifiedByAdminName()),
                instantStr(s.getVerifiedAt()),
                Boolean.toString(s.isInPersonVerified()),
                Boolean.toString(s.isHideDisplayNameByDefault()),
                instantStr(s.getCreatedAt()),
                instantStr(s.getUpdatedAt())
        );
    }

    @Override
    protected Student deserialize(List<String> f) {
        Student s = new Student();
        s.setId(f.get(0));
        s.setStudentId(f.get(1));
        s.setFullName(f.get(2));
        s.setHostelId(f.get(3));
        s.setRoomNumber(f.get(4));
        s.setPasswordSalt(f.get(5));
        s.setPasswordHash(f.get(6));
        s.setStatus(AccountStatus.valueOf(f.get(7)));
        s.setStatusReason(emptyToNull(f.get(8)));
        s.setVerifiedByAdminId(emptyToNull(f.get(9)));
        s.setVerifiedByAdminName(emptyToNull(f.get(10)));
        s.setVerifiedAt(parseInstant(f.get(11)));
        s.setInPersonVerified(Boolean.parseBoolean(f.get(12)));
        s.setHideDisplayNameByDefault(Boolean.parseBoolean(f.get(13)));
        s.setCreatedAt(parseInstant(f.get(14)));
        s.setUpdatedAt(parseInstant(f.get(15)));
        return s;
    }

    @Override
    public Optional<Student> findByStudentId(String studentId) {
        if (studentId == null) return Optional.empty();
        return findAll().stream()
                .filter(s -> studentId.equalsIgnoreCase(s.getStudentId()))
                .findFirst();
    }

    @Override
    public List<Student> findByHostelId(String hostelId) {
        return findAll().stream()
                .filter(s -> hostelId.equals(s.getHostelId()))
                .toList();
    }

    @Override
    public List<Student> findByHostelIdAndStatus(String hostelId, AccountStatus status) {
        return findAll().stream()
                .filter(s -> hostelId.equals(s.getHostelId()) && s.getStatus() == status)
                .toList();
    }
}
