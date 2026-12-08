package kz.kaznaru.vaultguard.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PasswordGeneratorTest {
    @Test
    void generatedPasswordHasRequestedLengthAndCharacterGroups() {
        String password = PasswordGenerator.generate(24);
        assertEquals(24, password.length());
        assertTrue(password.chars().anyMatch(Character::isLowerCase));
        assertTrue(password.chars().anyMatch(Character::isUpperCase));
        assertTrue(password.chars().anyMatch(Character::isDigit));
        assertTrue(password.chars().anyMatch(ch -> "!@#$%^&*()-_=+[]{}?".indexOf(ch) >= 0));
    }

    @Test
    void generatorRejectsShortPasswords() {
        assertThrows(IllegalArgumentException.class, () -> PasswordGenerator.generate(8));
    }
}
