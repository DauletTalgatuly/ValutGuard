package kz.kaznaru.vaultguard.model;

import java.util.Arrays;

public record EncryptedEntry(long id, byte[] payload, String createdAt, String updatedAt) {
    public EncryptedEntry {
        payload = payload.clone();
    }

    @Override
    public byte[] payload() {
        return payload.clone();
    }

    /** Clears the record's internal ciphertext buffer after it has been processed. */
    public void clear() {
        Arrays.fill(payload, (byte) 0);
    }
}
