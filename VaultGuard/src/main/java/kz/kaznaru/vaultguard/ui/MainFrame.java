package kz.kaznaru.vaultguard.ui;

import kz.kaznaru.vaultguard.crypto.VaultSession;
import kz.kaznaru.vaultguard.model.VaultEntry;
import kz.kaznaru.vaultguard.service.VaultService;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.awt.event.*;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class MainFrame extends JFrame {
    private final VaultService vaultService;
    private final VaultSession session;
    private final Runnable onLock;
    private final DefaultTableModel tableModel = new DefaultTableModel(
            new Object[]{"Қызмет", "Сайт", "Логин", "Соңғы өзгеріс"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable table = new JTable(tableModel);
    private final TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(tableModel);
    private final JTextField searchField = new JTextField(24);
    private final JLabel countLabel = new JLabel("0 жазба");
    private final JLabel statusLabel = new JLabel("Қойма ашық");
    private final JButton editButton = UiStyle.button("Өзгерту", false);
    private final JButton deleteButton = UiStyle.button("Жою", false);
    private final JButton copyPasswordButton = UiStyle.button("Парольді көшіру", false);
    private final JButton copyLoginButton = UiStyle.button("Логинді көшіру", false);
    private final JButton revealButton = UiStyle.button("Парольді көру", false);
    private List<VaultEntry> allEntries = new ArrayList<>();
    private List<VaultEntry> tableEntries = new ArrayList<>();
    private boolean sessionClosed;

    public MainFrame(VaultService vaultService, VaultSession session, Runnable onLock) {
        super("VaultGuard — пароль менеджері");
        this.vaultService = vaultService;
        this.session = session;
        this.onLock = onLock;
        buildUi();
        reloadEntries();
        setSize(1120, 700);
        setMinimumSize(new Dimension(900, 580));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent event) { closeSession(false); }
        });
    }

    private void buildUi() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UiStyle.BACKGROUND);

        JPanel header = new JPanel(new BorderLayout(16, 0));
        header.setBackground(UiStyle.NAVY);
        header.setBorder(BorderFactory.createEmptyBorder(22, 28, 22, 28));
        JPanel brand = new JPanel();
        brand.setOpaque(false);
        brand.setLayout(new BoxLayout(brand, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("VaultGuard");
        title.setFont(new Font("SansSerif", Font.BOLD, 27));
        title.setForeground(Color.WHITE);
        JLabel subtitle = new JLabel("Құпиясөздеріңіз бір жерде. Қауіпсіз және шифрланған.");
        subtitle.setFont(new Font("SansSerif", Font.PLAIN, 12));
        subtitle.setForeground(new Color(195, 207, 225));
        brand.add(title);
        brand.add(Box.createVerticalStrut(4));
        brand.add(subtitle);
        header.add(brand, BorderLayout.WEST);
        JButton lock = UiStyle.button("Құлыптау", false);
        lock.addActionListener(event -> closeSession(true));
        header.add(lock, BorderLayout.EAST);
        root.add(header, BorderLayout.NORTH);

        JPanel content = new JPanel(new BorderLayout(0, 16));
        content.setBackground(UiStyle.BACKGROUND);
        content.setBorder(BorderFactory.createEmptyBorder(22, 26, 18, 26));

        JPanel summary = new JPanel(new BorderLayout());
        summary.setOpaque(false);
        JPanel summaryText = new JPanel();
        summaryText.setOpaque(false);
        summaryText.setLayout(new BoxLayout(summaryText, BoxLayout.Y_AXIS));
        JLabel heading = new JLabel("Менің қоймам");
        heading.setFont(new Font("SansSerif", Font.BOLD, 21));
        heading.setForeground(UiStyle.TEXT);
        JLabel description = new JLabel("Сақталған аккаунттарды басқарыңыз");
        description.setFont(new Font("SansSerif", Font.PLAIN, 12));
        description.setForeground(UiStyle.MUTED);
        summaryText.add(heading);
        summaryText.add(Box.createVerticalStrut(4));
        summaryText.add(description);
        summary.add(summaryText, BorderLayout.WEST);
        countLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
        countLabel.setForeground(UiStyle.ACCENT);
        countLabel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(213, 225, 242)),
                BorderFactory.createEmptyBorder(9, 14, 9, 14)));
        countLabel.setOpaque(true);
        countLabel.setBackground(Color.WHITE);
        summary.add(countLabel, BorderLayout.EAST);
        content.add(summary, BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout(0, 12));
        center.setOpaque(false);
        JPanel toolbar = new JPanel(new BorderLayout(12, 0));
        toolbar.setOpaque(false);
        searchField.setToolTipText("Қызмет, сайт немесе логин бойынша іздеу");
        searchField.setPreferredSize(new Dimension(330, 38));
        searchField.setFont(new Font("SansSerif", Font.PLAIN, 13));
        JPanel searchPanel = new JPanel(new BorderLayout(8, 0));
        searchPanel.setOpaque(false);
        JLabel searchIcon = new JLabel("Іздеу");
        searchIcon.setFont(new Font("SansSerif", Font.BOLD, 12));
        searchIcon.setForeground(UiStyle.TEXT);
        searchPanel.add(searchIcon, BorderLayout.WEST);
        searchPanel.add(searchField, BorderLayout.CENTER);
        toolbar.add(searchPanel, BorderLayout.WEST);

        JPanel primaryActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 7, 0));
        primaryActions.setOpaque(false);
        JButton addButton = UiStyle.button("+ Жаңа жазба", true);
        JButton refreshButton = UiStyle.button("Жаңарту", false);
        addButton.addActionListener(event -> addEntry());
        refreshButton.addActionListener(event -> reloadEntries());
        primaryActions.add(refreshButton);
        primaryActions.add(addButton);
        toolbar.add(primaryActions, BorderLayout.EAST);
        center.add(toolbar, BorderLayout.NORTH);

        table.setRowSorter(sorter);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(39);
        table.setFillsViewportHeight(true);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(new Color(235, 238, 243));
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setSelectionBackground(new Color(226, 237, 252));
        table.setSelectionForeground(UiStyle.TEXT);
        table.setFont(new Font("SansSerif", Font.PLAIN, 13));
        table.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 12));
        table.getTableHeader().setBackground(new Color(239, 243, 249));
        table.getTableHeader().setForeground(UiStyle.TEXT);
        table.getTableHeader().setPreferredSize(new Dimension(0, 38));
        table.getColumnModel().getColumn(0).setPreferredWidth(210);
        table.getColumnModel().getColumn(1).setPreferredWidth(260);
        table.getColumnModel().getColumn(2).setPreferredWidth(230);
        table.getColumnModel().getColumn(3).setPreferredWidth(160);
        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(BorderFactory.createLineBorder(new Color(222, 228, 237)));
        center.add(scrollPane, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout(8, 0));
        footer.setOpaque(false);
        JPanel recordActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 7, 0));
        recordActions.setOpaque(false);
        editButton.addActionListener(event -> editEntry());
        deleteButton.addActionListener(event -> deleteEntry());
        copyPasswordButton.addActionListener(event -> copySelected(true));
        copyLoginButton.addActionListener(event -> copySelected(false));
        revealButton.addActionListener(event -> revealPassword());
        recordActions.add(editButton);
        recordActions.add(deleteButton);
        recordActions.add(copyLoginButton);
        recordActions.add(copyPasswordButton);
        recordActions.add(revealButton);
        footer.add(recordActions, BorderLayout.WEST);
        statusLabel.setFont(new Font("SansSerif", Font.PLAIN, 11));
        statusLabel.setForeground(UiStyle.MUTED);
        footer.add(statusLabel, BorderLayout.EAST);
        center.add(footer, BorderLayout.SOUTH);
        content.add(center, BorderLayout.CENTER);
        root.add(content, BorderLayout.CENTER);

        JLabel securityNote = new JLabel("AES-GCM шифрлауы белсенді  •  Master-пароль дерекқорда сақталмайды");
        securityNote.setFont(new Font("SansSerif", Font.PLAIN, 11));
        securityNote.setForeground(UiStyle.MUTED);
        securityNote.setBorder(BorderFactory.createEmptyBorder(0, 27, 13, 27));
        root.add(securityNote, BorderLayout.SOUTH);
        setContentPane(root);

        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent event) { applyFilter(); }
            @Override public void removeUpdate(DocumentEvent event) { applyFilter(); }
            @Override public void changedUpdate(DocumentEvent event) { applyFilter(); }
        });
        table.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) updateActionState();
        });
        table.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent event) {
                if (event.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(event)) editEntry();
            }
        });
        table.getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_DELETE, 0), "delete-entry");
        table.getActionMap().put("delete-entry", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent event) { deleteEntry(); }
        });
        updateActionState();
    }

    private void reloadEntries() {
        try {
            allEntries = vaultService.getEntries(session);
            applyFilter();
            statusLabel.setText("Қойма жаңартылды • " + java.time.LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")));
        } catch (Exception exception) {
            showError("Деректерді оқу мүмкін болмады: " + safeMessage(exception));
        }
    }

    private void applyFilter() {
        String query = searchField.getText().trim().toLowerCase(Locale.ROOT);
        tableModel.setRowCount(0);
        tableEntries = new ArrayList<>();
        for (VaultEntry entry : allEntries) {
            if (entry.service().toLowerCase(Locale.ROOT).contains(query)
                    || entry.website().toLowerCase(Locale.ROOT).contains(query)
                    || entry.username().toLowerCase(Locale.ROOT).contains(query)) {
                tableEntries.add(entry);
                tableModel.addRow(new Object[]{entry.service(), entry.website(), entry.username(), formatDate(entry.updatedAt())});
            }
        }
        countLabel.setText(tableModel.getRowCount() + " жазба");
        updateActionState();
    }

    private String formatDate(String value) {
        if (value == null || value.isBlank()) return "—";
        try {
            return Instant.parse(value).atZone(ZoneId.systemDefault())
                    .format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm"));
        } catch (Exception ignored) { return value; }
    }

    private VaultEntry selectedEntry() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) return null;
        int modelRow = table.convertRowIndexToModel(viewRow);
        if (modelRow < 0 || modelRow >= tableModel.getRowCount()) return null;
        return modelRow < tableEntries.size() ? tableEntries.get(modelRow) : null;
    }

    private void updateActionState() {
        boolean selected = table.getSelectedRow() >= 0;
        editButton.setEnabled(selected);
        deleteButton.setEnabled(selected);
        copyPasswordButton.setEnabled(selected);
        copyLoginButton.setEnabled(selected);
        revealButton.setEnabled(selected);
    }

    private void addEntry() {
        EntryDialog dialog = new EntryDialog(this, null);
        VaultEntry entry = dialog.showDialog();
        if (entry != null) save(entry);
    }

    private void editEntry() {
        VaultEntry selected = selectedEntry();
        if (selected == null) { showInfo("Алдымен кестеден жазбаны таңдаңыз."); return; }
        EntryDialog dialog = new EntryDialog(this, selected);
        VaultEntry updated = dialog.showDialog();
        if (updated != null) save(updated);
    }

    private void save(VaultEntry entry) {
        try {
            vaultService.saveEntry(session, entry);
            reloadEntries();
            statusLabel.setText("Жазба сәтті сақталды");
        } catch (Exception exception) { showError("Сақтау қатесі: " + safeMessage(exception)); }
    }

    private void deleteEntry() {
        VaultEntry selected = selectedEntry();
        if (selected == null) { showInfo("Алдымен кестеден жазбаны таңдаңыз."); return; }
        int answer = JOptionPane.showConfirmDialog(this,
                "«" + selected.service() + "» жазбасын біржола жоясыз ба?",
                "Жоюды растау", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (answer != JOptionPane.YES_OPTION) return;
        try {
            vaultService.deleteEntry(session, selected.id());
            reloadEntries();
            statusLabel.setText("Жазба жойылды");
        } catch (Exception exception) { showError("Жою қатесі: " + safeMessage(exception)); }
    }

    private void copySelected(boolean password) {
        VaultEntry selected = selectedEntry();
        if (selected == null) { showInfo("Алдымен кестеден жазбаны таңдаңыз."); return; }
        String value = password ? selected.password() : selected.username();
        if (value.isBlank()) { showInfo(password ? "Бұл жазбада пароль жоқ." : "Бұл жазбада логин жоқ."); return; }
        try {
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(value), null);
            if (password) clearClipboardAfter(value, 30_000);
            statusLabel.setText(password ? "Пароль көшірілді • буфер 30 секундтан кейін тазарады" : "Логин көшірілді");
        } catch (Exception exception) { showError("Алмасу буферіне көшіру мүмкін болмады: " + safeMessage(exception)); }
    }

    private void clearClipboardAfter(String copiedValue, int delay) {
        Timer timer = new Timer(delay, event -> {
            try {
                var clipboard = Toolkit.getDefaultToolkit().getSystemClipboard();
                var contents = clipboard.getContents(null);
                if (contents != null && contents.isDataFlavorSupported(java.awt.datatransfer.DataFlavor.stringFlavor)
                        && copiedValue.equals(contents.getTransferData(java.awt.datatransfer.DataFlavor.stringFlavor))) {
                    clipboard.setContents(new StringSelection(""), null);
                }
            } catch (Exception ignored) { /* Another application may own the clipboard. */ }
        });
        timer.setRepeats(false);
        timer.start();
    }

    private void revealPassword() {
        VaultEntry selected = selectedEntry();
        if (selected == null) { showInfo("Алдымен кестеден жазбаны таңдаңыз."); return; }
        JPasswordField field = new JPasswordField(selected.password(), 28);
        field.setEditable(false);
        field.setEchoChar((char) 0);
        JOptionPane.showMessageDialog(this, field, "«" + selected.service() + "» паролі", JOptionPane.INFORMATION_MESSAGE);
        field.setText("");
    }

    private void closeSession(boolean reopenUnlockScreen) {
        if (sessionClosed) return;
        sessionClosed = true;
        session.close();
        allEntries.clear();
        tableModel.setRowCount(0);
        searchField.setText("");
        dispose();
        if (reopenUnlockScreen) onLock.run();
    }

    private String safeMessage(Exception exception) {
        return exception.getMessage() == null ? exception.getClass().getSimpleName() : exception.getMessage();
    }
    private void showInfo(String message) {
        JOptionPane.showMessageDialog(this, message, "VaultGuard", JOptionPane.INFORMATION_MESSAGE);
    }
    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Қате", JOptionPane.ERROR_MESSAGE);
    }
}
