package kz.kaznaru.vaultguard.ui;

import kz.kaznaru.vaultguard.crypto.VaultSession;
import kz.kaznaru.vaultguard.service.VaultService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.Arrays;
import java.util.function.Consumer;

public final class UnlockDialog extends JDialog {
    private final VaultService vaultService;
    private final Consumer<VaultSession> onUnlocked;
    private final boolean creating;
    private final JPasswordField masterField = new JPasswordField(22);
    private final JPasswordField confirmField = new JPasswordField(22);

    public UnlockDialog(VaultService vaultService, boolean vaultExists, Consumer<VaultSession> onUnlocked) {
        super((java.awt.Frame) null, "VaultGuard — Secure Vault", true);
        this.vaultService = vaultService;
        this.onUnlocked = onUnlocked;
        this.creating = !vaultExists;
        buildUi();
    }

    private void buildUi() {
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setResizable(false);
        JPanel root = new JPanel(new BorderLayout(0, 19));
        root.setBackground(Color.WHITE);
        root.setBorder(BorderFactory.createEmptyBorder(27, 32, 25, 32));

        JPanel brand = new JPanel();
        brand.setOpaque(false);
        brand.setLayout(new javax.swing.BoxLayout(brand, javax.swing.BoxLayout.Y_AXIS));
        JLabel mark = new JLabel("V", SwingConstants.CENTER);
        mark.setOpaque(true);
        mark.setBackground(UiStyle.ACCENT);
        mark.setForeground(Color.WHITE);
        mark.setFont(new Font("Segoe UI", Font.BOLD, 25));
        mark.setPreferredSize(new Dimension(48, 48));
        mark.setMaximumSize(new Dimension(48, 48));
        mark.setAlignmentX(CENTER_ALIGNMENT);
        JLabel title = new JLabel(creating ? "Қауіпсіз қойма жасаңыз" : "Қойманы ашу");
        title.setFont(new Font("Segoe UI", Font.BOLD, 22));
        title.setForeground(UiStyle.TEXT);
        title.setAlignmentX(CENTER_ALIGNMENT);
        JLabel subtitle = new JLabel(creating
                ? "Master-пароль сіздің цифрлық кілтіңіз болады"
                : "Құпиясөздерге қол жеткізу үшін master-пароль енгізіңіз");
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        subtitle.setForeground(UiStyle.MUTED);
        subtitle.setAlignmentX(CENTER_ALIGNMENT);
        brand.add(mark);
        brand.add(javax.swing.Box.createVerticalStrut(13));
        brand.add(title);
        brand.add(javax.swing.Box.createVerticalStrut(5));
        brand.add(subtitle);
        root.add(brand, BorderLayout.NORTH);

        JPanel fields = new JPanel(new GridLayout(0, 1, 0, 10));
        fields.setOpaque(false);
        fields.add(fieldBlock("MASTER-ПАРОЛЬ", masterField));
        if (creating) fields.add(fieldBlock("MASTER-ПАРОЛЬДІ ҚАЙТАЛАҢЫЗ", confirmField));
        JCheckBox showPassword = new JCheckBox("Парольді көрсету");
        showPassword.setOpaque(false);
        showPassword.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        showPassword.setForeground(UiStyle.MUTED);
        showPassword.addActionListener(event -> {
            char echo = showPassword.isSelected() ? (char) 0 : '\u2022';
            masterField.setEchoChar(echo);
            confirmField.setEchoChar(echo);
        });
        fields.add(showPassword);
        JLabel hint = new JLabel(creating
                ? "Кемінде 12 таңба. Ұмытпаңыз: master-парольді қалпына келтіру мүмкін емес."
                : "Кілт PBKDF2 арқылы алынады. Master-пароль дерекқорда сақталмайды.");
        hint.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        hint.setForeground(UiStyle.MUTED);
        fields.add(hint);
        root.add(fields, BorderLayout.CENTER);

        JButton submit = UiStyle.button(creating ? "Қауіпсіз қойма жасау" : "Қойманы ашу", true);
        submit.setPreferredSize(new Dimension(100, 43));
        submit.addActionListener(event -> submit());
        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        footer.add(submit, BorderLayout.CENTER);
        root.add(footer, BorderLayout.SOUTH);

        setContentPane(root);
        getRootPane().setDefaultButton(submit);
        pack();
        setSize(creating ? new Dimension(500, 430) : new Dimension(500, 365));
        setLocationRelativeTo(null);
    }

    private JPanel fieldBlock(String label, JPasswordField field) {
        JPanel panel = new JPanel(new BorderLayout(0, 6));
        panel.setOpaque(false);
        JLabel caption = new JLabel(label);
        caption.setFont(new Font("Segoe UI", Font.BOLD, 10));
        caption.setForeground(UiStyle.TEXT);
        panel.add(caption, BorderLayout.NORTH);
        field.setPreferredSize(new Dimension(300, 39));
        field.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiStyle.BORDER),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)));
        panel.add(field, BorderLayout.CENTER);
        return panel;
    }

    private void submit() {
        char[] password = masterField.getPassword();
        char[] confirmation = confirmField.getPassword();
        try {
            if (password.length == 0) {
                showError("Master-парольді енгізіңіз.");
                return;
            }
            VaultSession session;
            if (creating) {
                if (password.length < 12) {
                    showError("Master-пароль кемінде 12 таңбадан тұруы керек.");
                    return;
                }
                if (!Arrays.equals(password, confirmation)) {
                    showError("Екі пароль бірдей емес.");
                    return;
                }
                session = vaultService.createVault(password);
            } else {
                session = vaultService.unlock(password);
            }
            dispose();
            onUnlocked.accept(session);
        } catch (Exception exception) {
            showError(exception.getMessage() == null ? "Қойманы ашу мүмкін болмады." : exception.getMessage());
        } finally {
            Arrays.fill(password, '\0');
            Arrays.fill(confirmation, '\0');
            masterField.setText("");
            confirmField.setText("");
        }
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Қате", JOptionPane.ERROR_MESSAGE);
    }
}
