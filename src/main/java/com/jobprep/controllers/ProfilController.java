package com.jobprep.controllers;

import com.jobprep.database.*;
import com.jobprep.models.*;
import com.jobprep.services.SessionManager;
import com.jobprep.services.ThemeManager;
import com.jobprep.services.NavigationManager;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.ResourceBundle;
import com.jobprep.services.LanguageManager;
public class ProfilController implements Initializable {

    @FXML private Label avatarLabel;
    @FXML private StackPane avatarPane;
    @FXML private ImageView photoView;
    @FXML private Label nomCompletLabel;
    @FXML private Label emailHeaderLabel;
    @FXML private TextField titreField;
    @FXML private TextField nomField;
    @FXML private TextField prenomField;
    @FXML private TextField emailField;
    @FXML private TextField entrepriseField;
    @FXML private VBox entrepriseBox;
    @FXML private TextArea bioArea;
    @FXML private TextArea competencesArea;
    @FXML private PasswordField newPasswordField;
    @FXML private PasswordField confirmPasswordField;
    @FXML private VBox experiencesContainer;
    @FXML private VBox formationsContainer;
    @FXML private VBox certificationsContainer;
    @FXML private Label messageLabel;
    @FXML private Button btnCVs;
    @FXML private Button btnBonus;
    @FXML private Button btnCandidatures;

    private static final String TEAL      = "#0d9488";
    private static final String TEXT_DARK = "#134e4a";
    private static final String TEXT_SUB  = "#5f7f7d";
    private static final String BORDER    = "#99d6d0";
    private static final String BG_INPUT  = "#f8fffe";

