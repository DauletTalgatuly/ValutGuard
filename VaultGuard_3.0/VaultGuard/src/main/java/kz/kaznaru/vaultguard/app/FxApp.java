package kz.kaznaru.vaultguard.app;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import kz.kaznaru.vaultguard.crypto.CryptoService;
import kz.kaznaru.vaultguard.crypto.VaultSession;
import kz.kaznaru.vaultguard.db.DatabaseManager;
import kz.kaznaru.vaultguard.db.VaultRepository;
import kz.kaznaru.vaultguard.model.VaultEntry;
import kz.kaznaru.vaultguard.service.VaultService;
import kz.kaznaru.vaultguard.util.PasswordGenerator;
import kz.kaznaru.vaultguard.util.PasswordStrength;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** JavaFX desktop client. All vault operations remain in VaultService. */
public final class FxApp extends Application {
    private VaultService service;
    private Path databasePath;
    private Stage stage;
    private VaultSession session;
    private final List<VaultEntry> entries = new ArrayList<>();
    private final TableView<VaultEntry> table = new TableView<>();
    private final TextField search = new TextField();
    private final Label status = new Label("Encrypted local vault");
    private final BorderPane shell = new BorderPane();
    private String section = "Dashboard";

    @Override public void start(Stage primaryStage) {
        stage = primaryStage;
        try {
            Path dir = Path.of(System.getProperty("user.home"), ".vaultguard");
            Files.createDirectories(dir);
            try { Files.setPosixFilePermissions(dir, java.nio.file.attribute.PosixFilePermissions.fromString("rwx------")); }
            catch (UnsupportedOperationException ignored) { }
            databasePath = dir.resolve("vault.db");
            DatabaseManager db = new DatabaseManager(databasePath);
            db.initialize();
            service = new VaultService(new VaultRepository(db), new CryptoService());
            stage.setTitle("VaultGuard | Secure Password Manager");
            stage.setMinWidth(980); stage.setMinHeight(680);
            stage.setOnCloseRequest(e -> lock(false));
            showAuth();
        } catch (Exception ex) { error("Could not start VaultGuard", ex); Platform.exit(); }
    }

    private void showAuth() {
        boolean creating;
        try { creating = !service.vaultExists(); } catch (SQLException e) { error("Vault status could not be read", e); return; }
        VBox card = new VBox(16); card.getStyleClass().add("auth-card"); card.setMaxWidth(440);
        Label logo = new Label("V"); logo.getStyleClass().add("logo");
        Label title = new Label(creating ? "Create your secure vault" : "Unlock your vault"); title.getStyleClass().add("title");
        Label subtitle = new Label(creating ? "One master password protects your encrypted credentials." : "Your vault is stored locally and encrypted."); subtitle.getStyleClass().add("muted"); subtitle.setWrapText(true);
        PasswordField master = new PasswordField(); master.setPromptText("Master password (12+ characters)");
        PasswordField confirm = new PasswordField(); confirm.setPromptText("Confirm master password"); confirm.setVisible(creating); confirm.setManaged(creating);
        Label strength = new Label("Use a long, unique password."); strength.getStyleClass().add("muted");
        master.textProperty().addListener((o, before, value) -> strength.setText(value.isEmpty() ? "Use a long, unique password." : "Password strength: " + PasswordStrength.assess(value).label()));
        Label message = new Label(); message.getStyleClass().add("error"); message.setWrapText(true);
        Button action = new Button(creating ? "Create secure vault" : "Unlock vault"); action.getStyleClass().add("primary"); action.setMaxWidth(Double.MAX_VALUE);
        action.setOnAction(e -> {
            char[] p = master.getText().toCharArray(), c = confirm.getText().toCharArray();
            try {
                if (p.length == 0) throw new IllegalArgumentException("Enter a master password.");
                if (creating && p.length < 12) throw new IllegalArgumentException("Use at least 12 characters.");
                if (creating && !Arrays.equals(p, c)) throw new IllegalArgumentException("The passwords do not match.");
                session = creating ? service.createVault(p) : service.unlock(p);
                master.clear(); confirm.clear(); refresh(); showDashboard();
            } catch (Exception ex) { message.setText(ex.getMessage() == null ? "Authentication failed." : ex.getMessage()); }
            finally { Arrays.fill(p, '\0'); Arrays.fill(c, '\0'); master.clear(); confirm.clear(); }
        });
        HBox confirmControl = revealable(confirm); confirmControl.setVisible(creating); confirmControl.setManaged(creating);
        card.getChildren().addAll(logo, new Label("VaultGuard"), title, subtitle, revealable(master), strength, confirmControl,
                styledText("Requirements: 12+ characters • confirmation must match", "tiny"), message, action,
                styledText("AES-256-GCM • PBKDF2-SHA256 • stored on this device", "muted"));
        VBox center = new VBox(card); center.setAlignment(Pos.CENTER); center.setPadding(new Insets(36)); center.getStyleClass().add("auth-bg");
        Scene scene = new Scene(center, 1100, 760); scene.getStylesheets().add(getClass().getResource("/vaultguard.css").toExternalForm());
        stage.setScene(scene); stage.show(); master.requestFocus();
    }

