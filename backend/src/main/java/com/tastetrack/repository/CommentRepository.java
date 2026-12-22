package com.tastetrack.repository;

import com.tastetrack.model.Comment;
import java.util.List;

public interface CommentRepository extends Repository<Comment> {
    List<Comment> findByPostId(String postId);

    List<Comment> findByHostelId(String hostelId);

    List<Comment> findByAuthorStudentRecordId(String studentRecordId);
}
