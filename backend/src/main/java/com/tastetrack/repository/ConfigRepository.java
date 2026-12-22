package com.tastetrack.repository;

import com.tastetrack.model.AppConfig;

public interface ConfigRepository {
    AppConfig load();

    void save(AppConfig config);
}
