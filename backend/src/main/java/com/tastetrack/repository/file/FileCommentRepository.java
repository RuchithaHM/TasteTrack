package com.tastetrack.repository.file;

import com.tastetrack.model.Comment;
import com.tastetrack.repository.CommentRepository;

import java.nio.file.Path;
import java.util.List;

public class FileCommentRepository extends FileRepositoryBase<Comment> implements CommentRepository {
    public FileCommentRepository(Path dataDir) {
        super(dataDir.resolve("comments.dat"));
    }

    @Override
    protected String getId(Comment entity) {
        return entity.getId();
    }

    @Override
    protected List<String> serialize(Comment c) {
        return List.of(
                str(c.getId()),
                str(c.getPostId()),
                str(c.getHostelId()),
                str(c.getParentCommentId()),
                str(c.getAuthorStudentRecordId()),
                Boolean.toString(c.isHideDisplayName()),
                str(c.getPublicAuthorLabel()),
                str(c.getBody()),
                Boolean.toString(c.isDeleted()),
                Boolean.toString(c.isReported()),
                str(c.getReportReason()),
                str(c.getReportedByStudentRecordId()),
                Boolean.toString(c.isHiddenByModerator()),
                str(c.getModerationReason()),
                instantStr(c.getCreatedAt()),
                instantStr(c.getUpdatedAt())
        );
    }

    @Override
    protected Comment deserialize(List<String> f) {
        Comment c = new Comment();
        c.setId(f.get(0));
        c.setPostId(f.get(1));
        c.setHostelId(f.get(2));
        c.setParentCommentId(emptyToNull(f.get(3)));
        c.setAuthorStudentRecordId(f.get(4));
        c.setHideDisplayName(Boolean.parseBoolean(f.get(5)));
        c.setPublicAuthorLabel(f.get(6));
        c.setBody(f.get(7));
        c.setDeleted(Boolean.parseBoolean(f.get(8)));
        c.setReported(Boolean.parseBoolean(f.get(9)));
        c.setReportReason(emptyToNull(f.get(10)));
        c.setReportedByStudentRecordId(emptyToNull(f.get(11)));
        c.setHiddenByModerator(Boolean.parseBoolean(f.get(12)));
        c.setModerationReason(emptyToNull(f.get(13)));
        c.setCreatedAt(parseInstant(f.get(14)));
        c.setUpdatedAt(parseInstant(f.get(15)));
        return c;
    }

    @Override
    public List<Comment> findByPostId(String postId) {
        return findAll().stream()
                .filter(c -> postId.equals(c.getPostId()))
                .toList();
    }

    @Override
    public List<Comment> findByHostelId(String hostelId) {
        return findAll().stream()
                .filter(c -> hostelId.equals(c.getHostelId()))
                .toList();
    }

    @Override
    public List<Comment> findByAuthorStudentRecordId(String studentRecordId) {
        return findAll().stream()
                .filter(c -> studentRecordId.equals(c.getAuthorStudentRecordId()))
                .toList();
    }
}
