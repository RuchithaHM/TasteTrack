package com.tastetrack.repository;

import com.tastetrack.model.AuditEntry;
import java.util.List;

public interface AuditEntryRepository extends Repository<AuditEntry> {
    List<AuditEntry> findByHostelId(String hostelId);
}
