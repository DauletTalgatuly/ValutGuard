package kz.kaznaru.vaultguard.app;

import kz.kaznaru.vaultguard.crypto.CryptoService;
import kz.kaznaru.vaultguard.crypto.VaultSession;
import kz.kaznaru.vaultguard.db.DatabaseManager;
import kz.kaznaru.vaultguard.db.VaultRepository;
import kz.kaznaru.vaultguard.model.VaultEntry;
import kz.kaznaru.vaultguard.service.VaultService;
import kz.kaznaru.vaultguard.util.PasswordGenerator;
import kz.kaznaru.vaultguard.util.PasswordStrength;

import java.io.Console;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.Scanner;

/** Optional terminal interface; can be used when a GUI is unavailable or a console workflow is required. */
public final class ConsoleApp {
    private final Scanner scanner = new Scanner(System.in);
    private final Console console = System.console();
    private final VaultService vaultService;

    private ConsoleApp(VaultService vaultService) {
        this.vaultService = vaultService;
    }

    public static void main(String[] args) {
        try {
            Path appDirectory = Path.of(System.getProperty("user.home"), ".vaultguard");
            Files.createDirectories(appDirectory);
            try {
                Files.setPosixFilePermissions(appDirectory,
                        java.nio.file.attribute.PosixFilePermissions.fromString("rwx------"));
            } catch (UnsupportedOperationException ignored) {
                // Windows uses the current user's directory ACL.
            }
            DatabaseManager database = new DatabaseManager(appDirectory.resolve("vault.db"));
            database.initialize();
            VaultService service = new VaultService(new VaultRepository(database), new CryptoService());
            new ConsoleApp(service).run();
        } catch (Exception exception) {
            System.err.println("VaultGuard іске қосылмады: " + safeMessage(exception));
        }
    }

    private void run() throws Exception {
        System.out.println("\n========================================");
        System.out.println("            VAULTGUARD CLI");
        System.out.println("      AES-256-GCM PASSWORD MANAGER");
        System.out.println("========================================\n");
        while (true) {
            VaultSession session = authenticate();
            if (session == null) return;
            try (session) {
                boolean lock = manageVault(session);
                if (!lock) return;
            }
            System.out.println("\nҚойма құлыпталды. Сессия кілті тазартылды.\n");
        }
    }

    private VaultSession authenticate() throws Exception {
        while (true) {
            boolean exists = vaultService.vaultExists();
            System.out.println(exists ? "[1] Қойманы ашу   [0] Шығу" : "Жаңа қойма жасалады.");
            if (exists && "0".equals(readLine("Таңдау: ").trim())) return null;
            char[] master = readSecret("Master-пароль: ");
            char[] confirmation = new char[0];
            try {
                if (!exists) {
                    if (master.length < 12) {
                        System.out.println("Қате: master-пароль кемінде 12 таңба болуы керек.\n");
                        continue;
                    }
                    confirmation = readSecret("Master-парольді қайталаңыз: ");
                    if (!Arrays.equals(master, confirmation)) {
                        System.out.println("Парольдер бірдей емес.\n");
                        continue;
                    }
                    return vaultService.createVault(master);
                }
                return vaultService.unlock(master);
            } catch (Exception exception) {
                System.out.println("Қойманы ашу қатесі: " + safeMessage(exception) + "\n");
            } finally {
                Arrays.fill(master, '\0');
                Arrays.fill(confirmation, '\0');
            }
        }
    }

    /** Returns true when the user chose to lock and return to the authentication screen. */
    private boolean manageVault(VaultSession session) throws Exception {
        while (true) {
            System.out.println("\n--------------- VAULT MENU ---------------");
            System.out.println("1. Аккаунттарды көрсету");
            System.out.println("2. Жаңа аккаунт қосу");
            System.out.println("3. Аккаунтты өзгерту");
            System.out.println("4. Аккаунтты жою");
            System.out.println("5. Қауіпсіз пароль генерациялау");
            System.out.println("6. Қауіпсіздік есебі");
            System.out.println("7. Шифрланған backup жасау");
            System.out.println("8. Іздеу");
            System.out.println("9. Қойманы құлыптау");
            System.out.println("0. Бағдарламадан шығу");
            String choice = readLine("Әрекет: ").trim();
            switch (choice) {
                case "1" -> listEntries(session, "");
                case "2" -> addEntry(session);
                case "3" -> editEntry(session);
                case "4" -> deleteEntry(session);
                case "5" -> generatePassword();
                case "6" -> securityReport(session);
                case "7" -> createBackup(session);
                case "8" -> listEntries(session, readLine("Іздеу сөзі: ").trim().toLowerCase());
                case "9" -> { return true; }
                case "0" -> { return false; }
                default -> System.out.println("Мәзірден 0–9 аралығындағы нұсқаны таңдаңыз.");
            }
        }
    }

    private void listEntries(VaultSession session, String query) throws Exception {
        List<VaultEntry> entries = vaultService.getEntries(session);
        int shown = 0;
        System.out.println("\nID | ҚЫЗМЕТ | САЙТ | ЛОГИН | ПАРОЛЬ САПАСЫ");
        System.out.println("---------------------------------------------------------------");
        for (VaultEntry entry : entries) {
            String searchable = (entry.service() + " " + entry.website() + " " + entry.username()).toLowerCase();
            if (!searchable.contains(query)) continue;
            System.out.printf("%d | %s | %s | %s | %s%n", entry.id(), entry.service(),
                    entry.website().isBlank() ? "—" : entry.website(),
                    entry.username().isBlank() ? "—" : entry.username(),
                    PasswordStrength.assess(entry.password()).label());
            shown++;
        }
        if (shown == 0) System.out.println("Сәйкес жазба табылмады.");
        else System.out.println("\nКөрсетілген жазба саны: " + shown);
    }

