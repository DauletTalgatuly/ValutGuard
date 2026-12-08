package kz.kaznaru.vaultguard.db;

import java.nio.file.Path;
import java.nio.file.Files;
import java.io.IOException;
import java.nio.file.attribute.PosixFilePermissions;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public final class DatabaseManager {
    private final String jdbcUrl;
    private final Path databasePath;

    public DatabaseManager(Path databasePath) {
        this.databasePath = databasePath.toAbsolutePath().normalize();
        this.jdbcUrl = "jdbc:sqlite:" + this.databasePath;
    }

    /** Creates a consistent SQLite snapshot. Entry payloads remain AES-GCM ciphertext. */
    public void backupTo(Path destination) throws SQLException, IOException {
        Path target = destination.toAbsolutePath().normalize();
        boolean sameFile = target.equals(databasePath);
        if (!sameFile && Files.exists(target) && Files.exists(databasePath)) {
            sameFile = Files.isSameFile(target, databasePath);
        }
        if (sameFile) {
            throw new IllegalArgumentException("Резервтік көшірме бастапқы дерекқордың үстінен жазылмауы керек.");
        }
        Path parent = target.getParent();
        if (parent != null) Files.createDirectories(parent);
        Files.deleteIfExists(target);
        String escapedPath = target.toString().replace("'", "''");
        try (Connection connection = connect(); Statement statement = connection.createStatement()) {
            statement.execute("VACUUM INTO '" + escapedPath + "'");
        }
        try {
            Files.setPosixFilePermissions(target, PosixFilePermissions.fromString("rw-------"));
        } catch (UnsupportedOperationException ignored) {
            // Windows relies on the current user's file ACL.
        }
    }

    /** Replaces vault tables transactionally from a previously validated SQLite snapshot. */
    public void restoreFrom(Path source) throws SQLException, IOException {
        Path input = source.toAbsolutePath().normalize();
        if (!Files.isRegularFile(input)) throw new IOException("Backup file does not exist.");
        if (Files.size(input) == 0) throw new IOException("Backup file is empty.");
        if (Files.exists(databasePath) && Files.isSameFile(input, databasePath)) {
            throw new IllegalArgumentException("Choose a backup file, not the active database.");
        }
        String escapedPath = input.toString().replace("'", "''");
        try (Connection connection = connect(); Statement statement = connection.createStatement()) {
            statement.execute("ATTACH DATABASE '" + escapedPath + "' AS restore_db");
            connection.setAutoCommit(false);
            try {
                statement.executeUpdate("DELETE FROM vault_entries");
                statement.executeUpdate("DELETE FROM vault_meta");
                statement.executeUpdate("INSERT INTO vault_meta SELECT * FROM restore_db.vault_meta");
                statement.executeUpdate("INSERT INTO vault_entries SELECT * FROM restore_db.vault_entries");
                connection.commit();
            } catch (SQLException ex) {
                connection.rollback();
                throw ex;
            } finally {
                try { statement.execute("DETACH DATABASE restore_db"); } catch (SQLException ignored) { }
            }
        }
    }

    public Connection connect() throws SQLException {
        Connection connection = DriverManager.getConnection(jdbcUrl);
        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA foreign_keys = ON");
            statement.execute("PRAGMA busy_timeout = 5000");
        }
        return connection;
    }

    public void initialize() throws SQLException {
        try (Connection connection = connect(); Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA journal_mode = WAL");
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS vault_meta (
                        id INTEGER PRIMARY KEY CHECK (id = 1),
                        salt BLOB NOT NULL,
                        iterations INTEGER NOT NULL,
                        verifier BLOB NOT NULL,
                        created_at TEXT NOT NULL
                    )
                    """);
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS vault_entries (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        payload BLOB NOT NULL,
                        created_at TEXT NOT NULL,
                        updated_at TEXT NOT NULL
                    )
                    """);
            statement.executeUpdate("CREATE INDEX IF NOT EXISTS idx_vault_entries_updated_at " +
                    "ON vault_entries(updated_at DESC)");
        }
    }
}
