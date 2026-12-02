package com.jobprep.controllers;

import com.jobprep.database.CandidatureDAO;
import com.jobprep.database.CVDAO;
import com.jobprep.models.Candidature;
import com.jobprep.models.Candidature.Statut;
import com.jobprep.models.CV;
import com.jobprep.models.User;
import com.jobprep.services.NavigationManager;
import com.jobprep.services.SessionManager;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.input.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import java.net.URL;
import java.util.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import com.jobprep.services.LanguageManager;
public class CandidaturesController implements Initializable {

    @FXML private Label sidebarName;
    @FXML private HBox kanbanBoard;
    @FXML private Label totalLabel;
    @FXML private Button btnBonus;
    @FXML private Label avatarLabel;
    @FXML private ImageView photoView;

    private final CandidatureDAO dao = new CandidatureDAO();
    private final CVDAO cvDAO = new CVDAO();
    private User currentUser;
    private final LanguageManager lang = LanguageManager.getInstance();
    private static final String[] COL_COLORS   = {"#e6f7f5","#fffbeb","#e0f2fe","#dcfce7","#fee2e2"};
    private static final String[] HEAD_COLORS  = {"#0d9488","#d97706","#0284c7","#059669","#dc2626"};
    private static final Statut[] STATUTS = Statut.values();

    private static final DataFormat CANDIDATURE_FORMAT = new DataFormat("application/candidature-id");
    private VBox draggedCard = null;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        currentUser = SessionManager.getInstance().getCurrentUser();
        if (currentUser != null && sidebarName != null)
            sidebarName.setText(currentUser.getPrenom() + " " + currentUser.getNom());
        if (currentUser != null && currentUser.isRecruteur()) {
            if (btnBonus != null) { btnBonus.setVisible(false); btnBonus.setManaged(false); }
        }
        buildKanban();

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

    private String[] getStatutLabels() {
        return new String[]{
                lang.get("candidatures.status.pending"),
                lang.get("candidatures.status.applied"),
                lang.get("candidatures.status.interview"),
                lang.get("candidatures.status.accepted"),
                lang.get("candidatures.status.rejected")
        };
    }

    private void buildKanban() {
        kanbanBoard.getChildren().clear();
        List<Candidature> all = dao.getByUser(currentUser.getId());
        totalLabel.setText(all.size() + " " + lang.get("candidatures.count"));

        Map<Statut, List<Candidature>> byStatut = new LinkedHashMap<>();
        for (Statut s : STATUTS) byStatut.put(s, new ArrayList<>());
        for (Candidature c : all) byStatut.get(c.getStatut()).add(c);

        String[] statutLabels = getStatutLabels();
        for (int i = 0; i < STATUTS.length; i++) {
            Statut statut = STATUTS[i];
            List<Candidature> cards = byStatut.get(statut);
            VBox column = buildColumn(statut, statutLabels[i], COL_COLORS[i], HEAD_COLORS[i], cards);
            HBox.setHgrow(column, Priority.ALWAYS);
            kanbanBoard.getChildren().add(column);
        }
    }

