package kz.kaznaru.vaultguard.service;

import kz.kaznaru.vaultguard.crypto.CryptoService;
import kz.kaznaru.vaultguard.crypto.VaultSession;
import kz.kaznaru.vaultguard.db.DatabaseManager;
import kz.kaznaru.vaultguard.db.VaultRepository;
import kz.kaznaru.vaultguard.model.EncryptedEntry;
import kz.kaznaru.vaultguard.model.VaultEntry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.nio.file.Files;
import java.util.List;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;

import static org.junit.jupiter.api.Assertions.*;

class VaultServiceTest {
    @TempDir Path tempDir;
    private VaultService service;
    private VaultRepository repository;

    @BeforeEach
    void setUp() throws Exception {
        DatabaseManager database = new DatabaseManager(tempDir.resolve("test-vault.db"));
        database.initialize();
        repository = new VaultRepository(database);
        service = new VaultService(repository, new CryptoService());
    }

    @Test
    void createsVaultSavesEntryAndUnlocksAgain() throws Exception {
        char[] password = "VeryStrongMasterPassword#2026".toCharArray();
        try (VaultSession firstSession = service.createVault(password)) {
            service.saveEntry(firstSession, new VaultEntry(0, "Email", "https://mail.example",
                    "student@example.com", "S3cret!", "main account", "", ""));
        }

        try (VaultSession secondSession = service.unlock(password)) {
            List<VaultEntry> entries = service.getEntries(secondSession);
            assertEquals(1, entries.size());
            assertEquals("Email", entries.getFirst().service());
            assertEquals("S3cret!", entries.getFirst().password());
        }
    }

    @Test
    void wrongMasterPasswordDoesNotUnlockVault() throws Exception {
        try (VaultSession ignored = service.createVault("StrongMasterPassword#2026".toCharArray())) {
            // Vault is initialized.
        }
        assertThrows(GeneralSecurityException.class, () -> service.unlock("WrongPassword#2026".toCharArray()));
    }

    @Test
    void sensitiveFieldsAreNotStoredAsPlaintextInDatabasePayload() throws Exception {
        try (VaultSession session = service.createVault("StrongMasterPassword#2026".toCharArray())) {
            service.saveEntry(session, new VaultEntry(0, "BankingPortal", "https://bank.example",
                    "demo-user", "UniqueSecretValue_2026!", "private note", "", ""));
            EncryptedEntry stored = repository.findAllEntries().getFirst();
            String rawPayload = new String(stored.payload(), StandardCharsets.ISO_8859_1);
            assertFalse(rawPayload.contains("UniqueSecretValue_2026!"));
            assertFalse(rawPayload.contains("demo-user"));
            assertFalse(rawPayload.contains("private note"));
        }
    }

    @Test
    void encryptedBackupCanBeOpenedAsAnIndependentVaultCopy() throws Exception {
        char[] masterPassword = "StrongMasterPassword#2026".toCharArray();
        Path backup = tempDir.resolve("vaultguard-backup.vgb");
        try (VaultSession session = service.createVault(masterPassword)) {
            service.saveEntry(session, new VaultEntry(0, "Mail", "https://mail.example",
                    "student@example.com", "BackupSecret#1", "backup test", "", ""));
            service.createEncryptedBackup(session, backup);
        }

        assertTrue(Files.exists(backup));
        String backupContent = new String(Files.readAllBytes(backup), StandardCharsets.ISO_8859_1);
        assertFalse(backupContent.contains("BackupSecret#1"));
        DatabaseManager backupDatabase = new DatabaseManager(backup);
        backupDatabase.initialize();
        VaultService backupService = new VaultService(new VaultRepository(backupDatabase), new CryptoService());
        try (VaultSession backupSession = backupService.unlock(masterPassword)) {
            assertEquals("BackupSecret#1", backupService.getEntries(backupSession).getFirst().password());
        }
    }

    @Test
    void restoresValidatedBackupIntoExistingVault() throws Exception {
        char[] masterPassword = "RestoreMaster#Password2026".toCharArray();
        Path backup = tempDir.resolve("restore-check.vgb");
        try (VaultSession session = service.createVault(masterPassword)) {
            service.saveEntry(session, new VaultEntry(0, "Original", "", "user", "OriginalSecret#1", "", "", ""));
            service.createEncryptedBackup(session, backup);
            service.saveEntry(session, new VaultEntry(0, "Later", "", "user", "LaterSecret#1", "", "", ""));
            service.restoreEncryptedBackup(session, backup);
            List<VaultEntry> restored = service.getEntries(session);
            assertEquals(1, restored.size());
            assertEquals("Original", restored.getFirst().service());
        }
    }

    @Test
    void deletingEntryRequiresAnUnlockedSession() throws Exception {
        VaultSession session = service.createVault("StrongMasterPassword#2026".toCharArray());
        session.close();
        assertThrows(IllegalStateException.class, () -> service.deleteEntry(session, 1L));
    }

    @Test
    void deletingEntryRemovesItFromVault() throws Exception {
        try (VaultSession session = service.createVault("StrongMasterPassword#2026".toCharArray())) {
            service.saveEntry(session, new VaultEntry(0, "Test", "", "user", "pw", "", "", ""));
            long id = service.getEntries(session).getFirst().id();
            service.deleteEntry(session, id);
            assertTrue(service.getEntries(session).isEmpty());
        }
    }
}
