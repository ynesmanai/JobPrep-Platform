package com.jobprep.controllers;

import com.jobprep.database.AdminDAO;
import com.jobprep.models.Offre;
import com.jobprep.models.User;
import com.jobprep.services.SessionManager;
import com.jobprep.services.ThemeManager;
import com.jobprep.services.NavigationManager;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.application.Platform;
import com.jobprep.services.LanguageManager;
import java.net.URL;
import java.util.List;
import java.util.Optional;
import java.util.ResourceBundle;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;

public class AdminDashboardController implements Initializable {

    // ── Sidebar / Header ──────────────────────────────────────────────────────
    @FXML private Label adminNameLabel;
    // ── KPI Cards ────────────────────────────────────────────────────────────
    @FXML private Label kpiUsersLabel;
    @FXML private Label kpiEtudiantsLabel;
    @FXML private Label kpiRecruteursLabel;
    @FXML private Label kpiOffresLabel;
    @FXML private Label kpiCandidaturesLabel;
    @FXML private Label kpiCVsLabel;
    // ── Charts ───────────────────────────────────────────────────────────────
    @FXML private PieChart userPieChart;
    @FXML private BarChart<String, Number> contratBarChart;
    @FXML private HBox pieLegendBox;
    @FXML private HBox barLegendBox;
    // ── Sections avec ancre ───────────────────────────────────────────────────
    @FXML private VBox recentUsersBox;
    @FXML private VBox recentUsersSection;   // ancre scroll → Dernières inscriptions
    @FXML private VBox usersSection;         // ancre scroll → Gestion utilisateurs
    @FXML private VBox offresSection;        // ancre scroll → Gestion offres
    // ── Users table section ───────────────────────────────────────────────────
    @FXML private VBox usersListBox;
    @FXML private TextField searchUsersField;
    // ── Offres table section ──────────────────────────────────────────────────
    @FXML private VBox offresListBox;
    @FXML private TextField searchOffresField;
    // ── ScrollPane principal ──────────────────────────────────────────────────
    @FXML private ScrollPane mainScrollPane;
    private final LanguageManager lang = LanguageManager.getInstance();
    private final AdminDAO adminDAO = new AdminDAO();
    private List<User>  allUsers;
    private List<Offre> allOffres;

    // Styles partagés pour les boutons du sidebar
    private static final String BTN_NORMAL =
            "-fx-background-color: transparent; -fx-text-fill: #94a3b8;" +
                    "-fx-font-size: 13; -fx-alignment: CENTER_LEFT;" +
                    "-fx-padding: 11 16; -fx-background-radius: 0; -fx-cursor: hand;";

    private static final String BTN_HOVER =
            "-fx-background-color: #1e293b; -fx-text-fill: #38bdf8;" +
                    "-fx-font-size: 13; -fx-alignment: CENTER_LEFT;" +
                    "-fx-padding: 11 16; -fx-background-radius: 0; -fx-cursor: hand;";

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        User admin = SessionManager.getInstance().getCurrentUser();
        if (admin != null)
            adminNameLabel.setText(admin.getPrenom() + " " + admin.getNom());

