package com.tastetrack.repository.file;

import com.tastetrack.model.AdminResponse;
import com.tastetrack.model.ComplaintStatus;
import com.tastetrack.repository.AdminResponseRepository;

import java.nio.file.Path;
import java.util.List;

public class FileAdminResponseRepository extends FileRepositoryBase<AdminResponse> implements AdminResponseRepository {
    public FileAdminResponseRepository(Path dataDir) {
        super(dataDir.resolve("admin_responses.dat"));
    }

    @Override
    protected String getId(AdminResponse entity) {
        return entity.getId();
    }

    @Override
    protected List<String> serialize(AdminResponse r) {
        return List.of(
                str(r.getId()),
                str(r.getPostId()),
                str(r.getHostelId()),
                str(r.getAdminId()),
                str(r.getAdminName()),
                r.getResultingStatus().name(),
                str(r.getMessage()),
                instantStr(r.getCreatedAt())
        );
    }

    @Override
    protected AdminResponse deserialize(List<String> f) {
        AdminResponse r = new AdminResponse();
        r.setId(f.get(0));
        r.setPostId(f.get(1));
        r.setHostelId(f.get(2));
        r.setAdminId(f.get(3));
        r.setAdminName(f.get(4));
        r.setResultingStatus(ComplaintStatus.valueOf(f.get(5)));
        r.setMessage(f.get(6));
        r.setCreatedAt(parseInstant(f.get(7)));
        return r;
    }

    @Override
    public List<AdminResponse> findByPostId(String postId) {
        return findAll().stream()
                .filter(r -> postId.equals(r.getPostId()))
                .toList();
    }

    @Override
    public List<AdminResponse> findByHostelId(String hostelId) {
        return findAll().stream()
                .filter(r -> hostelId.equals(r.getHostelId()))
                .toList();
    }
}
