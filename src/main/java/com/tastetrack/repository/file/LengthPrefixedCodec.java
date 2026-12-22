package com.tastetrack.repository.file;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Binary UTF-8 length-prefixed record codec.
 * Stores each record as [magic/version header][recordCount][fieldCount][len+utf8 bytes...]
 * so commas, quotes, newlines, and arbitrary Unicode characters never corrupt persisted records.
 */
public final class LengthPrefixedCodec {
    private static final int MAGIC = 0x5454524B; // "TTRK"
    private static final int FORMAT_VERSION = 1;

    private LengthPrefixedCodec() {
    }

    public static byte[] encodeRecords(List<List<String>> records) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(baos)) {
            out.writeInt(MAGIC);
            out.writeInt(FORMAT_VERSION);
            out.writeInt(records.size());
            for (List<String> fields : records) {
                out.writeInt(fields.size());
                for (String field : fields) {
                    if (field == null) {
                        out.writeInt(-1);
                    } else {
                        byte[] utf8 = field.getBytes(StandardCharsets.UTF_8);
                        out.writeInt(utf8.length);
                        out.write(utf8);
                    }
                }
            }
        }
        return baos.toByteArray();
    }

    public static List<List<String>> decodeRecords(byte[] data) throws IOException {
        if (data == null || data.length == 0) {
            return List.of();
        }
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(data))) {
            int magic = in.readInt();
            if (magic != MAGIC) {
                throw new IOException("Corrupt data file header (invalid magic).");
            }
            int version = in.readInt();
            if (version != FORMAT_VERSION) {
                throw new IOException("Unsupported data format version: " + version);
            }
            int recordCount = in.readInt();
            if (recordCount < 0 || recordCount > 1_000_000) {
                throw new IOException("Invalid record count: " + recordCount);
            }
            List<List<String>> records = new ArrayList<>(recordCount);
            for (int r = 0; r < recordCount; r++) {
                int fieldCount = in.readInt();
                if (fieldCount < 0 || fieldCount > 500) {
                    throw new IOException("Invalid field count: " + fieldCount);
                }
                List<String> fields = new ArrayList<>(fieldCount);
                for (int f = 0; f < fieldCount; f++) {
                    int len = in.readInt();
                    if (len == -1) {
                        fields.add(null);
                    } else if (len < 0 || len > 10_000_000) {
                        throw new IOException("Invalid field length: " + len);
                    } else {
                        byte[] buf = in.readNBytes(len);
                        if (buf.length != len) {
                            throw new EOFException("Unexpected EOF while reading length-prefixed field.");
                        }
                        fields.add(new String(buf, StandardCharsets.UTF_8));
                    }
                }
                records.add(fields);
            }
            return records;
        }
    }
}