    /** Format affiché dans les cards (lisible) */
    private static final DateTimeFormatter DISPLAY_FMT = DateTimeFormatter.ofPattern("MM/yyyy");
    /** Année courante pour les validations */
    private static final int ANNEE_COURANTE = LocalDate.now().getYear();
    private final LanguageManager lang = LanguageManager.getInstance();
    private final UserDAO userDAO             = new UserDAO();
    private final ExperienceDAO experienceDAO = new ExperienceDAO();
    private final FormationDAO formationDAO   = new FormationDAO();
    private final CertificationDAO certDAO    = new CertificationDAO();
    private User currentUser;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        currentUser = SessionManager.getInstance().getCurrentUser();
        if (currentUser == null) return;
        updateAvatar();
        nomCompletLabel.setText(currentUser.getPrenom() + " " + currentUser.getNom());
        emailHeaderLabel.setText(currentUser.getEmail());
        nomField.setText(currentUser.getNom());
        prenomField.setText(currentUser.getPrenom());
        emailField.setText(currentUser.getEmail());
        if (currentUser.getTitre()       != null) titreField.setText(currentUser.getTitre());
        if (currentUser.getBio()         != null) bioArea.setText(currentUser.getBio());
        if (currentUser.getCompetences() != null) competencesArea.setText(currentUser.getCompetences());
        loadExperiences(); loadFormations(); loadCertifications();
        if (currentUser.isRecruteur()) {
            hide(btnCVs); hide(btnCandidatures); hide(btnBonus);
            // Afficher champ entreprise pour recruteur
            show(entrepriseBox);
            if (currentUser.getEntreprise() != null) entrepriseField.setText(currentUser.getEntreprise());
        } else {
            hide(entrepriseBox);
        }
    }

    private void updateAvatar() {
        if (currentUser.getPhotoPath() != null && !currentUser.getPhotoPath().isEmpty()) {

            Image img = new Image("file:" + currentUser.getPhotoPath());
            photoView.setImage(img);

            photoView.setVisible(true);
            avatarLabel.setVisible(false);

        } else {

            // Initiales (ex: RH)
            String initials = "";
            User user = SessionManager.getInstance().getCurrentUser();
            if (user.getPhotoPath() != null && !user.getPhotoPath().isEmpty()) {
                photoView.setImage(new Image("file:" + user.getPhotoPath()));
                photoView.setVisible(true);
                avatarLabel.setVisible(false);
            } else {
                photoView.setVisible(false);
                avatarLabel.setVisible(true);

                String initiale = user.getPrenom() != null && !user.getPrenom().isEmpty()
                        ? user.getPrenom().substring(0, 1).toUpperCase()
                        : "U";

                avatarLabel.setText(initiale);
            }}
    }


    @FXML
    private void handleChangePhoto() {
        FileChooser ch = new FileChooser();
        ch.setTitle(lang.get("profil.photo.title"));
        ch.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Images","*.png","*.jpg","*.jpeg")
        );

        File file = ch.showOpenDialog(nomField.getScene().getWindow());

        if (file != null) {
            try {
                File dir = new File("profile_photos");
                dir.mkdirs();

                File dest = new File(dir, currentUser.getId() + "_" + file.getName());

                Files.copy(file.toPath(), dest.toPath(), StandardCopyOption.REPLACE_EXISTING);

                // ✅ UPDATE USER
                currentUser.setPhotoPath(dest.getAbsolutePath());
                userDAO.updateUser(currentUser);

                // ✅ UPDATE SESSION
                SessionManager.getInstance().setCurrentUser(currentUser);

                // ✅ FORCE REFRESH IMAGE (IMPORTANT)
                Image image = new Image(dest.toURI().toString(), false); // disable cache
                photoView.setImage(image);

                // ✅ UPDATE SIDEBAR + UI
                updateAvatar();

            } catch (IOException e) {
                System.out.println("Erreur photo: " + e.getMessage());
            }
        }
    }

    // ── Listes ────────────────────────────────────────────────────────────────

    private void loadExperiences() {
        experiencesContainer.getChildren().clear();
        List<Experience> list = experienceDAO.getByUserId(currentUser.getId());
        if (list.isEmpty()) { experiencesContainer.getChildren().add(emptyLbl(lang.get("profil.no.experience"))); return; }
        for (Experience e : list) experiencesContainer.getChildren().add(expCard(e));
    }

    private void loadFormations() {
        formationsContainer.getChildren().clear();
        List<Formation> list = formationDAO.getByUserId(currentUser.getId());
        if (list.isEmpty()) { formationsContainer.getChildren().add(emptyLbl(lang.get("profil.no.formation"))); return; }
        for (Formation f : list) formationsContainer.getChildren().add(formCard(f));
    }

    private void loadCertifications() {
        certificationsContainer.getChildren().clear();
        List<Certification> list = certDAO.getByUserId(currentUser.getId());
        if (list.isEmpty()) { certificationsContainer.getChildren().add(emptyLbl(lang.get("profil.no.certification"))); return; }
        for (Certification c : list) certificationsContainer.getChildren().add(certCard(c));
    }

    private VBox expCard(Experience exp) {
        VBox card = card();
        Label poste      = new Label("💼 " + exp.getPoste()); poste.setStyle(boldStyle());
        Label entreprise = new Label(exp.getEntreprise()); entreprise.setStyle(tealStyle());
        String debut = formatStoredDate(exp.getDateDebut());
        String fin   = exp.getDateFin() != null && !exp.getDateFin().isEmpty() ? formatStoredDate(exp.getDateFin()) : lang.get("profil.present");
        Label dates = new Label(debut + " → " + fin); dates.setStyle(subStyle());
        Button del = delBtn(); del.setOnAction(e -> { experienceDAO.delete(exp.getId()); loadExperiences(); });
        card.getChildren().addAll(poste, entreprise, dates, del);
        return card;
    }

    private VBox formCard(Formation f) {
        VBox card = card();
        Label diplome = new Label("🎓 " + f.getDiplome()); diplome.setStyle(boldStyle());
        Label etab    = new Label(f.getEtablissement()); etab.setStyle(tealStyle());
        String debut = f.getAnneeDebut() != null ? f.getAnneeDebut() : "";
        String fin   = f.getAnneeFin()  != null && !f.getAnneeFin().isEmpty() ? f.getAnneeFin() : lang.get("profil.ongoing");
        Label annees = new Label(debut + " → " + fin); annees.setStyle(subStyle());
        Button del = delBtn(); del.setOnAction(e -> { formationDAO.delete(f.getId()); loadFormations(); });
        card.getChildren().addAll(diplome, etab, annees, del);
        return card;
    }

    private VBox certCard(Certification c) {
        VBox card = card();
        Label titre     = new Label("🏆 " + c.getTitre()); titre.setStyle(boldStyle());
        Label organisme = new Label(c.getOrganisme() != null ? c.getOrganisme() : ""); organisme.setStyle(tealStyle());
        Label date      = new Label(c.getDateObtention() != null ? "📅 " + c.getDateObtention() : ""); date.setStyle(subStyle());
        HBox actions = new HBox(8);
        if (c.getFichierPath() != null && !c.getFichierPath().isEmpty()) {
            Button voir = new Button(lang.get("profil.view.file"));
            voir.setStyle("-fx-background-color: " + TEAL + "; -fx-text-fill: white; -fx-font-size: 11; -fx-padding: 4 10; -fx-background-radius: 6; -fx-cursor: hand;");
            voir.setOnAction(e -> openFile(c.getFichierPath())); actions.getChildren().add(voir);
        }
        Button del = delBtn(); del.setOnAction(e -> { certDAO.delete(c.getId()); loadCertifications(); });
        actions.getChildren().add(del);
        card.getChildren().addAll(titre, organisme, date, actions);
        return card;
    }

    private void openFile(String path) {
        try { java.awt.Desktop.getDesktop().open(new File(path)); }
        catch (Exception e) { System.out.println("Impossible d'ouvrir: " + e.getMessage()); }
    }

    // ── Dialogues d'ajout avec DatePicker ────────────────────────────────────

    @FXML private void handleAddExperience() {
        Dialog<Experience> dlg = dialog(lang.get("profil.add.experience"));
        VBox form = new VBox(8); form.setStyle("-fx-padding: 15;"); form.setPrefWidth(440);

        TextField posteF = fld(lang.get("profil.field.position"));
        TextField entF   = fld(lang.get("profil.field.company"));
        TextArea  descF  = tarea(lang.get("profil.field.description"));

        // DatePickers pour les dates
        DatePicker dpDebut = datePicker(lang.get("profil.field.start.date"));
        DatePicker dpFin   = datePicker(lang.get("profil.field.end.date"));
        CheckBox enCours = new CheckBox(lang.get("profil.field.current"));
        enCours.setStyle("-fx-text-fill: " + TEXT_DARK + "; -fx-font-size: 12;");
        enCours.selectedProperty().addListener((obs, old, val) -> dpFin.setDisable(val));

        // Contrainte : pas de date future pour un CDI passé / logique métier
        dpDebut.setDayCellFactory(d -> new DateCell() {
            @Override public void updateItem(LocalDate item, boolean empty) {
                super.updateItem(item, empty);
                setDisabled(empty || item.isAfter(LocalDate.now()));
            }
        });
        dpFin.setDayCellFactory(d -> new DateCell() {
            @Override public void updateItem(LocalDate item, boolean empty) {
                super.updateItem(item, empty);
                LocalDate debut = dpDebut.getValue();
                setDisabled(empty || item.isAfter(LocalDate.now())
                        || (debut != null && item.isBefore(debut)));
            }
        });

        form.getChildren().addAll(
                lbl(lang.get("profil.lbl.position")), posteF, lbl(lang.get("profil.lbl.company")), entF,
                lbl(lang.get("profil.lbl.start.date")), dpDebut,
                lbl(lang.get("profil.lbl.end.date")), dpFin, enCours,
                lbl(lang.get("profil.lbl.description")), descF);
        dlg.getDialogPane().setContent(new ScrollPane(form));

        dlg.setResultConverter(b -> {
            if (b != ButtonType.OK) return null;
            // Validations
            if (posteF.getText().trim().isEmpty() || entF.getText().trim().isEmpty()) {
                showError(lang.get("profil.error.position.required")); return null;
            }
            if (dpDebut.getValue() == null) {
                showError(lang.get("profil.error.start.required")); return null;
            }
            if (!enCours.isSelected() && dpFin.getValue() != null) {
                if (dpFin.getValue().isBefore(dpDebut.getValue())) {
                    showError(lang.get("profil.error.end.before.start")); return null;
                }
                if (dpFin.getValue().isAfter(LocalDate.now())) {
                    showError(lang.get("profil.error.end.future")); return null;
                }
            }
            String dateDebut = dpDebut.getValue().format(DateTimeFormatter.ofPattern("MM/yyyy"));
            String dateFin   = enCours.isSelected() ? "" : (dpFin.getValue() != null ? dpFin.getValue().format(DateTimeFormatter.ofPattern("MM/yyyy")) : "");
            return new Experience(0, currentUser.getId(), posteF.getText().trim(), entF.getText().trim(),
                    dateDebut, dateFin, descF.getText().trim());
        });

        dlg.showAndWait().ifPresent(e -> { if (e != null && !e.getPoste().isEmpty()) { experienceDAO.add(e); loadExperiences(); } });
    }

    @FXML private void handleAddFormation() {
        Dialog<Formation> dlg = dialog(lang.get("profil.add.formation"));
        VBox form = new VBox(8); form.setStyle("-fx-padding: 15;"); form.setPrefWidth(440);

        TextField dipF  = fld(lang.get("profil.field.diploma"));
        TextField etabF = fld(lang.get("profil.field.institution"));
        TextArea  descF = tarea(lang.get("profil.field.description"));

        // Pour les formations on utilise des spinners d'années (plus pratique que DatePicker)
        Spinner<Integer> spinDebut = anneeSpinner(2000, ANNEE_COURANTE, ANNEE_COURANTE - 3);
        Spinner<Integer> spinFin   = anneeSpinner(2000, ANNEE_COURANTE + 6, ANNEE_COURANTE);
        CheckBox enCours = new CheckBox(lang.get("profil.field.formation.ongoing"));
        enCours.setStyle("-fx-text-fill: " + TEXT_DARK + "; -fx-font-size: 12;");
        enCours.selectedProperty().addListener((obs, old, val) -> { spinFin.setDisable(val); });

        // Validation dynamique : année fin >= année début
        spinDebut.valueProperty().addListener((obs, old, val) -> {
            if (!enCours.isSelected() && spinFin.getValue() < val) spinFin.getValueFactory().setValue(val);
        });

        form.getChildren().addAll(
                lbl(lang.get("profil.lbl.diploma")), dipF, lbl(lang.get("profil.lbl.institution")), etabF,
                lbl(lang.get("profil.lbl.start.year")), spinDebut,
                lbl(lang.get("profil.lbl.end.year")), spinFin, enCours,
                lbl(lang.get("profil.lbl.description")), descF);
        dlg.getDialogPane().setContent(new ScrollPane(form));

        dlg.setResultConverter(b -> {
            if (b != ButtonType.OK) return null;
            if (dipF.getText().trim().isEmpty() || etabF.getText().trim().isEmpty()) {
                showError(lang.get("profil.error.diploma.required")); return null;
            }
            int debut = spinDebut.getValue();
            if (!enCours.isSelected() && spinFin.getValue() < debut) {
                showError(lang.get("profil.error.year.invalid")); return null;
            }
            // Un diplôme futur est autorisé (formation prévue) mais on borne à +6 ans
            String anneeDebut = String.valueOf(debut);
            String anneeFin   = enCours.isSelected() ? "" : String.valueOf(spinFin.getValue());
            return new Formation(0, currentUser.getId(), dipF.getText().trim(), etabF.getText().trim(),
                    anneeDebut, anneeFin, descF.getText().trim());
        });

        dlg.showAndWait().ifPresent(f -> { if (f != null && !f.getDiplome().isEmpty()) { boolean ok = formationDAO.add(f);

            if (!ok) {
                System.out.println("❌ Formation NOT saved");
            } else {
                System.out.println("✅ Formation saved");
                loadFormations();
            } } });
    }

    @FXML private void handleAddCertification() {
        Dialog<Certification> dlg = dialog(lang.get("profil.add.certification"));
        VBox form = new VBox(8); form.setStyle("-fx-padding: 15;"); form.setPrefWidth(440);

        TextField titreF   = fld(lang.get("profil.field.cert.title"));
        TextField orgF     = fld(lang.get("profil.field.cert.org"));

        // DatePicker pour la date d'obtention
        DatePicker dpDate = datePicker(lang.get("profil.field.cert.date"));
        // Une certification ne peut pas être obtenue dans le futur
        dpDate.setDayCellFactory(d -> new DateCell() {
            @Override public void updateItem(LocalDate item, boolean empty) {
                super.updateItem(item, empty);
                setDisabled(empty || item.isAfter(LocalDate.now()));
            }
        });

        Label fichierLabel = new Label(lang.get("profil.field.cert.no.file")); fichierLabel.setStyle(subStyle());
        final String[] path = {null};
        Button uploadBtn = new Button(lang.get("profil.field.cert.upload"));
        uploadBtn.setStyle("-fx-background-color: " + TEAL + "; -fx-text-fill: white; -fx-font-size: 11;"
                + " -fx-padding: 7 14; -fx-background-radius: 7; -fx-cursor: hand;");
        uploadBtn.setOnAction(e -> {
            FileChooser ch = new FileChooser();
            ch.getExtensionFilters().add(new FileChooser.ExtensionFilter("Fichiers","*.pdf","*.png","*.jpg","*.jpeg"));
            File file = ch.showOpenDialog(dlg.getDialogPane().getScene().getWindow());
            if (file != null) {
                try {
                    File dest = new File("certifications_files/" + currentUser.getId() + "_" + file.getName());
                    dest.getParentFile().mkdirs();
                    Files.copy(file.toPath(), dest.toPath(), StandardCopyOption.REPLACE_EXISTING);
                    path[0] = dest.getAbsolutePath();
                    fichierLabel.setText("✅ " + file.getName()); fichierLabel.setStyle("-fx-text-fill: #059669; -fx-font-size: 11;");
                } catch (IOException ex) { fichierLabel.setText("❌ Erreur d'upload"); }
            }
        });

        form.getChildren().addAll(lbl(lang.get("profil.lbl.cert.title")), titreF, lbl(lang.get("profil.lbl.cert.org")), orgF,
                lbl(lang.get("profil.lbl.cert.date")), dpDate, uploadBtn, fichierLabel);
        dlg.getDialogPane().setContent(new ScrollPane(form));

        dlg.setResultConverter(b -> {
            if (b != ButtonType.OK) return null;
            if (titreF.getText().trim().isEmpty()) { showError(lang.get("profil.error.cert.required")); return null; }
            if (dpDate.getValue() != null && dpDate.getValue().isAfter(LocalDate.now())) {
                showError(lang.get("profil.error.cert.future")); return null;
            }
            String dateStr = dpDate.getValue() != null ? dpDate.getValue().format(DateTimeFormatter.ofPattern("MM/yyyy")) : "";
            return new Certification(0, currentUser.getId(), titreF.getText().trim(), orgF.getText().trim(), dateStr, path[0]);
        });

        dlg.showAndWait().ifPresent(c -> { if (c != null && !c.getTitre().isEmpty()) {       boolean ok = certDAO.add(c);

            if (!ok) {
                System.out.println("❌ Certification NOT saved");
            } else {
                System.out.println("✅ Certification saved");
                loadCertifications();
            }
        } });
    }

    // ── Sauvegarde du profil ──────────────────────────────────────────────────

    @FXML private void handleSave() {
        String nom    = nomField.getText().trim();
        String prenom = prenomField.getText().trim();
        String email  = emailField.getText().trim();
        if (nom.isEmpty() || prenom.isEmpty() || email.isEmpty()) { err(lang.get("profil.error.required")); return; }
        if (!email.matches("^[\\w.+\\-]+@[\\w\\-]+\\.[a-z]{2,}$")) { err(lang.get("profil.error.email")); return; }
        String newPwd = newPasswordField.getText().trim(), confirmPwd = confirmPasswordField.getText().trim();
        if (!newPwd.isEmpty()) {
            if (!newPwd.equals(confirmPwd)) { err(lang.get("profil.error.password.match")); return; }
            if (newPwd.length() < 6)        { err(lang.get("profil.error.password.length")); return; }
            currentUser.setMotDePasse(newPwd);
        }
        currentUser.setNom(nom); currentUser.setPrenom(prenom); currentUser.setEmail(email);
        currentUser.setTitre(titreField.getText().trim());
        currentUser.setBio(bioArea.getText().trim());
        currentUser.setCompetences(competencesArea.getText().trim());
        if (currentUser.isRecruteur() && entrepriseField != null) {
            currentUser.setEntreprise(entrepriseField.getText().trim());
        }
        if (userDAO.updateUser(currentUser)) {
            SessionManager.getInstance().setCurrentUser(currentUser);
            nomCompletLabel.setText(prenom + " " + nom);
            messageLabel.setStyle("-fx-text-fill: #059669;");
            messageLabel.setText(lang.get("profil.update.success"));
        } else { err(lang.get("profil.error.update")); }
    }

    // ── Helpers UI ────────────────────────────────────────────────────────────

    /** Formate "MM/yyyy" stocké → affichage lisible (idem si déjà bon format) */
    private String formatStoredDate(String stored) {
        if (stored == null || stored.isEmpty()) return "";
        return stored; // déjà en MM/yyyy depuis les DatePickers
    }

    private DatePicker datePicker(String prompt) {
        DatePicker dp = new DatePicker();
        dp.setPromptText(prompt);
        dp.setMaxWidth(Double.MAX_VALUE);
        dp.setStyle("-fx-background-color: " + BG_INPUT + "; -fx-border-color: " + BORDER
                + "; -fx-border-radius: 7; -fx-background-radius: 7; -fx-font-size: 13;");
        return dp;
    }

    private Spinner<Integer> anneeSpinner(int min, int max, int initial) {
        Spinner<Integer> sp = new Spinner<>(min, max, initial);
        sp.setEditable(true);
        sp.setMaxWidth(Double.MAX_VALUE);
        sp.setStyle("-fx-font-size: 13;");
        return sp;
    }

    private void showError(String msg) {
        Alert a = new Alert(Alert.AlertType.ERROR);
        a.setTitle(lang.get("profil.error.input"));
        a.setHeaderText(null);
        a.setContentText(msg);
        a.showAndWait();
    }

    private void err(String msg) { messageLabel.setStyle("-fx-text-fill: #dc2626;"); messageLabel.setText("❌ " + msg); }
    private void hide(javafx.scene.Node n) { if (n != null) { n.setVisible(false); n.setManaged(false); } }
    private void show(javafx.scene.Node n) { if (n != null) { n.setVisible(true);  n.setManaged(true);  } }

    private VBox card() {
        VBox c = new VBox(4);
        c.setStyle("-fx-background-color: #f0fafa; -fx-padding: 12; -fx-border-color: " + BORDER
                + "; -fx-border-radius: 8; -fx-background-radius: 8;");
        return c;
    }

    private Label emptyLbl(String t) { Label l = new Label(t); l.setStyle(subStyle()); return l; }

    private Button delBtn() {
        Button b = new Button(lang.get("profil.delete"));
        b.setStyle("-fx-background-color: #fee2e2; -fx-text-fill: #dc2626; -fx-font-size: 11;"
                + " -fx-cursor: hand; -fx-padding: 4 10; -fx-background-radius: 6;");
        return b;
    }

    private <T> Dialog<T> dialog(String title) {
        Dialog<T> d = new Dialog<>();
        d.setTitle(title);
        d.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        d.getDialogPane().setStyle("-fx-background-color: #f0fafa;");
        return d;
    }

    private TextField fld(String prompt) {
        TextField f = new TextField(); f.setPromptText(prompt);
        f.setStyle("-fx-background-color: " + BG_INPUT + "; -fx-text-fill: " + TEXT_DARK
                + "; -fx-prompt-text-fill: #99b8b6; -fx-padding: 9;"
                + " -fx-border-color: " + BORDER + "; -fx-border-radius: 7; -fx-background-radius: 7;");
        return f;
    }

    private TextArea tarea(String prompt) {
        TextArea t = new TextArea(); t.setPromptText(prompt); t.setPrefRowCount(3); t.setWrapText(true);
        t.setStyle("-fx-background-color: " + BG_INPUT + "; -fx-control-inner-background: " + BG_INPUT
                + "; -fx-text-fill: " + TEXT_DARK + "; -fx-prompt-text-fill: #99b8b6; -fx-padding: 8;");
        return t;
    }

    private Label lbl(String t) {
        Label l = new Label(t);
        l.setStyle("-fx-text-fill: " + TEXT_SUB + "; -fx-font-size: 11; -fx-font-weight: bold;");
        return l;
    }

    private String boldStyle() { return "-fx-text-fill: " + TEXT_DARK + "; -fx-font-size: 13; -fx-font-weight: bold;"; }
    private String tealStyle() { return "-fx-text-fill: " + TEAL + "; -fx-font-size: 12;"; }
    private String subStyle()  { return "-fx-text-fill: " + TEXT_SUB + "; -fx-font-size: 11;"; }

    // ── Navigation ────────────────────────────────────────────────────────────

    @FXML private void handleRetour()    { nav("/views/Dashboard.fxml",    1100, 680); }
    @FXML private void goCVs()           { nav("/views/MesCVs.fxml",       1100, 680); }
    @FXML private void goOffres()        { nav("/views/Offres.fxml",       1100, 680); }
    @FXML private void goCandidatures() { nav("/views/Candidatures.fxml", 1200, 720); }
    @FXML private void goIA()            { nav("/views/IAAssistant.fxml",  1100, 680); }
    @FXML private void goBonus()         { nav("/views/Bonus.fxml",         1200, 750); }
    @FXML private void handleLogout()    { SessionManager.getInstance().logout(); nav("/views/Login.fxml", 920, 580); }

    private void nav(String fxml, double w, double h) {
        Stage stage = (Stage) nomField.getScene().getWindow();
        NavigationManager.navigate(stage, fxml, w, h);
    }
}