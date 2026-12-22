package com.tastetrack.repository.file;

import com.tastetrack.model.Hostel;
import com.tastetrack.repository.HostelRepository;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

public class FileHostelRepository extends FileRepositoryBase<Hostel> implements HostelRepository {
    public FileHostelRepository(Path dataDir) {
        super(dataDir.resolve("hostels.dat"));
    }

    @Override
    protected String getId(Hostel entity) {
        return entity.getId();
    }

    @Override
    protected List<String> serialize(Hostel h) {
        return List.of(str(h.getId()), str(h.getCode()), str(h.getName()), str(h.getLocation()));
    }

    @Override
    protected Hostel deserialize(List<String> f) {
        return new Hostel(f.get(0), f.get(1), f.get(2), f.get(3));
    }

    @Override
    public Optional<Hostel> findByCode(String code) {
        if (code == null) return Optional.empty();
        return findAll().stream()
                .filter(h -> code.equalsIgnoreCase(h.getCode()))
                .findFirst();
    }
}
