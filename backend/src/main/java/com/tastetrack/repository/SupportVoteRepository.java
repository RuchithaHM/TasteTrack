package com.tastetrack.repository;

import com.tastetrack.model.SupportVote;
import java.util.List;
import java.util.Optional;

public interface SupportVoteRepository extends Repository<SupportVote> {
    List<SupportVote> findByPostId(String postId);

    List<SupportVote> findByStudentRecordId(String studentRecordId);

    Optional<SupportVote> findByPostAndStudent(String postId, String studentRecordId);
}
