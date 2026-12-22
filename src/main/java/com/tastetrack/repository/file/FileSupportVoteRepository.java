package com.tastetrack.repository.file;

import com.tastetrack.model.SupportVote;
import com.tastetrack.repository.SupportVoteRepository;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

public class FileSupportVoteRepository extends FileRepositoryBase<SupportVote> implements SupportVoteRepository {
    public FileSupportVoteRepository(Path dataDir) {
        super(dataDir.resolve("support_votes.dat"));
    }

    @Override
    protected String getId(SupportVote entity) {
        return entity.getId();
    }

    @Override
    protected List<String> serialize(SupportVote v) {
        return List.of(
                str(v.getId()),
                str(v.getPostId()),
                str(v.getHostelId()),
                str(v.getStudentRecordId()),
                instantStr(v.getCreatedAt())
        );
    }

    @Override
    protected SupportVote deserialize(List<String> f) {
        return new SupportVote(
                f.get(0),
                f.get(1),
                f.get(2),
                f.get(3),
                parseInstant(f.get(4))
        );
    }

    @Override
    public List<SupportVote> findByPostId(String postId) {
        return findAll().stream()
                .filter(v -> postId.equals(v.getPostId()))
                .toList();
    }

    @Override
    public List<SupportVote> findByStudentRecordId(String studentRecordId) {
        return findAll().stream()
                .filter(v -> studentRecordId.equals(v.getStudentRecordId()))
                .toList();
    }

    @Override
    public Optional<SupportVote> findByPostAndStudent(String postId, String studentRecordId) {
        return findAll().stream()
                .filter(v -> postId.equals(v.getPostId()) && studentRecordId.equals(v.getStudentRecordId()))
                .findFirst();
    }
}
