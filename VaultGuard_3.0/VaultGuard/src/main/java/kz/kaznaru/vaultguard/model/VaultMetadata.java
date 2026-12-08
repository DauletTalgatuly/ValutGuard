package kz.kaznaru.vaultguard.model;

import java.util.Arrays;

public record VaultMetadata(byte[] salt, int iterations, byte[] verifier) {
    public VaultMetadata {
        salt = salt.clone();
        verifier = verifier.clone();
    }

    @Override
    public byte[] salt() {
        return salt.clone();
    }

    @Override
    public byte[] verifier() {
        return verifier.clone();
    }

    public void clear() {
        Arrays.fill(salt, (byte) 0);
        Arrays.fill(verifier, (byte) 0);
    }
}
