package com.tastetrack.util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/**
 * Creates timestamped snapshots of local data files and supports safe recovery.
 */
public class BackupManager {
    private static final DateTimeFormatter BACKUP_DIR_FORMAT =
            DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSS").withZone(ZoneId.systemDefault());

    private final Path dataDir;
    private final Path backupsDir;

    public BackupManager(Path dataDir) {
        this.dataDir = dataDir;
        this.backupsDir = dataDir.resolve("backups");
    }

    public synchronized Path createBackup() {
        try {
            Files.createDirectories(backupsDir);
            String folderName = "backup-" + BACKUP_DIR_FORMAT.format(Instant.now());
            Path snapshotDir = backupsDir.resolve(folderName);
            Files.createDirectories(snapshotDir);

            try (Stream<Path> files = Files.list(dataDir)) {
                for (Path file : files.toList()) {
                    if (Files.isRegularFile(file) && file.getFileName().toString().endsWith(".dat")) {
                        Files.copy(file, snapshotDir.resolve(file.getFileName()), StandardCopyOption.REPLACE_EXISTING);
                    }
                }
            }
            return snapshotDir;
        } catch (IOException e) {
            throw new AppException("Failed to create local backup: " + e.getMessage(), e);
        }
    }

    public synchronized List<Path> listBackups() {
        if (!Files.exists(backupsDir)) {
            return List.of();
        }
        try (Stream<Path> dirs = Files.list(backupsDir)) {
            return dirs.filter(Files::isDirectory)
                    .sorted(Comparator.comparing((Path p) -> p.getFileName().toString()).reversed())
                    .toList();
        } catch (IOException e) {
            throw new AppException("Failed to list backups: " + e.getMessage(), e);
        }
    }

    public synchronized void restoreBackup(Path snapshotDir) {
        if (snapshotDir == null || !Files.isDirectory(snapshotDir)) {
            throw new AppException("Selected backup folder does not exist.");
        }
        // Save a pre-restore safety backup before overwriting current data
        createBackup();
        try (Stream<Path> files = Files.list(snapshotDir)) {
            for (Path backupFile : files.toList()) {
                if (Files.isRegularFile(backupFile) && backupFile.getFileName().toString().endsWith(".dat")) {
                    Path target = dataDir.resolve(backupFile.getFileName());
                    Path temp = dataDir.resolve(backupFile.getFileName() + ".restore.tmp");
                    Files.copy(backupFile, temp, StandardCopyOption.REPLACE_EXISTING);
                    try {
                        Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
                    } catch (IOException atomicUnsupported) {
                        Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
                    }
                }
            }
        } catch (IOException e) {
            throw new AppException("Failed to restore backup: " + e.getMessage(), e);
        }
    }
}
