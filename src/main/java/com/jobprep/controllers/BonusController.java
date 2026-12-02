package com.jobprep.controllers;
import com.jobprep.services.LanguageManager;
import com.google.gson.*;
import com.jobprep.database.CVDAO;
import com.jobprep.database.ExperienceDAO;
import com.jobprep.database.FormationDAO;
import com.jobprep.database.OffreDAO;
import com.jobprep.models.*;
import com.jobprep.services.SessionManager;
import com.jobprep.services.ThemeManager;
import com.jobprep.services.NavigationManager;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.text.*;
import javafx.stage.Stage;
import java.net.URI;
import java.net.URL;
import java.net.http.*;
import java.time.Duration;
import java.util.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.shape.Circle;
/**
 * BonusController — 5 fonctionnalités bonus :
 *  1. Score Matching CV × Offre (graphique radar)
 *  2. Heatmap mots-clés manquants
 *  3. CV multilingue automatique (FR → EN)
 *  4. Lettre de motivation auto-personnalisée par offre
 *  5. Coach Carrière personnalisé (conseil IA proactif)
 */
public class BonusController implements Initializable {
    private final LanguageManager lang = LanguageManager.getInstance();
    // ── Gemini ─────────────────────────────────────────────────────────────────
    private static final String GEMINI_API_KEY = com.jobprep.config.AppConfig.get("GEMINI_API_KEY", "");
    private static final String GEMINI_URL =
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=";

    // ── FXML ───────────────────────────────────────────────────────────────────
    @FXML private Label sidebarName;
    @FXML private ComboBox<String> cvSelector;
    @FXML private ComboBox<String> offreSelector;
    @FXML private VBox mainContent;
    @FXML private Label statusLabel;
    @FXML private ProgressIndicator spinner;
    @FXML private Label avatarLabel;
    @FXML private ImageView photoView;