    private void showDashboard() {
        shell.getStyleClass().add("app-bg"); shell.setLeft(sidebar()); shell.setCenter(content());
        Scene scene = new Scene(shell, 1220, 800); scene.getStylesheets().add(getClass().getResource("/vaultguard.css").toExternalForm());
        stage.setScene(scene); stage.show();
    }

    private VBox sidebar() {
        VBox side = new VBox(8); side.getStyleClass().add("sidebar"); side.setPrefWidth(230); side.setPadding(new Insets(22, 14, 18, 14));
        HBox brand = new HBox(10, new Label("V"), new VBox(2, styledText("VaultGuard", "brand"), styledText("SECURE PASSWORD MANAGER", "tiny")));
        brand.getChildren().getFirst().getStyleClass().add("logo-small"); brand.setAlignment(Pos.CENTER_LEFT); brand.setPadding(new Insets(4, 8, 26, 8));
        side.getChildren().add(brand);
        for (String item : List.of("Dashboard", "All Passwords", "Password Generator", "Security Center", "Backup & Restore", "Settings")) {
            Button b = new Button(item); b.getStyleClass().add("nav-button"); b.setMaxWidth(Double.MAX_VALUE); b.setAlignment(Pos.CENTER_LEFT);
            b.setOnAction(e -> { section = item; renderContent(); }); side.getChildren().add(b);
        }
        Region spacer = new Region(); VBox.setVgrow(spacer, Priority.ALWAYS); side.getChildren().add(spacer);
        Label protectedLabel = styledText("●  Vault protected", "secure"); side.getChildren().addAll(protectedLabel, new Separator());
        Button lock = new Button("Lock vault"); lock.getStyleClass().add("nav-button"); lock.setMaxWidth(Double.MAX_VALUE); lock.setOnAction(e -> lock(true)); side.getChildren().add(lock);
        return side;
    }

    private VBox content() {
        VBox pane = new VBox(20); pane.setPadding(new Insets(30, 34, 24, 34)); pane.getStyleClass().add("workspace");
        HBox head = new HBox(14); head.setAlignment(Pos.CENTER_LEFT);
        VBox heading = new VBox(4, styledText("Your passwords, under control.", "muted"), styledText("Welcome back", "page-title"));
        Region push = new Region(); HBox.setHgrow(push, Priority.ALWAYS);
        search.setPromptText("Search services or usernames"); search.setPrefWidth(270); search.textProperty().addListener((o,a,b)->renderTable());
        Button add = new Button("＋  Add password"); add.getStyleClass().add("primary"); add.setOnAction(e -> edit(null));
        head.getChildren().addAll(heading, push, search, add); pane.getChildren().add(head);
        StackPane view = new StackPane(); VBox.setVgrow(view, Priority.ALWAYS); view.setId("content-view"); pane.getChildren().add(view);
        shell.setUserData(view); renderContent();
        HBox foot = new HBox(status); foot.getStyleClass().add("footer"); pane.getChildren().add(foot);
        return pane;
    }

