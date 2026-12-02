package com.jobprep.controllers;

import com.jobprep.database.CVDAO;
import com.jobprep.models.CV;
import com.jobprep.models.User;
import com.jobprep.services.NavigationManager;
import com.jobprep.services.SessionManager;
import com.jobprep.services.ThemeManager;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import com.jobprep.services.LanguageManager;
import java.net.URL;
import java.util.Comparator;
import java.util.List;
import java.util.ResourceBundle;
import java.util.stream.Collectors;

public class MesCVController implements Initializable {

    @FXML private Label avatarLabel;
    @FXML private ImageView profileImage;
    @FXML private VBox cvsContainer;
    @FXML private Label nbCVLabel;
    @FXML private Label sidebarName;
    @FXML private ImageView photoView;

    @FXML private TextField searchField;
    @FXML private ComboBox<String> filterTemplate;
    @FXML private ComboBox<String> sortBox;
    @FXML private Label statTotalLabel;
    @FXML private Label statModerneLabel;
    @FXML private Label statClassiqueLabel;
    @FXML private Label statMinimalisteLabel;
    private final LanguageManager lang = LanguageManager.getInstance();
    private CVDAO cvDAO = new CVDAO();
    private User currentUser;
    private List<CV> allCVs;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        currentUser = SessionManager.getInstance().getCurrentUser();
        if (currentUser != null && sidebarName != null)
            sidebarName.setText(currentUser.getPrenom() + " " + currentUser.getNom());

        // Initialiser les ComboBox avec traductions
        filterTemplate.setItems(FXCollections.observableArrayList(
                lang.get("cvs.filter.all"),
                lang.get("cvs.filter.modern"),
                lang.get("cvs.filter.classic"),
                lang.get("cvs.filter.minimalist")
        ));
        filterTemplate.getSelectionModel().selectFirst();

        sortBox.setItems(FXCollections.observableArrayList(
                lang.get("cvs.sort.az"),
                lang.get("cvs.sort.za"),
                lang.get("cvs.sort.template")
        ));
        sortBox.getSelectionModel().selectFirst();

        loadCVs();

