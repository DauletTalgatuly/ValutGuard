package kz.kaznaru.vaultguard.crypto;

import org.junit.jupiter.api.Test;

import java.security.GeneralSecurityException;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

class CryptoServiceTest {
    private final CryptoService crypto = new CryptoService();

    @Test
    void encryptedPayloadCanBeDecrypted() throws Exception {
        byte[] key = new byte[32];
        Arrays.fill(key, (byte) 7);
        byte[] original = "correct horse battery staple".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        byte[] encrypted = crypto.encrypt(key, original);
        assertArrayEquals(original, crypto.decrypt(key, encrypted));
    }

    @Test
    void everyEncryptionUsesANewNonce() throws Exception {
        byte[] key = new byte[32];
        byte[] data = "same text".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        assertFalse(Arrays.equals(crypto.encrypt(key, data), crypto.encrypt(key, data)));
    }

    @Test
    void tamperedCiphertextIsRejected() throws Exception {
        byte[] key = new byte[32];
        byte[] encrypted = crypto.encrypt(key, "secret".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        encrypted[encrypted.length - 1] ^= 1;
        assertThrows(GeneralSecurityException.class, () -> crypto.decrypt(key, encrypted));
    }

    @Test
    void samePasswordAndSaltDeriveSameKey() throws Exception {
        char[] password = "long-example-password".toCharArray();
        byte[] salt = crypto.newSalt();
        assertArrayEquals(crypto.deriveKey(password, salt, 100_000),
                crypto.deriveKey(password, salt, 100_000));
    }
}
