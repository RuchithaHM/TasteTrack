package com.tastetrack.repository.file;

import com.tastetrack.model.AppConfig;
import com.tastetrack.repository.ConfigRepository;

import java.nio.file.Path;
import java.util.List;

public class FileConfigRepository implements ConfigRepository {
    private final AtomicFileStore store;

    public FileConfigRepository(Path dataDir) {
        this.store = new AtomicFileStore(dataDir.resolve("config.dat"));
    }

    @Override
    public synchronized AppConfig load() {
        List<List<String>> rows = store.readAll();
        AppConfig config = new AppConfig();
        if (!rows.isEmpty()) {
            List<String> f = rows.get(0);
            if (f.size() >= 2) {
                config.setLowRatedMealThreshold(Double.parseDouble(f.get(0)));
                config.setMinSampleSizeForMealAlert(Integer.parseInt(f.get(1)));
            }
        }
        return config;
    }

    @Override
    public synchronized void save(AppConfig config) {
        List<String> row = List.of(
                Double.toString(config.getLowRatedMealThreshold()),
                Integer.toString(config.getMinSampleSizeForMealAlert())
        );
        store.writeAll(List.of(row));
    }
}
