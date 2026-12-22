package com.tastetrack.repository;

import com.tastetrack.model.Admin;
import java.util.Optional;

public interface AdminRepository extends Repository<Admin> {
    Optional<Admin> findByUsername(String username);
}
