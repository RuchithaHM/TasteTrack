package com.tastetrack.repository.file;

import com.tastetrack.util.AppException;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.List;

/**
 * Atomic file store using length-prefixed UTF-8 binary encoding, temp-file staging,
 * atomic move replacement, and .bak fallback recovery.
 */
public class AtomicFileStore {
    private final Path dataFile;
    private final Path backupFile;

    public AtomicFileStore(Path dataFile) {
        this.dataFile = dataFile;
        this.backupFile = dataFile.resolveSibling(dataFile.getFileName().toString() + ".bak");
    }

    public synchronized List<List<String>> readAll() {
        try {
            Files.createDirectories(dataFile.getParent());
            if (!Files.exists(dataFile)) {
                if (Files.exists(backupFile)) {
                    byte[] bakBytes = Files.readAllBytes(backupFile);
                    return LengthPrefixedCodec.decodeRecords(bakBytes);
                }
                return List.of();
            }
            byte[] bytes = Files.readAllBytes(dataFile);
            return LengthPrefixedCodec.decodeRecords(bytes);
        } catch (IOException primaryError) {
            if (Files.exists(backupFile)) {
                try {
                    byte[] bakBytes = Files.readAllBytes(backupFile);
                    return LengthPrefixedCodec.decodeRecords(bakBytes);
                } catch (IOException backupError) {
                    throw new AppException("Data file and backup are unreadable for "
                            + dataFile.getFileName() + ": " + backupError.getMessage(), backupError);
                }
            }
            throw new AppException("Failed to read data file " + dataFile.getFileName()
                    + ": " + primaryError.getMessage(), primaryError);
        }
    }

    public synchronized void writeAll(List<List<String>> records) {
        try {
            Files.createDirectories(dataFile.getParent());
            byte[] encoded = LengthPrefixedCodec.encodeRecords(records);

            if (Files.exists(dataFile)) {
                Files.copy(dataFile, backupFile, StandardCopyOption.REPLACE_EXISTING);
            }

            Path tempFile = dataFile.resolveSibling(dataFile.getFileName().toString() + ".tmp");
            Files.write(tempFile, encoded,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.TRUNCATE_EXISTING,
                    StandardOpenOption.WRITE);

            try {
                Files.move(tempFile, dataFile,
                        StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tempFile, dataFile, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new AppException("Failed to persist data file " + dataFile.getFileName()
                    + ": " + e.getMessage(), e);
        }
    }
}
