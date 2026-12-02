package com.jobprep.controllers;

import com.google.gson.*;
import com.jobprep.database.CandidatureDAO;
import com.jobprep.database.CVDAO;
import com.jobprep.database.ExperienceDAO;
import com.jobprep.database.FormationDAO;
import com.jobprep.database.OffreDAO;
import com.jobprep.models.Candidature;
import com.jobprep.models.CV;
import com.jobprep.models.Experience;
import com.jobprep.models.Formation;
import com.jobprep.models.Candidature.Statut;
import com.jobprep.models.Offre;
import com.jobprep.models.User;
import com.jobprep.services.SessionManager;
import com.jobprep.services.ThemeManager;
import com.jobprep.services.NavigationManager;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import java.net.URL;
import java.util.*;
import java.util.ResourceBundle;
import javafx.scene.image.Image;
import javafx.scene.shape.Circle;
import com.jobprep.services.LanguageManager;
public class OffresController implements Initializable {
    @FXML private Label avatarLabel;
    @FXML private ImageView profileImage;
    @FXML private Label sidebarName, sidebarRole, pageTitle, pageSubtitle, nbOffresLabel;
    @FXML private Button btnAjouter, btnCVs, btnCandidatures, btnProfil;
    @FXML private Button btnBonus;
    @FXML private TextField searchField;
    @FXML private ComboBox<String> filtreContrat;
    @FXML private VBox offresContainer;
    @FXML private ImageView photoView;

    // ── Nouveau : barre de sélection CV + tri ──────────────────────────────────
    @FXML private HBox cvSelectorBar;           // barre visible seulement pour les étudiants
    @FXML private ComboBox<String> cvSelectorCombo; // sélecteur de CV
    @FXML private CheckBox chkRecommandation;   // activer/désactiver le tri par score

    private final OffreDAO offreDAO = new OffreDAO();
    private final CandidatureDAO candidatureDAO = new CandidatureDAO();
    private final CVDAO cvDAO = new CVDAO();
    private final ExperienceDAO expDAO = new ExperienceDAO();
    private final FormationDAO formDAO = new FormationDAO();
    private User currentUser;
    private List<CV> userCVs = new ArrayList<>();
    private final LanguageManager lang = LanguageManager.getInstance();
    private static final String TEAL        = "#0d9488";
    private static final String TEAL_LIGHT  = "#e6f7f5";
    private static final String TEXT_DARK   = "#134e4a";
    private static final String TEXT_SUB    = "#5f7f7d";
    private static final String BORDER      = "#c7e9e6";

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        currentUser = SessionManager.getInstance().getCurrentUser();
        if (currentUser == null) return;

        sidebarName.setText(currentUser.getPrenom() + " " + currentUser.getNom());
        sidebarRole.setText(currentUser.isRecruteur() ? lang.get("nav.role.recruiter") : lang.get("nav.role.student"));
        filtreContrat.getItems().addAll(lang.get("offres.filter.tous"),"CDI","CDD","Stage","Alternance","Freelance");
        filtreContrat.setValue(lang.get("offres.filter.tous"));

        if (currentUser.isRecruteur()) {
            pageTitle.setText(lang.get("offres.my.title"));
            pageSubtitle.setText(lang.get("offres.my.subtitle"));
            btnAjouter.setVisible(true);
            if (btnCVs != null)           { btnCVs.setVisible(false);           btnCVs.setManaged(false); }
            if (btnCandidatures != null)  { btnCandidatures.setVisible(false);  btnCandidatures.setManaged(false); }
            if (btnBonus != null)         { btnBonus.setVisible(false);         btnBonus.setManaged(false); }
            if (btnProfil != null)        { btnProfil.setVisible(true);         btnProfil.setManaged(true); }
            // Masquer la barre CV pour les recruteurs
            if (cvSelectorBar != null)    { cvSelectorBar.setVisible(false);    cvSelectorBar.setManaged(false); }
        } else {
            pageTitle.setText(lang.get("offres.title"));
            pageSubtitle.setText(lang.get("offres.subtitle"));
            btnAjouter.setVisible(false);
            if (btnProfil != null)        { btnProfil.setVisible(false);        btnProfil.setManaged(false); }

            // Charger les CVs de l'étudiant
            userCVs = cvDAO.getByUserId(currentUser.getId());
            if (cvSelectorBar != null) {
                if (userCVs.isEmpty()) {
                    cvSelectorBar.setVisible(false);
                    cvSelectorBar.setManaged(false);
                } else {
                    cvSelectorBar.setVisible(true);
                    cvSelectorBar.setManaged(true);
                    if (cvSelectorCombo != null) {
                        cvSelectorCombo.getItems().clear();
                        for (CV cv : userCVs) cvSelectorCombo.getItems().add(cv.getTitre());
                        cvSelectorCombo.getSelectionModel().selectFirst();
                        // Recharger les offres dès qu'on change de CV
                        cvSelectorCombo.setOnAction(e -> loadOffres());
                    }
                    if (chkRecommandation != null) {
                        chkRecommandation.setOnAction(e -> loadOffres());
                    }
                }
            }
        }

