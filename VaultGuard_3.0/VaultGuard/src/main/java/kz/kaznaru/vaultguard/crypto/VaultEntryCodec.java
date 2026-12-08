package kz.kaznaru.vaultguard.crypto;

import kz.kaznaru.vaultguard.model.VaultEntry;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/** A small length-prefixed binary format; no extra JSON dependency is required. */
public final class VaultEntryCodec {
    private static final int MAX_FIELD_BYTES = 1_000_000;

    private VaultEntryCodec() { }

    public static byte[] encode(VaultEntry entry) throws IOException {
        WipingByteArrayOutputStream buffer = new WipingByteArrayOutputStream();
        try {
            try (DataOutputStream output = new DataOutputStream(buffer)) {
                writeString(output, entry.service());
                writeString(output, entry.website());
                writeString(output, entry.username());
                writeString(output, entry.password());
                writeString(output, entry.notes());
            }
            return buffer.copyAndWipe();
        } finally {
            buffer.wipe();
        }
    }

    public static VaultEntry decode(long id, byte[] data, String createdAt, String updatedAt) throws IOException {
        try (DataInputStream input = new DataInputStream(new ByteArrayInputStream(data))) {
            String service = readString(input);
            String website = readString(input);
            String username = readString(input);
            String password = readString(input);
            String notes = readString(input);
            if (input.available() != 0) {
                throw new IOException("Записьте артық деректер бар.");
            }
            return new VaultEntry(id, service, website, username, password, notes, createdAt, updatedAt);
        }
    }

    private static final class WipingByteArrayOutputStream extends ByteArrayOutputStream {
        byte[] copyAndWipe() {
            byte[] copy = toByteArray();
            wipe();
            return copy;
        }

        void wipe() {
            Arrays.fill(buf, (byte) 0);
            reset();
        }
    }

    private static void writeString(DataOutputStream output, String value) throws IOException {
        byte[] bytes = (value == null ? "" : value).getBytes(StandardCharsets.UTF_8);
        try {
            if (bytes.length > MAX_FIELD_BYTES) {
                throw new IOException("Өріс тым үлкен.");
            }
            output.writeInt(bytes.length);
            output.write(bytes);
        } finally {
            Arrays.fill(bytes, (byte) 0);
        }
    }

    private static String readString(DataInputStream input) throws IOException {
        int length = input.readInt();
        if (length < 0 || length > MAX_FIELD_BYTES || length > input.available()) {
            throw new IOException("Жазба өрісінің өлшемі жарамсыз.");
        }
        byte[] bytes = input.readNBytes(length);
        try {
            return new String(bytes, StandardCharsets.UTF_8);
        } finally {
            Arrays.fill(bytes, (byte) 0);
        }
    }
}
