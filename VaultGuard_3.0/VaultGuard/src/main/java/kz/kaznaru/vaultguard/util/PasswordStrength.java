package kz.kaznaru.vaultguard.util;

import java.util.Locale;

/** A lightweight local estimate for password quality; it is not a breach-database check. */
public final class PasswordStrength {
    public enum Level { WEAK, MEDIUM, STRONG }

    public record Assessment(int score, Level level, String label, String advice) { }

    private PasswordStrength() { }

    public static Assessment assess(String password) {
        if (password == null || password.isEmpty()) {
            return new Assessment(0, Level.WEAK, "Әлсіз", "Ұзын әрі бірегей пароль жасаңыз.");
        }

        int pool = 0;
        if (password.matches("(?s).*\\p{Ll}.*")) pool += 26;
        if (password.matches("(?s).*\\p{Lu}.*")) pool += 26;
        if (password.matches("(?s).*\\d.*")) pool += 10;
        if (password.matches("(?s).*[^\\p{L}\\d].*")) pool += 32;

        double entropy = password.length() * (pool == 0 ? 0 : log2(pool));
        int score = (int) Math.round(Math.min(100, entropy / 110.0 * 100));
        String normalized = password.toLowerCase(Locale.ROOT);
        if (normalized.matches("(.)\\1{5,}") || normalized.contains("123456")
                || normalized.contains("qwerty") || normalized.contains("password")) {
            score = Math.min(score, 20);
        }
        if (password.length() < 8) score = Math.min(score, 25);
        else if (password.length() < 12) score = Math.min(score, 45);

        if (score >= 75) {
            return new Assessment(score, Level.STRONG, "Күшті", "Жақсы. Әр сервис үшін бөлек пароль қолданыңыз.");
        }
        if (score >= 45) {
            return new Assessment(score, Level.MEDIUM, "Орташа", "Парольді 14+ таңбаға ұзартып, таңбалар түрін көбейтіңіз.");
        }
        return new Assessment(score, Level.WEAK, "Әлсіз", "Кемінде 14 таңбадан тұратын күрделі пароль жасаңыз.");
    }

    private static double log2(double value) {
        return Math.log(value) / Math.log(2.0);
    }
}
