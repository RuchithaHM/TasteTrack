package com.tastetrack.repository;

import java.util.List;
import java.util.Optional;

/**
 * Generic repository contract so file-backed storage can be swapped later without touching services.
 */
public interface Repository<T> {
    List<T> findAll();

    Optional<T> findById(String id);

    T save(T entity);

    void saveAll(List<T> entities);

    boolean deleteById(String id);

    long count();
}
