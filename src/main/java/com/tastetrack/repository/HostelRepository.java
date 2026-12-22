package com.tastetrack.repository;

import com.tastetrack.model.Hostel;
import java.util.Optional;

public interface HostelRepository extends Repository<Hostel> {
    Optional<Hostel> findByCode(String code);
}
