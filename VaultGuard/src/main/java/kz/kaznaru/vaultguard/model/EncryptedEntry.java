package kz.kaznaru.vaultguard.model;

public record EncryptedEntry(long id, byte[] payload, String createdAt, String updatedAt) {
    public EncryptedEntry {
        payload = payload.clone();
    }

    @Override
    public byte[] payload() {
        return payload.clone();
    }
}
