package com.tastetrack.util;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.OverlappingFileLockException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

/**
 * Prevents multiple running TasteTrack instances from corrupting shared local files.
 */
public class SingleInstanceLock implements AutoCloseable {
    private final Path lockFile;
    private FileChannel channel;
    private FileLock lock;

    public SingleInstanceLock(Path dataDirectory) {
        this.lockFile = dataDirectory.resolve("tastetrack.lock");
    }

    public boolean tryAcquire() {
        try {
            Files.createDirectories(lockFile.getParent());
            channel = FileChannel.open(lockFile,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.WRITE);
            lock = channel.tryLock();
            if (lock == null) {
                close();
                return false;
            }
            return true;
        } catch (IOException | OverlappingFileLockException e) {
            close();
            return false;
        }
    }

    @Override
    public void close() {
        try {
            if (lock != null && lock.isValid()) {
                lock.release();
            }
        } catch (IOException ignored) {
        }
        try {
            if (channel != null && channel.isOpen()) {
                channel.close();
            }
        } catch (IOException ignored) {
        }
    }
}