        loadOffres();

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

    // ── Calcule le score de compatibilité d'une offre avec le CV sélectionné ──
    private int computeScore(Offre offre, CV cv, Set<String> cvCompSet) {
        String compOffre = offre.getCompetencesRequises() != null ? offre.getCompetencesRequises() : "";
        List<String> compsOffre = Arrays.stream(compOffre.split(","))
                .map(String::trim).filter(s -> !s.isEmpty()).map(String::toLowerCase).distinct().toList();

        if (compsOffre.isEmpty()) return 50; // score neutre si pas de compétences définies

        long found = compsOffre.stream()
                .filter(comp -> cvCompSet.stream().anyMatch(c -> c.contains(comp) || comp.contains(c)))
                .count();

        int score = (int) Math.min(100, found * 100 / compsOffre.size());

        // Bonus si le titre du CV correspond au titre de l'offre
        String titreOffre = offre.getTitre() != null ? offre.getTitre().toLowerCase() : "";
        String cvTitre    = cv.getTitre()    != null ? cv.getTitre().toLowerCase()    : "";
        if (!titreOffre.isEmpty() && !cvTitre.isEmpty()) {
            for (String mot : titreOffre.split("\\s+")) {
                if (mot.length() > 3 && cvTitre.contains(mot)) { score = Math.min(100, score + 5); break; }
            }
        }
        return score;
    }

    // ── Construit le Set de compétences du CV sélectionné ─────────────────────
    private Set<String> buildCvCompSet(CV cv) {
        Set<String> set = new HashSet<>();
        if (cv == null) return set;
        List<com.jobprep.models.CVCompetence> cvComps = cvDAO.getCompetences(cv.getId());
        cvComps.stream().map(c -> c.getCompetence().toLowerCase().trim()).forEach(set::add);
        // Inclure aussi les compétences du profil utilisateur
        String userCompsStr = currentUser.getCompetences() != null ? currentUser.getCompetences() : "";
        Arrays.stream(userCompsStr.split(",")).map(String::trim).map(String::toLowerCase)
                .filter(s -> !s.isEmpty()).forEach(set::add);
        return set;
    }

    private void loadOffres() {
        offresContainer.getChildren().clear();
        List<Offre> offres;
        if (currentUser.isRecruteur()) {
            offres = offreDAO.getByRecruteur(currentUser.getId());
        } else {
            String kw = searchField.getText().trim();
            offres = kw.isEmpty() ? offreDAO.getAll() : offreDAO.search(kw);
            String contrat = filtreContrat.getValue();
            if (contrat != null && !contrat.equals(lang.get("offres.filter.tous")))
                offres = offres.stream().filter(o -> contrat.equals(o.getTypeContrat())).toList();

            // ── Tri par score si recommandation activée ───────────────────────
            boolean recomm = chkRecommandation != null && chkRecommandation.isSelected();
            if (recomm && !userCVs.isEmpty()) {
                CV selectedCV = getSelectedCV();
                if (selectedCV != null) {
                    Set<String> compSet = buildCvCompSet(selectedCV);
                    // Associer score à chaque offre, puis trier décroissant
                    final CV finalCV = selectedCV;
                    offres = offres.stream()
                            .sorted(Comparator.comparingInt((Offre o) -> computeScore(o, finalCV, compSet)).reversed())
                            .toList();
                }
            }
        }

        nbOffresLabel.setText(offres.size() + " " + lang.get("offres.found"));

        if (offres.isEmpty()) {
            VBox empty = new VBox(10);
            empty.setAlignment(Pos.CENTER);
            empty.setStyle("-fx-padding: 60;");
            Label ico = new Label("💼"); ico.setStyle("-fx-font-size: 48;");
            Label msg = new Label(currentUser.isRecruteur()
                    ? lang.get("offres.empty.recruiter")
                    : lang.get("offres.empty.student"));
            msg.setStyle("-fx-text-fill: " + TEXT_SUB + "; -fx-font-size: 15;");
            empty.getChildren().addAll(ico, msg);
            offresContainer.getChildren().add(empty);
        } else {
            boolean recomm = !currentUser.isRecruteur()
                    && chkRecommandation != null && chkRecommandation.isSelected()
                    && !userCVs.isEmpty();

            CV selectedCV = recomm ? getSelectedCV() : null;
            Set<String> compSet = (selectedCV != null) ? buildCvCompSet(selectedCV) : Collections.emptySet();

            for (Offre o : offres) {
                int score = (selectedCV != null) ? computeScore(o, selectedCV, compSet) : -1;
                offresContainer.getChildren().add(createOffreCard(o, score));
            }
        }
    }

