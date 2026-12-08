package kz.kaznaru.vaultguard.crypto;

import java.util.Arrays;

/** Holds the derived key only for the lifetime of an unlocked session. */
public final class VaultSession implements AutoCloseable {
    private byte[] key;

    public VaultSession(byte[] key) {
        this.key = key.clone();
    }

    public synchronized byte[] copyKey() {
        if (key == null) {
            throw new IllegalStateException("Vault сессиясы жабылған.");
        }
        return key.clone();
    }

    @Override
    public synchronized void close() {
        if (key != null) {
            Arrays.fill(key, (byte) 0);
            key = null;
        }
    }
}
