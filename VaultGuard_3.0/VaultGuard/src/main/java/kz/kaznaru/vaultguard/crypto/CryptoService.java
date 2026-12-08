package kz.kaznaru.vaultguard.crypto;

import javax.crypto.AEADBadTagException;
import javax.crypto.Cipher;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;

/** Cryptographic primitives used by the vault. */
public final class CryptoService {
    public static final int SALT_LENGTH = 16;
    public static final int NONCE_LENGTH = 12;
    public static final int KEY_LENGTH_BITS = 256;
    public static final int GCM_TAG_LENGTH_BITS = 128;
    public static final int PBKDF2_ITERATIONS = 600_000;

    private static final SecureRandom RANDOM = new SecureRandom();

    public byte[] newSalt() {
        byte[] salt = new byte[SALT_LENGTH];
        RANDOM.nextBytes(salt);
        return salt;
    }

    public byte[] deriveKey(char[] password, byte[] salt, int iterations) throws GeneralSecurityException {
        if (password == null || password.length == 0) {
            throw new IllegalArgumentException("Master-пароль не может быть пустым.");
        }
        if (salt == null || salt.length < SALT_LENGTH || iterations < 100_000 || iterations > 2_000_000) {
            throw new IllegalArgumentException("Некорректные параметры KDF.");
        }

        PBEKeySpec spec = new PBEKeySpec(password, salt, iterations, KEY_LENGTH_BITS);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec).getEncoded();
        } finally {
            spec.clearPassword();
        }
    }

    /** Returns nonce || ciphertext || 128-bit authentication tag. */
    public byte[] encrypt(byte[] key, byte[] plaintext) throws GeneralSecurityException {
        byte[] nonce = new byte[NONCE_LENGTH];
        byte[] encrypted = null;
        try {
            RANDOM.nextBytes(nonce);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, "AES"),
                    new GCMParameterSpec(GCM_TAG_LENGTH_BITS, nonce));
            encrypted = cipher.doFinal(plaintext);

            byte[] result = new byte[nonce.length + encrypted.length];
            System.arraycopy(nonce, 0, result, 0, nonce.length);
            System.arraycopy(encrypted, 0, result, nonce.length, encrypted.length);
            return result;
        } finally {
            Arrays.fill(nonce, (byte) 0);
            if (encrypted != null) Arrays.fill(encrypted, (byte) 0);
        }
    }

    public byte[] decrypt(byte[] key, byte[] payload) throws GeneralSecurityException {
        if (payload == null || payload.length < NONCE_LENGTH + 16) {
            throw new GeneralSecurityException("Шифрланған деректердің форматы қате.");
        }

        byte[] nonce = Arrays.copyOfRange(payload, 0, NONCE_LENGTH);
        byte[] ciphertext = Arrays.copyOfRange(payload, NONCE_LENGTH, payload.length);
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "AES"),
                    new GCMParameterSpec(GCM_TAG_LENGTH_BITS, nonce));
            return cipher.doFinal(ciphertext);
        } catch (AEADBadTagException exception) {
            throw exception;
        } finally {
            Arrays.fill(ciphertext, (byte) 0);
            Arrays.fill(nonce, (byte) 0);
        }
    }
}
