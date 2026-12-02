package com.jobprep.controllers;
import com.jobprep.database.CertificationDAO;
import java.util.ResourceBundle;
import com.itextpdf.text.Document;
import com.itextpdf.text.PageSize;
import com.itextpdf.text.Image;
import com.itextpdf.text.pdf.PdfWriter;
import com.jobprep.database.CVDAO;
import com.jobprep.database.ExperienceDAO;
import com.jobprep.database.FormationDAO;
import com.jobprep.models.*;
import com.jobprep.services.SessionManager;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.image.ImageView;
import javafx.scene.shape.Circle;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.geometry.Pos;
import java.io.*;
import java.net.URL;
import java.util.List;
import java.util.ArrayList;
import javafx.embed.swing.SwingFXUtils;
import javafx.scene.SnapshotParameters;
import javafx.scene.image.WritableImage;
import javax.imageio.ImageIO;
import com.jobprep.models.Certification;
import java.awt.Desktop;
import java.io.File;
import com.jobprep.services.LanguageManager;
public class CVController implements Initializable {

    @FXML private TextField titreCVField;
    @FXML private Button btnModerne, btnClassique, btnMinimaliste;
    @FXML private TextArea resumeField;
    @FXML private VBox competencesContainer, languesContainer, certificationsContainer, loisirsContainer;
    @FXML private TextField githubField, portfolioField, linkedinField;
    @FXML private VBox cvPreview;
    @FXML private ProgressBar scoreBar;
    @FXML private Label scoreLabel, messageLabel;
    @FXML private Button btnLangFR, btnLangEN;
    private final LanguageManager lang = LanguageManager.getInstance();
    private CVDAO cvDAO = new CVDAO();
    private ExperienceDAO experienceDAO = new ExperienceDAO();
    private FormationDAO formationDAO = new FormationDAO();
    private User currentUser;
    private CV currentCV;
    private String selectedTemplate = "moderne";
    private String cvLangue = "FR";
    private String imagePath = null;
    private List<CVCompetence> competences = new ArrayList<>();
    private List<CVLangue> langues = new ArrayList<>();
    private List<String> loisirs = new ArrayList<>();
    private CertificationDAO certDAO = new CertificationDAO();

    private String l(String fr, String en) { return "EN".equals(cvLangue) ? en : fr; }

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        currentUser = SessionManager.getInstance().getCurrentUser();
        if (currentUser == null) return;

        if (currentUser.getBio() != null && !currentUser.getBio().isEmpty()) {
            resumeField.setText(currentUser.getBio());
        }

        // FIX : clear avant de charger pour éviter les doublons
        competences.clear();
        if (currentCV != null) {
            competences.addAll(cvDAO.getCompetencesByCvId(currentCV.getId()));
        } else {
            List<CVCompetence> userComps = cvDAO.getCompetencesByUserId(currentUser.getId());
            if (userComps != null) {
                competences.addAll(userComps);
            }
        }

        setLangButtons();
        refreshAllContainers();
        updateScore();
        updatePreview();

