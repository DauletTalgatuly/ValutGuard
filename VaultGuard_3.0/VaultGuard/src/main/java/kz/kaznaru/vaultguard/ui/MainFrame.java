package kz.kaznaru.vaultguard.ui;

import kz.kaznaru.vaultguard.crypto.VaultSession;
import kz.kaznaru.vaultguard.model.VaultEntry;
import kz.kaznaru.vaultguard.service.VaultService;
import kz.kaznaru.vaultguard.util.PasswordStrength;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.awt.event.*;
import java.nio.file.Path;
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
            new Object[]{"ҚЫЗМЕТ", "САЙТ", "ЛОГИН / EMAIL", "ПАРОЛЬ КҮШІ", "ӨЗГЕРТІЛДІ"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable table = new JTable(tableModel);
    private final TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(tableModel);
    private final JTextField searchField = new JTextField();
    private final JLabel totalValue = metricValue("0");
    private final JLabel strongValue = metricValue("0");
    private final JLabel attentionValue = metricValue("0");
    private final JLabel countLabel = new JLabel("0 жазба");
    private final JLabel statusLabel = new JLabel("Қойма қорғалған");
    private final JButton editButton = UiStyle.button("Өзгерту", false);
    private final JButton deleteButton = UiStyle.button("Жою", false);
    private final JButton copyPasswordButton = UiStyle.button("Парольді көшіру", false);
    private final JButton copyLoginButton = UiStyle.button("Логинді көшіру", false);
    private final JButton revealButton = UiStyle.button("Көру", false);
    private List<VaultEntry> allEntries = new ArrayList<>();
    private List<VaultEntry> tableEntries = new ArrayList<>();
    private boolean sessionClosed;

    public MainFrame(VaultService vaultService, VaultSession session, Runnable onLock) {
        super("VaultGuard | Secure Password Manager");
        this.vaultService = vaultService;
        this.session = session;
        this.onLock = onLock;
        buildUi();
        reloadEntries();
        setSize(1280, 790);
        setMinimumSize(new Dimension(1050, 680));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent event) { closeSession(false); }
        });
    }

    private void buildUi() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UiStyle.BACKGROUND);
        root.add(buildSidebar(), BorderLayout.WEST);
        JPanel workspace = new JPanel(new BorderLayout());
        workspace.setOpaque(false);
        workspace.add(buildHeader(), BorderLayout.NORTH);
        workspace.add(buildContent(), BorderLayout.CENTER);
        root.add(workspace, BorderLayout.CENTER);
        setContentPane(root);
    }

    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel();
        sidebar.setPreferredSize(new Dimension(218, 0));
        sidebar.setBackground(UiStyle.NAVY);
        sidebar.setBorder(new EmptyBorder(23, 16, 20, 16));
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));

        JPanel brand = new JPanel(new BorderLayout(10, 0));
        brand.setOpaque(false);
        brand.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel mark = new JLabel("V", SwingConstants.CENTER);
        mark.setOpaque(true);
        mark.setBackground(UiStyle.ACCENT);
        mark.setForeground(Color.WHITE);
        mark.setFont(new Font("Segoe UI", Font.BOLD, 23));
        mark.setPreferredSize(new Dimension(43, 43));
        JLabel brandText = new JLabel("VaultGuard");
        brandText.setForeground(Color.WHITE);
        brandText.setFont(new Font("Segoe UI", Font.BOLD, 19));
        JPanel brandWords = new JPanel();
        brandWords.setOpaque(false);
        brandWords.setLayout(new BoxLayout(brandWords, BoxLayout.Y_AXIS));
        brandWords.add(brandText);
        JLabel tagline = new JLabel("PRIVATE BY DESIGN");
        tagline.setForeground(new Color(145, 164, 190));
        tagline.setFont(new Font("Segoe UI", Font.BOLD, 9));
        brandWords.add(tagline);
        brand.add(mark, BorderLayout.WEST);
        brand.add(brandWords, BorderLayout.CENTER);
        sidebar.add(brand);
        sidebar.add(Box.createVerticalStrut(42));

        JLabel navCaption = new JLabel("ЖҰМЫС АЙМАҒЫ");
        navCaption.setForeground(new Color(125, 145, 174));
        navCaption.setFont(new Font("Segoe UI", Font.BOLD, 10));
        navCaption.setBorder(new EmptyBorder(0, 10, 10, 0));
        navCaption.setAlignmentX(Component.LEFT_ALIGNMENT);
        sidebar.add(navCaption);
        sidebar.add(sidebarItem("▦", "Менің қоймам", true));
        sidebar.add(Box.createVerticalStrut(7));
        JButton report = sidebarItem("◈", "Қауіпсіздік есебі", false);
        report.addActionListener(event -> showSecurityReport());
        sidebar.add(report);

        sidebar.add(Box.createVerticalGlue());
        JPanel securityBox = new JPanel();
        securityBox.setAlignmentX(Component.LEFT_ALIGNMENT);
        securityBox.setOpaque(true);
        securityBox.setBackground(UiStyle.NAVY_LIGHT);
        securityBox.setBorder(new EmptyBorder(14, 13, 14, 13));
        securityBox.setLayout(new BoxLayout(securityBox, BoxLayout.Y_AXIS));
        JLabel shield = new JLabel("●  ҚОРҒАНЫС БЕЛСЕНДІ");
        shield.setForeground(new Color(113, 222, 177));
        shield.setFont(new Font("Segoe UI", Font.BOLD, 10));
        JLabel encryption = new JLabel("AES-256-GCM");
        encryption.setForeground(Color.WHITE);
        encryption.setFont(new Font("Segoe UI", Font.BOLD, 13));
        JLabel local = new JLabel("Локалды шифрланған қойма");
        local.setForeground(new Color(164, 180, 201));
        local.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        securityBox.add(shield);
        securityBox.add(Box.createVerticalStrut(9));
        securityBox.add(encryption);
        securityBox.add(Box.createVerticalStrut(3));
        securityBox.add(local);
        sidebar.add(securityBox);
        sidebar.add(Box.createVerticalStrut(16));
        JLabel version = new JLabel("VAULTGUARD  •  VERSION 1.0");
        version.setForeground(new Color(106, 126, 155));
        version.setFont(new Font("Segoe UI", Font.PLAIN, 9));
        version.setAlignmentX(Component.LEFT_ALIGNMENT);
        sidebar.add(version);
        return sidebar;
    }

    private JButton sidebarItem(String icon, String text, boolean active) {
        JButton button = new JButton("  " + icon + "     " + text);
        button.setAlignmentX(Component.LEFT_ALIGNMENT);
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 43));
        button.setPreferredSize(new Dimension(184, 43));
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setFont(new Font("Segoe UI", Font.BOLD, 12));
        button.setFocusPainted(false);
        button.setBorder(new EmptyBorder(0, 12, 0, 8));
        button.setBackground(active ? new Color(36, 59, 91) : UiStyle.NAVY);
        button.setForeground(active ? Color.WHITE : new Color(174, 190, 212));
        button.setOpaque(true);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent event) {
                if (!active) button.setBackground(UiStyle.NAVY_LIGHT);
            }
            @Override public void mouseExited(MouseEvent event) {
                if (!active) button.setBackground(UiStyle.NAVY);
            }
        });
        return button;
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Color.WHITE);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UiStyle.BORDER),
                new EmptyBorder(17, 27, 17, 28)));
        JPanel welcome = new JPanel();
        welcome.setOpaque(false);
        welcome.setLayout(new BoxLayout(welcome, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Қауіпсіздік орталығы");
        title.setForeground(UiStyle.TEXT);
        title.setFont(new Font("Segoe UI", Font.BOLD, 17));
        JLabel subtitle = new JLabel("Барлық құпиясөздеріңіз бір қорғалған кеңістікте");
        subtitle.setForeground(UiStyle.MUTED);
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        welcome.add(title);
        welcome.add(Box.createVerticalStrut(3));
        welcome.add(subtitle);
        header.add(welcome, BorderLayout.WEST);

        JButton lock = UiStyle.button("Қойманы құлыптау  ↗", false);
        lock.addActionListener(event -> closeSession(true));
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        right.setOpaque(false);
        JLabel locked = new JLabel("●  Шифрланған сессия");
        locked.setForeground(UiStyle.SUCCESS);
        locked.setFont(new Font("Segoe UI", Font.BOLD, 11));
        locked.setBorder(new EmptyBorder(0, 0, 0, 18));
        right.add(locked);
        right.add(lock);
        header.add(right, BorderLayout.EAST);
        return header;
    }

    private JPanel buildContent() {
        JPanel content = new JPanel(new BorderLayout(0, 18));
        content.setBackground(UiStyle.BACKGROUND);
        content.setBorder(new EmptyBorder(24, 27, 20, 28));

        JPanel top = new JPanel(new BorderLayout(0, 17));
        top.setOpaque(false);
        JPanel pageTitle = new JPanel(new BorderLayout());
        pageTitle.setOpaque(false);
        JPanel heading = new JPanel();
        heading.setOpaque(false);
        heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Менің қоймам");
        title.setFont(new Font("Segoe UI", Font.BOLD, 24));
        title.setForeground(UiStyle.TEXT);
        JLabel description = new JLabel("Аккаунттарды басқарыңыз және құпиясөздердің сапасын бақылаңыз.");
        description.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        description.setForeground(UiStyle.MUTED);
        heading.add(title);
        heading.add(Box.createVerticalStrut(4));
        heading.add(description);
        pageTitle.add(heading, BorderLayout.WEST);
        JButton securityReport = UiStyle.button("Қауіпсіздікті талдау", false);
        securityReport.addActionListener(event -> showSecurityReport());
        pageTitle.add(securityReport, BorderLayout.EAST);
        top.add(pageTitle, BorderLayout.NORTH);

        JPanel metrics = new JPanel(new GridLayout(1, 3, 13, 0));
        metrics.setOpaque(false);
        metrics.add(metricCard("БАРЛЫҚ ЖАЗБА", totalValue, "Сақталған аккаунттар", new Color(48, 113, 222)));
        metrics.add(metricCard("КҮШТІ ПАРОЛЬДЕР", strongValue, "Жақсы қорғалған аккаунттар", UiStyle.SUCCESS));
        metrics.add(metricCard("НАЗАР АУДАРУ КЕРЕК", attentionValue, "Орташа немесе әлсіз", UiStyle.WARNING));
        top.add(metrics, BorderLayout.CENTER);
        content.add(top, BorderLayout.NORTH);

        JPanel vaultCard = new RoundedPanel(Color.WHITE, 18);
        vaultCard.setLayout(new BorderLayout(0, 14));
        vaultCard.setBorder(new EmptyBorder(18, 19, 14, 19));
        JPanel toolbar = new JPanel(new BorderLayout(12, 0));
        toolbar.setOpaque(false);
        JPanel searchWrap = new JPanel(new BorderLayout(9, 0));
        searchWrap.setOpaque(true);
        searchWrap.setBackground(new Color(247, 249, 252));
        searchWrap.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiStyle.BORDER), new EmptyBorder(0, 12, 0, 12)));
        JLabel searchIcon = new JLabel("⌕");
        searchIcon.setFont(new Font("Segoe UI", Font.PLAIN, 22));
        searchIcon.setForeground(UiStyle.MUTED);
        searchField.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        searchField.setForeground(UiStyle.TEXT);
        searchField.setBorder(BorderFactory.createEmptyBorder(10, 0, 10, 0));
        searchField.setOpaque(false);
        searchField.setToolTipText("Қызмет, сайт немесе логин бойынша іздеу");
        searchWrap.add(searchIcon, BorderLayout.WEST);
        searchWrap.add(searchField, BorderLayout.CENTER);
        searchWrap.setPreferredSize(new Dimension(340, 40));
        toolbar.add(searchWrap, BorderLayout.WEST);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 7, 0));
        actions.setOpaque(false);
        JButton backupButton = UiStyle.button("Резервтік көшірме", false);
        JButton refreshButton = UiStyle.button("↻", false);
        refreshButton.setToolTipText("Жаңарту");
        JButton addButton = UiStyle.button("+  Жаңа жазба", true);
        backupButton.addActionListener(event -> createBackup());
        refreshButton.addActionListener(event -> reloadEntries());
        addButton.addActionListener(event -> addEntry());
        actions.add(backupButton);
        actions.add(refreshButton);
        actions.add(addButton);
        toolbar.add(actions, BorderLayout.EAST);
        vaultCard.add(toolbar, BorderLayout.NORTH);

        table.setRowSorter(sorter);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(44);
        table.setFillsViewportHeight(true);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(new Color(239, 242, 247));
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setSelectionBackground(new Color(233, 241, 255));
        table.setSelectionForeground(UiStyle.TEXT);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        table.setForeground(UiStyle.TEXT);
        table.setBackground(Color.WHITE);
        JTableHeader tableHeader = table.getTableHeader();
        tableHeader.setFont(new Font("Segoe UI", Font.BOLD, 10));
        tableHeader.setBackground(new Color(247, 249, 252));
        tableHeader.setForeground(UiStyle.MUTED);
        tableHeader.setPreferredSize(new Dimension(0, 39));
        tableHeader.setReorderingAllowed(false);
        table.setDefaultRenderer(Object.class, new BodyCellRenderer());
        table.getColumnModel().getColumn(0).setPreferredWidth(190);
        table.getColumnModel().getColumn(1).setPreferredWidth(200);
        table.getColumnModel().getColumn(2).setPreferredWidth(210);
        table.getColumnModel().getColumn(3).setPreferredWidth(125);
        table.getColumnModel().getColumn(4).setPreferredWidth(150);
        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(BorderFactory.createLineBorder(UiStyle.BORDER));
        scrollPane.getViewport().setBackground(Color.WHITE);
        vaultCard.add(scrollPane, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout());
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
        JPanel info = new JPanel();
        info.setOpaque(false);
        countLabel.setForeground(UiStyle.MUTED);
        countLabel.setFont(new Font("Segoe UI", Font.BOLD, 11));
        statusLabel.setForeground(UiStyle.SUCCESS);
        statusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        info.add(countLabel);
        info.add(new JLabel("  •  "));
        info.add(statusLabel);
        footer.add(info, BorderLayout.EAST);
        vaultCard.add(footer, BorderLayout.SOUTH);
        content.add(vaultCard, BorderLayout.CENTER);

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
        return content;
    }

    private JPanel metricCard(String caption, JLabel value, String hint, Color accent) {
        JPanel card = new RoundedPanel(Color.WHITE, 16);
        card.setLayout(new BorderLayout(12, 0));
        card.setBorder(new EmptyBorder(15, 17, 15, 17));
        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        JLabel title = new JLabel(caption);
        title.setForeground(UiStyle.MUTED);
        title.setFont(new Font("Segoe UI", Font.BOLD, 9));
        value.setForeground(UiStyle.TEXT);
        JLabel foot = new JLabel(hint);
        foot.setForeground(UiStyle.MUTED);
        foot.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        text.add(title);
        text.add(Box.createVerticalStrut(6));
        text.add(value);
        text.add(Box.createVerticalStrut(3));
        text.add(foot);
        JLabel dot = new JLabel("●");
        dot.setForeground(accent);
        dot.setFont(new Font("Segoe UI", Font.BOLD, 21));
        card.add(text, BorderLayout.CENTER);
        card.add(dot, BorderLayout.EAST);
        return card;
    }

    private static JLabel metricValue(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("Segoe UI", Font.BOLD, 27));
        return label;
    }

    private void reloadEntries() {
        try {
            allEntries = vaultService.getEntries(session);
            applyFilter();
            updateMetrics();
            statusLabel.setText("Қойма жаңартылды • " + java.time.LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")));
        } catch (Exception exception) {
            showError("Деректерді оқу мүмкін болмады: " + safeMessage(exception));
        }
    }

    private void updateMetrics() {
        int strong = 0;
        int attention = 0;
        for (VaultEntry entry : allEntries) {
            PasswordStrength.Level level = PasswordStrength.assess(entry.password()).level();
            if (level == PasswordStrength.Level.STRONG) strong++;
            else attention++;
        }
        totalValue.setText(String.valueOf(allEntries.size()));
        strongValue.setText(String.valueOf(strong));
        attentionValue.setText(String.valueOf(attention));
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
                tableModel.addRow(new Object[]{entry.service(), entry.website(), entry.username(),
                        PasswordStrength.assess(entry.password()).label(), formatDate(entry.updatedAt())});
            }
        }
        countLabel.setText(tableModel.getRowCount() + " жазба көрсетілді");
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

    private void createBackup() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Шифрланған резервтік көшірмені сақтау");
        chooser.setSelectedFile(new java.io.File("vaultguard-backup-" +
                java.time.LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmm")) + ".vgb"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        Path destination = chooser.getSelectedFile().toPath();
        if (java.nio.file.Files.exists(destination)) {
            int answer = JOptionPane.showConfirmDialog(this, "Бұл файл бар. Үстінен жазылсын ба?",
                    "Растау", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (answer != JOptionPane.YES_OPTION) return;
        }
        try {
            vaultService.createEncryptedBackup(session, destination);
            showInfo("Резервтік көшірме сақталды:\n" + destination.toAbsolutePath()
                    + "\n\nЖазбалардың мазмұны AES-GCM арқылы шифрланған күйде сақталады.");
            statusLabel.setText("Резервтік көшірме жасалды");
        } catch (Exception exception) {
            showError("Резервтік көшірме жасау мүмкін болмады: " + safeMessage(exception));
        }
    }

    private void showSecurityReport() {
        List<VaultEntry> weak = new ArrayList<>();
        List<VaultEntry> medium = new ArrayList<>();
        int strong = 0;
        for (VaultEntry entry : allEntries) {
            PasswordStrength.Level level = PasswordStrength.assess(entry.password()).level();
            if (level == PasswordStrength.Level.WEAK) weak.add(entry);
            else if (level == PasswordStrength.Level.MEDIUM) medium.add(entry);
            else strong++;
        }
        StringBuilder report = new StringBuilder();
        report.append("ҚАУІПСІЗДІК ҚОРЫТЫНДЫСЫ\n\n")
                .append("Барлық аккаунт: ").append(allEntries.size()).append('\n')
                .append("Күшті парольдер: ").append(strong).append('\n')
                .append("Орташа парольдер: ").append(medium.size()).append('\n')
                .append("Әлсіз парольдер: ").append(weak.size()).append("\n\n");
        if (!weak.isEmpty()) {
            report.append("Әлсіз парольдері бар аккаунттар:\n");
            for (VaultEntry entry : weak) report.append(" • ").append(entry.service()).append('\n');
            report.append('\n');
        }
        if (!medium.isEmpty()) {
            report.append("Жақсартуды қажет етеді:\n");
            for (VaultEntry entry : medium) report.append(" • ").append(entry.service()).append('\n');
            report.append('\n');
        }
        report.append("Ұсыныс: әр сервиске жеке, кемінде 14 таңбалық пароль қолданыңыз.\n")
                .append("Бағалау ұзындық пен таңбалар жиынына негізделген; деректердің бұзылу базасымен салыстыру жасалмайды.");
        JTextArea area = new JTextArea(report.toString(), 18, 43);
        area.setEditable(false);
        area.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        area.setBackground(new Color(248, 250, 253));
        area.setBorder(new EmptyBorder(14, 14, 14, 14));
        JOptionPane.showMessageDialog(this, new JScrollPane(area), "VaultGuard — қауіпсіздік есебі",
                JOptionPane.INFORMATION_MESSAGE);
    }

    private void closeSession(boolean reopenUnlockScreen) {
        if (sessionClosed) return;
        sessionClosed = true;
        session.close();
        allEntries.clear();
        tableEntries.clear();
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

    private static final class BodyCellRenderer extends DefaultTableCellRenderer {
        @Override public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                                  boolean focused, int row, int column) {
            super.getTableCellRendererComponent(table, value, selected, focused, row, column);
            setBorder(new EmptyBorder(0, 10, 0, 8));
            setFont(new Font("Segoe UI", column == 0 ? Font.BOLD : Font.PLAIN, 12));
            if (!selected) {
                setBackground(Color.WHITE);
                setForeground(column == 0 ? UiStyle.TEXT : UiStyle.MUTED);
            }
            if (column == 3 && !selected) {
                String level = String.valueOf(value);
                if ("Күшті".equals(level)) setForeground(UiStyle.SUCCESS);
                else if ("Орташа".equals(level)) setForeground(UiStyle.WARNING);
                else setForeground(UiStyle.DANGER);
                setFont(new Font("Segoe UI", Font.BOLD, 11));
            }
            return this;
        }
    }

    private static final class RoundedPanel extends JPanel {
        private final Color background;
        private final int radius;
        RoundedPanel(Color background, int radius) {
            this.background = background;
            this.radius = radius;
            setOpaque(false);
        }
        @Override protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(background);
            g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
            g.setColor(new Color(230, 235, 243));
            g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
            g.dispose();
            super.paintComponent(graphics);
        }
    }
}
