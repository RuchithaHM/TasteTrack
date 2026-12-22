package com.tastetrack.util;

import java.util.UUID;

/**
 * Generates stable unique IDs with readable domain prefixes.
 */
public final class IdGenerator {
    private IdGenerator() {
    }

    public static String nextId(String prefix) {
        String raw = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        return prefix + "_" + raw;
    }
}