    private VBox buildColumn(Statut statut, String label, String bgColor, String headColor,
                             List<Candidature> cards) {
        VBox col = new VBox(12);
        col.setMinWidth(210);
        col.setStyle("-fx-background-color: " + bgColor + "; -fx-padding: 14;"
                + " -fx-background-radius: 14; -fx-border-radius: 14;");

        HBox header = new HBox(8);
        header.setAlignment(Pos.CENTER_LEFT);
        Label dot = new Label("●");
        dot.setStyle("-fx-text-fill: " + headColor + "; -fx-font-size: 14;");
        Label titre = new Label(label);
        titre.setStyle("-fx-text-fill: " + headColor + "; -fx-font-size: 13; -fx-font-weight: bold;");
        Label count = new Label(String.valueOf(cards.size()));
        count.setStyle("-fx-background-color: " + headColor + "; -fx-text-fill: white;"
                + " -fx-padding: 1 7; -fx-background-radius: 10; -fx-font-size: 11;");
        HBox.setHgrow(titre, Priority.ALWAYS);
        header.getChildren().addAll(dot, titre, count);

        VBox cardsBox = new VBox(10);
        cardsBox.setStyle("-fx-padding: 4 0 4 0;");
        cardsBox.setMinHeight(60);

        if (cards.isEmpty()) {
            Label empty = new Label(lang.get("candidatures.drag.hint"));
            empty.setStyle("-fx-text-fill: #99b8b6; -fx-font-size: 12; -fx-font-style: italic;"
                    + " -fx-padding: 12; -fx-alignment: CENTER;");
            cardsBox.getChildren().add(empty);
        } else {
            for (Candidature c : cards) cardsBox.getChildren().add(buildCard(c, headColor));
        }

        cardsBox.setOnDragOver(event -> {
            if (event.getGestureSource() != cardsBox && event.getDragboard().hasContent(CANDIDATURE_FORMAT)) {
                event.acceptTransferModes(TransferMode.MOVE);
                col.setStyle("-fx-background-color: " + bgColor + "; -fx-padding: 14;"
                        + " -fx-background-radius: 14; -fx-border-radius: 14;"
                        + " -fx-border-color: " + headColor + "; -fx-border-width: 2;");
            }
            event.consume();
        });

        cardsBox.setOnDragExited(event -> {
            col.setStyle("-fx-background-color: " + bgColor + "; -fx-padding: 14;"
                    + " -fx-background-radius: 14; -fx-border-radius: 14;");
            event.consume();
        });

        cardsBox.setOnDragDropped(event -> {
            Dragboard db = event.getDragboard();
            boolean success = false;
            if (db.hasContent(CANDIDATURE_FORMAT)) {
                int candidatureId = (int) db.getContent(CANDIDATURE_FORMAT);
                dao.updateStatut(candidatureId, statut);
                success = true;
            }
            event.setDropCompleted(success);
            event.consume();
            if (success) buildKanban();
        });

        ScrollPane scroll = new ScrollPane(cardsBox);
        scroll.setFitToWidth(true);
        scroll.setPrefHeight(480);
        scroll.setStyle("-fx-background: transparent; -fx-background-color: transparent; -fx-border-color: transparent;");

        col.getChildren().addAll(header, scroll);
        return col;
    }

    private VBox buildCard(Candidature c, String accentColor) {
        VBox card = new VBox(8);
        card.setStyle("-fx-background-color: #ffffff; -fx-padding: 14 16;"
                + " -fx-background-radius: 10; -fx-border-radius: 10;"
                + " -fx-effect: dropshadow(gaussian,rgba(0,0,0,0.07),8,0,0,2);"
                + " -fx-cursor: hand;");

        Label dragHandle = new Label("⠿⠿⠿");
        dragHandle.setStyle("-fx-text-fill: #c0d0cf; -fx-font-size: 11; -fx-letter-spacing: 2;");

        Label titre = new Label(c.getOffreTitre() != null ? c.getOffreTitre() : "Offre #" + c.getOffreId());
        titre.setWrapText(true);
        titre.setStyle("-fx-text-fill: #134e4a; -fx-font-size: 13; -fx-font-weight: bold;");

        Label entreprise = new Label(c.getOffreEntreprise() != null ? "🏢 " + c.getOffreEntreprise() : "");
        entreprise.setStyle("-fx-text-fill: #5f7f7d; -fx-font-size: 11;");

        HBox cvRow = new HBox(6);
        cvRow.setAlignment(Pos.CENTER_LEFT);
        Label cvIcon = new Label("📄");
        cvIcon.setStyle("-fx-font-size: 11;");
        Label cvLbl = new Label(c.getCvTitre() != null ? c.getCvTitre() : lang.get("candidatures.no.cv"));
        cvLbl.setStyle("-fx-text-fill: " + accentColor + "; -fx-font-size: 11;");
        cvRow.getChildren().addAll(cvIcon, cvLbl);

        if (c.getNotes() != null && !c.getNotes().isEmpty()) {
            Label notes = new Label("📝 " + c.getNotes());
            notes.setWrapText(true);
            notes.setStyle("-fx-text-fill: #888; -fx-font-size: 11; -fx-font-style: italic;");
            card.getChildren().add(notes);
        }

        HBox actionsRow = new HBox(6);
        actionsRow.setAlignment(Pos.CENTER_LEFT);

        Button btnNotes = new Button("📝");
        btnNotes.setStyle("-fx-background-color: #f0fafa; -fx-text-fill: #0d9488;"
                + " -fx-font-size: 11; -fx-padding: 4 8; -fx-background-radius: 6; -fx-cursor: hand;"
                + " -fx-border-color: #c7e9e6; -fx-border-radius: 6;");
        btnNotes.setTooltip(new Tooltip(lang.get("candidatures.tooltip.notes")));
        btnNotes.setOnAction(e -> editNotes(c));

        Button btnCV = new Button("🔗");
        btnCV.setStyle("-fx-background-color: #f0fafa; -fx-text-fill: #0d9488;"
                + " -fx-font-size: 11; -fx-padding: 4 8; -fx-background-radius: 6; -fx-cursor: hand;"
                + " -fx-border-color: #c7e9e6; -fx-border-radius: 6;");
        btnCV.setTooltip(new Tooltip(lang.get("candidatures.tooltip.cv")));
        btnCV.setOnAction(e -> linkCv(c));

        Button btnDel = new Button("🗑");
        btnDel.setStyle("-fx-background-color: #fff0f0; -fx-text-fill: #e63946;"
                + " -fx-font-size: 11; -fx-padding: 4 8; -fx-background-radius: 6; -fx-cursor: hand;"
                + " -fx-border-color: #ffd0d0; -fx-border-radius: 6;");
        btnDel.setTooltip(new Tooltip(lang.get("candidatures.tooltip.delete")));
        btnDel.setOnAction(e -> {
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                    lang.get("candidatures.delete.confirm"), ButtonType.YES, ButtonType.NO);
            confirm.setHeaderText(null);
            confirm.showAndWait().ifPresent(r -> { if (r == ButtonType.YES) { dao.delete(c.getId()); buildKanban(); } });
        });

