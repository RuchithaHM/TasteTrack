package com.tastetrack.repository.file;

import com.tastetrack.model.AuditActionType;
import com.tastetrack.model.AuditEntry;
import com.tastetrack.model.UserRole;
import com.tastetrack.repository.AuditEntryRepository;

import java.nio.file.Path;
import java.util.List;

public class FileAuditEntryRepository extends FileRepositoryBase<AuditEntry> implements AuditEntryRepository {
    public FileAuditEntryRepository(Path dataDir) {
        super(dataDir.resolve("audit_log.dat"));
    }

    @Override
    protected String getId(AuditEntry entity) {
        return entity.getId();
    }

    @Override
    protected List<String> serialize(AuditEntry a) {
        return List.of(
                str(a.getId()),
                str(a.getHostelId()),
                a.getActionType().name(),
                a.getActorRole() == null ? "" : a.getActorRole().name(),
                str(a.getActorId()),
                str(a.getActorName()),
                str(a.getTargetEntityType()),
                str(a.getTargetEntityId()),
                str(a.getDetails()),
                instantStr(a.getTimestamp())
        );
    }

    @Override
    protected AuditEntry deserialize(List<String> f) {
        AuditEntry a = new AuditEntry();
        a.setId(f.get(0));
        a.setHostelId(emptyToNull(f.get(1)));
        a.setActionType(AuditActionType.valueOf(f.get(2)));
        String roleStr = f.get(3);
        a.setActorRole(roleStr.isEmpty() ? null : UserRole.valueOf(roleStr));
        a.setActorId(emptyToNull(f.get(4)));
        a.setActorName(emptyToNull(f.get(5)));
        a.setTargetEntityType(emptyToNull(f.get(6)));
        a.setTargetEntityId(emptyToNull(f.get(7)));
        a.setDetails(emptyToNull(f.get(8)));
        a.setTimestamp(parseInstant(f.get(9)));
        return a;
    }

    @Override
    public List<AuditEntry> findByHostelId(String hostelId) {
        return findAll().stream()
                .filter(a -> hostelId.equals(a.getHostelId()))
                .toList();
    }
}
