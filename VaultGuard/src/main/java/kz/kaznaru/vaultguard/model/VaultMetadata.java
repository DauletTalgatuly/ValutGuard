package kz.kaznaru.vaultguard.model;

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
}
