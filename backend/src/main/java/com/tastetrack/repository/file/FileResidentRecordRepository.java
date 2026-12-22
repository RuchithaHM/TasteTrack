package com.tastetrack.repository.file;

import com.tastetrack.model.ResidentRecord;
import com.tastetrack.repository.ResidentRecordRepository;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

public class FileResidentRecordRepository extends FileRepositoryBase<ResidentRecord> implements ResidentRecordRepository {
    public FileResidentRecordRepository(Path dataDir) {
        super(dataDir.resolve("residents.dat"));
    }

    @Override
    protected String getId(ResidentRecord entity) {
        return entity.getId();
    }

    @Override
    protected List<String> serialize(ResidentRecord r) {
        return List.of(
                str(r.getId()),
                str(r.getStudentId()),
                str(r.getFullName()),
                str(r.getHostelId()),
                str(r.getRoomNumber()),
                Boolean.toString(r.isActiveResident()),
                instantStr(r.getUpdatedAt())
        );
    }

    @Override
    protected ResidentRecord deserialize(List<String> f) {
        ResidentRecord r = new ResidentRecord();
        r.setId(f.get(0));
        r.setStudentId(f.get(1));
        r.setFullName(f.get(2));
        r.setHostelId(f.get(3));
        r.setRoomNumber(f.get(4));
        r.setActiveResident(Boolean.parseBoolean(f.get(5)));
        r.setUpdatedAt(parseInstant(f.get(6)));
        return r;
    }

    @Override
    public Optional<ResidentRecord> findByStudentId(String studentId) {
        if (studentId == null) return Optional.empty();
        return findAll().stream()
                .filter(r -> studentId.equalsIgnoreCase(r.getStudentId()))
                .findFirst();
    }

    @Override
    public List<ResidentRecord> findByHostelId(String hostelId) {
        return findAll().stream()
                .filter(r -> hostelId.equals(r.getHostelId()))
                .toList();
    }
}
