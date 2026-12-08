package kz.kaznaru.vaultguard.model;

/** Plaintext entry model. Instances exist only while the vault is unlocked. */
public record VaultEntry(
        long id,
        String service,
        String website,
        String username,
        String password,
        String notes,
        String createdAt,
        String updatedAt
) {
    public VaultEntry {
        service = safe(service);
        website = safe(website);
        username = safe(username);
        password = safe(password);
        notes = safe(notes);
        createdAt = safe(createdAt);
        updatedAt = safe(updatedAt);
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }

    public VaultEntry withId(long newId, String created, String updated) {
        return new VaultEntry(newId, service, website, username, password, notes, created, updated);
    }
}
