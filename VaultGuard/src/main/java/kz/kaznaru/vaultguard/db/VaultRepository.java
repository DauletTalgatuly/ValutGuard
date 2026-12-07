package kz.kaznaru.vaultguard.db;

import kz.kaznaru.vaultguard.model.EncryptedEntry;
import kz.kaznaru.vaultguard.model.VaultMetadata;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class VaultRepository {
    private final DatabaseManager database;

    public VaultRepository(DatabaseManager database) {
        this.database = database;
    }

    public boolean vaultExists() throws SQLException {
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement("SELECT 1 FROM vault_meta WHERE id = 1");
             ResultSet result = statement.executeQuery()) {
            return result.next();
        }
    }

    public Optional<VaultMetadata> findMetadata() throws SQLException {
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT salt, iterations, verifier FROM vault_meta WHERE id = 1");
             ResultSet result = statement.executeQuery()) {
            if (!result.next()) return Optional.empty();
            return Optional.of(new VaultMetadata(result.getBytes("salt"), result.getInt("iterations"),
                    result.getBytes("verifier")));
        }
    }

    public void insertMetadata(byte[] salt, int iterations, byte[] verifier) throws SQLException {
        String sql = "INSERT INTO vault_meta(id, salt, iterations, verifier, created_at) VALUES(1, ?, ?, ?, ?)";
        try (Connection connection = database.connect(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setBytes(1, salt);
            statement.setInt(2, iterations);
            statement.setBytes(3, verifier);
            statement.setString(4, Instant.now().toString());
            statement.executeUpdate();
        }
    }

    public List<EncryptedEntry> findAllEntries() throws SQLException {
        List<EncryptedEntry> entries = new ArrayList<>();
        String sql = "SELECT id, payload, created_at, updated_at FROM vault_entries ORDER BY updated_at DESC";
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                entries.add(new EncryptedEntry(result.getLong("id"), result.getBytes("payload"),
                        result.getString("created_at"), result.getString("updated_at")));
            }
        }
        return entries;
    }

    public long insertEntry(byte[] payload) throws SQLException {
        String now = Instant.now().toString();
        try (Connection connection = database.connect()) {
            try (PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO vault_entries(payload, created_at, updated_at) VALUES(?, ?, ?)")) {
                statement.setBytes(1, payload);
                statement.setString(2, now);
                statement.setString(3, now);
                statement.executeUpdate();
            }
            try (Statement statement = connection.createStatement();
                 ResultSet result = statement.executeQuery("SELECT last_insert_rowid()")) {
                if (result.next()) return result.getLong(1);
                throw new SQLException("Жаңа жазбаның ID мәнін алу мүмкін болмады.");
            }
        }
    }

    public void updateEntry(long id, byte[] payload) throws SQLException {
        String sql = "UPDATE vault_entries SET payload = ?, updated_at = ? WHERE id = ?";
        try (Connection connection = database.connect(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setBytes(1, payload);
            statement.setString(2, Instant.now().toString());
            statement.setLong(3, id);
            if (statement.executeUpdate() != 1) throw new SQLException("Жазба табылмады: " + id);
        }
    }

    public void deleteEntry(long id) throws SQLException {
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement("DELETE FROM vault_entries WHERE id = ?")) {
            statement.setLong(1, id);
            if (statement.executeUpdate() != 1) throw new SQLException("Жазба табылмады: " + id);
        }
    }
}
