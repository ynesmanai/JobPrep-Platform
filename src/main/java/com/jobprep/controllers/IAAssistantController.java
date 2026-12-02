package com.jobprep.controllers;

import com.google.gson.*;
import com.jobprep.database.CVDAO;
import com.jobprep.database.ExperienceDAO;
import com.jobprep.database.FormationDAO;
import com.jobprep.database.OffreDAO;
import com.jobprep.models.*;
import com.jobprep.services.LanguageManager;
import com.jobprep.services.SessionManager;
import com.jobprep.services.ThemeManager;
import com.jobprep.services.NavigationManager;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import java.net.URI;
import java.net.URL;
import java.net.http.*;
import java.time.Duration;
import java.util.*;
import javafx.scene.image.Image;
import javafx.scene.shape.Circle;
public class IAAssistantController implements Initializable {
    private final LanguageManager lang = LanguageManager.getInstance();
    private static final String GEMINI_API_KEY = com.jobprep.config.AppConfig.get("GEMINI_API_KEY", "");
    private static final String GEMINI_URL =
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=";

    @FXML private Label avatarLabel;
    @FXML private ImageView profileImage;
    @FXML private Label sidebarName;
    @FXML private Label sidebarRole;
    @FXML private Label headerTitle;
    @FXML private Label headerSub;
    @FXML private ScrollPane chatScroll;
    @FXML private VBox chatContainer;
    @FXML private TextArea inputField;
    @FXML private Button sendBtn;
    @FXML private Button btnBonus;
    @FXML private Button btnCVs;
    @FXML private Button btnCandidatures;
    @FXML private Button btnProfil;
    @FXML private Label statusLabel;
    @FXML private VBox etudiantSuggestions;
    @FXML private VBox recruteurSuggestions;
    @FXML private HBox cvSelectorBar;
    @FXML private ComboBox<String> cvSelector;
    @FXML private ImageView photoView;