    private void renderContent() {
        if (shell.getUserData() == null) return;
        StackPane view = (StackPane) shell.getUserData(); view.getChildren().clear();
        switch (section) {
            case "Password Generator" -> view.getChildren().add(generatorPage());
            case "Security Center" -> view.getChildren().add(securityPage());
            case "Backup & Restore" -> view.getChildren().add(backupPage());
            case "Settings" -> view.getChildren().add(settingsPage());
            case "All Passwords" -> view.getChildren().add(passwordsPage());
            default -> view.getChildren().add(dashboardPage());
        }
    }

    private VBox dashboardPage() {
        VBox page = new VBox(18); Label title = styledText("Security overview", "section-title");
        long weak = entries.stream().filter(x -> PasswordStrength.assess(x.password()).level() == PasswordStrength.Level.WEAK).count();
        long strong = entries.stream().filter(x -> PasswordStrength.assess(x.password()).level() == PasswordStrength.Level.STRONG).count();
        int score = entries.isEmpty() ? 100 : (int)Math.round(strong * 100.0 / entries.size());
        HBox cards = new HBox(14, metric("Total passwords", "" + entries.size()), metric("Strong passwords", "" + strong), metric("Needs attention", "" + weak), metric("Security score", score + "%"));
        cards.getChildren().forEach(n -> HBox.setHgrow(n, Priority.ALWAYS));
        VBox recent = new VBox(12, styledText("Recently updated", "section-title"), passwordsPage());
        page.getChildren().addAll(title, cards, recent); VBox.setVgrow(recent, Priority.ALWAYS); return page;
    }

    private VBox passwordsPage() {
        configureTable();
        HBox actions = new HBox(8); Button edit = new Button("Edit"), remove = new Button("Delete"), copyUser = new Button("Copy username"), copyPass = new Button("Copy password"), reveal = new Button("Show password");
        edit.setOnAction(e -> edit(table.getSelectionModel().getSelectedItem()));
        remove.setOnAction(e -> delete()); copyUser.setOnAction(e -> copy(false)); copyPass.setOnAction(e -> copy(true)); reveal.setOnAction(e -> reveal());
        actions.getChildren().addAll(edit, remove, copyUser, copyPass, reveal);
        VBox box = new VBox(12, actions, table); VBox.setVgrow(table, Priority.ALWAYS); return box;
    }

    private void configureTable() {
        if (!table.getColumns().isEmpty()) return;
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        table.getColumns().add(column("Service", VaultEntry::service)); table.getColumns().add(column("Website", VaultEntry::website));
        table.getColumns().add(column("Username / Email", VaultEntry::username));
        table.getColumns().add(column("Strength", x -> PasswordStrength.assess(x.password()).label()));
        table.getColumns().add(column("Updated", VaultEntry::updatedAt));
        table.setItems(FXCollections.observableArrayList()); renderTable();
    }
    private TableColumn<VaultEntry,String> column(String name, java.util.function.Function<VaultEntry,String> f) {
        TableColumn<VaultEntry,String> c = new TableColumn<>(name); c.setCellValueFactory(v -> new SimpleStringProperty(f.apply(v.getValue()))); return c;
    }
    private void renderTable() {
        if (table.getItems() == null) return;
        String q = search.getText() == null ? "" : search.getText().toLowerCase();
        table.setItems(FXCollections.observableArrayList(entries.stream().filter(x -> (x.service()+" "+x.website()+" "+x.username()).toLowerCase().contains(q)).toList()));
    }

    private VBox generatorPage() {
        VBox box = pageBox("Password generator", "Generate a unique password locally with SecureRandom.");
        Slider length = new Slider(12, 64, 20); length.setShowTickLabels(true); length.setMajorTickUnit(13); length.setBlockIncrement(1);
        TextField generated = new TextField(PasswordGenerator.generate(20)); generated.setEditable(false); generated.getStyleClass().add("generated");
        Label strength = new Label(); Runnable assess = () -> strength.setText("Strength: " + PasswordStrength.assess(generated.getText()).label()); assess.run();
        Button make = new Button("Generate"), copy = new Button("Copy"); make.getStyleClass().add("primary");
        make.setOnAction(e -> { generated.setText(PasswordGenerator.generate((int)length.getValue())); assess.run(); }); copy.setOnAction(e -> clipboard(generated.getText()));
        box.getChildren().addAll(new Label("Length: 12–64"), length, generated, new HBox(10, make, copy, strength)); return box;
    }

