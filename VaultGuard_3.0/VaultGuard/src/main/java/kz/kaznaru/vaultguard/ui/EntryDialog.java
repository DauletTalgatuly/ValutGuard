package kz.kaznaru.vaultguard.ui;

import kz.kaznaru.vaultguard.model.VaultEntry;
import kz.kaznaru.vaultguard.util.PasswordGenerator;
import kz.kaznaru.vaultguard.util.PasswordStrength;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JProgressBar;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Color;
import java.awt.Font;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

final class EntryDialog extends JDialog {
    private final JTextField serviceField = new JTextField(26);
    private final JTextField websiteField = new JTextField(26);
    private final JTextField usernameField = new JTextField(26);
    private final JPasswordField passwordField = new JPasswordField(26);
    private final JTextArea notesArea = new JTextArea(4, 26);
    private final JProgressBar strengthBar = new JProgressBar(0, 100);
    private final JLabel strengthLabel = new JLabel("Пароль күшін енгізгенде бағалаймыз");
    private VaultEntry result;
    private final VaultEntry original;

    EntryDialog(java.awt.Frame owner, VaultEntry entry) {
        super(owner, entry == null ? "Жаңа жазба" : "Жазбаны өзгерту", Dialog.ModalityType.APPLICATION_MODAL);
        this.original = entry;
        buildUi();
        if (entry != null) populate(entry);
    }

    VaultEntry showDialog() {
        setVisible(true);
        return result;
    }

    private void buildUi() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        form.setBorder(BorderFactory.createEmptyBorder(22, 24, 14, 24));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6, 5, 6, 5);
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 0;
        addRow(form, c, 0, "Қызмет атауы *", serviceField);
        addRow(form, c, 1, "Сайт URL", websiteField);
        addRow(form, c, 2, "Логин / Email", usernameField);

        JPanel passwordPanel = new JPanel(new BorderLayout(6, 0));
        passwordPanel.add(passwordField, BorderLayout.CENTER);
        JButton generate = UiStyle.button("Генерация", false);
        generate.addActionListener(event -> passwordField.setText(PasswordGenerator.generate(20)));
        passwordPanel.add(generate, BorderLayout.EAST);
        addRow(form, c, 3, "Пароль *", passwordPanel);

        JPanel strengthPanel = new JPanel(new BorderLayout(0, 5));
        strengthPanel.setOpaque(false);
        strengthBar.setStringPainted(false);
        strengthBar.setPreferredSize(new Dimension(100, 7));
        strengthBar.setBorderPainted(false);
        strengthBar.setBackground(new Color(235, 239, 245));
        strengthLabel.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        strengthLabel.setForeground(UiStyle.MUTED);
        strengthPanel.add(strengthBar, BorderLayout.NORTH);
        strengthPanel.add(strengthLabel, BorderLayout.CENTER);
        c.gridy = 4;
        c.gridx = 1;
        c.weightx = 1;
        form.add(strengthPanel, c);

        notesArea.setLineWrap(true);
        notesArea.setWrapStyleWord(true);
        addRow(form, c, 5, "Ескертпе", new JScrollPane(notesArea));

        JCheckBox showPassword = new JCheckBox("Парольді көрсету");
        showPassword.addActionListener(event -> passwordField.setEchoChar(showPassword.isSelected() ? (char) 0 : '\u2022'));
        c.gridx = 1;
        c.gridy = 6;
        form.add(showPassword, c);

        JButton save = UiStyle.button("Сақтау", true);
        JButton cancel = UiStyle.button("Болдырмау", false);
        save.addActionListener(event -> saveEntry());
        cancel.addActionListener(event -> dispose());
        JPanel actions = new JPanel(new BorderLayout(8, 0));
        actions.setBorder(BorderFactory.createEmptyBorder(0, 20, 18, 20));
        actions.add(cancel, BorderLayout.WEST);
        actions.add(save, BorderLayout.EAST);

        setLayout(new BorderLayout());
        add(form, BorderLayout.CENTER);
        add(actions, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(save);
        pack();
        setMinimumSize(new Dimension(590, 445));
        passwordField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent event) { refreshStrength(); }
            @Override public void removeUpdate(DocumentEvent event) { refreshStrength(); }
            @Override public void changedUpdate(DocumentEvent event) { refreshStrength(); }
        });
        refreshStrength();
        setLocationRelativeTo(getOwner());
    }

    private void addRow(JPanel panel, GridBagConstraints c, int row, String label, java.awt.Component field) {
        c.gridy = row;
        c.gridx = 0;
        c.weightx = 0;
        JLabel caption = new JLabel(label);
        panel.add(caption, c);
        c.gridx = 1;
        c.weightx = 1;
        panel.add(field, c);
    }

    private void populate(VaultEntry entry) {
        serviceField.setText(entry.service());
        websiteField.setText(entry.website());
        usernameField.setText(entry.username());
        passwordField.setText(entry.password());
        notesArea.setText(entry.notes());
        refreshStrength();
    }

    private void refreshStrength() {
        char[] entered = passwordField.getPassword();
        PasswordStrength.Assessment assessment;
        try {
            assessment = PasswordStrength.assess(new String(entered));
        } finally {
            java.util.Arrays.fill(entered, '\0');
        }
        strengthBar.setValue(assessment.score());
        strengthBar.setForeground(switch (assessment.level()) {
            case STRONG -> UiStyle.SUCCESS;
            case MEDIUM -> UiStyle.WARNING;
            case WEAK -> UiStyle.DANGER;
        });
        strengthLabel.setText("Пароль деңгейі: " + assessment.label() + " • " + assessment.advice());
        strengthLabel.setForeground(switch (assessment.level()) {
            case STRONG -> UiStyle.SUCCESS;
            case MEDIUM -> UiStyle.WARNING;
            case WEAK -> UiStyle.DANGER;
        });
    }

    private void saveEntry() {
        char[] password = passwordField.getPassword();
        try {
            String service = serviceField.getText().trim();
            if (service.isBlank() || password.length == 0) {
                JOptionPane.showMessageDialog(this, "Қызмет атауы мен пароль міндетті.", "Тексеру", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (service.length() > 120 || websiteField.getText().length() > 500
                    || usernameField.getText().length() > 250 || notesArea.getText().length() > 4000) {
                JOptionPane.showMessageDialog(this, "Өрістердің бірінде рұқсат етілген ұзындық асып кетті.", "Тексеру", JOptionPane.WARNING_MESSAGE);
                return;
            }
            String createdAt = original == null ? "" : original.createdAt();
            String updatedAt = original == null ? "" : original.updatedAt();
            result = new VaultEntry(original == null ? 0 : original.id(), service,
                    websiteField.getText().trim(), usernameField.getText().trim(), new String(password),
                    notesArea.getText().trim(), createdAt, updatedAt);
            passwordField.setText("");
            dispose();
        } finally {
            java.util.Arrays.fill(password, '\0');
        }
    }
}