        actionsRow.getChildren().addAll(btnNotes, btnCV, btnDel);
        card.getChildren().addAll(dragHandle, titre, entreprise, cvRow, actionsRow);

        card.setOnDragDetected(event -> {
            Dragboard db = card.startDragAndDrop(TransferMode.MOVE);
            ClipboardContent content = new ClipboardContent();
            content.put(CANDIDATURE_FORMAT, c.getId());
            db.setContent(content);
            card.setOpacity(0.4);
            draggedCard = card;
            event.consume();
        });

        card.setOnDragDone(event -> {
            card.setOpacity(1.0);
            draggedCard = null;
            event.consume();
        });

        return card;
    }

    private void editNotes(Candidature c) {
        TextInputDialog dlg = new TextInputDialog(c.getNotes() != null ? c.getNotes() : "");
        dlg.setTitle(lang.get("candidatures.notes.title"));
        dlg.setHeaderText(lang.get("candidatures.notes.header") + " " + c.getOffreTitre());
        dlg.setContentText(lang.get("candidatures.notes.label"));
        dlg.showAndWait().ifPresent(notes -> { dao.updateNotes(c.getId(), notes); buildKanban(); });
    }

    private void linkCv(Candidature c) {
        List<CV> cvs = cvDAO.getByUserId(currentUser.getId());
        if (cvs.isEmpty()) {
            new Alert(Alert.AlertType.INFORMATION, lang.get("candidatures.no.cv.created")).showAndWait();
            return;
        }
        ChoiceDialog<CV> dlg = new ChoiceDialog<>(cvs.get(0), cvs);
        dlg.setTitle(lang.get("candidatures.cv.link.title"));
        dlg.setHeaderText(lang.get("candidatures.cv.link.header"));
        dlg.setContentText(lang.get("candidatures.cv.link.label"));
        dlg.showAndWait().ifPresent(cv -> { dao.updateCv(c.getId(), cv.getId()); buildKanban(); });
    }

    @FXML private void goDashboard()  { nav("/views/Dashboard.fxml",   1100, 680); }
    @FXML private void goProfil()     { nav("/views/Profil.fxml",       1100, 700); }
    @FXML private void goCVs()        { nav("/views/MesCVs.fxml",       1100, 680); }
    @FXML private void goOffres()     { nav("/views/Offres.fxml",       1100, 680); }
    @FXML private void goIA()         { nav("/views/IAAssistant.fxml",  1100, 680); }
    @FXML private void goBonus()      { nav("/views/Bonus.fxml",        1200, 750); }
    @FXML private void handleLogout() {
        SessionManager.getInstance().logout();
        nav("/views/Login.fxml", 920, 580);
    }

    private void nav(String fxml, double w, double h) {
        Stage stage = (Stage) kanbanBoard.getScene().getWindow();
        NavigationManager.navigate(stage, fxml, w, h);
    }
}
