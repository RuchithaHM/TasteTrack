package com.tastetrack.repository.file;

import com.tastetrack.model.Admin;
import com.tastetrack.repository.AdminRepository;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

public class FileAdminRepository extends FileRepositoryBase<Admin> implements AdminRepository {
    public FileAdminRepository(Path dataDir) {
        super(dataDir.resolve("admins.dat"));
    }

    @Override
    protected String getId(Admin entity) {
        return entity.getId();
    }

    @Override
    protected List<String> serialize(Admin a) {
        return List.of(
                str(a.getId()),
                str(a.getUsername()),
                str(a.getFullName()),
                str(a.getHostelId()),
                str(a.getPasswordSalt()),
                str(a.getPasswordHash()),
                instantStr(a.getCreatedAt())
        );
    }

    @Override
    protected Admin deserialize(List<String> f) {
        Admin a = new Admin();
        a.setId(f.get(0));
        a.setUsername(f.get(1));
        a.setFullName(f.get(2));
        a.setHostelId(f.get(3));
        a.setPasswordSalt(f.get(4));
        a.setPasswordHash(f.get(5));
        a.setCreatedAt(parseInstant(f.get(6)));
        return a;
    }

    @Override
    public Optional<Admin> findByUsername(String username) {
        if (username == null) return Optional.empty();
        return findAll().stream()
                .filter(a -> username.equalsIgnoreCase(a.getUsername()))
                .findFirst();
    }
}