        User user = SessionManager.getInstance().getCurrentUser();
        if (user.getPhotoPath() != null && !user.getPhotoPath().isEmpty()) {
            photoView.setImage(new Image("file:" + user.getPhotoPath()));
            photoView.setVisible(true);
            avatarLabel.setVisible(false);
        } else {
            photoView.setVisible(false);
            avatarLabel.setVisible(true);
            String initiale = user.getPrenom() != null && !user.getPrenom().isEmpty()
                    ? user.getPrenom().substring(0, 1).toUpperCase() : "U";
            avatarLabel.setText(initiale);
        }
    }

    private void loadCVs() {
        allCVs = cvDAO.getByUserId(currentUser.getId());
        updateStats();
        applyFilters();
    }

    private void updateStats() {
        long total     = allCVs.size();
        long moderne   = allCVs.stream().filter(c -> "moderne".equals(c.getTemplate())   || c.getTemplate() == null).count();
        long classique = allCVs.stream().filter(c -> "classique".equals(c.getTemplate())).count();
        long minimal   = allCVs.stream().filter(c -> "minimaliste".equals(c.getTemplate())).count();

        nbCVLabel.setText(total + " CV(s)");
        statTotalLabel.setText(String.valueOf(total));
        statModerneLabel.setText(String.valueOf(moderne));
        statClassiqueLabel.setText(String.valueOf(classique));
        statMinimalisteLabel.setText(String.valueOf(minimal));
    }

    @FXML
    private void handleSearch() { applyFilters(); }

    @FXML
    private void handleFilter() { applyFilters(); }

    @FXML
    private void handleSort() { applyFilters(); }

    private void applyFilters() {
        String search   = searchField  != null && searchField.getText()  != null ? searchField.getText().toLowerCase().trim()  : "";
        String filterVal = filterTemplate != null ? filterTemplate.getValue() : lang.get("cvs.filter.all");
        String sort     = sortBox != null ? sortBox.getValue() : lang.get("cvs.sort.az");

        // Normalize filter value to internal key
        String template = normalizeTemplate(filterVal);

        List<CV> filtered = allCVs.stream()
                .filter(cv -> {
                    boolean matchSearch = search.isEmpty()
                            || cv.getTitre().toLowerCase().contains(search)
                            || (cv.getResumeObjectif() != null && cv.getResumeObjectif().toLowerCase().contains(search));
                    boolean matchTemplate = template == null
                            || template.equals(cv.getTemplate())
                            || (cv.getTemplate() == null && "moderne".equals(template));
                    return matchSearch && matchTemplate;
                })
                .sorted(getComparator(sort))
                .collect(Collectors.toList());

        renderCVs(filtered);
    }

    /** Converts the displayed (translated) filter value to the internal DB key */
    private String normalizeTemplate(String val) {
        if (val == null) return null;
        if (val.equals(lang.get("cvs.filter.all"))) return null;
        if (val.equals(lang.get("cvs.filter.modern"))) return "moderne";
        if (val.equals(lang.get("cvs.filter.classic"))) return "classique";
        if (val.equals(lang.get("cvs.filter.minimalist"))) return "minimaliste";
        // Fallback: already internal key
        return val;
    }

    private Comparator<CV> getComparator(String sort) {
        if (sort == null) return Comparator.comparing(CV::getTitre, String.CASE_INSENSITIVE_ORDER);
        if (sort.equals(lang.get("cvs.sort.za")))
            return Comparator.comparing(CV::getTitre, String.CASE_INSENSITIVE_ORDER).reversed();
        if (sort.equals(lang.get("cvs.sort.template")))
            return Comparator.comparing(cv -> cv.getTemplate() != null ? cv.getTemplate() : "moderne");
        return Comparator.comparing(CV::getTitre, String.CASE_INSENSITIVE_ORDER);
    }

    private void renderCVs(List<CV> cvs) {
        cvsContainer.getChildren().clear();
        if (cvs.isEmpty()) {
            VBox empty = new VBox(12);
            empty.setStyle("-fx-alignment: CENTER; -fx-padding: 60;");
            Label ico  = new Label("📄"); ico.setStyle("-fx-font-size: 48;");
            Label msg  = new Label(allCVs.isEmpty() ? lang.get("cvs.empty.title") : lang.get("cvs.no.result"));
            msg.setStyle("-fx-text-fill: #134e4a; -fx-font-size: 15;");
            Label hint = new Label(allCVs.isEmpty() ? lang.get("cvs.empty.hint") : lang.get("cvs.no.result.hint"));
            hint.setStyle("-fx-text-fill: #5f9f9d; -fx-font-size: 13;");
            empty.getChildren().addAll(ico, msg, hint);
            cvsContainer.getChildren().add(empty);
        } else {
            for (CV cv : cvs) cvsContainer.getChildren().add(createCVCard(cv));
        }
    }

    private HBox createCVCard(CV cv) {
        HBox card = new HBox(16);

        String accentColor = switch (cv.getTemplate() != null ? cv.getTemplate() : "moderne") {
            case "classique"   -> "#f59e0b";
            case "minimaliste" -> "#10b981";
            default            -> "#6366f1";
        };

        card.setStyle("-fx-background-color: #ffffff; -fx-padding: 18 22;"
                + " -fx-border-color: " + accentColor + "; -fx-border-radius: 12; -fx-border-width: 0 0 0 4;"
                + " -fx-background-radius: 12; -fx-cursor: hand;"
                + " -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.06), 10, 0, 0, 2);");
        card.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

        VBox iconBox = new VBox();
        iconBox.setAlignment(javafx.geometry.Pos.CENTER);
        iconBox.setStyle("-fx-background-color: " + accentColor + "22; -fx-background-radius: 10; -fx-padding: 10 14;");
        String ico = switch (cv.getTemplate() != null ? cv.getTemplate() : "moderne") {
            case "classique"   -> "📰";
            case "minimaliste" -> "⬜";
            default            -> "🎨";
        };
        Label iconLbl = new Label(ico);
        iconLbl.setStyle("-fx-font-size: 26;");
        iconBox.getChildren().add(iconLbl);

        VBox info = new VBox(4);
        HBox.setHgrow(info, Priority.ALWAYS);

        Label titre = new Label(cv.getTitre());
        titre.setStyle("-fx-text-fill: #0d2550; -fx-font-size: 15; -fx-font-weight: bold;");

        // Badge template — always show internal key capitalized
        String templateDisplay = (cv.getTemplate() != null ? cv.getTemplate() : "moderne").toUpperCase();
        Label templateBadge = new Label(templateDisplay);
        templateBadge.setStyle("-fx-background-color: " + accentColor + "22; -fx-text-fill: " + accentColor + ";"
                + "-fx-font-size: 10; -fx-font-weight: bold; -fx-padding: 2 8; -fx-background-radius: 4;");

        HBox badgeRow = new HBox(8);
        badgeRow.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        badgeRow.getChildren().add(templateBadge);

        Label resume = new Label(cv.getResumeObjectif() != null && !cv.getResumeObjectif().isEmpty()
                ? (cv.getResumeObjectif().length() > 90 ? cv.getResumeObjectif().substring(0, 90) + "…" : cv.getResumeObjectif())
                : lang.get("cvs.no.summary"));
        resume.setStyle("-fx-text-fill: #7090b0; -fx-font-size: 12;");
        resume.setWrapText(true);

        info.getChildren().addAll(titre, badgeRow, resume);

        HBox actions = new HBox(8);
        actions.setAlignment(javafx.geometry.Pos.CENTER_RIGHT);

        Button modifier = new Button(lang.get("cvs.btn.edit"));
        modifier.setStyle("-fx-background-color: #0d9488; -fx-text-fill: white;"
                + " -fx-font-size: 12; -fx-font-weight: bold; -fx-cursor: hand;"
                + " -fx-padding: 8 16; -fx-background-radius: 8;");
        modifier.setOnAction(e -> openCV(cv));

        Button dupliquer = new Button(lang.get("cvs.btn.duplicate"));
        dupliquer.setStyle("-fx-background-color: #f0fafa; -fx-text-fill: #0d9488;"
                + " -fx-font-size: 12; -fx-cursor: hand; -fx-padding: 8 14;"
                + " -fx-background-radius: 8; -fx-border-color: #c7e9e6; -fx-border-radius: 8;");
        dupliquer.setOnAction(e -> dupliquerCV(cv));

        Button suppr = new Button("🗑");
        suppr.setStyle("-fx-background-color: #fff0f0; -fx-text-fill: #e63946;"
                + " -fx-font-size: 12; -fx-cursor: hand; -fx-padding: 8 12;"
                + " -fx-background-radius: 8; -fx-border-color: #ffd0d0; -fx-border-radius: 8;");
        suppr.setOnAction(e -> supprimerCV(cv));

        actions.getChildren().addAll(modifier, dupliquer, suppr);
        card.getChildren().addAll(iconBox, info, actions);
        return card;
    }

    private void dupliquerCV(CV cv) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle(lang.get("cvs.duplicate.title"));
        confirm.setHeaderText(lang.get("cvs.duplicate.header"));
        confirm.setContentText(lang.get("cvs.duplicate.content"));
        confirm.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                CV copie = new CV();
                copie.setUserId(cv.getUserId());
                copie.setTitre(lang.get("cvs.duplicate.prefix") + " " + cv.getTitre());
                copie.setTemplate(cv.getTemplate());
                copie.setResumeObjectif(cv.getResumeObjectif());
                cvDAO.add(copie);
                loadCVs();
            }
        });
    }

    private void supprimerCV(CV cv) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle(lang.get("cvs.delete.title"));
        confirm.setHeaderText(lang.get("cvs.delete.header"));
        confirm.setContentText(lang.get("cvs.delete.content"));
        confirm.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                cvDAO.delete(cv.getId());
                loadCVs();
            }
        });
    }

    private void openCV(CV cv) {
        try {
            Stage stage = (Stage) cvsContainer.getScene().getWindow();
            boolean wasMaximized  = stage.isMaximized();
            boolean wasFullScreen = stage.isFullScreen();
            double w = stage.getWidth();
            double h = stage.getHeight();
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/views/CV.fxml"));
            Scene scene = new Scene(loader.load(), w > 0 ? w : 1200, h > 0 ? h : 720);
            ThemeManager.getInstance().setScene(scene);
            CVController ctrl = loader.getController();
            ctrl.loadCV(cv);
            if (wasMaximized)  stage.setMaximized(false);
            if (wasFullScreen) stage.setFullScreen(false);
            stage.setScene(scene);
            if (wasMaximized)  stage.setMaximized(true);
            if (wasFullScreen) stage.setFullScreen(true);
        } catch (Exception e) {
            System.out.println("Erreur ouverture CV: " + e.getMessage());
        }
    }

    @FXML private void handleNouveauCV() {
        Stage stage = (Stage) cvsContainer.getScene().getWindow();
        NavigationManager.navigate(stage, "/views/CV.fxml", 1200, 720);
    }

    @FXML private void handleRetour()    { nav("/views/Dashboard.fxml",    1100, 680); }
    @FXML private void goProfil()        { nav("/views/Profil.fxml",       1100, 700); }
    @FXML private void goCandidatures()  { nav("/views/Candidatures.fxml", 1200, 720); }
    @FXML private void goBonus()         { nav("/views/Bonus.fxml",        1200, 750); }
    @FXML private void goOffres()        { nav("/views/Offres.fxml",       1100, 680); }
    @FXML private void goIA()            { nav("/views/IAAssistant.fxml",  1100, 680); }
    @FXML private void handleLogout() {
        SessionManager.getInstance().logout();
        nav("/views/Login.fxml", 920, 580);
    }

    private void nav(String fxml, double w, double h) {
        Stage stage = (Stage) cvsContainer.getScene().getWindow();
        NavigationManager.navigate(stage, fxml, w, h);
    }
}