    private VBox securityPage() {
        long weak=0, medium=0, strong=0; java.util.Set<String> seen = new java.util.HashSet<>(); int dup=0;
        for (VaultEntry e:entries) { switch(PasswordStrength.assess(e.password()).level()){case WEAK->weak++;case MEDIUM->medium++;case STRONG->strong++;} if(!seen.add(e.password()))dup++; }
        int score = entries.isEmpty()?100:(int)Math.round((strong + medium*.5)*100.0/entries.size());
        VBox box=pageBox("Security center", "Local strength estimate only. No passwords leave this device.");
        ProgressBar bar=new ProgressBar(score/100.0); bar.setMaxWidth(Double.MAX_VALUE);
        box.getChildren().addAll(metric("Strong passwords", ""+strong), metric("Weak passwords", ""+weak), metric("Duplicate password occurrences", ""+dup), metric("Security score", score+"%"), bar,
                styledText("Strength distribution", "section-title"), new Label("Strong  " + strong + "     Medium  " + medium + "     Weak  " + weak)); return box;
    }

    private VBox backupPage() {
        VBox box=pageBox("Backup & restore", "Backups contain the vault database; credential payloads remain AES-GCM encrypted.");
        Button backup=new Button("Create encrypted backup"); backup.getStyleClass().add("primary"); backup.setOnAction(e->createBackup());
        Button restore=new Button("Restore backup"); restore.setOnAction(e->restoreBackup());
        Label note=new Label("The backup is checked against this vault and every encrypted entry is authenticated before data is replaced."); note.setWrapText(true); note.getStyleClass().add("muted");
        box.getChildren().addAll(backup,restore,note); return box;
    }
    private VBox settingsPage() {
        VBox box=pageBox("Settings", "VaultGuard stores its encrypted SQLite vault on this device.");
        box.getChildren().addAll(new Label("Database: " + databasePath), new Label("Java: " + System.getProperty("java.version")), new Label("Encryption: AES-256-GCM / PBKDF2-HMAC-SHA256")); return box;
    }
    private VBox pageBox(String title,String subtitle){ VBox b=new VBox(16); b.getStyleClass().add("panel"); b.setPadding(new Insets(24)); b.getChildren().addAll(styledText(title,"section-title"),styledText(subtitle,"muted")); return b; }
    private VBox metric(String name,String value){ VBox b=new VBox(8,styledText(name,"muted"),styledText(value,"metric")); b.getStyleClass().add("metric-card"); b.setPadding(new Insets(20)); return b; }