    private User currentUser;
    private List<CV> userCVs = new ArrayList<>();
    private final CVDAO cvDAO = new CVDAO();
    private final ExperienceDAO expDAO = new ExperienceDAO();
    private final FormationDAO formDAO = new FormationDAO();
    private final OffreDAO offreDAO = new OffreDAO();
    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(15)).build();
    private final List<Map<String, Object>> history = new ArrayList<>();

    // ── Langue ───────────────────────────────────────────────────────────────

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        currentUser = SessionManager.getInstance().getCurrentUser();
        if (currentUser == null) return;

        sidebarName.setText(currentUser.getPrenom() + " " + currentUser.getNom());

        // Rôle affiché selon la langue
        if (sidebarRole != null) {
            sidebarRole.setText(currentUser.isRecruteur()
                    ? (lang.isFrench() ? "Recruteur" : "Recruiter")
                    : (lang.isFrench() ? "Étudiant"  : "Student"));
        }

        if (currentUser.isRecruteur()) setupRecruteurMode();
        else setupEtudiantMode();

        // Photo profil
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

        // Status
        if (statusLabel != null) {
            statusLabel.setText(lang.get("ia.status.online"));
            statusLabel.setStyle("-fx-text-fill: #06d6a0; -fx-font-size: 12;");
        }

        // Placeholder champ de saisie
        if (inputField != null) {
            inputField.setPromptText(lang.get("ia.input.placeholder"));
        }
    }

    // ── Setup par rôle ────────────────────────────────────────────────────────

    private void setupRecruteurMode() {
        hide(btnCVs); hide(etudiantSuggestions); hide(cvSelectorBar);
        hide(btnBonus); hide(btnCandidatures);
        show(recruteurSuggestions); show(btnProfil);

        if (headerTitle != null) headerTitle.setText(lang.get("ia.header.recruiter"));
        if (headerSub   != null) headerSub.setText(lang.get("ia.header.sub.recruiter"));

        int nbOffres = offreDAO.getByRecruteur(currentUser.getId()).size();

        // Message d'accueil selon langue
        String welcome = lang.isFrench()
                ? "👋 Bonjour **" + currentUser.getPrenom() + "** ! Je suis votre assistant IA dédié au **recrutement**.\n\n"
                + "Vous avez actuellement **" + nbOffres + " offre(s)** publiée(s).\n\n"
                + "Voici ce que je peux faire pour vous :\n"
                + "• ✍️ **Rédiger des offres d'emploi** attractives et bien ciblées\n"
                + "• 🔍 **Analyser des profils de candidats** et vous aider à les évaluer\n"
                + "• ❓ **Générer des questions d'entretien** adaptées au poste\n"
                + "• 📋 **Définir des critères de sélection** objectifs\n"
                + "• 📊 **Décrypter les tendances** du marché de l'emploi\n\n"
                + "Choisissez une suggestion à gauche ou posez directement votre question ! 💼"
                : "👋 Hello **" + currentUser.getPrenom() + "**! I am your AI assistant dedicated to **recruitment**.\n\n"
                + "You currently have **" + nbOffres + " published offer(s)**.\n\n"
                + "Here is what I can do for you:\n"
                + "• ✍️ **Write attractive job offers** that are well targeted\n"
                + "• 🔍 **Analyze candidate profiles** and help you evaluate them\n"
                + "• ❓ **Generate interview questions** tailored to the position\n"
                + "• 📋 **Define objective selection criteria**\n"
                + "• 📊 **Decode job market trends**\n\n"
                + "Choose a suggestion on the left or ask your question directly! 💼";

        Platform.runLater(() -> addBotMessage(welcome));
    }

    private void setupEtudiantMode() {
        hide(recruteurSuggestions); hide(btnProfil);
        show(etudiantSuggestions); show(cvSelectorBar);

        userCVs = cvDAO.getByUserId(currentUser.getId());
        if (cvSelector != null) {
            cvSelector.getItems().clear();
            for (CV cv : userCVs) cvSelector.getItems().add(cv.getTitre());
            if (!userCVs.isEmpty()) cvSelector.getSelectionModel().selectFirst();
        }

        if (headerTitle != null) headerTitle.setText(lang.get("ia.header.student"));
        if (headerSub   != null) headerSub.setText(lang.get("ia.header.sub.student"));

        int nbCVs = userCVs.size();
        String welcome = lang.isFrench()
                ? "👋 Bonjour **" + currentUser.getPrenom() + "** ! Je suis votre assistant IA dédié à la **préparation à l'emploi**.\n\n"
                + "Vous avez **" + nbCVs + " CV(s)** créé(s)."
                + (nbCVs > 0 ? " Sélectionnez un CV dans la barre ci-dessus pour que je l'analyse.\n\n" : "\n\n")
                + "Voici ce que je peux faire pour vous :\n"
                + "• 🔍 **Analyser votre CV** en profondeur et vous dire exactement quoi améliorer\n"
                + "• 🔗 **Matcher votre CV** avec les offres d'emploi disponibles\n"
                + "• 🎤 **Simuler un entretien** avec des questions personnalisées\n"
                + "• 📝 **Rédiger une lettre de motivation** sur mesure\n"
                + "• 💡 **Identifier vos compétences manquantes** selon le marché\n\n"
                + "Choisissez une suggestion à gauche ou posez directement votre question ! 🚀"
                : "👋 Hello **" + currentUser.getPrenom() + "**! I am your AI assistant dedicated to **career preparation**.\n\n"
                + "You have **" + nbCVs + " CV(s)** created."
                + (nbCVs > 0 ? " Select a CV in the bar above so I can analyze it.\n\n" : "\n\n")
                + "Here is what I can do for you:\n"
                + "• 🔍 **Analyze your CV** in depth and tell you exactly what to improve\n"
                + "• 🔗 **Match your CV** with available job offers\n"
                + "• 🎤 **Simulate an interview** with personalized questions\n"
                + "• 📝 **Write a cover letter** tailored to a specific offer\n"
                + "• 💡 **Identify your missing skills** based on the market\n\n"
                + "Choose a suggestion on the left or ask your question directly! 🚀";

        Platform.runLater(() -> addBotMessage(welcome));
    }

    private void hide(javafx.scene.Node n) { if (n != null) { n.setVisible(false); n.setManaged(false); } }
    private void show(javafx.scene.Node n) { if (n != null) { n.setVisible(true);  n.setManaged(true);  } }

    // ── Envoi ─────────────────────────────────────────────────────────────────

    @FXML private void handleSend() { String t = inputField.getText().trim(); if (!t.isEmpty()) sendMessage(t); }
    @FXML private void handleKeyPress(KeyEvent e) { if (e.getCode() == KeyCode.ENTER && e.isControlDown()) handleSend(); }

    private void sendMessage(String text) {
        inputField.clear();
        addUserMessage(text);
        sendBtn.setDisable(true);
        statusLabel.setText(lang.get("ia.status.thinking"));
        statusLabel.setStyle("-fx-text-fill: #ffaa00; -fx-font-size: 12;");
        String ctx = currentUser.isRecruteur() ? buildRecruteurContext() : buildEtudiantContext();
        new Thread(() -> {
            try {
                String reply = callGemini(text, ctx);
                Platform.runLater(() -> {
                    addBotMessage(reply);
                    sendBtn.setDisable(false);
                    statusLabel.setText(lang.get("ia.status.online"));
                    statusLabel.setStyle("-fx-text-fill: #06d6a0; -fx-font-size: 12;");
                    scrollToBottom();
                });
            } catch (Exception ex) {
                Platform.runLater(() -> {
                    addBotMessage(lang.get("ia.error") + " " + ex.getMessage());
                    sendBtn.setDisable(false);
                    statusLabel.setText(lang.get("ia.status.offline"));
                    statusLabel.setStyle("-fx-text-fill: #e63946; -fx-font-size: 12;");
                });
            }
        }).start();
    }

    // ── Contextes ─────────────────────────────────────────────────────────────

    private String buildEtudiantContext() {
        StringBuilder sb = new StringBuilder();
        // Le contexte indique à Gemini dans quelle langue répondre
        sb.append(lang.get("ia.context.role.student")).append(" Ne donne jamais de conseils génériques.\n\n");
        sb.append("PROFIL:\nNom: ").append(currentUser.getPrenom()).append(" ").append(currentUser.getNom()).append("\n");
        sb.append("Formation: ").append(s(currentUser.getFormation())).append("\n");
        sb.append("Titre: ").append(s(currentUser.getTitre())).append("\n");
        sb.append("Compétences: ").append(s(currentUser.getCompetences())).append("\n");

        List<Experience> exps = expDAO.getByUserId(currentUser.getId());
        if (!exps.isEmpty()) {
            sb.append("\nEXPÉRIENCES:\n");
            for (Experience e : exps)
                sb.append("- ").append(s(e.getPoste())).append(" chez ").append(s(e.getEntreprise()))
                        .append(e.getDateDebut() != null ? " (" + e.getDateDebut() + " → " + s(e.getDateFin()) + ")" : "").append("\n");
        }

        List<Formation> forms = formDAO.getByUserId(currentUser.getId());
        if (!forms.isEmpty()) {
            sb.append("\nFORMATIONS:\n");
            for (Formation f : forms)
                sb.append("- ").append(s(f.getDiplome())).append(" à ").append(s(f.getEtablissement()))
                        .append(f.getAnneeDebut() != null ? " (" + f.getAnneeDebut() + " → " + s(f.getAnneeFin()) + ")" : "").append("\n");
        }

        CV cv = getSelectedCV();
        if (cv != null) {
            sb.append("\n=== CV SÉLECTIONNÉ : « ").append(cv.getTitre()).append(" » ===\n");
            if (cv.getResumeObjectif() != null && !cv.getResumeObjectif().isEmpty())
                sb.append("Résumé/Objectif: ").append(cv.getResumeObjectif()).append("\n");
            if (cv.getTemplate() != null)
                sb.append("Template: ").append(cv.getTemplate()).append("\n");
            if (cv.getLienGithub() != null && !cv.getLienGithub().isEmpty())
                sb.append("GitHub: ").append(cv.getLienGithub()).append("\n");
            if (cv.getLienLinkedin() != null && !cv.getLienLinkedin().isEmpty())
                sb.append("LinkedIn: ").append(cv.getLienLinkedin()).append("\n");
            if (cv.getLienPortfolio() != null && !cv.getLienPortfolio().isEmpty())
                sb.append("Portfolio: ").append(cv.getLienPortfolio()).append("\n");
            sb.append("==============================\n");
        }

        List<Offre> offres = offreDAO.getAll();
        if (!offres.isEmpty()) {
            sb.append("\nOFFRES DISPONIBLES (").append(offres.size()).append("):\n");
            int n = 0;
            for (Offre o : offres) {
                if (n++ >= 8) { sb.append("... et ").append(offres.size()-8).append(" autres.\n"); break; }
                sb.append("- [").append(s(o.getTypeContrat())).append("] ").append(s(o.getTitre())).append(" chez ").append(s(o.getEntreprise()));
                if (o.getCompetencesRequises() != null && !o.getCompetencesRequises().isEmpty())
                    sb.append(" | Compétences: ").append(o.getCompetencesRequises());
                sb.append("\n");
            }
        }
        return sb.toString();
    }

    private String buildRecruteurContext() {
        StringBuilder sb = new StringBuilder();
        sb.append(lang.get("ia.context.role.recruiter")).append("\n\n");
        sb.append("RECRUTEUR:\nNom: ").append(currentUser.getPrenom()).append(" ").append(currentUser.getNom()).append("\n");
        if (currentUser.getTitre() != null) sb.append("Fonction: ").append(currentUser.getTitre()).append("\n");
        List<Offre> offres = offreDAO.getByRecruteur(currentUser.getId());
        if (!offres.isEmpty()) {
            sb.append("\nMES OFFRES (").append(offres.size()).append("):\n");
            for (Offre o : offres)
                sb.append("- [").append(s(o.getTypeContrat())).append("] ").append(s(o.getTitre()))
                        .append(" chez ").append(s(o.getEntreprise()))
                        .append(o.getCompetencesRequises() != null ? " | Compétences: " + o.getCompetencesRequises() : "").append("\n");
        }
        return sb.toString();
    }

    private CV getSelectedCV() {
        if (cvSelector == null || userCVs.isEmpty()) return null;
        int idx = cvSelector.getSelectionModel().getSelectedIndex();
        return (idx >= 0 && idx < userCVs.size()) ? userCVs.get(idx) : userCVs.get(0);
    }

    private String s(String v) { return v != null ? v : (lang.isFrench() ? "Non renseigné" : "Not provided"); }

    // ── Suggestions Étudiant ──────────────────────────────────────────────────

    @FXML private void suggestionAnalyserCV() {
        CV cv = getSelectedCV();
        if (cv == null) {
            sendMessage(lang.isFrench()
                    ? "Je n'ai pas encore de CV. Que me conseilles-tu pour commencer ?"
                    : "I don't have a CV yet. What do you advise me to start with?");
            return;
        }
        sendMessage(lang.isFrench()
                ? "Fais une analyse complète de mon CV « " + cv.getTitre() + " ». Dis-moi point par point : "
                + "(1) points forts, (2) faiblesses à corriger, (3) ce qui manque (mots-clés, chiffres, sections), "
                + "(4) des reformulations concrètes pour le résumé et les descriptions. Sois très précis."
                : "Do a full analysis of my CV \"" + cv.getTitre() + "\". Tell me point by point: "
                + "(1) strengths, (2) weaknesses to fix, (3) what is missing (keywords, numbers, sections), "
                + "(4) concrete rewrites for the summary and descriptions. Be very specific.");
    }

    @FXML private void suggestionMatcherOffre() {
        CV cv = getSelectedCV();
        if (cv == null) {
            sendMessage(lang.isFrench()
                    ? "Je n'ai pas de CV. Comment cibler les offres disponibles selon mon profil ?"
                    : "I have no CV. How can I target available offers based on my profile?");
            return;
        }
        sendMessage(lang.isFrench()
                ? "Compare mon CV « " + cv.getTitre() + " » avec les offres disponibles. "
                + "Pour chaque offre pertinente : score de compatibilité en %, compétences que j'ai, "
                + "compétences manquantes, verdict postuler/non. Classe-les de la plus à la moins compatible."
                : "Compare my CV \"" + cv.getTitre() + "\" with the available offers. "
                + "For each relevant offer: compatibility score in %, skills I have, "
                + "missing skills, apply/no verdict. Rank them from most to least compatible.");
    }

    @FXML private void suggestionEntretien() {
        CV cv = getSelectedCV();
        String info = cv != null
                ? (lang.isFrench() ? " pour le poste lié à mon CV « " + cv.getTitre() + " »"
                : " for the position related to my CV \"" + cv.getTitre() + "\"")
                : (lang.isFrench() ? " selon mon profil" : " based on my profile");
        sendMessage(lang.isFrench()
                ? "Simule un entretien d'embauche" + info + ". Pose-moi 6 questions variées "
                + "(2 techniques, 2 comportementales STAR, 1 situationnelle, 1 motivation). Commence maintenant par la première."
                : "Simulate a job interview" + info + ". Ask me 6 varied questions "
                + "(2 technical, 2 STAR behavioral, 1 situational, 1 motivation). Start now with the first one.");
    }

    @FXML private void suggestionLettreMotiv() {
        CV cv = getSelectedCV();
        String info = cv != null
                ? (lang.isFrench() ? "basée sur mon CV « " + cv.getTitre() + " »"
                : "based on my CV \"" + cv.getTitre() + "\"")
                : (lang.isFrench() ? "basée sur mon profil" : "based on my profile");
        sendMessage(lang.isFrench()
                ? "Rédige une lettre de motivation percutante " + info + ". "
                + "3 paragraphes (accroche forte + argumentaire + conclusion), ~300 mots, ton professionnel mais humain."
                : "Write a compelling cover letter " + info + ". "
                + "3 paragraphs (strong hook + argument + conclusion), ~300 words, professional yet human tone.");
    }

    @FXML private void suggestionCompetences() {
        sendMessage(lang.isFrench()
                ? "En analysant mon profil et les offres disponibles sur la plateforme, "
                + "quelles compétences techniques et soft skills me manquent-il ? "
                + "Pour chacune : pourquoi c'est important, et une ressource concrète pour l'acquérir."
                : "By analyzing my profile and the available offers on the platform, "
                + "which technical skills and soft skills am I missing? "
                + "For each: why it matters, and a concrete resource to acquire it.");
    }

    // ── Suggestions Recruteur ─────────────────────────────────────────────────

    @FXML private void suggestionRedigerOffre() {
        sendMessage(lang.isFrench()
                ? "Aide-moi à rédiger une offre d'emploi attractive. Commence par me demander quel poste je veux publier, "
                + "puis rédige : titre accrocheur, description du poste, missions, profil recherché, avantages."
                : "Help me write an attractive job offer. Start by asking me which position I want to post, "
                + "then write: catchy title, job description, missions, desired profile, benefits.");
    }

    @FXML private void suggestionAnalyserCandidatures() {
        sendMessage(lang.isFrench()
                ? "Comment évaluer objectivement mes candidatures ? Donne-moi une grille d'évaluation pratique, "
                + "comment pondérer technique vs. soft skills, et les biais à éviter dans la sélection."
                : "How can I objectively evaluate my applications? Give me a practical evaluation grid, "
                + "how to weigh technical vs. soft skills, and biases to avoid in the selection process.");
    }

    @FXML private void suggestionQuestionsEntretien() {
        List<Offre> offres = offreDAO.getByRecruteur(currentUser.getId());
        String ctx = lang.isFrench()
                ? (offres.isEmpty() ? "un poste dans mon secteur"
                : "le poste de " + offres.get(0).getTitre() + " chez " + offres.get(0).getEntreprise())
                : (offres.isEmpty() ? "a position in my field"
                : "the position of " + offres.get(0).getTitre() + " at " + offres.get(0).getEntreprise());
        sendMessage(lang.isFrench()
                ? "Génère 10 questions d'entretien pour " + ctx + " : 3 techniques, 3 comportementales STAR, "
                + "2 situationnelles, 1 motivation, 1 créative. Pour chacune, dis ce que tu évalues."
                : "Generate 10 interview questions for " + ctx + ": 3 technical, 3 STAR behavioral, "
                + "2 situational, 1 motivation, 1 creative. For each, say what you are evaluating.");
    }

    @FXML private void suggestionCriteres() {
        sendMessage(lang.isFrench()
                ? "Aide-moi à définir des critères de sélection objectifs. "
                + "Comment pondérer technique vs. soft skills ? Quelles méthodes d'évaluation modernes existent ? "
                + "Comment documenter mes décisions de façon professionnelle et équitable ?"
                : "Help me define objective selection criteria. "
                + "How to weigh technical vs. soft skills? What modern evaluation methods exist? "
                + "How to document my decisions in a professional and fair way?");
    }

    @FXML private void suggestionMarche() {
        sendMessage(lang.isFrench()
                ? "Analyse les tendances actuelles du marché de l'emploi dans mon secteur : "
                + "compétences les plus demandées, salaires de référence, comment mes offres se positionnent, "
                + "et quelles pratiques RH innovantes pourrais-je adopter pour attirer les meilleurs profils ?"
                : "Analyze current job market trends in my sector: "
                + "most in-demand skills, benchmark salaries, how my offers compare, "
                + "and what innovative HR practices could I adopt to attract the best profiles?");
    }

    // ── Appel Gemini ──────────────────────────────────────────────────────────

    private String callGemini(String userMessage, String context) throws Exception {
        List<Map<String, Object>> contents = new ArrayList<>(history);
        String prefix = history.isEmpty()
                ? "[CONTEXT - do not repeat]\n" + context + "\n[END CONTEXT]\n\n" : "";

        Map<String, Object> msg = new LinkedHashMap<>();
        msg.put("role", "user");
        msg.put("parts", List.of(Map.of("text", prefix + userMessage)));
        contents.add(msg);

        JsonObject payload = new JsonObject();
        JsonArray arr = new JsonArray();
        for (Map<String, Object> c : contents) {
            JsonObject co = new JsonObject();
            co.addProperty("role", (String) c.get("role"));
            JsonArray parts = new JsonArray();
            @SuppressWarnings("unchecked")
            List<Map<String, String>> pl = (List<Map<String, String>>) c.get("parts");
            for (Map<String, String> p : pl) {
                JsonObject po = new JsonObject();
                po.addProperty("text", p.get("text"));
                parts.add(po);
            }
            co.add("parts", parts);
            arr.add(co);
        }

        // System instruction avec langue forcée via LanguageManager
        String systemPrompt = currentUser.isRecruteur()
                ? lang.get("ia.system.recruiter")
                : lang.get("ia.system.student");

        JsonObject sysInstr = new JsonObject();
        JsonObject sysPart = new JsonObject();
        sysPart.addProperty("text", systemPrompt);
        JsonArray sysParts = new JsonArray();
        sysParts.add(sysPart);
        sysInstr.add("parts", sysParts);
        payload.add("system_instruction", sysInstr);
        payload.add("contents", arr);

        JsonObject gc = new JsonObject();
        gc.addProperty("maxOutputTokens", 8192);
        gc.addProperty("temperature", 0.4);
        payload.add("generationConfig", gc);

        if (GEMINI_API_KEY.isBlank()) {
            throw new IllegalStateException("GEMINI_API_KEY is not configured. Add it to config.properties or environment variables.");
        }

        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(GEMINI_URL + GEMINI_API_KEY))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(payload.toString()))
                .timeout(Duration.ofSeconds(30)).build();

        HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString());
        if (resp.statusCode() != 200) {
            JsonObject err = JsonParser.parseString(resp.body()).getAsJsonObject();
            throw new RuntimeException(err.has("error")
                    ? err.getAsJsonObject("error").get("message").getAsString()
                    : "HTTP " + resp.statusCode());
        }

        String reply = JsonParser.parseString(resp.body()).getAsJsonObject()
                .getAsJsonArray("candidates").get(0).getAsJsonObject()
                .getAsJsonObject("content").getAsJsonArray("parts")
                .get(0).getAsJsonObject().get("text").getAsString();

        history.add(Map.of("role", "user",  "parts", List.of(Map.of("text", userMessage))));
        history.add(Map.of("role", "model", "parts", List.of(Map.of("text", reply))));
        while (history.size() > 40) { history.remove(0); history.remove(0); }
        return reply;
    }

    // ── Rendu ─────────────────────────────────────────────────────────────────

    private void addUserMessage(String text) {
        HBox w = new HBox(); w.setAlignment(Pos.CENTER_RIGHT);
        Label b = new Label(text); b.setWrapText(true); b.setMaxWidth(520);
        b.setStyle("-fx-background-color: #0d9488; -fx-text-fill: white; -fx-padding: 12 16; -fx-background-radius: 16 16 4 16; -fx-font-size: 13;");
        HBox.setMargin(b, new Insets(0, 4, 0, 60)); w.getChildren().add(b);
        chatContainer.getChildren().add(w); scrollToBottom();
    }

    private void addBotMessage(String text) {
        HBox w = new HBox(10); w.setAlignment(Pos.TOP_LEFT);
        Label av = new Label("🤖"); av.setStyle("-fx-font-size: 20;");
        VBox box = new VBox(4); box.setMaxWidth(580);
        box.setStyle("-fx-background-color: #ffffff; -fx-padding: 14 18; -fx-background-radius: 4 16 16 16; -fx-border-color: #c7e9e6; -fx-border-radius: 4 16 16 16; -fx-effect: dropshadow(gaussian,rgba(13,148,136,0.08),8,0,0,2);");
        for (String line : text.split("\n")) {
            Label l = new Label(line.isEmpty() ? " " : renderLine(line));
            l.setWrapText(true);
            boolean h = line.startsWith("#");
            l.setStyle("-fx-text-fill:" + (h ? "#134e4a" : "#1a2a3a") + "; -fx-font-size:" + (h ? "14" : "13") + ";" + (h ? "-fx-font-weight:bold;" : ""));
            box.getChildren().add(l);
        }
        HBox.setMargin(box, new Insets(0, 60, 0, 0)); w.getChildren().addAll(av, box);
        chatContainer.getChildren().add(w); scrollToBottom();
    }

    private String renderLine(String l) {
        return l.replaceAll("\\*\\*(.*?)\\*\\*", "$1").replaceAll("^#+\\s*", "").replaceAll("^[•\\-]\\s*", "• ");
    }

    private void scrollToBottom() { Platform.runLater(() -> chatScroll.setVvalue(1.0)); }

    @FXML private void clearChat() {
        chatContainer.getChildren().clear();
        history.clear();
        addBotMessage(lang.get("ia.cleared"));
    }

    @FXML private void goDashboard()    { nav("/views/Dashboard.fxml",    1100, 680); }
    @FXML private void goProfil()       { nav("/views/Profil.fxml",       1100, 700); }
    @FXML private void goCVs()          { nav("/views/MesCVs.fxml",       1100, 680); }
    @FXML private void goCandidatures() { nav("/views/Candidatures.fxml", 1200, 720); }
    @FXML private void goBonus()        { nav("/views/Bonus.fxml",        1200, 750); }
    @FXML private void goOffres()       { nav("/views/Offres.fxml",       1100, 680); }
    @FXML private void handleLogout()   { SessionManager.getInstance().logout(); nav("/views/Login.fxml", 900, 580); }

    private void nav(String fxml, double w, double h) {
        Stage stage = (Stage) chatContainer.getScene().getWindow();
        NavigationManager.navigate(stage, fxml, w, h);
    }
}