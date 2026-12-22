package com.tastetrack.repository.file;

import com.tastetrack.repository.Repository;

import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Thread-safe file-backed repository base using AtomicFileStore and length-prefixed serialization.
 */
public abstract class FileRepositoryBase<T> implements Repository<T> {
    private final AtomicFileStore store;
    private final Map<String, T> cache = new LinkedHashMap<>();
    private boolean loaded = false;

    protected FileRepositoryBase(Path filePath) {
        this.store = new AtomicFileStore(filePath);
    }

    protected abstract String getId(T entity);

    protected abstract List<String> serialize(T entity);

    protected abstract T deserialize(List<String> fields);

    private synchronized void ensureLoaded() {
        if (loaded) {
            return;
        }
        cache.clear();
        List<List<String>> rows = store.readAll();
        for (List<String> row : rows) {
            T item = deserialize(row);
            cache.put(getId(item), item);
        }
        loaded = true;
    }

    private synchronized void persist() {
        List<List<String>> rows = new ArrayList<>(cache.size());
        for (T entity : cache.values()) {
            rows.add(serialize(entity));
        }
        store.writeAll(rows);
    }

    public synchronized void reloadFromDisk() {
        loaded = false;
        ensureLoaded();
    }

    @Override
    public synchronized List<T> findAll() {
        ensureLoaded();
        return new ArrayList<>(cache.values());
    }

    @Override
    public synchronized Optional<T> findById(String id) {
        if (id == null) {
            return Optional.empty();
        }
        ensureLoaded();
        return Optional.ofNullable(cache.get(id));
    }

    @Override
    public synchronized T save(T entity) {
        ensureLoaded();
        cache.put(getId(entity), entity);
        persist();
        return entity;
    }

    @Override
    public synchronized void saveAll(List<T> entities) {
        ensureLoaded();
        for (T entity : entities) {
            cache.put(getId(entity), entity);
        }
        persist();
    }

    @Override
    public synchronized boolean deleteById(String id) {
        if (id == null) {
            return false;
        }
        ensureLoaded();
        boolean removed = cache.remove(id) != null;
        if (removed) {
            persist();
        }
        return removed;
    }

    @Override
    public synchronized long count() {
        ensureLoaded();
        return cache.size();
    }

    protected static String str(String val) {
        return val == null ? "" : val;
    }

    protected static String emptyToNull(String val) {
        return (val == null || val.isEmpty()) ? null : val;
    }

    protected static String instantStr(Instant instant) {
        return instant == null ? "" : instant.toString();
    }

    protected static Instant parseInstant(String val) {
        return (val == null || val.isEmpty()) ? null : Instant.parse(val);
    }

    protected static String dateStr(LocalDate date) {
        return date == null ? "" : date.toString();
    }

    protected static LocalDate parseDate(String val) {
        return (val == null || val.isEmpty()) ? null : LocalDate.parse(val);
    }
}