        titreCVField.textProperty().addListener((o, ov, nv) -> { updateScore(); updatePreview(); });
        resumeField.textProperty().addListener((o, ov, nv) -> { updateScore(); updatePreview(); });
        githubField.textProperty().addListener((o, ov, nv) -> updatePreview());
        portfolioField.textProperty().addListener((o, ov, nv) -> updatePreview());
        linkedinField.textProperty().addListener((o, ov, nv) -> updatePreview());
    }

    private void refreshAllContainers() {
        refreshCompetences();
        refreshLangues();
        refreshLoisirs();
    }

    // ── GESTION PHOTO ─────────────────────────────────────────────────────────

    @FXML
    private void handleSelectPhoto() {
        FileChooser chooser = new FileChooser();
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Images", "*.png", "*.jpg", "*.jpeg"));
        File file = chooser.showOpenDialog(titreCVField.getScene().getWindow());
        if (file != null) { imagePath = file.toURI().toString(); updatePreview(); }
    }

    @FXML private void handleRemovePhoto() { imagePath = null; updatePreview(); }

    // ── LOISIRS ───────────────────────────────────────────────────────────────

    @FXML
    private void handleAddLoisir() {
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle(l("Loisir", "Hobby"));
        dialog.setHeaderText(l("Ajouter un centre d'intérêt", "Add a hobby"));
        dialog.showAndWait().ifPresent(h -> {
            if (!h.trim().isEmpty()) { loisirs.add(h.trim()); refreshLoisirs(); updatePreview(); }
        });
    }

    private void refreshLoisirs() {
        loisirsContainer.getChildren().clear();
        for (String s : loisirs) {
            HBox row = new HBox(5); row.setAlignment(Pos.CENTER_LEFT);
            Label lbl = new Label("• " + s); lbl.setStyle("-fx-font-size: 12;");
            Button del = new Button("✕");
            del.setStyle("-fx-text-fill: #e63946; -fx-background-color: transparent; -fx-cursor: hand;");
            del.setOnAction(e -> { loisirs.remove(s); refreshLoisirs(); updatePreview(); });
            row.getChildren().addAll(lbl, del);
            loisirsContainer.getChildren().add(row);
        }
    }

    // ── COMPETENCES & LANGUES ─────────────────────────────────────────────────

    private void refreshCompetences() {
        competencesContainer.getChildren().clear();
        for (int i = 0; i < competences.size(); i++) {
            final int idx = i;
            CVCompetence c = competences.get(i);
            HBox row = new HBox(10); row.setAlignment(Pos.CENTER_LEFT);
            Label nom = new Label(c.getCompetence()); nom.setPrefWidth(120);
            HBox dots = new HBox(4);
            for (int j = 1; j <= 5; j++) {
                final int level = j;
                Label dot = new Label("●");
                dot.setStyle(j <= c.getNiveau()
                        ? "-fx-text-fill: #0d9488; -fx-font-size: 14; -fx-cursor: hand;"
                        : "-fx-text-fill: #d0d4e8; -fx-font-size: 14; -fx-cursor: hand;");
                dot.setOnMouseClicked(e -> { competences.get(idx).setNiveau(level); refreshCompetences(); updatePreview(); });
                dots.getChildren().add(dot);
            }
            Button suppr = new Button("✕");
            suppr.setStyle("-fx-background-color: transparent; -fx-text-fill: #e63946;");
            suppr.setOnAction(e -> { competences.remove(idx); refreshCompetences(); updateScore(); updatePreview(); });
            row.getChildren().addAll(nom, dots, suppr);
            competencesContainer.getChildren().add(row);
        }
    }

    private void refreshLangues() {
        languesContainer.getChildren().clear();
        for (int i = 0; i < langues.size(); i++) {
            final int idx = i;
            CVLangue lv = langues.get(i);
            HBox row = new HBox(10); row.setAlignment(Pos.CENTER_LEFT);
            Label nom = new Label(lv.getLangue()); nom.setPrefWidth(120);
            Label niv = new Label(lv.getNiveau()); niv.setStyle("-fx-text-fill: #0d9488; -fx-font-size: 11;");
            Button suppr = new Button("✕");
            suppr.setStyle("-fx-background-color: transparent; -fx-text-fill: #e63946;");
            suppr.setOnAction(e -> { langues.remove(idx); refreshLangues(); updatePreview(); });
            row.getChildren().addAll(nom, niv, suppr);
            languesContainer.getChildren().add(row);
        }
    }

    // ── APERÇU ────────────────────────────────────────────────────────────────

    private void updatePreview() {
        cvPreview.getChildren().clear();
        switch (selectedTemplate) {
            case "classique"   -> buildClassique();
            case "minimaliste" -> buildMinimaliste();
            default            -> buildModerne();
        }
    }

    // ── Helper : bloc certifications (sans lien cliquable, compatible PDF export)
    private VBox buildCertificationsBlock() {
        VBox certBox = new VBox(6);
        List<Certification> certs = certDAO.getByUserId(currentUser.getId());
        for (Certification c : certs) {
            VBox certItem = new VBox(2);
            Label certTitle = new Label("📌 " + c.getTitre());
            certTitle.setStyle("-fx-font-weight: bold; -fx-font-size: 12;");
            Label certOrg = new Label("🏢 " + c.getOrganisme());
            certOrg.setStyle("-fx-font-size: 11; -fx-text-fill: #0d9488;");
            Label certDate = new Label("📅 " + c.getDateObtention());
            certDate.setStyle("-fx-font-size: 10; -fx-text-fill: #888;");
            certItem.getChildren().addAll(certTitle, certOrg, certDate);
            // Pas de lien "Voir certificat" : le PDF est un snapshot,
            // les liens cliquables ne fonctionnent pas dans le rendu PDF.
            certBox.getChildren().add(certItem);
        }
        return certBox;
    }

    private void buildModerne() {
        cvPreview.setStyle("-fx-background-color: white;");

        HBox header = new HBox(20);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setStyle("-fx-background-color: #1a1a2e; -fx-padding: 25;");

        if (imagePath != null) {
            try {
                javafx.scene.image.Image img = new javafx.scene.image.Image(imagePath);
                ImageView iv = new ImageView(img);
                iv.setFitWidth(80); iv.setFitHeight(80); iv.setPreserveRatio(false);
                Circle clip = new Circle(40, 40, 40); iv.setClip(clip);
                header.getChildren().add(iv);
            } catch (Exception ignored) {}
        }

        VBox contact = new VBox(4);
        Label nom = new Label(currentUser.getPrenom() + " " + currentUser.getNom());
        nom.setStyle("-fx-text-fill: #0d9488; -fx-font-size: 20; -fx-font-weight: bold;");
        Label titre = new Label(currentUser.getTitre() != null && !currentUser.getTitre().isEmpty() ? currentUser.getTitre() : "");
        titre.setStyle("-fx-text-fill: white; -fx-font-size: 13;");
        Label mail = new Label("✉ " + currentUser.getEmail());
        mail.setStyle("-fx-text-fill: #cccccc; -fx-font-size: 11;");
        contact.getChildren().addAll(nom, titre, mail);

        // Bloc liens (GitHub, Portfolio, LinkedIn)
        String gh = githubField != null ? githubField.getText().trim() : "";
        String pf = portfolioField != null ? portfolioField.getText().trim() : "";
        String li = linkedinField != null ? linkedinField.getText().trim() : "";
        if (!gh.isEmpty()) {
            Label ghLbl = new Label("⌥ GitHub: " + gh);
            ghLbl.setStyle("-fx-text-fill: #99d6d0; -fx-font-size: 10;");
            contact.getChildren().add(ghLbl);
        }
        if (!pf.isEmpty()) {
            Label pfLbl = new Label("🌐 Portfolio: " + pf);
            pfLbl.setStyle("-fx-text-fill: #99d6d0; -fx-font-size: 10;");
            contact.getChildren().add(pfLbl);
        }
        if (!li.isEmpty()) {
            Label liLbl = new Label("💼 LinkedIn: " + li);
            liLbl.setStyle("-fx-text-fill: #99d6d0; -fx-font-size: 10;");
            contact.getChildren().add(liLbl);
        }
        header.getChildren().add(contact);
        cvPreview.getChildren().add(header);

        VBox content = new VBox(14); content.setStyle("-fx-padding: 20;");

        if (resumeField != null && !resumeField.getText().isEmpty()) {
            content.getChildren().add(secTitle(l("🎯 Profil", "🎯 Summary"), "#1a1a2e"));
            Label r = new Label(resumeField.getText()); r.setWrapText(true); r.setStyle("-fx-font-size: 12;");
            content.getChildren().add(r);
        }

        List<Experience> exps = experienceDAO.getByUserId(currentUser.getId());
        if (!exps.isEmpty()) {
            content.getChildren().add(secTitle(l("💼 Expériences", "💼 Experience"), "#1a1a2e"));
            for (Experience exp : exps) {
                VBox box = new VBox(2);
                Label p = new Label(exp.getPoste()); p.setStyle("-fx-font-weight: bold; -fx-font-size: 13;");
                String fin = (exp.getDateFin() != null && !exp.getDateFin().isEmpty()) ? exp.getDateFin() : l("Présent", "Present");
                Label d = new Label(exp.getEntreprise() + " | " + exp.getDateDebut() + " – " + fin);
                d.setStyle("-fx-text-fill: #0d9488; -fx-font-size: 11;");
                box.getChildren().addAll(p, d);
                if (exp.getDescription() != null && !exp.getDescription().isEmpty()) {
                    Label desc = new Label(exp.getDescription()); desc.setWrapText(true);
                    desc.setStyle("-fx-font-size: 11; -fx-text-fill: #555;");
                    box.getChildren().add(desc);
                }
                content.getChildren().add(box);
            }
        }

        List<Formation> forms = formationDAO.getByUserId(currentUser.getId());
        if (!forms.isEmpty()) {
            content.getChildren().add(secTitle(l("🎓 Formations", "🎓 Education"), "#1a1a2e"));
            for (Formation f : forms) {
                VBox box = new VBox(2);
                Label d = new Label(f.getDiplome()); d.setStyle("-fx-font-weight: bold; -fx-font-size: 13;");
                String fin = (f.getAnneeFin() != null && !f.getAnneeFin().isEmpty()) ? f.getAnneeFin() : l("En cours", "Ongoing");
                Label e = new Label(f.getEtablissement() + " (" + f.getAnneeDebut() + " – " + fin + ")");
                e.setStyle("-fx-text-fill: #0d9488; -fx-font-size: 11;");
                box.getChildren().addAll(d, e); content.getChildren().add(box);
            }
        }

        List<Certification> certs = certDAO.getByUserId(currentUser.getId());
        if (!certs.isEmpty()) {
            content.getChildren().add(secTitle("📜 Certifications", "#1a1a2e"));
            content.getChildren().add(buildCertificationsBlock());
        }

        if (!competences.isEmpty()) {
            content.getChildren().add(secTitle(l("🛠 Compétences", "🛠 Skills"), "#1a1a2e"));
            FlowPane fp = new FlowPane(10, 8);
            for (CVCompetence c : competences) {
                VBox v = new VBox(2);
                Label lbl = new Label(c.getCompetence()); lbl.setStyle("-fx-font-size: 11; -fx-font-weight: bold;");
                HBox dots = new HBox(2);
                for (int i = 1; i <= 5; i++) {
                    Label dot = new Label(i <= c.getNiveau() ? "●" : "○");
                    dot.setStyle("-fx-text-fill: #0d9488; -fx-font-size: 10;");
                    dots.getChildren().add(dot);
                }
                v.getChildren().addAll(lbl, dots);
                v.setStyle("-fx-background-color: #f0fdfa; -fx-padding: 5 10; -fx-background-radius: 5;");
                fp.getChildren().add(v);
            }
            content.getChildren().add(fp);
        }

        if (!langues.isEmpty()) {
            content.getChildren().add(secTitle(l("🌍 Langues", "🌍 Languages"), "#1a1a2e"));
            HBox langRow = new HBox(12);
            for (CVLangue lv : langues) {
                VBox v = new VBox(2);
                Label ln = new Label(lv.getLangue()); ln.setStyle("-fx-font-weight: bold; -fx-font-size: 11;");
                Label niv = new Label(lv.getNiveau()); niv.setStyle("-fx-text-fill: #0d9488; -fx-font-size: 10;");
                v.getChildren().addAll(ln, niv);
                v.setStyle("-fx-background-color: #f0fdfa; -fx-padding: 6 10; -fx-background-radius: 6;");
                langRow.getChildren().add(v);
            }
            content.getChildren().add(langRow);
        }

        if (!loisirs.isEmpty()) {
            content.getChildren().add(secTitle(l("🎨 Loisirs", "🎨 Hobbies"), "#1a1a2e"));
            Label loisirLabel = new Label(String.join("  •  ", loisirs));
            loisirLabel.setWrapText(true); loisirLabel.setStyle("-fx-font-size: 12;");
            content.getChildren().add(loisirLabel);
        }

        cvPreview.getChildren().add(content);
    }

    private void buildClassique() {
        cvPreview.setStyle("-fx-background-color: white;");

        VBox header = new VBox(4);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setStyle("-fx-background-color: #f5f7fa; -fx-padding: 24; -fx-border-color: transparent transparent #0d9488 transparent; -fx-border-width: 0 0 3 0;");
        HBox topRow = new HBox(16); topRow.setAlignment(Pos.CENTER_LEFT);

        if (imagePath != null) {
            try {
                javafx.scene.image.Image img = new javafx.scene.image.Image(imagePath);
                ImageView iv = new ImageView(img);
                iv.setFitWidth(72); iv.setFitHeight(72); iv.setPreserveRatio(false);
                Circle clip = new Circle(36, 36, 36); iv.setClip(clip);
                topRow.getChildren().add(iv);
            } catch (Exception ignored) {}
        }

        VBox info = new VBox(3);
        Label nom = new Label(currentUser.getPrenom() + " " + currentUser.getNom());
        nom.setStyle("-fx-text-fill: #134e4a; -fx-font-size: 20; -fx-font-weight: bold;");
        Label titre = new Label(currentUser.getTitre() != null ? currentUser.getTitre() : "");
        titre.setStyle("-fx-text-fill: #0d9488; -fx-font-size: 13;");
        Label mail = new Label(currentUser.getEmail()); mail.setStyle("-fx-text-fill: #555; -fx-font-size: 11;");
        info.getChildren().addAll(nom, titre, mail);

        // Liens
        String gh = githubField != null ? githubField.getText().trim() : "";
        String pf = portfolioField != null ? portfolioField.getText().trim() : "";
        String li = linkedinField != null ? linkedinField.getText().trim() : "";
        if (!gh.isEmpty()) { Label l = new Label("⌥ GitHub: " + gh); l.setStyle("-fx-text-fill: #0d9488; -fx-font-size: 10;"); info.getChildren().add(l); }
        if (!pf.isEmpty()) { Label l = new Label("🌐 Portfolio: " + pf); l.setStyle("-fx-text-fill: #0d9488; -fx-font-size: 10;"); info.getChildren().add(l); }
        if (!li.isEmpty()) { Label l = new Label("💼 LinkedIn: " + li); l.setStyle("-fx-text-fill: #0d9488; -fx-font-size: 10;"); info.getChildren().add(l); }
        topRow.getChildren().add(info);
        header.getChildren().add(topRow);
        cvPreview.getChildren().add(header);

        VBox content = new VBox(14); content.setStyle("-fx-padding: 20;");

        if (resumeField != null && !resumeField.getText().isEmpty()) {
            content.getChildren().add(secTitle(l("Profil", "Summary"), "#134e4a"));
            Label r = new Label(resumeField.getText()); r.setWrapText(true); r.setStyle("-fx-font-size: 12;");
            content.getChildren().add(r);
        }

        List<Experience> exps = experienceDAO.getByUserId(currentUser.getId());
        if (!exps.isEmpty()) {
            content.getChildren().add(secTitle(l("Expériences", "Experience"), "#134e4a"));
            for (Experience exp : exps) {
                VBox box = new VBox(2);
                Label p = new Label(exp.getPoste()); p.setStyle("-fx-font-weight: bold; -fx-font-size: 13;");
                String fin = (exp.getDateFin() != null && !exp.getDateFin().isEmpty()) ? exp.getDateFin() : l("Présent", "Present");
                Label d = new Label(exp.getEntreprise() + " | " + exp.getDateDebut() + " – " + fin);
                d.setStyle("-fx-text-fill: #0d9488; -fx-font-size: 11;");
                box.getChildren().addAll(p, d); content.getChildren().add(box);
            }
        }

        List<Formation> forms = formationDAO.getByUserId(currentUser.getId());
        if (!forms.isEmpty()) {
            content.getChildren().add(secTitle(l("Formations", "Education"), "#134e4a"));
            for (Formation f : forms) {
                VBox box = new VBox(2);
                Label d = new Label(f.getDiplome()); d.setStyle("-fx-font-weight: bold; -fx-font-size: 13;");
                Label e = new Label(f.getEtablissement() + " (" + f.getAnneeDebut() + " – " + (f.getAnneeFin() != null && !f.getAnneeFin().isEmpty() ? f.getAnneeFin() : l("En cours","Ongoing")) + ")");
                e.setStyle("-fx-text-fill: #0d9488; -fx-font-size: 11;");
                box.getChildren().addAll(d, e); content.getChildren().add(box);
            }
        }

        if (!competences.isEmpty()) {
            content.getChildren().add(secTitle(l("Compétences", "Skills"), "#134e4a"));
            FlowPane fp = new FlowPane(10, 8);
            for (CVCompetence c : competences) {
                VBox v = new VBox(2);
                Label lbl = new Label(c.getCompetence()); lbl.setStyle("-fx-font-size: 11; -fx-font-weight: bold;");
                HBox dots = new HBox(2);
                for (int i = 1; i <= 5; i++) {
                    Label dot = new Label(i <= c.getNiveau() ? "●" : "○");
                    dot.setStyle("-fx-text-fill: #0d9488; -fx-font-size: 10;");
                    dots.getChildren().add(dot);
                }
                v.getChildren().addAll(lbl, dots);
                v.setStyle("-fx-background-color: #e6f7f5; -fx-padding: 5 10; -fx-background-radius: 5;");
                fp.getChildren().add(v);
            }
            content.getChildren().add(fp);
        }

        List<Certification> certs = certDAO.getByUserId(currentUser.getId());
        if (!certs.isEmpty()) {
            content.getChildren().add(secTitle("📜 Certifications", "#134e4a"));
            content.getChildren().add(buildCertificationsBlock());
        }

        if (!loisirs.isEmpty()) {
            content.getChildren().add(secTitle(l("Loisirs", "Hobbies"), "#134e4a"));
            Label l = new Label(String.join("  •  ", loisirs)); l.setWrapText(true); l.setStyle("-fx-font-size: 12;");
            content.getChildren().add(l);
        }

        cvPreview.getChildren().add(content);
    }

    private void buildMinimaliste() {
        cvPreview.setStyle("-fx-background-color: white;");

        HBox header = new HBox(16); header.setAlignment(Pos.CENTER_LEFT);
        header.setStyle("-fx-padding: 28 24 16 24;");

        if (imagePath != null) {
            try {
                javafx.scene.image.Image img = new javafx.scene.image.Image(imagePath);
                ImageView iv = new ImageView(img);
                iv.setFitWidth(64); iv.setFitHeight(64); iv.setPreserveRatio(false);
                Circle clip = new Circle(32, 32, 32); iv.setClip(clip);
                header.getChildren().add(iv);
            } catch (Exception ignored) {}
        }

        VBox info = new VBox(2);
        Label nom = new Label(currentUser.getPrenom() + " " + currentUser.getNom());
        nom.setStyle("-fx-text-fill: #111; -fx-font-size: 22; -fx-font-weight: bold;");
        Label titre = new Label(currentUser.getTitre() != null ? currentUser.getTitre() : "");
        titre.setStyle("-fx-text-fill: #555; -fx-font-size: 12;");
        Label mail = new Label(currentUser.getEmail()); mail.setStyle("-fx-text-fill: #888; -fx-font-size: 11;");
        info.getChildren().addAll(nom, titre, mail);

        // Liens
        String gh = githubField != null ? githubField.getText().trim() : "";
        String pf = portfolioField != null ? portfolioField.getText().trim() : "";
        String li = linkedinField != null ? linkedinField.getText().trim() : "";
        if (!gh.isEmpty() || !pf.isEmpty() || !li.isEmpty()) {
            HBox linksRow = new HBox(14);
            if (!gh.isEmpty()) { Label l = new Label("⌥ " + gh); l.setStyle("-fx-text-fill: #555; -fx-font-size: 10;"); linksRow.getChildren().add(l); }
            if (!pf.isEmpty()) { Label l = new Label("🌐 " + pf); l.setStyle("-fx-text-fill: #555; -fx-font-size: 10;"); linksRow.getChildren().add(l); }
            if (!li.isEmpty()) { Label l = new Label("💼 " + li); l.setStyle("-fx-text-fill: #555; -fx-font-size: 10;"); linksRow.getChildren().add(l); }
            info.getChildren().add(linksRow);
        }
        cvPreview.getChildren().add(header);

        Label sep = new Label(""); sep.setMaxWidth(Double.MAX_VALUE);
        sep.setStyle("-fx-border-color: transparent transparent #ddd transparent; -fx-border-width: 0 0 1 0; -fx-padding: 0 24;");
        cvPreview.getChildren().add(sep);

        VBox content = new VBox(12); content.setStyle("-fx-padding: 18 24;");

        if (resumeField != null && !resumeField.getText().isEmpty()) {
            Label r = new Label(resumeField.getText()); r.setWrapText(true); r.setStyle("-fx-font-size: 12; -fx-text-fill: #444;");
            content.getChildren().addAll(minSecTitle(l("Profil", "Summary")), r);
        }

        List<Experience> exps = experienceDAO.getByUserId(currentUser.getId());
        if (!exps.isEmpty()) {
            content.getChildren().add(minSecTitle(l("Expériences", "Experience")));
            for (Experience exp : exps) {
                HBox row = new HBox(10); row.setAlignment(Pos.TOP_LEFT);
                Label dash = new Label("—"); dash.setStyle("-fx-text-fill: #0d9488;");
                VBox box = new VBox(1);
                Label p = new Label(exp.getPoste()); p.setStyle("-fx-font-weight: bold; -fx-font-size: 12;");
                String fin = (exp.getDateFin() != null && !exp.getDateFin().isEmpty()) ? exp.getDateFin() : l("Présent","Present");
                Label d = new Label(exp.getEntreprise() + "  " + exp.getDateDebut() + " – " + fin);
                d.setStyle("-fx-text-fill: #888; -fx-font-size: 11;");
                box.getChildren().addAll(p, d); row.getChildren().addAll(dash, box);
                content.getChildren().add(row);
            }
        }

        List<Formation> forms = formationDAO.getByUserId(currentUser.getId());
        if (!forms.isEmpty()) {
            content.getChildren().add(minSecTitle(l("Formations", "Education")));
            for (Formation f : forms) {
                HBox row = new HBox(10); row.setAlignment(Pos.TOP_LEFT);
                Label dash = new Label("—"); dash.setStyle("-fx-text-fill: #0d9488;");
                VBox box = new VBox(1);
                Label d = new Label(f.getDiplome()); d.setStyle("-fx-font-weight: bold; -fx-font-size: 12;");
                Label e = new Label(f.getEtablissement() + "  " + f.getAnneeDebut() + " – " + (f.getAnneeFin() != null && !f.getAnneeFin().isEmpty() ? f.getAnneeFin() : l("En cours","Ongoing")));
                e.setStyle("-fx-text-fill: #888; -fx-font-size: 11;");
                box.getChildren().addAll(d, e); row.getChildren().addAll(dash, box);
                content.getChildren().add(row);
            }
        }

        if (!competences.isEmpty()) {
            content.getChildren().add(minSecTitle(l("Compétences", "Skills")));
            FlowPane fp = new FlowPane(8, 6);
            for (CVCompetence c : competences) {
                VBox v = new VBox(1);
                Label lbl = new Label(c.getCompetence()); lbl.setStyle("-fx-font-size: 11;");
                HBox dots = new HBox(2);
                for (int i = 1; i <= 5; i++) {
                    Label dot = new Label(i <= c.getNiveau() ? "●" : "○");
                    dot.setStyle("-fx-text-fill: #0d9488; -fx-font-size: 9;");
                    dots.getChildren().add(dot);
                }
                v.getChildren().addAll(lbl, dots);
                v.setStyle("-fx-border-color: #ddd; -fx-padding: 4 8; -fx-background-radius: 4;");
                fp.getChildren().add(v);
            }
            content.getChildren().add(fp);
        }

        List<Certification> certs = certDAO.getByUserId(currentUser.getId());
        if (!certs.isEmpty()) {
            content.getChildren().add(minSecTitle("Certifications"));
            content.getChildren().add(buildCertificationsBlock());
        }

        if (!loisirs.isEmpty()) {
            content.getChildren().add(minSecTitle(l("Loisirs", "Hobbies")));
            Label l = new Label(String.join("  /  ", loisirs)); l.setWrapText(true); l.setStyle("-fx-font-size: 12; -fx-text-fill: #555;");
            content.getChildren().add(l);
        }

        cvPreview.getChildren().add(content);
    }

    // ── SAVE ─────────────────────────────────────────────────────────────────

    @FXML
    private void handleSave() {
        if (titreCVField.getText().isEmpty()) {
            messageLabel.setText("❌ Titre requis");
            return;
        }
        try {
            CV cv = currentCV != null ? currentCV : new CV();
            cv.setUserId(currentUser.getId());
            cv.setTitre(titreCVField.getText());
            cv.setResumeObjectif(resumeField.getText());
            cv.setTemplate(selectedTemplate);
            cv.setLienGithub(githubField.getText().trim());
            cv.setLienPortfolio(portfolioField.getText().trim());
            cv.setLienLinkedin(linkedinField.getText().trim());

            int cvId;
            if (currentCV != null && currentCV.getId() > 0) {
                // Mise à jour d'un CV existant
                cvDAO.update(cv);
                cvId = currentCV.getId();
            } else {
                // Création d'un nouveau CV
                cvId = cvDAO.add(cv);
                if (cvId == -1) { messageLabel.setText("❌ Erreur insertion CV"); return; }
                cv.setId(cvId);
                this.currentCV = cv;
            }

            cvDAO.deleteCompetencesByCvId(cvId);
            for (CVCompetence c : competences) { c.setCvId(cvId); cvDAO.addCompetence(c); }

            cvDAO.deleteLanguesByCvId(cvId);
            for (CVLangue l : langues) { l.setCvId(cvId); cvDAO.addLangue(l); }

            messageLabel.setText("✅ CV sauvegardé avec succès !");
            updateScore();
            updatePreview();
        } catch (Exception e) {
            e.printStackTrace();
            messageLabel.setText("❌ Erreur sauvegarde CV");
        }
    }

    // ── EXPORT PDF ────────────────────────────────────────────────────────────

    @FXML
    private void handleExportPDF() {
        FileChooser chooser = new FileChooser();
        chooser.setInitialFileName("MonCV.pdf");
        File file = chooser.showSaveDialog(titreCVField.getScene().getWindow());
        if (file != null) generatePDF(file);
    }

    private void generatePDF(File file) {
        try {
            Document doc = new Document(PageSize.A4);
            PdfWriter.getInstance(doc, new FileOutputStream(file));
            doc.open();

            WritableImage snapshot = cvPreview.snapshot(new SnapshotParameters(), null);
            java.awt.image.BufferedImage bufferedImage = SwingFXUtils.fromFXImage(snapshot, null);
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            ImageIO.write(bufferedImage, "png", baos);

            Image img = Image.getInstance(baos.toByteArray());
            img.scaleToFit(PageSize.A4.getWidth() - 20, PageSize.A4.getHeight() - 20);
            img.setAlignment(Image.ALIGN_CENTER);
            doc.add(img);
            doc.close();

            Desktop.getDesktop().open(file);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // ── HELPERS UI ────────────────────────────────────────────────────────────

    private Label secTitle(String t, String color) {
        Label l = new Label(t);
        l.setStyle("-fx-font-size: 13; -fx-font-weight: bold; -fx-text-fill: " + color
                + "; -fx-padding: 6 0 2 0;"
                + "-fx-border-color: transparent transparent #0d9488 transparent; -fx-border-width: 0 0 2 0;");
        l.setMaxWidth(Double.MAX_VALUE);
        return l;
    }

    private Label minSecTitle(String t) {
        Label l = new Label(t.toUpperCase());
        l.setStyle("-fx-font-size: 10; -fx-font-weight: bold; -fx-text-fill: #aaa; -fx-padding: 8 0 2 0;");
        l.setMaxWidth(Double.MAX_VALUE);
        return l;
    }

    // ── LANGUE ────────────────────────────────────────────────────────────────

    @FXML private void handleLangFR() { cvLangue = "FR"; setLangButtons(); updatePreview(); }
    @FXML private void handleLangEN() { cvLangue = "EN"; setLangButtons(); updatePreview(); }

    private void setLangButtons() {
        String active   = "-fx-background-color: #0d9488; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 7 18; -fx-background-radius: 7; -fx-cursor: hand;";
        String inactive = "-fx-background-color: #e6f7f5; -fx-text-fill: #0d9488; -fx-padding: 7 18; -fx-background-radius: 7; -fx-cursor: hand; -fx-border-color: #c7e9e6; -fx-border-radius: 7;";
        btnLangFR.setStyle(cvLangue.equals("FR") ? active : inactive);
        btnLangEN.setStyle(cvLangue.equals("EN") ? active : inactive);
    }

    // ── TEMPLATE ──────────────────────────────────────────────────────────────

    @FXML private void handleTemplate(javafx.event.ActionEvent event) {
        Button b = (Button) event.getSource();
        String active   = "-fx-background-color: #0d9488; -fx-text-fill: white; -fx-font-weight: bold; -fx-cursor: hand; -fx-background-radius: 7; -fx-padding: 7 16;";
        String inactive = "-fx-background-color: #e6f7f5; -fx-text-fill: #0d9488; -fx-cursor: hand; -fx-background-radius: 7; -fx-padding: 7 16; -fx-border-color: #c7e9e6; -fx-border-radius: 7;";
        btnModerne.setStyle(inactive); btnClassique.setStyle(inactive); btnMinimaliste.setStyle(inactive);
        if (b == btnModerne)        { selectedTemplate = "moderne";     btnModerne.setStyle(active); }
        else if (b == btnClassique) { selectedTemplate = "classique";   btnClassique.setStyle(active); }
        else                        { selectedTemplate = "minimaliste"; btnMinimaliste.setStyle(active); }
        updatePreview();
    }

    public void loadCV(CV cv) {
        this.currentCV = cv;
        titreCVField.setText(cv.getTitre() != null ? cv.getTitre() : "");
        resumeField.setText(cv.getResumeObjectif() != null ? cv.getResumeObjectif() : "");
        if (cv.getTemplate() != null) selectedTemplate = cv.getTemplate();

        // Charger les liens
        if (githubField    != null) githubField.setText(cv.getLienGithub()    != null ? cv.getLienGithub()    : "");
        if (portfolioField != null) portfolioField.setText(cv.getLienPortfolio() != null ? cv.getLienPortfolio() : "");
        if (linkedinField  != null) linkedinField.setText(cv.getLienLinkedin()  != null ? cv.getLienLinkedin()  : "");

        // Charger compétences et langues liées à ce CV
        competences.clear();
        competences.addAll(cvDAO.getCompetencesByCvId(cv.getId()));
        langues.clear();
        langues.addAll(cvDAO.getLanguesByCvId(cv.getId()));

        // Mettre à jour les boutons template
        String active   = "-fx-background-color: #0d9488; -fx-text-fill: white; -fx-font-weight: bold; -fx-cursor: hand; -fx-background-radius: 7; -fx-padding: 7 16;";
        String inactive = "-fx-background-color: #e6f7f5; -fx-text-fill: #0d9488; -fx-cursor: hand; -fx-background-radius: 7; -fx-padding: 7 16; -fx-border-color: #c7e9e6; -fx-border-radius: 7;";
        btnModerne.setStyle(inactive); btnClassique.setStyle(inactive); btnMinimaliste.setStyle(inactive);
        switch (selectedTemplate) {
            case "classique"   -> btnClassique.setStyle(active);
            case "minimaliste" -> btnMinimaliste.setStyle(active);
            default            -> btnModerne.setStyle(active);
        }

        refreshAllContainers();
        updateScore();
        updatePreview();
    }

    // ── SCORE ─────────────────────────────────────────────────────────────────

    private void updateScore() {
        double s = 0;
        if (!titreCVField.getText().isEmpty()) s += 0.15;
        if (!resumeField.getText().isEmpty())  s += 0.20;
        if (!competences.isEmpty())            s += 0.20;
        List<Experience> exps = experienceDAO.getByUserId(currentUser.getId());
        if (!exps.isEmpty()) s += 0.20;
        if (!langues.isEmpty())                s += 0.10;
        s = Math.min(s, 1.0);
        scoreBar.setProgress(s);
        scoreLabel.setText((int)(s * 100) + "%");
    }

    // ── NAVIGATION ────────────────────────────────────────────────────────────

    @FXML private void handleRetour() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/views/MesCVs.fxml"));
            Scene scene = new Scene(loader.load());
            Stage stage = (Stage) titreCVField.getScene().getWindow();
            stage.setScene(scene);
        } catch (Exception e) { e.printStackTrace(); }
    }

    // ── AJOUT LANGUE / COMPÉTENCE ────────────────────────────────────────────

    @FXML private void handleAddLangue() {
        Dialog<CVLangue> dlg = new Dialog<>();
        dlg.setTitle(l("Ajouter une langue", "Add a language"));
        dlg.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        VBox form = new VBox(8); form.setStyle("-fx-padding: 12;");
        TextField langField = new TextField(); langField.setPromptText(l("Ex: Arabe, Anglais...", "Ex: Arabic, French..."));
        ComboBox<String> niveauBox = new ComboBox<>();
        niveauBox.getItems().addAll("A1", "A2", "B1", "B2", "C1", "C2", l("Natif","Native"));
        niveauBox.setValue("B2");
        form.getChildren().addAll(new Label(l("Langue","Language")), langField, new Label(l("Niveau","Level")), niveauBox);
        dlg.getDialogPane().setContent(form);
        dlg.setResultConverter(b -> {
            if (b != ButtonType.OK || langField.getText().trim().isEmpty()) return null;
            return new CVLangue(0, 0, langField.getText().trim(), niveauBox.getValue());
        });
        dlg.showAndWait().ifPresent(lv -> { if (lv != null) { langues.add(lv); refreshLangues(); updatePreview(); } });
    }

    @FXML private void handleAddCompetence() {
        Dialog<CVCompetence> dlg = new Dialog<>();
        dlg.setTitle(l("Ajouter une compétence", "Add a skill"));
        dlg.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        VBox form = new VBox(8); form.setStyle("-fx-padding: 12;");
        TextField compField = new TextField(); compField.setPromptText(l("Ex: Java, Photoshop...", "Ex: Java, Photoshop..."));
        Slider niveauSlider = new Slider(1, 5, 3);
        niveauSlider.setMajorTickUnit(1); niveauSlider.setSnapToTicks(true); niveauSlider.setShowTickLabels(true);
        form.getChildren().addAll(new Label(l("Compétence","Skill")), compField, new Label(l("Niveau (1–5)","Level (1–5)")), niveauSlider);
        dlg.getDialogPane().setContent(form);
        dlg.setResultConverter(b -> {
            if (b != ButtonType.OK || compField.getText().trim().isEmpty()) return null;
            return new CVCompetence(0, 0, compField.getText().trim(), (int) niveauSlider.getValue());
        });
        dlg.showAndWait().ifPresent(c -> { if (c != null) { competences.add(c); refreshCompetences(); updateScore(); updatePreview(); } });
    }
}