    private CV getSelectedCV() {
        if (cvSelectorCombo == null || userCVs.isEmpty()) return null;
        int idx = cvSelectorCombo.getSelectionModel().getSelectedIndex();
        return (idx >= 0 && idx < userCVs.size()) ? userCVs.get(idx) : userCVs.get(0);
    }

    // ── Carte offre — score affiché si >= 0 ───────────────────────────────────
    private VBox createOffreCard(Offre offre, int score) {
        boolean dejaPostule = candidatureDAO.existsForUser(currentUser.getId(), offre.getId());

        VBox card = new VBox(10);
        card.setStyle("-fx-background-color: #ffffff; -fx-padding: 22 26;"
                + " -fx-border-color: " + BORDER + "; -fx-border-radius: 12;"
                + " -fx-background-radius: 12;"
                + " -fx-effect: dropshadow(gaussian,rgba(13,148,136,0.07),12,0,0,2);");

        // ── Header ─────────────────────────────────────────────────────────────
        HBox header = new HBox(12);
        header.setAlignment(Pos.CENTER_LEFT);
        VBox titreBox = new VBox(3); HBox.setHgrow(titreBox, Priority.ALWAYS);
        Label titre = new Label(offre.getTitre());
        titre.setStyle("-fx-text-fill: " + TEXT_DARK + "; -fx-font-size: 16; -fx-font-weight: bold;");
        Label entreprise = new Label("🏢  " + offre.getEntreprise());
        entreprise.setStyle("-fx-text-fill: " + TEAL + "; -fx-font-size: 13;");
        titreBox.getChildren().addAll(titre, entreprise);

        Label badge = new Label(offre.getTypeContrat() != null ? offre.getTypeContrat() : "—");
        badge.setStyle("-fx-background-color: " + TEAL_LIGHT + "; -fx-text-fill: " + TEAL + ";"
                + " -fx-padding: 4 12; -fx-background-radius: 20; -fx-font-size: 12; -fx-font-weight: bold;");
        header.getChildren().addAll(titreBox, badge);

        // ── Score badge (si recommandation active) ─────────────────────────────
        if (score >= 0) {
            String scoreColor = score >= 70 ? "#0d9488" : score >= 40 ? "#f59e0b" : "#e63946";
            String scoreBg    = score >= 70 ? "#d1fae5" : score >= 40 ? "#fef3c7" : "#fee2e2";
            HBox scoreRow = new HBox(10);
            scoreRow.setAlignment(Pos.CENTER_LEFT);

            Label scoreLbl = new Label(lang.get("offres.compatibility") + " " + score + "%");
            scoreLbl.setStyle("-fx-background-color: " + scoreBg + "; -fx-text-fill: " + scoreColor + ";"
                    + " -fx-padding: 4 12; -fx-background-radius: 20; -fx-font-size: 12; -fx-font-weight: bold;");

            ProgressBar bar = new ProgressBar(score / 100.0);
            bar.setPrefWidth(160); bar.setPrefHeight(10);
            bar.setStyle("-fx-accent: " + scoreColor + ";");

            scoreRow.getChildren().addAll(scoreLbl, bar);
            card.getChildren().add(scoreRow);
        }

        // ── Meta ───────────────────────────────────────────────────────────────
        HBox meta = new HBox(20); meta.setAlignment(Pos.CENTER_LEFT);
        if (offre.getLocalisation() != null && !offre.getLocalisation().isEmpty()) {
            Label loc = new Label("📍 " + offre.getLocalisation());
            loc.setStyle("-fx-text-fill: " + TEXT_SUB + "; -fx-font-size: 12;");
            meta.getChildren().add(loc);
        }
        if (offre.getSalaire() != null && !offre.getSalaire().isEmpty()) {
            Label sal = new Label("💶 " + offre.getSalaire());
            sal.setStyle("-fx-text-fill: #059669; -fx-font-size: 12; -fx-font-weight: bold;");
            meta.getChildren().add(sal);
        }
        if (dejaPostule && !currentUser.isRecruteur()) {
            Label tag = new Label(lang.get("offres.already.tracked"));
            tag.setStyle("-fx-background-color: #dcfce7; -fx-text-fill: #059669;"
                    + " -fx-padding: 3 10; -fx-background-radius: 12; -fx-font-size: 11;");
            meta.getChildren().add(tag);
        }

        if (offre.getDescription() != null && !offre.getDescription().isEmpty()) {
            Label desc = new Label(offre.getDescription().length() > 180
                    ? offre.getDescription().substring(0, 180) + "…" : offre.getDescription());
            desc.setWrapText(true);
            desc.setStyle("-fx-text-fill: " + TEXT_SUB + "; -fx-font-size: 13;");
            card.getChildren().add(desc);
        }

        if (offre.getCompetencesRequises() != null && !offre.getCompetencesRequises().isEmpty()) {
            FlowPane tags = new FlowPane(8, 6);
            CV selectedCV = getSelectedCV();
            Set<String> compSet = (selectedCV != null) ? buildCvCompSet(selectedCV) : Collections.emptySet();

            for (String comp : offre.getCompetencesRequises().split(",")) {
                if (!comp.trim().isEmpty()) {
                    String c = comp.trim();
                    boolean matched = !compSet.isEmpty() &&
                            compSet.stream().anyMatch(cv -> cv.contains(c.toLowerCase()) || c.toLowerCase().contains(cv));
                    Label tag = new Label(c);
                    if (matched && score >= 0) {
                        // Compétence que l'étudiant possède → vert
                        tag.setStyle("-fx-background-color: #d1fae5; -fx-text-fill: #065f46;"
                                + " -fx-padding: 3 10; -fx-background-radius: 14; -fx-font-size: 11;");
                    } else if (!matched && score >= 0) {
                        // Compétence manquante → rouge clair
                        tag.setStyle("-fx-background-color: #fee2e2; -fx-text-fill: #b91c1c;"
                                + " -fx-padding: 3 10; -fx-background-radius: 14; -fx-font-size: 11;");
                    } else {
                        tag.setStyle("-fx-background-color: " + TEAL_LIGHT + "; -fx-text-fill: " + TEAL + ";"
                                + " -fx-padding: 3 10; -fx-background-radius: 14; -fx-font-size: 11;");
                    }
                    tags.getChildren().add(tag);
                }
            }
            card.getChildren().add(tags);
        }

        // ── Actions ────────────────────────────────────────────────────────────
        HBox actions = new HBox(10); actions.setAlignment(Pos.CENTER_RIGHT);
        if (currentUser.isRecruteur()) {
            Button modifier = btn("✏️ " + lang.get("cvs.btn.edit").replace("✏️  ", ""), TEAL, "#ffffff");
            modifier.setOnAction(e -> openOffreDialog(offre));
            Button suppr = btn("🗑", "#fff0f0", "#dc2626");
            suppr.setStyle(suppr.getStyle() + " -fx-border-color: #fecaca; -fx-border-radius: 7;");
            suppr.setOnAction(e -> {
                Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                        lang.get("offres.delete.confirm") + " « " + offre.getTitre() + " »", ButtonType.OK, ButtonType.CANCEL);
                confirm.setHeaderText(null);
                confirm.showAndWait().filter(b -> b == ButtonType.OK)
                        .ifPresent(b -> { offreDAO.delete(offre.getId()); loadOffres(); });
            });
            actions.getChildren().addAll(modifier, suppr);
        } else {
            Button voir = btn(lang.get("offres.detail"), "#f0fafa", TEAL);
            voir.setStyle(voir.getStyle() + " -fx-border-color: " + BORDER + "; -fx-border-radius: 7;");
            voir.setOnAction(e -> showDetailDialog(offre));

            if (!dejaPostule) {
                Button postuler = btn(lang.get("offres.track"), TEAL, "#ffffff");
                postuler.setOnAction(e -> ajouterCandidature(offre));
                actions.getChildren().addAll(voir, postuler);
            } else {
                Button postuler = btn(lang.get("offres.tracked"), "#dcfce7", "#059669");
                postuler.setDisable(true);
                actions.getChildren().addAll(voir, postuler);
            }
        }