    // ── Data ───────────────────────────────────────────────────────────────────
    private User currentUser;
    private List<CV>    userCVs  = new ArrayList<>();
    private List<Offre> allOffres = new ArrayList<>();
    private final CVDAO cvDAO      = new CVDAO();
    private final OffreDAO offreDAO = new OffreDAO();
    private final ExperienceDAO expDAO  = new ExperienceDAO();
    private final FormationDAO  formDAO = new FormationDAO();
    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(15)).build();

    // ══════════════════════════════════════════════════════════════════════════
    //  Init
    // ══════════════════════════════════════════════════════════════════════════
    @Override
    public void initialize(URL url, ResourceBundle rb) {
        currentUser = SessionManager.getInstance().getCurrentUser();
        if (currentUser == null) return;
        sidebarName.setText(currentUser.getPrenom() + " " + currentUser.getNom());

        userCVs   = cvDAO.getByUserId(currentUser.getId());
        allOffres = offreDAO.getAll();

        cvSelector.getItems().clear();
        userCVs.forEach(cv -> cvSelector.getItems().add(cv.getTitre()));
        if (!userCVs.isEmpty()) cvSelector.getSelectionModel().selectFirst();

        offreSelector.getItems().clear();
        allOffres.forEach(o -> offreSelector.getItems().add(o.getTitre() + " — " + o.getEntreprise()));
        if (!allOffres.isEmpty()) offreSelector.getSelectionModel().selectFirst();

        showWelcome();
        User user = SessionManager.getInstance().getCurrentUser();
        if (user == null) return;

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
        }
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  1. SCORE MATCHING — graphique radar Canvas
    // ══════════════════════════════════════════════════════════════════════════
    @FXML public void handleScoreMatching() {
        CV    cv    = getSelectedCV();
        Offre offre = getSelectedOffre();
        if (cv == null || offre == null) { showError(lang.get("bonus.error.select")); return; }

        setBusy(true);
        String prompt = buildMatchPrompt(cv, offre);
        callGeminiAsync(prompt, json -> {
            // On attend un JSON : {"competences":75,"experience":60,"formation":80,"global":72,"manquants":["Docker","AWS"]}
            try {
                String clean = json.replaceAll("```json|```", "").trim();
                JsonObject obj = JsonParser.parseString(clean).getAsJsonObject();
                int competences = obj.get("competences").getAsInt();
                int experience  = obj.get("experience").getAsInt();
                int formation   = obj.get("formation").getAsInt();
                int global      = obj.get("global").getAsInt();
                JsonArray manq  = obj.getAsJsonArray("manquants");

                Platform.runLater(() -> showRadarResult(cv, offre, competences, experience, formation, global, manq));
            } catch (Exception e) {
                Platform.runLater(() -> showTextResult("📊 Résultat du matching :\n\n" + json, "🎯 Score Matching"));
            }
        });
    }

    private String buildMatchPrompt(CV cv, Offre offre) {
        String cvComp = currentUser.getCompetences() != null ? currentUser.getCompetences() : "";
        String cvForm = currentUser.getFormation() != null ? currentUser.getFormation() : "";
        List<Experience> exps = expDAO.getByUserId(currentUser.getId());
        StringBuilder expStr = new StringBuilder();
        exps.forEach(e -> expStr.append(e.getPoste()).append(" chez ").append(e.getEntreprise()).append("; "));

        return "Tu es un expert RH. Compare ce CV avec cette offre d'emploi et réponds UNIQUEMENT en JSON valide (sans markdown).\n\n"
                + "CV:\n- Compétences: " + cvComp + "\n- Formation: " + cvForm
                + "\n- Expériences: " + expStr + "\n- Résumé: " + s(cv.getResumeObjectif()) + "\n\n"
                + "OFFRE:\n- Titre: " + offre.getTitre() + "\n- Entreprise: " + offre.getEntreprise()
                + "\n- Compétences requises: " + s(offre.getCompetencesRequises())
                + "\n- Description: " + s(offre.getDescription()) + "\n\n"
                + "Réponds avec ce JSON exact:\n"
                + "{\"competences\": <0-100>, \"experience\": <0-100>, \"formation\": <0-100>, "
                + "\"global\": <0-100>, \"manquants\": [\"comp1\", \"comp2\", ...], "
                + "\"verdict\": \"POSTULER\" ou \"NE PAS POSTULER\", \"conseil\": \"<conseil court>\"}";
    }

    private void showRadarResult(CV cv, Offre offre, int comp, int exp, int form, int global, JsonArray manq) {
        mainContent.getChildren().clear();

        // Titre
        Label title = new Label("🎯 Score Matching : " + cv.getTitre() + "  ↔  " + offre.getTitre());
        title.setStyle("-fx-font-size: 17; -fx-font-weight: bold; -fx-text-fill: #134e4a; -fx-padding: 0 0 8 0;");

        // Radar canvas
        Canvas radar = drawRadar(comp, exp, form);

        // Score global
        String color = global >= 70 ? "#0d9488" : global >= 50 ? "#f59e0b" : "#e63946";
        Label scoreLabel = new Label(lang.get("bonus.score.global") + " " + global + "%");
        scoreLabel.setStyle("-fx-font-size: 22; -fx-font-weight: bold; -fx-text-fill: " + color + ";");

        // Verdict
        String verdict = global >= 60 ? lang.get("bonus.score.verdict.ok") : lang.get("bonus.score.verdict.nok");
        Label verdictLabel = new Label(verdict);
        verdictLabel.setStyle("-fx-font-size: 14; -fx-font-weight: bold; -fx-text-fill: " + color
                + "; -fx-background-color: " + (global >= 60 ? "#d1fae5" : "#fef3c7")
                + "; -fx-padding: 8 16; -fx-background-radius: 8;");

        // Barres détail
        VBox bars = new VBox(8);
        bars.setStyle("-fx-background-color: #ffffff; -fx-padding: 16; -fx-background-radius: 10; -fx-border-color: #c7e9e6; -fx-border-radius: 10;");
        bars.getChildren().add(makeBar(lang.get("bonus.bar.competences"), comp));
        bars.getChildren().add(makeBar(lang.get("bonus.bar.experience"), exp));
        bars.getChildren().add(makeBar(lang.get("bonus.bar.formation"), form));

        // Mots-clés manquants
        VBox manqBox = new VBox(6);
        manqBox.setStyle("-fx-background-color: #fff5f5; -fx-padding: 14; -fx-background-radius: 10; -fx-border-color: #fecaca; -fx-border-radius: 10;");
        Label manqTitle = new Label(lang.get("bonus.missing.title"));
        manqTitle.setStyle("-fx-font-weight: bold; -fx-text-fill: #991b1b; -fx-font-size: 13;");
        manqBox.getChildren().add(manqTitle);
        FlowPane tags = new FlowPane(); tags.setHgap(8); tags.setVgap(8);
        for (JsonElement m : manq) {
            Label tag = new Label(m.getAsString());
            tag.setStyle("-fx-background-color: #fee2e2; -fx-text-fill: #b91c1c; -fx-padding: 4 10; -fx-background-radius: 12; -fx-font-size: 12;");
            tags.getChildren().add(tag);
        }
        manqBox.getChildren().add(tags);

        mainContent.getChildren().addAll(title, radar, scoreLabel, verdictLabel, bars, manqBox);
        setBusy(false);
    }

    private Canvas drawRadar(int comp, int exp, int form) {
        int W = 340, H = 300, cx = 170, cy = 150, r = 110;
        Canvas canvas = new Canvas(W, H);
        GraphicsContext g = canvas.getGraphicsContext2D();

        // Grille
        g.setStroke(Color.web("#c7e9e6")); g.setLineWidth(1);
        for (int i = 1; i <= 4; i++) {
            double ri = r * i / 4.0;
            double[] xs = {cx + ri*Math.cos(-Math.PI/2), cx + ri*Math.cos(-Math.PI/2 + 2*Math.PI/3), cx + ri*Math.cos(-Math.PI/2 + 4*Math.PI/3)};
            double[] ys = {cy + ri*Math.sin(-Math.PI/2), cy + ri*Math.sin(-Math.PI/2 + 2*Math.PI/3), cy + ri*Math.sin(-Math.PI/2 + 4*Math.PI/3)};
            g.strokePolygon(xs, ys, 3);
        }
        // Axes
        g.setStroke(Color.web("#99d6d0"));
        for (int i = 0; i < 3; i++) {
            double angle = -Math.PI/2 + i * 2*Math.PI/3;
            g.strokeLine(cx, cy, cx + r*Math.cos(angle), cy + r*Math.sin(angle));
        }

        // Données
        double[] vals = {comp/100.0, exp/100.0, form/100.0};
        double[] px = new double[3], py = new double[3];
        for (int i = 0; i < 3; i++) {
            double angle = -Math.PI/2 + i * 2*Math.PI/3;
            px[i] = cx + r * vals[i] * Math.cos(angle);
            py[i] = cy + r * vals[i] * Math.sin(angle);
        }
        g.setFill(Color.web("#0d9488", 0.25));
        g.fillPolygon(px, py, 3);
        g.setStroke(Color.web("#0d9488")); g.setLineWidth(2.5);
        g.strokePolygon(px, py, 3);

        // Points
        g.setFill(Color.web("#0d9488"));
        for (int i = 0; i < 3; i++) { g.fillOval(px[i]-5, py[i]-5, 10, 10); }

        // Labels
        g.setFill(Color.web("#134e4a")); g.setFont(Font.font("System", FontWeight.BOLD, 12));
        String[] labels = {lang.get("bonus.bar.competences") + "\n" + comp + "%", lang.get("bonus.bar.experience") + "\n" + exp + "%", lang.get("bonus.bar.formation") + "\n" + form + "%"};
        double[] lx = {cx - 50, cx + r + 5, cx - r - 90};
        double[] ly = {cy - r - 25, cy + r*Math.sin(Math.PI/6) - 5, cy + r*Math.sin(Math.PI/6) - 5};
        for (int i = 0; i < 3; i++) {
            for (String line : labels[i].split("\n")) {
                g.fillText(line, lx[i], ly[i]);
                ly[i] += 15;
            }
        }
        return canvas;
    }

    private HBox makeBar(String label, int val) {
        HBox row = new HBox(10); row.setAlignment(Pos.CENTER_LEFT);
        Label lbl = new Label(label); lbl.setMinWidth(140);
        lbl.setStyle("-fx-text-fill: #1a2a3a; -fx-font-size: 13;");
        ProgressBar bar = new ProgressBar(val / 100.0); bar.setPrefWidth(200); bar.setPrefHeight(14);
        String col = val >= 70 ? "#0d9488" : val >= 50 ? "#f59e0b" : "#e63946";
        bar.setStyle("-fx-accent: " + col + ";");
        Label pct = new Label(val + "%"); pct.setStyle("-fx-text-fill: " + col + "; -fx-font-weight: bold;");
        row.getChildren().addAll(lbl, bar, pct);
        return row;
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  2. HEATMAP MOTS-CLÉS
    // ══════════════════════════════════════════════════════════════════════════
    @FXML public void handleHeatmap() {
        CV    cv    = getSelectedCV();
        Offre offre = getSelectedOffre();
        if (cv == null || offre == null) { showError(lang.get("bonus.error.select")); return; }

        setBusy(true);
        String prompt = "Tu es expert RH. L'offre requiert ces compétences : " + s(offre.getCompetencesRequises())
                + ". Le profil du candidat contient : " + s(currentUser.getCompetences())
                + " et ce résumé CV : " + s(cv.getResumeObjectif())
                + ".\n\nRéponds UNIQUEMENT en JSON sans markdown :\n"
                + "{\"presents\":[\"mot1\",\"mot2\",...], \"manquants\":[\"mot1\",\"mot2\",...], "
                + "\"conseil\":\"<un conseil court pour combler les manques>\"}";

        callGeminiAsync(prompt, json -> {
            try {
                String clean = json.replaceAll("```json|```", "").trim();
                JsonObject obj = JsonParser.parseString(clean).getAsJsonObject();
                JsonArray presents  = obj.getAsJsonArray("presents");
                JsonArray manquants = obj.getAsJsonArray("manquants");
                String conseil = obj.has("conseil") ? obj.get("conseil").getAsString() : "";
                Platform.runLater(() -> showHeatmapResult(offre, presents, manquants, conseil));
            } catch (Exception e) {
                Platform.runLater(() -> showTextResult("🔥 Résultat heatmap :\n\n" + json, "🔥 Heatmap"));
            }
        });
    }

    private void showHeatmapResult(Offre offre, JsonArray presents, JsonArray manquants, String conseil) {
        mainContent.getChildren().clear();

        Label title = new Label("🔥 Heatmap des mots-clés — " + offre.getTitre());
        title.setStyle("-fx-font-size: 17; -fx-font-weight: bold; -fx-text-fill: #134e4a; -fx-padding: 0 0 12 0;");

        // Présents (vert)
        VBox presentBox = new VBox(8);
        presentBox.setStyle("-fx-background-color: #f0fdf4; -fx-padding: 16; -fx-background-radius: 10; -fx-border-color: #86efac; -fx-border-radius: 10;");
        Label pTitle = new Label(lang.get("bonus.heatmap.present") + " (" + presents.size() + ")");
        pTitle.setStyle("-fx-font-weight: bold; -fx-text-fill: #166534; -fx-font-size: 13;");
        presentBox.getChildren().add(pTitle);
        FlowPane pFlow = new FlowPane(); pFlow.setHgap(8); pFlow.setVgap(8);
        for (JsonElement e : presents) {
            Label tag = new Label("✔ " + e.getAsString());
            tag.setStyle("-fx-background-color: #dcfce7; -fx-text-fill: #166534; -fx-padding: 5 12; -fx-background-radius: 14; -fx-font-size: 12; -fx-font-weight: bold;");
            pFlow.getChildren().add(tag);
        }
        presentBox.getChildren().add(pFlow);

        // Manquants (rouge)
        VBox manqBox = new VBox(8);
        manqBox.setStyle("-fx-background-color: #fff5f5; -fx-padding: 16; -fx-background-radius: 10; -fx-border-color: #fca5a5; -fx-border-radius: 10;");
        Label mTitle = new Label(lang.get("bonus.heatmap.missing") + " (" + manquants.size() + ")");
        mTitle.setStyle("-fx-font-weight: bold; -fx-text-fill: #991b1b; -fx-font-size: 13;");
        manqBox.getChildren().add(mTitle);
        FlowPane mFlow = new FlowPane(); mFlow.setHgap(8); mFlow.setVgap(8);
        for (JsonElement e : manquants) {
            Label tag = new Label("✖ " + e.getAsString());
            tag.setStyle("-fx-background-color: #fee2e2; -fx-text-fill: #b91c1c; -fx-padding: 5 12; -fx-background-radius: 14; -fx-font-size: 12; -fx-font-weight: bold;");
            mFlow.getChildren().add(tag);
        }
        manqBox.getChildren().add(mFlow);

        // Score rapide
        int total = presents.size() + manquants.size();
        int pct = total > 0 ? (presents.size() * 100 / total) : 0;
        Label score = new Label(lang.get("bonus.heatmap.rate") + " " + pct + "%");
        score.setStyle("-fx-font-size: 16; -fx-font-weight: bold; -fx-text-fill: " + (pct >= 60 ? "#0d9488" : "#e63946") + ";");

        // Conseil
        if (!conseil.isEmpty()) {
            Label conseilLbl = new Label("💡 " + conseil);
            conseilLbl.setWrapText(true);
            conseilLbl.setStyle("-fx-background-color: #fffbeb; -fx-padding: 12 16; -fx-background-radius: 8; -fx-border-color: #fcd34d; -fx-border-radius: 8; -fx-text-fill: #92400e; -fx-font-size: 13;");
            mainContent.getChildren().addAll(title, score, presentBox, manqBox, conseilLbl);
        } else {
            mainContent.getChildren().addAll(title, score, presentBox, manqBox);
        }
        setBusy(false);
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  3. CV MULTILINGUE FR → EN
    // ══════════════════════════════════════════════════════════════════════════
    @FXML public void handleTraduireCV() {
        CV cv = getSelectedCV();
        if (cv == null) { showError(lang.get("bonus.error.select.cv")); return; }
        setBusy(true);

        List<Experience> exps  = expDAO.getByUserId(currentUser.getId());
        List<Formation>  forms = formDAO.getByUserId(currentUser.getId());

        StringBuilder cvText = new StringBuilder();
        cvText.append("NOM: ").append(currentUser.getPrenom()).append(" ").append(currentUser.getNom()).append("\n");
        cvText.append("TITRE: ").append(s(currentUser.getTitre())).append("\n");
        cvText.append("RÉSUMÉ: ").append(s(cv.getResumeObjectif())).append("\n");
        cvText.append("COMPÉTENCES: ").append(s(currentUser.getCompetences())).append("\n");
        if (!exps.isEmpty()) {
            cvText.append("EXPÉRIENCES:\n");
            exps.forEach(e -> cvText.append("- ").append(e.getPoste()).append(" chez ").append(e.getEntreprise()).append("\n"));
        }
        if (!forms.isEmpty()) {
            cvText.append("FORMATIONS:\n");
            forms.forEach(f -> cvText.append("- ").append(f.getDiplome()).append(" à ").append(f.getEtablissement()).append("\n"));
        }

        String prompt = "Tu es expert en rédaction de CV anglophone (UK/US standards).\n"
                + "Traduis et adapte ce CV français en anglais professionnel. "
                + "Reformule selon les conventions anglophones (action verbs, concision, ATS-friendly). "
                + "Ne traduis pas mot à mot — adapte culturellement.\n\n"
                + "CV SOURCE (français):\n" + cvText + "\n\n"
                + "Réponds directement avec le CV en anglais, structuré avec des sections claires "
                + "(PROFESSIONAL SUMMARY, SKILLS, WORK EXPERIENCE, EDUCATION). "
                + "Utilise des bullet points avec des verbes d'action forts.";

        callGeminiAsync(prompt, result ->
                Platform.runLater(() -> showEditableResult(result, "🌍 CV Traduit en Anglais")));
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  4. LETTRE DE MOTIVATION AUTO-PERSONNALISÉE
    // ══════════════════════════════════════════════════════════════════════════
    @FXML public void handleLettreMotivation() {
        CV    cv    = getSelectedCV();
        Offre offre = getSelectedOffre();
        if (cv == null || offre == null) { showError(lang.get("bonus.error.select")); return; }
        setBusy(true);

        String prompt = "Tu es expert en rédaction de lettres de motivation.\n\n"
                + "CANDIDAT:\n"
                + "- Nom: " + currentUser.getPrenom() + " " + currentUser.getNom() + "\n"
                + "- Formation: " + s(currentUser.getFormation()) + "\n"
                + "- Titre: " + s(currentUser.getTitre()) + "\n"
                + "- Compétences: " + s(currentUser.getCompetences()) + "\n"
                + "- Résumé CV: " + s(cv.getResumeObjectif()) + "\n\n"
                + "OFFRE CIBLÉE:\n"
                + "- Poste: " + offre.getTitre() + "\n"
                + "- Entreprise: " + offre.getEntreprise() + "\n"
                + "- Contrat: " + s(offre.getTypeContrat()) + "\n"
                + "- Description: " + s(offre.getDescription()) + "\n"
                + "- Compétences requises: " + s(offre.getCompetencesRequises()) + "\n\n"
                + "Rédige une lettre de motivation ULTRA-PERSONNALISÉE en français. "
                + "Elle doit: (1) accrocher avec une phrase forte liée au poste précis, "
                + "(2) montrer comment les compétences du candidat correspondent EXACTEMENT aux besoins de l'offre, "
                + "(3) démontrer la connaissance de l'entreprise, "
                + "(4) conclure avec une invitation à l'entretien. "
                + "Ton: professionnel mais humain. Longueur: 300-350 mots. "
                + "Format: lettre complète avec formule d'appel et de politesse.";

        callGeminiAsync(prompt, result ->
                Platform.runLater(() -> showLettreResult(result, cv, offre)));
    }
    private void showAnalyseComplete(CV cv, Offre offre,
                                     int comp, int exp, int form, int global,
                                     JsonArray presents, JsonArray manq,
                                     String conseil) {

        mainContent.getChildren().clear();

        Label title = new Label("🚀 Analyse complète : " + cv.getTitre() + " ↔ " + offre.getTitre());
        title.setStyle("-fx-font-size: 18; -fx-font-weight: bold; -fx-text-fill: #134e4a;");

        // Radar
        Canvas radar = drawRadar(comp, exp, form);

        // Score global
        Label score = new Label("Score global : " + global + "%");
        score.setStyle("-fx-font-size: 20; -fx-font-weight: bold; -fx-text-fill: #0d9488;");

        // Présents
        FlowPane presentFlow = new FlowPane(8, 8);
        for (JsonElement e : presents) {
            Label tag = new Label("✔ " + e.getAsString());
            tag.setStyle("-fx-background-color:#dcfce7; -fx-text-fill:#166534; -fx-padding:5 10; -fx-background-radius:12;");
            presentFlow.getChildren().add(tag);
        }

        // Manquants
        FlowPane manqFlow = new FlowPane(8, 8);
        for (JsonElement e : manq) {
            Label tag = new Label("✖ " + e.getAsString());
            tag.setStyle("-fx-background-color:#fee2e2; -fx-text-fill:#b91c1c; -fx-padding:5 10; -fx-background-radius:12;");
            manqFlow.getChildren().add(tag);
        }

        VBox presentBox = new VBox(new Label(lang.get("bonus.present.label")), presentFlow);
        VBox manqBox = new VBox(new Label(lang.get("bonus.missing.label")), manqFlow);

        presentBox.setSpacing(6);
        manqBox.setSpacing(6);

        // Conseil
        Label conseilLbl = new Label("💡 " + conseil);
        conseilLbl.setWrapText(true);
        conseilLbl.setStyle("-fx-background-color:#fffbeb; -fx-padding:10; -fx-background-radius:8;");

        mainContent.getChildren().addAll(
                title,
                radar,
                score,
                presentBox,
                manqBox,
                conseilLbl
        );

        setBusy(false);
    }
    private void showLettreResult(String lettre, CV cv, Offre offre) {
        mainContent.getChildren().clear();

        Label title = new Label("📝 Lettre de motivation — " + offre.getTitre() + " chez " + offre.getEntreprise());
        title.setStyle("-fx-font-size: 16; -fx-font-weight: bold; -fx-text-fill: #134e4a; -fx-padding: 0 0 8 0;");
        title.setWrapText(true);

        Label badge = new Label(lang.get("bonus.lettre.badge"));
        badge.setStyle("-fx-background-color: #dbeafe; -fx-text-fill: #1e40af; -fx-padding: 4 12; -fx-background-radius: 10; -fx-font-size: 11;");

        TextArea textArea = new TextArea(lettre);
        textArea.setWrapText(true);
        textArea.setEditable(true);
        textArea.setPrefRowCount(18);
        textArea.setStyle("-fx-font-size: 13; -fx-text-fill: #1a2a3a; -fx-background-color: #ffffff; "
                + "-fx-border-color: #c7e9e6; -fx-border-radius: 8; -fx-background-radius: 8; -fx-padding: 14;");
        VBox.setVgrow(textArea, Priority.ALWAYS);

        Button copyBtn = new Button(lang.get("bonus.copy.letter"));
        copyBtn.setStyle("-fx-background-color: #0d9488; -fx-text-fill: white; -fx-font-size: 13; "
                + "-fx-font-weight: bold; -fx-padding: 10 20; -fx-background-radius: 8; -fx-cursor: hand;");
        copyBtn.setOnAction(e -> {
            javafx.scene.input.Clipboard cb = javafx.scene.input.Clipboard.getSystemClipboard();
            javafx.scene.input.ClipboardContent content = new javafx.scene.input.ClipboardContent();
            content.putString(textArea.getText());
            cb.setContent(content);
            copyBtn.setText(lang.get("bonus.copied.letter"));
        });

        Button pdfBtn = new Button(lang.get("bonus.btn.pdf"));
        pdfBtn.setStyle("-fx-background-color: #2563eb; -fx-text-fill: white;");
        pdfBtn.setOnAction(e -> exportToPDF(textArea.getText(), title.getText()));

        HBox btnRow = new HBox(12, copyBtn, pdfBtn);
        mainContent.getChildren().addAll(title, badge, textArea, btnRow);
        setBusy(false);
    }
    @FXML
    public void handleAnalyseComplete() {
        CV cv = getSelectedCV();
        Offre offre = getSelectedOffre();

        if (cv == null || offre == null) {
            showError("Sélectionnez un CV et une offre.");
            return;
        }

        setBusy(true);

        String prompt =
                "Tu es un expert RH.\n\n" +

                        "Analyse COMPLETEMENT la compatibilité entre ce CV et cette offre.\n\n" +

                        "CV:\n" +
                        "- Compétences: " + s(currentUser.getCompetences()) + "\n" +
                        "- Formation: " + s(currentUser.getFormation()) + "\n" +
                        "- Résumé: " + s(cv.getResumeObjectif()) + "\n\n" +

                        "OFFRE:\n" +
                        "- Titre: " + offre.getTitre() + "\n" +
                        "- Compétences requises: " + s(offre.getCompetencesRequises()) + "\n\n" +

                        "Réponds UNIQUEMENT en JSON :\n" +
                        "{\n" +
                        "\"competences\": 0-100,\n" +
                        "\"experience\": 0-100,\n" +
                        "\"formation\": 0-100,\n" +
                        "\"global\": 0-100,\n" +
                        "\"presents\": [\"...\"],\n" +
                        "\"manquants\": [\"...\"],\n" +
                        "\"conseil\": \"...\"\n" +
                        "}";

        callGeminiAsync(prompt, json -> {
            try {
                String clean = json.replaceAll("```json|```", "").trim();
                JsonObject obj = JsonParser.parseString(clean).getAsJsonObject();

                int comp = obj.get("competences").getAsInt();
                int exp  = obj.get("experience").getAsInt();
                int form = obj.get("formation").getAsInt();
                int global = obj.get("global").getAsInt();

                JsonArray presents = obj.getAsJsonArray("presents");
                JsonArray manq = obj.getAsJsonArray("manquants");

                String conseil = obj.has("conseil")
                        ? obj.get("conseil").getAsString()
                        : "";

                Platform.runLater(() ->
                        showAnalyseComplete(cv, offre, comp, exp, form, global, presents, manq, conseil));

            } catch (Exception e) {
                Platform.runLater(() -> showTextResult(json, "Analyse complète"));
            }
        });
    }
    // ══════════════════════════════════════════════════════════════════════════
    //  5. COACH CARRIÈRE PERSONNALISÉ
    // ══════════════════════════════════════════════════════════════════════════
    @FXML public void handleCoachCarriere() {
        CV cv = getSelectedCV();
        setBusy(true);

        List<Experience> exps  = expDAO.getByUserId(currentUser.getId());
        List<Offre>      offres = offreDAO.getAll();

        StringBuilder ctx = new StringBuilder();
        ctx.append("PROFIL ÉTUDIANT:\n");
        ctx.append("Nom: ").append(currentUser.getPrenom()).append(" ").append(currentUser.getNom()).append("\n");
        ctx.append("Formation: ").append(s(currentUser.getFormation())).append("\n");
        ctx.append("Titre visé: ").append(s(currentUser.getTitre())).append("\n");
        ctx.append("Compétences actuelles: ").append(s(currentUser.getCompetences())).append("\n");
        if (cv != null) ctx.append("Résumé CV: ").append(s(cv.getResumeObjectif())).append("\n");
        if (!exps.isEmpty()) {
            ctx.append("Expériences: ");
            exps.forEach(e -> ctx.append(e.getPoste()).append(", "));
            ctx.append("\n");
        }
        ctx.append("\nOFFRES POPULAIRES SUR LA PLATEFORME (top 5):\n");
        int n = 0;
        for (Offre o : offres) {
            if (n++ >= 5) break;
            ctx.append("- ").append(o.getTitre()).append(" | Compétences: ").append(s(o.getCompetencesRequises())).append("\n");
        }

        String prompt = "Tu es un Coach Carrière expert et bienveillant. Analyse ce profil étudiant et les offres disponibles.\n\n"
                + ctx + "\n"
                + "Génère un rapport de coaching personnalisé structuré ainsi:\n\n"
                + "## 🎯 Analyse de ton profil\n"
                + "(analyse honnête des forces et faiblesses du profil)\n\n"
                + "## 🔥 Ton gap le plus critique\n"
                + "(la chose la plus urgente à améliorer, avec explication)\n\n"
                + "## 📅 Plan d'action sur 30 jours\n"
                + "(5 actions concrètes et réalisables, avec des ressources gratuites)\n\n"
                + "## 💼 Les 3 offres les mieux adaptées à ton profil\n"
                + "(liste les offres de la plateforme les plus compatibles et explique pourquoi)\n\n"
                + "## 💡 Conseil de la semaine\n"
                + "(un conseil original et actionnable basé sur les tendances du marché)\n\n"
                + "Sois direct, concret et encourageant. Personnalise chaque section au profil réel.";

        callGeminiAsync(prompt, result ->
                Platform.runLater(() -> showTextResult(result, "🧠 Coach Carrière — " + currentUser.getPrenom())));
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  Affichage générique texte formaté
    // ══════════════════════════════════════════════════════════════════════════
    private void exportToPDF(String content, String title) {
        try {
            javafx.stage.FileChooser fileChooser = new javafx.stage.FileChooser();
            fileChooser.setTitle("Enregistrer en PDF");
            fileChooser.getExtensionFilters().add(
                    new javafx.stage.FileChooser.ExtensionFilter("PDF files", "*.pdf")
            );

            java.io.File file = fileChooser.showSaveDialog(mainContent.getScene().getWindow());
            if (file == null) return;

            com.itextpdf.text.Document document = new com.itextpdf.text.Document();
            com.itextpdf.text.pdf.PdfWriter.getInstance(document, new java.io.FileOutputStream(file));

            document.open();

            document.add(new com.itextpdf.text.Paragraph(title));
            document.add(new com.itextpdf.text.Paragraph(" "));
            document.add(new com.itextpdf.text.Paragraph(content));

            document.close();

            showSuccess(lang.get("bonus.success.pdf"));
        } catch (Exception e) {
            showError("Erreur PDF: " + e.getMessage());
        }
    }
    private void showEditableResult(String text, String titleStr) {
        mainContent.getChildren().clear();

        Label title = new Label(titleStr);
        title.setStyle("-fx-font-size: 17; -fx-font-weight: bold; -fx-text-fill: #134e4a;");

        TextArea textArea = new TextArea(text);
        textArea.setWrapText(true);
        textArea.setPrefHeight(400);
        textArea.setStyle("-fx-font-size: 13; -fx-background-color: white; "
                + "-fx-border-color: #c7e9e6; -fx-border-radius: 8; -fx-padding: 10;");

        Button pdfBtn = new Button("📄 Export PDF");
        pdfBtn.setStyle("-fx-background-color: #2563eb; -fx-text-fill: white;");

        pdfBtn.setOnAction(e -> exportToPDF(textArea.getText(), titleStr));

        mainContent.getChildren().addAll(title, textArea, pdfBtn);
    }
    private void showTextResult(String text, String titleStr) {
        mainContent.getChildren().clear();

        Label title = new Label(titleStr);
        title.setStyle("-fx-font-size: 17; -fx-font-weight: bold; -fx-text-fill: #134e4a; -fx-padding: 0 0 10 0;");
        title.setWrapText(true);

        VBox contentBox = new VBox(4);
        contentBox.setStyle("-fx-background-color: #ffffff; -fx-padding: 20; -fx-background-radius: 12; "
                + "-fx-border-color: #c7e9e6; -fx-border-radius: 12; "
                + "-fx-effect: dropshadow(gaussian,rgba(13,148,136,0.08),8,0,0,2);");
        VBox.setVgrow(contentBox, Priority.ALWAYS);

        for (String line : text.split("\n")) {
            Label l = new Label(line.isEmpty() ? " " : renderLine(line));
            l.setWrapText(true);
            boolean isHeader = line.startsWith("#");
            boolean isBold   = line.startsWith("**") || line.startsWith("## ");
            l.setStyle("-fx-text-fill: " + (isHeader ? "#134e4a" : "#1a2a3a") + "; "
                    + "-fx-font-size: " + (isHeader ? "14" : "13") + "; "
                    + (isBold || isHeader ? "-fx-font-weight: bold;" : ""));
            contentBox.getChildren().add(l);
        }

        ScrollPane scroll = new ScrollPane(contentBox);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background: transparent; -fx-background-color: transparent;");
        VBox.setVgrow(scroll, Priority.ALWAYS);

        Button copyBtn = new Button(lang.get("bonus.btn.copy"));
        Button pdfBtn = new Button("📄 Export PDF");
        pdfBtn.setStyle("-fx-background-color: #2563eb; -fx-text-fill: white; -fx-font-size: 12; "
                + "-fx-padding: 8 16; -fx-background-radius: 8; -fx-cursor: hand;");

        pdfBtn.setOnAction(e -> exportToPDF(text, titleStr));
        copyBtn.setStyle("-fx-background-color: #e6f7f5; -fx-text-fill: #0d9488; -fx-font-size: 12; "
                + "-fx-padding: 8 16; -fx-background-radius: 8; -fx-cursor: hand; -fx-border-color: #c7e9e6; -fx-border-radius: 8;");
        copyBtn.setOnAction(e -> {
            javafx.scene.input.Clipboard cb = javafx.scene.input.Clipboard.getSystemClipboard();
            javafx.scene.input.ClipboardContent cc = new javafx.scene.input.ClipboardContent();
            cc.putString(text); cb.setContent(cc);
            copyBtn.setText(lang.get("bonus.btn.copied"));
        });

        HBox actions = new HBox(10, copyBtn, pdfBtn);
        mainContent.getChildren().addAll(title, scroll, actions);
        setBusy(false);
    }
    private void showSuccess(String msg) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.showAndWait();
    }
    private String renderLine(String l) {
        return l.replaceAll("\\*\\*(.*?)\\*\\*", "$1").replaceAll("^#+\\s*", "").replaceAll("^[•\\-]\\s*", "• ");
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  Welcome screen
    // ══════════════════════════════════════════════════════════════════════════
    private void showWelcome() {
        mainContent.getChildren().clear();
        VBox welcome = new VBox(16);
        welcome.setAlignment(Pos.CENTER);
        welcome.setStyle("-fx-padding: 60;");

        Label ico  = new Label("⭐"); ico.setStyle("-fx-font-size: 56;");
        Label msg  = new Label(lang.get("bonus.title"));
        msg.setStyle("-fx-font-size: 22; -fx-font-weight: bold; -fx-text-fill: #134e4a;");
        Label sub  = new Label(lang.get("bonus.welcome.sub"));
        sub.setStyle("-fx-font-size: 14; -fx-text-fill: #5f7f7d;"); sub.setWrapText(true); sub.setTextAlignment(TextAlignment.CENTER);

        String[] features = {
                lang.get("bonus.score"),
                lang.get("bonus.heatmap"),
                lang.get("bonus.cv.en"),
                lang.get("bonus.lettre"),
                lang.get("bonus.coach")
        };
        VBox featureList = new VBox(8);
        for (String f : features) {
            Label fl = new Label(f);
            fl.setStyle("-fx-text-fill: #1a2a3a; -fx-font-size: 13; -fx-background-color: #e6f7f5; "
                    + "-fx-padding: 8 16; -fx-background-radius: 8;");
            fl.setMaxWidth(500);
            featureList.getChildren().add(fl);
        }
        featureList.setAlignment(Pos.CENTER);
        welcome.getChildren().addAll(ico, msg, sub, featureList);
        mainContent.getChildren().add(welcome);
    }

    private void showError(String msg) {
        mainContent.getChildren().clear();
        Label err = new Label("⚠️ " + msg);
        err.setStyle("-fx-text-fill: #b91c1c; -fx-font-size: 14; -fx-background-color: #fee2e2; "
                + "-fx-padding: 16; -fx-background-radius: 8;");
        mainContent.getChildren().add(err);
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  Gemini async
    // ══════════════════════════════════════════════════════════════════════════
    private void callGeminiAsync(String prompt, java.util.function.Consumer<String> callback) {
        new Thread(() -> {
            try {
                JsonObject payload = new JsonObject();
                JsonArray contents = new JsonArray();
                JsonObject msg = new JsonObject(); msg.addProperty("role", "user");
                JsonArray parts = new JsonArray();
                JsonObject part = new JsonObject(); part.addProperty("text", prompt);
                parts.add(part); msg.add("parts", parts); contents.add(msg);
                payload.add("contents", contents);
                JsonObject gc = new JsonObject();
                gc.addProperty("maxOutputTokens", 8192);
                gc.addProperty("temperature", 0.7);
                payload.add("generationConfig", gc);

                HttpRequest req = HttpRequest.newBuilder()
                        .uri(URI.create(GEMINI_URL + GEMINI_API_KEY))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(payload.toString()))
                        .timeout(Duration.ofSeconds(60)).build();

                HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString());
                if (resp.statusCode() != 200) {
                    Platform.runLater(() -> { showError("Erreur API Gemini: HTTP " + resp.statusCode()); setBusy(false); });
                    return;
                }
                String reply = JsonParser.parseString(resp.body()).getAsJsonObject()
                        .getAsJsonArray("candidates").get(0).getAsJsonObject()
                        .getAsJsonObject("content").getAsJsonArray("parts")
                        .get(0).getAsJsonObject().get("text").getAsString();
                callback.accept(reply);
            } catch (Exception ex) {
                Platform.runLater(() -> { showError("Erreur: " + ex.getMessage()); setBusy(false); });
            }
        }).start();
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  Utilitaires
    // ══════════════════════════════════════════════════════════════════════════
    private CV getSelectedCV() {
        int idx = cvSelector.getSelectionModel().getSelectedIndex();
        return (idx >= 0 && idx < userCVs.size()) ? userCVs.get(idx) : null;
    }

    private Offre getSelectedOffre() {
        int idx = offreSelector.getSelectionModel().getSelectedIndex();
        return (idx >= 0 && idx < allOffres.size()) ? allOffres.get(idx) : null;
    }

    private String s(String v) { return v != null ? v : ""; }

    private void setBusy(boolean busy) {
        if (spinner != null) { spinner.setVisible(busy); spinner.setManaged(busy); }
        if (statusLabel != null) statusLabel.setText(busy ? lang.get("bonus.busy") : lang.get("bonus.ready"));
        if (statusLabel != null) statusLabel.setStyle(busy
                ? "-fx-text-fill: #f59e0b; -fx-font-size: 12;"
                : "-fx-text-fill: #0d9488; -fx-font-size: 12;");
    }

    // ── Navigation ─────────────────────────────────────────────────────────────
    @FXML private void goDashboard() { nav("/views/Dashboard.fxml", 1100, 680); }
    @FXML private void goCVs()       { nav("/views/MesCVs.fxml",   1100, 680); }
    @FXML private void goOffres()    { nav("/views/Offres.fxml",    1100, 680); }
    @FXML private void goIA()        { nav("/views/IAAssistant.fxml", 1100, 680); }
    @FXML private void handleLogout() {
        SessionManager.getInstance().logout(); nav("/views/Login.fxml", 900, 580);
    }

    private void nav(String fxml, double w, double h) {
        Stage stage = (Stage) mainContent.getScene().getWindow();
        NavigationManager.navigate(stage, fxml, w, h);
    }
}