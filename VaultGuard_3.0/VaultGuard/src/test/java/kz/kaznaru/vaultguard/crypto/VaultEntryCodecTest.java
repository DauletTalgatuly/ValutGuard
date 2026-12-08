package kz.kaznaru.vaultguard.crypto;

import kz.kaznaru.vaultguard.model.VaultEntry;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class VaultEntryCodecTest {
    @Test
    void encodesAndDecodesAllSensitiveFields() throws Exception {
        VaultEntry source = new VaultEntry(42, "Email", "https://example.com", "student@example.com",
                "StrongPassword!", "private note", "created", "updated");
        VaultEntry result = VaultEntryCodec.decode(source.id(), VaultEntryCodec.encode(source),
                source.createdAt(), source.updatedAt());
        assertEquals(source, result);
    }

    @Test
    void rejectsTruncatedPayload() {
        assertThrows(java.io.IOException.class,
                () -> VaultEntryCodec.decode(1, new byte[]{0, 0, 0, 8, 65}, "", ""));
    }

    @Test
    void rejectsUnexpectedTrailingData() throws Exception {
        byte[] valid = VaultEntryCodec.encode(new VaultEntry(1, "A", "", "", "p", "", "", ""));
        byte[] malformed = java.util.Arrays.copyOf(valid, valid.length + 1);
        assertThrows(java.io.IOException.class, () -> VaultEntryCodec.decode(1, malformed, "", ""));
    }
}
