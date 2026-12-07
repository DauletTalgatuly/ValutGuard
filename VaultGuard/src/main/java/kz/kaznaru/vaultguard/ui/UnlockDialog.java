package kz.kaznaru.vaultguard.ui;

import kz.kaznaru.vaultguard.crypto.VaultSession;
import kz.kaznaru.vaultguard.service.VaultService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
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
        super((java.awt.Frame) null, "VaultGuard — қауіпсіз қойма", true);
        this.vaultService = vaultService;
        this.onUnlocked = onUnlocked;
        this.creating = !vaultExists;
        buildUi();
    }

    private void buildUi() {
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setResizable(false);

        JPanel root = new JPanel(new BorderLayout(0, 16));
        root.setBackground(UiStyle.BACKGROUND);
        root.setBorder(BorderFactory.createEmptyBorder(24, 28, 24, 28));

        JLabel title = new JLabel(creating ? "Жаңа қойма жасау" : "Қойманы ашу", SwingConstants.CENTER);
        title.setFont(new Font("SansSerif", Font.BOLD, 22));
        title.setForeground(UiStyle.NAVY);
        root.add(title, BorderLayout.NORTH);

        JPanel fields = new JPanel(new GridLayout(creating ? 3 : 2, 1, 0, 7));
        fields.setOpaque(false);
        fields.add(fieldBlock("Master-пароль", masterField));
        if (creating) fields.add(fieldBlock("Master-парольді қайталаңыз", confirmField));
        JLabel hint = new JLabel(creating
                ? "Кемінде 12 таңба. Парольді ұмытпаңыз: қалпына келтіру мүмкін емес."
                : "Қойманы ашу үшін master-парольді енгізіңіз.");
        hint.setFont(new Font("SansSerif", Font.PLAIN, 11));
        hint.setForeground(UiStyle.MUTED);
        fields.add(hint);
        root.add(fields, BorderLayout.CENTER);

        JButton submit = UiStyle.button(creating ? "Қойма жасау" : "Ашу", true);
        submit.addActionListener(event -> submit());
        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        footer.add(submit, BorderLayout.CENTER);
        root.add(footer, BorderLayout.SOUTH);

        setContentPane(root);
        getRootPane().setDefaultButton(submit);
        pack();
        setMinimumSize(new Dimension(430, creating ? 330 : 255));
        setLocationRelativeTo(null);
    }

    private JPanel fieldBlock(String label, JPasswordField field) {
        JPanel panel = new JPanel(new BorderLayout(0, 5));
        panel.setOpaque(false);
        JLabel caption = new JLabel(label);
        caption.setFont(new Font("SansSerif", Font.BOLD, 12));
        caption.setForeground(UiStyle.TEXT);
        panel.add(caption, BorderLayout.NORTH);
        field.setPreferredSize(new Dimension(300, 34));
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
