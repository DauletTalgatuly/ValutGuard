package kz.kaznaru.vaultguard.ui;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.UIManager;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;

public final class UiStyle {
    static final Color NAVY = new Color(15, 27, 48);
    static final Color NAVY_LIGHT = new Color(25, 43, 70);
    static final Color BACKGROUND = new Color(243, 246, 251);
    static final Color ACCENT = new Color(41, 112, 235);
    static final Color ACCENT_DARK = new Color(29, 89, 198);
    static final Color TEXT = new Color(29, 41, 61);
    static final Color MUTED = new Color(116, 129, 149);
    static final Color BORDER = new Color(226, 232, 241);
    static final Color SUCCESS = new Color(22, 148, 103);
    static final Color WARNING = new Color(218, 145, 38);
    static final Color DANGER = new Color(205, 72, 82);

    private UiStyle() { }

    public static void apply() {
        Font base = new Font("Segoe UI", Font.PLAIN, 13);
        UIManager.put("OptionPane.messageFont", base);
        UIManager.put("OptionPane.buttonFont", new Font("Segoe UI", Font.BOLD, 12));
        UIManager.put("TextField.font", base);
        UIManager.put("PasswordField.font", base);
        UIManager.put("Table.font", base);
        UIManager.put("Table.rowHeight", 38);
        UIManager.put("Panel.background", BACKGROUND);
        UIManager.put("Button.font", new Font("Segoe UI", Font.BOLD, 12));
    }

    static JButton button(String text, boolean primary) {
        JButton button = new JButton(text);
        button.setFont(new Font("Segoe UI", Font.BOLD, 12));
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(primary ? ACCENT : BORDER),
                BorderFactory.createEmptyBorder(9, 14, 9, 14)));
        button.setBackground(primary ? ACCENT : Color.WHITE);
        button.setForeground(primary ? Color.WHITE : TEXT);
        button.setOpaque(true);
        button.setContentAreaFilled(true);
        button.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseEntered(java.awt.event.MouseEvent event) {
                if (button.isEnabled()) button.setBackground(primary ? ACCENT_DARK : new Color(246, 249, 253));
            }
            @Override public void mouseExited(java.awt.event.MouseEvent event) {
                button.setBackground(primary ? ACCENT : Color.WHITE);
            }
        });
        button.setEnabled(true);
        return button;
    }

    static void padded(JComponent component, int top, int left, int bottom, int right) {
        component.setBorder(BorderFactory.createEmptyBorder(top, left, bottom, right));
    }
}