    private void addEntry(VaultSession session) throws Exception {
        String service = readLine("Қызмет атауы: ").trim();
        String website = readLine("Сайт URL: ").trim();
        String username = readLine("Логин / Email: ").trim();
        char[] secret = readSecret("Пароль (бос қалдырмаңыз): ");
        try {
            if (service.isBlank() || secret.length == 0) {
                System.out.println("Қызмет атауы мен пароль міндетті.");
                return;
            }
            String notes = readLine("Ескертпе: ").trim();
            VaultEntry entry = new VaultEntry(0, service, website, username, new String(secret), notes, "", "");
            vaultService.saveEntry(session, entry);
            System.out.println("Аккаунт шифрланып сақталды.");
        } finally {
            Arrays.fill(secret, '\0');
        }
    }

    private void editEntry(VaultSession session) throws Exception {
        VaultEntry existing = findById(session, readLong("Өзгертілетін жазба ID: "));
        if (existing == null) { System.out.println("Жазба табылмады."); return; }
        System.out.println("Өрісті өзгертпеу үшін Enter басыңыз.");
        String service = readOrKeep("Қызмет атауы", existing.service());
        String website = readOrKeep("Сайт URL", existing.website());
        String username = readOrKeep("Логин / Email", existing.username());
        char[] secret = readSecret("Жаңа пароль (өзгермесе Enter): ");
        String password = secret.length == 0 ? existing.password() : new String(secret);
        Arrays.fill(secret, '\0');
        String notes = readOrKeep("Ескертпе", existing.notes());
        vaultService.saveEntry(session, new VaultEntry(existing.id(), service, website, username,
                password, notes, existing.createdAt(), existing.updatedAt()));
        System.out.println("Жазба жаңартылды.");
    }

    private void deleteEntry(VaultSession session) throws Exception {
        long id = readLong("Жойылатын жазба ID: ");
        VaultEntry entry = findById(session, id);
        if (entry == null) { System.out.println("Жазба табылмады."); return; }
        if ("ИӘ".equalsIgnoreCase(readLine("" + entry.service() + " жазбасын жоясыз ба? ИӘ деп жазыңыз: ").trim())) {
            vaultService.deleteEntry(session, id);
            System.out.println("Жазба жойылды.");
        } else {
            System.out.println("Жою тоқтатылды.");
        }
    }

    private void generatePassword() {
        int length;
        try { length = Integer.parseInt(readLine("Пароль ұзындығы (12–128): ").trim()); }
        catch (NumberFormatException exception) { System.out.println("Сан енгізіңіз."); return; }
        try {
            String password = PasswordGenerator.generate(length);
            System.out.println("Жаңа пароль: " + password);
            System.out.println("Сапасы: " + PasswordStrength.assess(password).label());
        } catch (IllegalArgumentException exception) {
            System.out.println(exception.getMessage());
        }
    }

    private void securityReport(VaultSession session) throws Exception {
        int strong = 0, medium = 0, weak = 0;
        for (VaultEntry entry : vaultService.getEntries(session)) {
            switch (PasswordStrength.assess(entry.password()).level()) {
                case STRONG -> strong++;
                case MEDIUM -> medium++;
                case WEAK -> weak++;
            }
        }
        System.out.printf("\nҚауіпсіздік есебі: күшті — %d, орташа — %d, әлсіз — %d%n", strong, medium, weak);
        System.out.println("Ескерту: бағалау жергілікті эвристикаға негізделген, breach дерекқорымен салыстырмайды.");
    }

    private void createBackup(VaultSession session) {
        String defaultName = "vaultguard-backup-" + LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmm")) + ".vgb";
        String enteredPath = readLine("Backup файл жолы [" + defaultName + "]: ").trim();
        Path path = Path.of(enteredPath.isBlank() ? defaultName : enteredPath);
        try {
            if (Files.exists(path) && !"ИӘ".equalsIgnoreCase(
                    readLine("Файл бар. Үстінен жазу үшін ИӘ деп жазыңыз: ").trim())) {
                System.out.println("Backup жасалмады.");
                return;
            }
            vaultService.createEncryptedBackup(session, path);
            System.out.println("Шифрланған backup сақталды: " + path.toAbsolutePath());
        } catch (Exception exception) {
            System.out.println("Backup қатесі: " + safeMessage(exception));
        }
    }

    private String lastInput = "";

    private VaultEntry findById(VaultSession session, long id) throws Exception {
        return vaultService.getEntries(session).stream().filter(entry -> entry.id() == id).findFirst().orElse(null);
    }

    private String readOrKeep(String label, String current) {
        String value = readLine(label + " [қазіргі: " + current + "]: ");
        return value.isBlank() ? current : value.trim();
    }

    private long readLong(String prompt) {
        try { return Long.parseLong(readLine(prompt).trim()); }
        catch (NumberFormatException exception) { return -1; }
    }

    private String readLine(String prompt) {
        if (console != null) return console.readLine("%s", prompt);
        System.out.print(prompt);
        lastInput = scanner.nextLine();
        return lastInput;
    }

    private char[] readSecret(String prompt) {
        if (console != null) {
            char[] value = console.readPassword("%s", prompt);
            return value == null ? new char[0] : value;
        }
        return readLine(prompt).toCharArray();
    }

    private static String safeMessage(Exception exception) {
        return exception.getMessage() == null ? exception.getClass().getSimpleName() : exception.getMessage();
    }
}