        card.getChildren().addAll(header, meta, actions);
        return card;
    }

    private void ajouterCandidature(Offre offre) {
        Candidature c = new Candidature(0, currentUser.getId(), offre.getId(), null, Statut.INTERESSE, "");
        candidatureDAO.add(c);
        loadOffres();
        Alert info = new Alert(Alert.AlertType.INFORMATION);
        info.setTitle(lang.get("offres.candidature.added.title"));
        info.setHeaderText(null);
        info.setContentText("« " + offre.getTitre() + " » " + lang.get("offres.candidature.added.text"));
        info.showAndWait();
    }

    private void showDetailDialog(Offre offre) {
        Dialog<Void> dlg = new Dialog<>();
        dlg.setTitle(offre.getTitre() + " — " + offre.getEntreprise());
        dlg.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dlg.getDialogPane().setStyle("-fx-background-color: #f0fafa;");
        VBox content = new VBox(14); content.setStyle("-fx-padding: 20;"); content.setPrefWidth(560);
        addRow(content,"Entreprise",  offre.getEntreprise());
        addRow(content,"Contrat",     offre.getTypeContrat());
        addRow(content,"Localisation",offre.getLocalisation());
        addRow(content,"Salaire",     offre.getSalaire());
        if (offre.getDescription() != null && !offre.getDescription().isEmpty()) {
            Label s = new Label("Description"); s.setStyle("-fx-text-fill: " + TEAL + "; -fx-font-size: 13; -fx-font-weight: bold;");
            Label d = new Label(offre.getDescription()); d.setWrapText(true); d.setStyle("-fx-text-fill: " + TEXT_DARK + "; -fx-font-size: 13;");
            content.getChildren().addAll(s, d);
        }
        if (offre.getCompetencesRequises() != null && !offre.getCompetencesRequises().isEmpty()) {
            Label s = new Label("Compétences requises"); s.setStyle("-fx-text-fill: " + TEAL + "; -fx-font-size: 13; -fx-font-weight: bold;");
            FlowPane tags = new FlowPane(8,6);
            for (String c : offre.getCompetencesRequises().split(",")) {
                if (!c.trim().isEmpty()) {
                    Label t = new Label(c.trim());
                    t.setStyle("-fx-background-color: " + TEAL_LIGHT + "; -fx-text-fill: " + TEAL + ";"
                            + " -fx-padding: 4 12; -fx-background-radius: 14; -fx-font-size: 12;");
                    tags.getChildren().add(t);
                }
            }
            content.getChildren().addAll(s, tags);
        }
        dlg.getDialogPane().setContent(new ScrollPane(content));
        dlg.showAndWait();
    }

    private void addRow(VBox parent, String label, String value) {
        if (value == null || value.isEmpty()) return;
        HBox row = new HBox(10);
        Label lbl = new Label(label); lbl.setStyle("-fx-text-fill: " + TEXT_SUB + "; -fx-font-size: 12; -fx-min-width: 130;");
        Label val = new Label(value); val.setStyle("-fx-text-fill: " + TEXT_DARK + "; -fx-font-size: 13; -fx-font-weight: bold;");
        row.getChildren().addAll(lbl, val); parent.getChildren().add(row);
    }

    @FXML private void handleAjouter() { openOffreDialog(null); }

    private void openOffreDialog(Offre existing) {
        Dialog<Offre> dlg = new Dialog<>();
        dlg.setTitle(existing == null ? lang.get("offres.new") : lang.get("offres.edit"));
        dlg.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        dlg.getDialogPane().setStyle("-fx-background-color: #f0fafa;");
        VBox form = new VBox(10); form.setStyle("-fx-padding: 20;"); form.setPrefWidth(500);

        TextField titreF = fld(lang.get("offres.dialog.title"),  existing != null ? existing.getTitre() : "");
        String entrepriseDefaut = existing != null ? existing.getEntreprise()
                : (currentUser.getEntreprise() != null ? currentUser.getEntreprise() : "");
        TextField entF   = fld(lang.get("offres.dialog.company"), entrepriseDefaut);
        TextField locF   = fld(lang.get("offres.dialog.location"),          existing != null ? existing.getLocalisation() : "");
        TextField salF   = fld(lang.get("offres.dialog.salary"),existing != null ? existing.getSalaire() : "");
        ComboBox<String> contratCB = new ComboBox<>();
        contratCB.getItems().addAll("CDI","CDD","Stage","Alternance","Freelance");
        contratCB.setValue(existing != null && existing.getTypeContrat() != null ? existing.getTypeContrat() : "Stage");
        contratCB.setMaxWidth(Double.MAX_VALUE);
        contratCB.setStyle("-fx-background-color: #ffffff; -fx-border-color: #99d6d0;"
                + " -fx-border-radius: 8; -fx-background-radius: 8; -fx-font-size: 13; -fx-padding: 4;");
        TextArea descF = new TextArea(existing != null ? existing.getDescription() : "");
        descF.setPromptText(lang.get("offres.dialog.description")); descF.setPrefRowCount(4); descF.setWrapText(true);
        descF.setStyle("-fx-background-color: #ffffff; -fx-text-fill: " + TEXT_DARK + ";"
                + " -fx-border-color: #99d6d0; -fx-border-radius: 8; -fx-background-radius: 8;"
                + " -fx-font-size: 13; -fx-padding: 10;");
        TextField compF = fld(lang.get("offres.dialog.skills"), existing != null ? existing.getCompetencesRequises() : "");

        form.getChildren().addAll(
                lbl(lang.get("offres.dialog.title").replace(" *","")), titreF, lbl(lang.get("offres.dialog.company").replace(" *","")), entF,
                lbl(lang.get("offres.dialog.contract")), contratCB, lbl(lang.get("offres.dialog.location")), locF,
                lbl(lang.get("offres.dialog.salary")), salF, lbl(lang.get("offres.dialog.description").replace("...","")), descF, lbl(lang.get("offres.dialog.skills").replace(" (séparées par ,)","").replace(" (separated by ,)","")), compF);
        dlg.getDialogPane().setContent(new ScrollPane(form));
        dlg.setResultConverter(b -> {
            if (b != ButtonType.OK) return null;
            Offre o = existing != null ? existing : new Offre();
            o.setRecruteurId(currentUser.getId());
            o.setTitre(titreF.getText().trim()); o.setEntreprise(entF.getText().trim());
            o.setLocalisation(locF.getText().trim()); o.setTypeContrat(contratCB.getValue());
            o.setDescription(descF.getText().trim()); o.setCompetencesRequises(compF.getText().trim());
            o.setSalaire(salF.getText().trim()); return o;
        });
        dlg.showAndWait().ifPresent(o -> {
            if (o.getTitre().isEmpty() || o.getEntreprise().isEmpty()) return;
            if (existing == null) offreDAO.add(o); else offreDAO.update(o);
            loadOffres();
        });
    }

    @FXML private void handleSearch()   { loadOffres(); }
    @FXML private void clearFilters()   { searchField.clear(); filtreContrat.setValue(lang.get("offres.filter.tous")); loadOffres(); }
    @FXML private void goDashboard()    { nav("/views/Dashboard.fxml",    1100, 680); }
    @FXML private void goProfil()       { nav("/views/Profil.fxml",       1100, 700); }
    @FXML private void goCVs()          { nav("/views/MesCVs.fxml",       1100, 680); }
    @FXML private void goCandidatures() { nav("/views/Candidatures.fxml", 1200, 720); }
    @FXML private void goIA()           { nav("/views/IAAssistant.fxml",  1100, 680); }
    @FXML private void goBonus()        { nav("/views/Bonus.fxml",        1200, 750); }
    @FXML private void handleLogout()   { SessionManager.getInstance().logout(); nav("/views/Login.fxml", 920, 580); }

    private void nav(String fxml, double w, double h) {
        Stage stage = (Stage) offresContainer.getScene().getWindow();
        NavigationManager.navigate(stage, fxml, w, h);
    }

    private Button btn(String text, String bg, String fg) {
        Button b = new Button(text);
        b.setStyle("-fx-background-color: " + bg + "; -fx-text-fill: " + fg + ";"
                + " -fx-font-size: 12; -fx-font-weight: bold; -fx-cursor: hand;"
                + " -fx-padding: 7 16; -fx-background-radius: 7;");
        return b;
    }
    private TextField fld(String prompt, String val) {
        TextField f = new TextField(val); f.setPromptText(prompt);
        f.setStyle("-fx-background-color: #ffffff; -fx-text-fill: " + TEXT_DARK + ";"
                + " -fx-prompt-text-fill: #99b8b6; -fx-padding: 10;"
                + " -fx-border-color: #99d6d0; -fx-border-radius: 8; -fx-background-radius: 8; -fx-font-size: 13;");
        return f;
    }
    private Label lbl(String text) {
        Label l = new Label(text); l.setStyle("-fx-text-fill: " + TEXT_SUB + "; -fx-font-size: 12; -fx-font-weight: bold;"); return l;
    }
}