package com.tastetrack.repository;

import com.tastetrack.model.AdminResponse;
import java.util.List;

public interface AdminResponseRepository extends Repository<AdminResponse> {
    List<AdminResponse> findByPostId(String postId);

    List<AdminResponse> findByHostelId(String hostelId);
}
