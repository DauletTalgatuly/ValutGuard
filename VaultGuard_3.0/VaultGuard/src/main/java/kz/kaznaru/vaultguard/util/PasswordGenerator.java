package kz.kaznaru.vaultguard.util;

import java.security.SecureRandom;

public final class PasswordGenerator {
    private static final String LOWER = "abcdefghijkmnopqrstuvwxyz";
    private static final String UPPER = "ABCDEFGHJKLMNPQRSTUVWXYZ";
    private static final String DIGITS = "23456789";
    private static final String SYMBOLS = "!@#$%^&*()-_=+[]{}?";
    private static final SecureRandom RANDOM = new SecureRandom();

    private PasswordGenerator() { }

    public static String generate(int length) {
        if (length < 12 || length > 128) {
            throw new IllegalArgumentException("Пароль ұзындығы 12–128 таңба аралығында болуы керек.");
        }
        String all = LOWER + UPPER + DIGITS + SYMBOLS;
        char[] result = new char[length];
        result[0] = LOWER.charAt(RANDOM.nextInt(LOWER.length()));
        result[1] = UPPER.charAt(RANDOM.nextInt(UPPER.length()));
        result[2] = DIGITS.charAt(RANDOM.nextInt(DIGITS.length()));
        result[3] = SYMBOLS.charAt(RANDOM.nextInt(SYMBOLS.length()));
        for (int i = 4; i < length; i++) result[i] = all.charAt(RANDOM.nextInt(all.length()));
        for (int i = result.length - 1; i > 0; i--) {
            int j = RANDOM.nextInt(i + 1);
            char temp = result[i];
            result[i] = result[j];
            result[j] = temp;
        }
        return new String(result);
    }
}
