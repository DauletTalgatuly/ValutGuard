package kz.kaznaru.vaultguard.app;

import kz.kaznaru.vaultguard.crypto.CryptoService;
import kz.kaznaru.vaultguard.crypto.VaultSession;
import kz.kaznaru.vaultguard.db.DatabaseManager;
import kz.kaznaru.vaultguard.db.VaultRepository;
import kz.kaznaru.vaultguard.service.VaultService;
import kz.kaznaru.vaultguard.ui.MainFrame;
import kz.kaznaru.vaultguard.ui.UiStyle;
import kz.kaznaru.vaultguard.ui.UnlockDialog;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import java.nio.file.Files;
import java.nio.file.Path;

public final class App {
    private final VaultService vaultService;

    private App(VaultService vaultService) {
        this.vaultService = vaultService;
    }

    public static void main(String[] args) {
        UiStyle.apply();
        try {
            Path appDirectory = Path.of(System.getProperty("user.home"), ".vaultguard");
            Files.createDirectories(appDirectory);
            // Keep the local vault directory private on POSIX systems.
            try {
                Files.setPosixFilePermissions(appDirectory,
                        java.nio.file.attribute.PosixFilePermissions.fromString("rwx------"));
            } catch (UnsupportedOperationException ignored) {
                // Windows uses the current user's directory ACL instead.
            }
            DatabaseManager database = new DatabaseManager(appDirectory.resolve("vault.db"));
            database.initialize();
            VaultRepository repository = new VaultRepository(database);
            VaultService service = new VaultService(repository, new CryptoService());
            App app = new App(service);
            SwingUtilities.invokeLater(app::showUnlock);
        } catch (Exception exception) {
            SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(null,
                    "Бағдарламаны іске қосу мүмкін болмады: " + exception.getMessage(),
                    "VaultGuard", JOptionPane.ERROR_MESSAGE));
        }
    }

    private void showUnlock() {
        try {
            boolean exists = vaultService.vaultExists();
            UnlockDialog dialog = new UnlockDialog(vaultService, exists, this::showMain);
            dialog.setVisible(true);
        } catch (Exception exception) {
            JOptionPane.showMessageDialog(null, "Қойма күйін тексеру қатесі: " + exception.getMessage(),
                    "VaultGuard", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void showMain(VaultSession session) {
        MainFrame frame = new MainFrame(vaultService, session, this::showUnlock);
        frame.setVisible(true);
    }
}
