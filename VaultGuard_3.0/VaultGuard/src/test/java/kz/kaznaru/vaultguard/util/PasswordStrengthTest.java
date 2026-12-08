package kz.kaznaru.vaultguard.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordStrengthTest {
    @Test
    void shortCommonPasswordIsWeak() {
        PasswordStrength.Assessment result = PasswordStrength.assess("qwerty123");
        assertEquals(PasswordStrength.Level.WEAK, result.level());
        assertTrue(result.score() < 45);
    }

    @Test
    void mixedLongPasswordIsStrong() {
        PasswordStrength.Assessment result = PasswordStrength.assess("K9!dR4#pW2@xY7$m");
        assertEquals(PasswordStrength.Level.STRONG, result.level());
        assertTrue(result.score() >= 75);
    }

    @Test
    void emptyPasswordIsWeak() {
        assertEquals(PasswordStrength.Level.WEAK, PasswordStrength.assess("").level());
    }
}