    private void edit(VaultEntry old) {
        Dialog<VaultEntry> d=new Dialog<>(); d.setTitle(old==null?"Add password":"Edit password"); d.getDialogPane().getButtonTypes().addAll(ButtonType.OK,ButtonType.CANCEL);
        TextField serviceField=new TextField(old==null?"":old.service()), site=new TextField(old==null?"":old.website()), user=new TextField(old==null?"":old.username());
        PasswordField pass=new PasswordField(); pass.setText(old==null?"":old.password()); TextArea notes=new TextArea(old==null?"":old.notes()); notes.setPrefRowCount(3);
        GridPane grid=new GridPane(); grid.setHgap(12);grid.setVgap(10);int r=0; for(Object[] row:new Object[][]{{"Service",serviceField},{"Website / URL",site},{"Username / email",user},{"Password",pass},{"Notes",notes}}){grid.add(new Label((String)row[0]),0,r);grid.add((javafx.scene.Node)row[1],1,r++);} d.getDialogPane().setContent(grid);
        d.setResultConverter(bt->{if(bt!=ButtonType.OK)return null;if(serviceField.getText().isBlank()||pass.getText().isBlank()){error("Service and password are required.",null);return null;}return new VaultEntry(old==null?0:old.id(),serviceField.getText().trim(),site.getText().trim(),user.getText().trim(),pass.getText(),notes.getText(),old==null?"":old.createdAt(),old==null?"":old.updatedAt());});
        d.showAndWait().ifPresent(v->{try{service.saveEntry(session,v);refresh();status.setText("Password saved");}catch(Exception ex){error("Could not save password",ex);}});
    }
    private void delete(){VaultEntry e=table.getSelectionModel().getSelectedItem();if(e==null)return;Alert a=new Alert(Alert.AlertType.CONFIRMATION,"Delete ‘"+e.service()+"’ permanently?",ButtonType.CANCEL,ButtonType.OK);a.showAndWait().filter(x->x==ButtonType.OK).ifPresent(x->{try{service.deleteEntry(session,e.id());refresh();}catch(Exception ex){error("Delete failed",ex);}});}
    private void copy(boolean password){VaultEntry e=table.getSelectionModel().getSelectedItem();if(e==null)return;clipboard(password?e.password():e.username());status.setText(password?"Password copied; clipboard clears in 30 seconds":"Username copied");if(password){String value=e.password();javafx.animation.PauseTransition timer=new javafx.animation.PauseTransition(javafx.util.Duration.seconds(30));timer.setOnFinished(x->{if(Clipboard.getSystemClipboard().hasString()&&value.equals(Clipboard.getSystemClipboard().getString()))clipboard("");});timer.play();}}
    private void reveal(){VaultEntry e=table.getSelectionModel().getSelectedItem();if(e!=null){TextField f=new TextField(e.password());f.setEditable(false);Alert a=new Alert(Alert.AlertType.INFORMATION);a.setTitle("Password");a.setHeaderText(e.service());a.getDialogPane().setContent(f);a.showAndWait();f.clear();}}
    private void clipboard(String s){ClipboardContent c=new ClipboardContent();c.putString(s);Clipboard.getSystemClipboard().setContent(c);}
    private void createBackup(){FileChooser fc=new FileChooser();fc.setTitle("Save encrypted vault backup");fc.setInitialFileName("vaultguard-backup.vgb");fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("VaultGuard backup","*.vgb"));java.io.File f=fc.showSaveDialog(stage);if(f==null)return;try{service.createEncryptedBackup(session,f.toPath());status.setText("Encrypted backup created");new Alert(Alert.AlertType.INFORMATION,"Backup saved to:\n"+f).showAndWait();}catch(Exception ex){error("Backup failed",ex);}}
    private void restoreBackup(){FileChooser fc=new FileChooser();fc.setTitle("Select VaultGuard backup");fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("VaultGuard backup","*.vgb","*.db"));java.io.File f=fc.showOpenDialog(stage);if(f==null)return;Alert confirm=new Alert(Alert.AlertType.CONFIRMATION,"Replace the current vault with this backup? A copy of the current vault is recommended first.",ButtonType.CANCEL,ButtonType.OK);confirm.setHeaderText("Restore vault backup");if(confirm.showAndWait().orElse(ButtonType.CANCEL)!=ButtonType.OK)return;try{service.restoreEncryptedBackup(session,f.toPath());refresh();status.setText("Vault restored from backup");new Alert(Alert.AlertType.INFORMATION,"Vault backup restored successfully.").showAndWait();}catch(Exception ex){error("Backup could not be restored",ex);}}
    private void refresh(){try{entries.clear();entries.addAll(service.getEntries(session));renderTable();}catch(Exception e){error("Could not load vault entries",e);}}
    private void lock(boolean reopen){if(session!=null){session.close();session=null;}entries.clear();if(reopen&&stage!=null)showAuth();}
    private Label styledText(String text,String style){Label l=new Label(text);l.getStyleClass().add(style);return l;}
    private HBox revealable(PasswordField password){TextField visible=new TextField();visible.textProperty().bindBidirectional(password.textProperty());visible.setPromptText(password.getPromptText());visible.setVisible(false);visible.setManaged(false);Button toggle=new Button("Show");toggle.setOnAction(e->{boolean show=!visible.isVisible();visible.setVisible(show);visible.setManaged(show);password.setVisible(!show);password.setManaged(!show);toggle.setText(show?"Hide":"Show");(show?visible:password).requestFocus();});StackPane input=new StackPane(password,visible);HBox row=new HBox(8,input,toggle);HBox.setHgrow(input,Priority.ALWAYS);return row;}
    private void error(String title,Exception e){Alert a=new Alert(Alert.AlertType.ERROR);a.setTitle("VaultGuard");a.setHeaderText(title);a.setContentText(e==null?"":(e.getMessage()==null?e.getClass().getSimpleName():e.getMessage()));a.showAndWait();}
    public static void main(String[] args){launch(args);}
}
