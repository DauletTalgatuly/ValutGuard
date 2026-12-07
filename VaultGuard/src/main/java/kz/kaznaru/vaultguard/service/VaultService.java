package kz.kaznaru.vaultguard.service;

import kz.kaznaru.vaultguard.crypto.CryptoService;
import kz.kaznaru.vaultguard.crypto.VaultEntryCodec;
import kz.kaznaru.vaultguard.crypto.VaultSession;
import kz.kaznaru.vaultguard.db.VaultRepository;
import kz.kaznaru.vaultguard.model.EncryptedEntry;
import kz.kaznaru.vaultguard.model.VaultEntry;
import kz.kaznaru.vaultguard.model.VaultMetadata;

import javax.crypto.AEADBadTagException;
import java.io.IOException;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class VaultService {
    private static final byte[] VERIFIER_TEXT = "VAULTGUARD_MASTER_PASSWORD_CHECK_V1".getBytes(java.nio.charset.StandardCharsets.UTF_8);

    private final VaultRepository repository;
    private final CryptoService crypto;

    public VaultService(VaultRepository repository, CryptoService crypto) {
        this.repository = repository;
        this.crypto = crypto;
    }

    public boolean vaultExists() throws SQLException {
        return repository.vaultExists();
    }

    public VaultSession createVault(char[] masterPassword) throws SQLException, GeneralSecurityException {
        if (repository.vaultExists()) throw new IllegalStateException("Қойма бұрыннан бар.");
        if (masterPassword == null || masterPassword.length < 12) {
            throw new IllegalArgumentException("Master-пароль кемінде 12 таңбадан тұруы керек.");
        }

        byte[] salt = crypto.newSalt();
        byte[] key = crypto.deriveKey(masterPassword, salt, CryptoService.PBKDF2_ITERATIONS);
        byte[] verifier = crypto.encrypt(key, VERIFIER_TEXT);
        try {
            repository.insertMetadata(salt, CryptoService.PBKDF2_ITERATIONS, verifier);
            return new VaultSession(key);
        } finally {
            Arrays.fill(key, (byte) 0);
            Arrays.fill(salt, (byte) 0);
            Arrays.fill(verifier, (byte) 0);
        }
    }

    public VaultSession unlock(char[] masterPassword) throws SQLException, GeneralSecurityException {
        VaultMetadata metadata = repository.findMetadata()
                .orElseThrow(() -> new IllegalStateException("Әлі қойма жасалмаған."));
        byte[] salt = metadata.salt();
        byte[] verifier = metadata.verifier();
        byte[] key = crypto.deriveKey(masterPassword, salt, metadata.iterations());
        try {
            byte[] decrypted = crypto.decrypt(key, verifier);
            boolean valid = MessageDigest.isEqual(VERIFIER_TEXT, decrypted);
            Arrays.fill(decrypted, (byte) 0);
            if (!valid) throw new GeneralSecurityException("Master-пароль дұрыс емес.");
            return new VaultSession(key);
        } catch (AEADBadTagException exception) {
            throw new GeneralSecurityException("Master-пароль дұрыс емес.");
        } finally {
            Arrays.fill(key, (byte) 0);
            Arrays.fill(salt, (byte) 0);
            Arrays.fill(verifier, (byte) 0);
        }
    }

    public List<VaultEntry> getEntries(VaultSession session) throws SQLException, GeneralSecurityException, IOException {
        byte[] key = session.copyKey();
        try {
            List<VaultEntry> entries = new ArrayList<>();
            for (EncryptedEntry encrypted : repository.findAllEntries()) {
                byte[] encryptedPayload = encrypted.payload();
                byte[] plaintext = crypto.decrypt(key, encryptedPayload);
                try {
                    entries.add(VaultEntryCodec.decode(encrypted.id(), plaintext,
                            encrypted.createdAt(), encrypted.updatedAt()));
                } finally {
                    Arrays.fill(plaintext, (byte) 0);
                    Arrays.fill(encryptedPayload, (byte) 0);
                }
            }
            return entries;
        } finally {
            Arrays.fill(key, (byte) 0);
        }
    }

    public void saveEntry(VaultSession session, VaultEntry entry) throws SQLException, GeneralSecurityException, IOException {
        byte[] key = session.copyKey();
        byte[] plaintext = VaultEntryCodec.encode(entry);
        byte[] encrypted = null;
        try {
            encrypted = crypto.encrypt(key, plaintext);
            if (entry.id() <= 0) repository.insertEntry(encrypted);
            else repository.updateEntry(entry.id(), encrypted);
        } finally {
            Arrays.fill(key, (byte) 0);
            Arrays.fill(plaintext, (byte) 0);
            if (encrypted != null) Arrays.fill(encrypted, (byte) 0);
        }
    }

    public void deleteEntry(VaultSession session, long id) throws SQLException {
        // Require a live unlocked session before mutating the vault.
        byte[] key = session.copyKey();
        try {
            repository.deleteEntry(id);
        } finally {
            Arrays.fill(key, (byte)  0);
        }
    }
}