        loadStats();
        loadUsers();
        loadOffres();
        buildCharts();
        loadRecentUsers();
    }

    // ── Scroll vers sections ──────────────────────────────────────────────────

    /**
     * Appelé par le bouton "🕐  Dernières inscriptions" du sidebar.
     * Fait défiler le ScrollPane jusqu'à la section recentUsersSection.
     */
    @FXML
    private void scrollToRecentUsers() {
        scrollTo(recentUsersSection);
    }

    /**
     * Appelé par le bouton "👥  Gestion des utilisateurs" du sidebar.
     * Fait défiler le ScrollPane jusqu'à la section usersSection.
     */
    @FXML
    private void scrollToUsers() {
        scrollTo(usersSection);
    }

    /**
     * Appelé par le bouton "💼  Gestion des offres" du sidebar.
     * Fait défiler le ScrollPane jusqu'à la section offresSection.
     */
    @FXML
    private void scrollToOffres() {
        scrollTo(offresSection);
    }

    /**
     * Méthode utilitaire : calcule la position Y d'un nœud dans le contenu
     * du ScrollPane et y positionne le scroll.
     */
    private void scrollTo(javafx.scene.Node target) {
        Platform.runLater(() -> {
            double y = target.getBoundsInParent().getMinY();
            double contentHeight = mainScrollPane.getContent().getBoundsInLocal().getHeight();
            double viewportHeight = mainScrollPane.getViewportBounds().getHeight();
            // Évite de dépasser vvalue=1 si la section est trop proche du bas
            double vValue = Math.min(1.0, y / (contentHeight - viewportHeight));
            mainScrollPane.setVvalue(vValue);
        });
    }

    // ── Stats ─────────────────────────────────────────────────────────────────

    private void loadStats() {
        kpiUsersLabel.setText(String.valueOf(adminDAO.countUsers()));
        kpiEtudiantsLabel.setText(String.valueOf(adminDAO.countEtudiants()));
        kpiRecruteursLabel.setText(String.valueOf(adminDAO.countRecruteurs()));
        kpiOffresLabel.setText(String.valueOf(adminDAO.countOffres()));
        kpiCandidaturesLabel.setText(String.valueOf(adminDAO.countCandidatures()));
        kpiCVsLabel.setText(String.valueOf(adminDAO.countCVs()));
    }

    // ── Charts ────────────────────────────────────────────────────────────────

    private HBox createLegendItem(String color, String text) {
        Region box = new Region();
        box.setPrefSize(12, 12);
        box.setMinSize(12, 12);
        box.setStyle("-fx-background-color: " + color + "; -fx-background-radius: 3;");
        Label label = new Label(text);
        label.setStyle("-fx-text-fill: #1e293b; -fx-font-size: 12;");
        HBox h = new HBox(6, box, label);
        h.setAlignment(Pos.CENTER_LEFT);
        h.setMinWidth(80);
        return h;
    }

    private void buildCharts() {
        // ── PIE CHART ──
        userPieChart.getData().clear();
        pieLegendBox.getChildren().clear();
        int nbEtudiants  = adminDAO.countEtudiants();
        int nbRecruteurs = adminDAO.countRecruteurs();
        String blue   = "#3b82f6";
        String orange = "#f59e0b";
        ObservableList<PieChart.Data> data = FXCollections.observableArrayList(
                new PieChart.Data("Étudiants",  nbEtudiants),
                new PieChart.Data("Recruteurs", nbRecruteurs)
        );
        userPieChart.setData(data);
        userPieChart.setLegendVisible(false);
        userPieChart.setLabelsVisible(true);
        userPieChart.setTitle(null);
        Platform.runLater(() -> {
            data.get(0).getNode().setStyle("-fx-pie-color: " + blue   + ";");
            data.get(1).getNode().setStyle("-fx-pie-color: " + orange + ";");
        });
        pieLegendBox.getChildren().addAll(
                createLegendItem(blue,   "Étudiants ("  + nbEtudiants  + ")"),
                createLegendItem(orange, "Recruteurs (" + nbRecruteurs + ")")
        );

        // ── BAR CHART ──
        CategoryAxis xAxis = (CategoryAxis) contratBarChart.getXAxis();
        NumberAxis   yAxis = (NumberAxis)   contratBarChart.getYAxis();
        xAxis.setLabel("Type de contrat");
        yAxis.setLabel("Nombre d'offres");
        xAxis.setTickLabelsVisible(true);
        yAxis.setTickLabelsVisible(true);

        XYChart.Series<String, Number> series = new XYChart.Series<>();
        var dataMap = adminDAO.countOffresByContrat();
        String[] colors = {"#3b82f6", "#10b981", "#f59e0b", "#ef4444", "#8b5cf6"};
        int i = 0;
        contratBarChart.setAnimated(false);
        contratBarChart.getData().clear();
        barLegendBox.getChildren().clear();

        for (var entry : dataMap.entrySet()) {
            String type  = entry.getKey();
            int    count = entry.getValue();
            String color = colors[i % colors.length];
            i++;
            XYChart.Data<String, Number> d = new XYChart.Data<>(type, count);
            d.nodeProperty().addListener((obs, oldNode, node) -> {
                if (node == null) return;
                node.setStyle("-fx-bar-fill: " + color + ";");
                Tooltip.install(node, new Tooltip(type + " : " + count));
                StackPane stack = (StackPane) node;
                Label valueLabel = new Label(String.valueOf(count));
                valueLabel.setStyle("-fx-text-fill: #111; -fx-font-weight: bold;");
                stack.getChildren().add(valueLabel);
                StackPane.setAlignment(valueLabel, Pos.CENTER);
            });
            barLegendBox.getChildren().add(createLegendItem(color, type + " (" + count + ")"));
            series.getData().add(d);
        }
        barLegendBox.setVisible(true);
        barLegendBox.setManaged(true);
        contratBarChart.getData().add(series);
        contratBarChart.setLegendVisible(false);
        contratBarChart.setCategoryGap(20);
        contratBarChart.setBarGap(5);
        Platform.runLater(() -> contratBarChart.requestLayout());
    }

    // ── Dernières inscriptions ────────────────────────────────────────────────

    private void loadRecentUsers() {
        recentUsersBox.getChildren().clear();
        HBox header = recentRow(true, "Prénom", "Nom", "Email", "Rôle", "Inscrit le");
        recentUsersBox.getChildren().add(header);
        List<User> recents = adminDAO.getRecentUsers(5);
        if (recents.isEmpty()) {
            Label empty = new Label("Aucune inscription récente.");
            empty.setStyle("-fx-padding: 14; -fx-text-fill: #888;");
            recentUsersBox.getChildren().add(empty);
            return;
        }
        for (User u : recents) {
            String dateStr = "—";
            try {
                String ca = u.getCreatedAt();
                if (ca != null && ca.length() >= 10) dateStr = ca.substring(0, 10);
            } catch (Exception ignored) {}
            HBox row = recentRow(false,
                    u.getPrenom()    != null ? u.getPrenom()   : "—",
                    u.getNom()       != null ? u.getNom()      : "—",
                    u.getEmail()     != null ? u.getEmail()    : "—",
                    roleBadge(u.getRole()),
                    dateStr
            );
            recentUsersBox.getChildren().add(row);
        }
    }

    private HBox recentRow(boolean isHeader, String... cols) {
        HBox row = new HBox(0);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setMinHeight(isHeader ? 34 : 38);
        row.setStyle(isHeader
                ? "-fx-background-color: #1e3a5f; -fx-padding: 0 10; -fx-background-radius: 8;"
                : "-fx-background-color: white; -fx-padding: 0 10;" +
                "-fx-border-color: #f1f5f9; -fx-border-width: 0 0 1 0;");
        double[] widths = {100, 100, 200, 110, 110};
        for (int i = 0; i < cols.length; i++) {
            HBox cell = new HBox();
            cell.setAlignment(Pos.CENTER_LEFT);
            cell.setMinWidth(widths[i]);
            cell.setPrefWidth(widths[i]);
            cell.setPadding(new Insets(0, 8, 0, 8));
            Label lbl = new Label(cols[i]);
            lbl.setStyle(isHeader
                    ? "-fx-text-fill: #38bdf8; -fx-font-weight: bold; -fx-font-size: 12;"
                    : "-fx-text-fill: #374151; -fx-font-size: 12;");
            lbl.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(lbl, Priority.ALWAYS);
            cell.getChildren().add(lbl);
            row.getChildren().add(cell);
        }
        return row;
    }

    // ── Users ─────────────────────────────────────────────────────────────────

    private void loadUsers() {
        allUsers = adminDAO.getAllUsers();
        renderUsers(allUsers);
    }

    @FXML
    private void onSearchUsers() {
        String kw = searchUsersField.getText().trim().toLowerCase();
        if (kw.isEmpty()) {
            renderUsers(allUsers);
        } else {
            renderUsers(allUsers.stream()
                    .filter(u -> u.getNom().toLowerCase().contains(kw)
                            || u.getPrenom().toLowerCase().contains(kw)
                            || u.getEmail().toLowerCase().contains(kw)
                            || u.getRole().toLowerCase().contains(kw))
                    .toList());
        }
    }

    private void renderUsers(List<User> users) {
        usersListBox.getChildren().clear();
        HBox header = tableRow(true, null, "ID", "Prénom", "Nom", "Email", "Rôle", "Formation", "Action");
        usersListBox.getChildren().add(header);
        if (users.isEmpty()) {
            Label empty = new Label("Aucun utilisateur trouvé.");
            empty.setStyle("-fx-padding: 14; -fx-text-fill: #888;");
            usersListBox.getChildren().add(empty);
            return;
        }
        for (User u : users) {
            boolean isAdmin = "admin".equals(u.getRole());
            Button delBtn = new Button("🗑");
            delBtn.setStyle("-fx-background-color: #fee2e2; -fx-text-fill: #dc2626;" +
                    " -fx-border-color: #fca5a5; -fx-border-radius: 6;" +
                    " -fx-background-radius: 6; -fx-cursor: hand; -fx-padding: 4 10;");
            delBtn.setDisable(isAdmin);
            delBtn.setOnAction(e -> confirmDeleteUser(u));
            HBox row = tableRow(false, delBtn,
                    String.valueOf(u.getId()),
                    u.getPrenom()    != null ? u.getPrenom()    : "—",
                    u.getNom()       != null ? u.getNom()       : "—",
                    u.getEmail()     != null ? u.getEmail()     : "—",
                    roleBadge(u.getRole()),
                    u.getFormation() != null ? u.getFormation() : "—",
                    ""
            );
            usersListBox.getChildren().add(row);
        }
    }

    private void confirmDeleteUser(User u) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Supprimer l'utilisateur");
        confirm.setHeaderText("Supprimer " + u.getPrenom() + " " + u.getNom() + " ?");
        confirm.setContentText("Toutes les données liées (CVs, candidatures, offres) seront supprimées.");
        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            adminDAO.deleteUser(u.getId());
            loadStats(); loadUsers(); buildCharts();
        }
    }

    // ── Offres ────────────────────────────────────────────────────────────────

    private void loadOffres() {
        allOffres = adminDAO.getAllOffres();
        renderOffres(allOffres);
    }

    @FXML
    private void onSearchOffres() {
        String kw = searchOffresField.getText().trim().toLowerCase();
        if (kw.isEmpty()) {
            renderOffres(allOffres);
        } else {
            renderOffres(allOffres.stream()
                    .filter(o -> o.getTitre().toLowerCase().contains(kw)
                            || (o.getEntreprise()  != null && o.getEntreprise().toLowerCase().contains(kw))
                            || (o.getTypeContrat() != null && o.getTypeContrat().toLowerCase().contains(kw)))
                    .toList());
        }
    }

    private void renderOffres(List<Offre> offres) {
        offresListBox.getChildren().clear();
        HBox header = tableRow(true, null, "ID", "Titre", "Entreprise", "Localisation", "Contrat", "Salaire", "Action");
        offresListBox.getChildren().add(header);
        if (offres.isEmpty()) {
            Label empty = new Label("Aucune offre trouvée.");
            empty.setStyle("-fx-padding: 14; -fx-text-fill: #888;");
            offresListBox.getChildren().add(empty);
            return;
        }
        for (Offre o : offres) {
            Button delBtn = new Button("🗑");
            delBtn.setStyle("-fx-background-color: #fee2e2; -fx-text-fill: #dc2626;" +
                    " -fx-border-color: #fca5a5; -fx-border-radius: 6;" +
                    " -fx-background-radius: 6; -fx-cursor: hand; -fx-padding: 4 10;");
            delBtn.setOnAction(e -> confirmDeleteOffre(o));
            HBox row = tableRow(false, delBtn,
                    String.valueOf(o.getId()),
                    o.getTitre()        != null ? o.getTitre()        : "—",
                    o.getEntreprise()   != null ? o.getEntreprise()   : "—",
                    o.getLocalisation() != null ? o.getLocalisation() : "—",
                    o.getTypeContrat()  != null ? o.getTypeContrat()  : "—",
                    o.getSalaire()      != null ? o.getSalaire()      : "—",
                    ""
            );
            offresListBox.getChildren().add(row);
        }
    }

    private void confirmDeleteOffre(Offre o) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Supprimer l'offre");
        confirm.setHeaderText("Supprimer « " + o.getTitre() + " » ?");
        confirm.setContentText("Les candidatures liées à cette offre seront aussi supprimées.");
        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            adminDAO.deleteOffre(o.getId());
            loadStats(); loadOffres(); buildCharts();
        }
    }

    // ── Helpers UI ────────────────────────────────────────────────────────────

    private HBox tableRow(boolean isHeader, Button actionBtn, String... cols) {
        HBox row = new HBox(0);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setMinHeight(isHeader ? 36 : 40);
        row.setStyle(isHeader
                ? "-fx-background-color: #0d9488; -fx-padding: 0 10; -fx-background-radius: 8;"
                : "-fx-background-color: white; -fx-padding: 0 10; -fx-border-color: #e2e8f0;" +
                " -fx-border-width: 0 0 1 0;");
        double[] widths = {36, 80, 80, 160, 80, 100, 100, 60};
        for (int i = 0; i < cols.length; i++) {
            boolean isActionCol = (i == cols.length - 1 && actionBtn != null);
            HBox cell = new HBox();
            cell.setAlignment(Pos.CENTER_LEFT);
            cell.setMinWidth(i < widths.length ? widths[i] : 90);
            cell.setPrefWidth(i < widths.length ? widths[i] : 90);
            cell.setPadding(new Insets(0, 6, 0, 6));
            if (isActionCol) {
                cell.getChildren().add(actionBtn);
                cell.setAlignment(Pos.CENTER);
            } else {
                Label lbl = new Label(cols[i]);
                lbl.setWrapText(false);
                lbl.setStyle(isHeader
                        ? "-fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: 12;"
                        : "-fx-text-fill: #374151; -fx-font-size: 12;");
                lbl.setMaxWidth(Double.MAX_VALUE);
                HBox.setHgrow(lbl, Priority.ALWAYS);
                cell.getChildren().add(lbl);
            }
            row.getChildren().add(cell);
        }
        return row;
    }

    private String roleBadge(String role) {
        if (role == null) return "étudiant";
        return switch (role) {
            case "admin"     -> "⭐ admin";
            case "recruteur" -> "💼 recruteur";
            default          -> "🎓 étudiant";
        };
    }

    // ── Refresh / Logout ──────────────────────────────────────────────────────

    @FXML
    private void handleRefresh() {
        loadStats(); loadUsers(); loadOffres(); buildCharts(); loadRecentUsers();
    }

    @FXML
    private void handleLogout() {
        SessionManager.getInstance().logout();
        nav("/views/Login.fxml", 920, 580);
    }

    private void nav(String fxml, double w, double h) {
        Stage stage = (Stage) usersListBox.getScene().getWindow();
        NavigationManager.navigate(stage, fxml, w, h);
    }
}