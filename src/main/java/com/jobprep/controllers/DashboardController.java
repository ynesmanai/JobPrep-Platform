package com.jobprep.controllers;

import com.jobprep.database.CVDAO;
import com.jobprep.database.CandidatureDAO;
import com.jobprep.database.OffreDAO;
import com.jobprep.models.Candidature.Statut;
import com.jobprep.models.User;
import com.jobprep.services.LanguageManager;
import com.jobprep.services.NavigationManager;
import com.jobprep.services.SessionManager;
import com.jobprep.services.ThemeManager;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.chart.*;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.stage.Stage;

import java.net.URL;
import java.util.List;
import java.util.Map;
import java.util.ResourceBundle;

public class DashboardController implements Initializable {

    @FXML private Label     avatarLabel;
    @FXML private ImageView profileImage;
    @FXML private BorderPane rootPane;
    @FXML private Label     welcomeLabel;
    @FXML private Label     roleLabel;
    @FXML private Label     nbCVLabel;
    @FXML private Label     nbOffresLabel;
    @FXML private Label     nbCandidaturesLabel;
    @FXML private Label     offresCardLabel;
    @FXML private Label     titleLabel;
    @FXML private Label     subtitleLabel;
    @FXML private Label     promoTitle;
    @FXML private Label     promoSub;
    @FXML private VBox      card1;
    @FXML private VBox      card3;
    @FXML private PieChart  pieChart;
    @FXML private BarChart<String, Number> barChart;
    @FXML private VBox      barChartContainer;
    @FXML private HBox      promoEtudiantButtons;
    @FXML private HBox      promoRecruteurButtons;
    @FXML private ImageView photoView;
    @FXML private Button    btnCVs;
    @FXML private Button    btnCandidatures;
    @FXML private Button    btnBonus;

    private final CVDAO          cvDAO          = new CVDAO();
    private final OffreDAO       offreDAO       = new OffreDAO();
    private final CandidatureDAO candidatureDAO = new CandidatureDAO();
    private final LanguageManager lang          = LanguageManager.getInstance();

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        User user = SessionManager.getInstance().getCurrentUser();
        if (user == null) return;

        // Photo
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

        // Nom + rôle
        welcomeLabel.setText(user.getPrenom() + " " + user.getNom());

        // Traductions
        applyLanguage(user);
    }

    private void applyLanguage(User user) {
        boolean fr = lang.isFrench();

        // Rôle sidebar
        if (roleLabel != null) roleLabel.setText(user.isRecruteur()
                ? (fr ? "Recruteur" : "Recruiter")
                : (fr ? "Étudiant"  : "Student"));

        if (user.isRecruteur()) {
            setupRecruteurDashboard(user);
        } else {
            setupEtudiantDashboard(user);
        }
    }

    // ── Dashboard Recruteur ───────────────────────────────────────────────────

    private void setupRecruteurDashboard(User user) {
        boolean fr = lang.isFrench();

        if (btnCVs != null)          { btnCVs.setVisible(false);          btnCVs.setManaged(false); }
        if (btnCandidatures != null) { btnCandidatures.setVisible(false); btnCandidatures.setManaged(false); }
        if (btnBonus != null)        { btnBonus.setVisible(false);        btnBonus.setManaged(false); }
        if (card1 != null)           { card1.setVisible(false);           card1.setManaged(false); }
        if (card3 != null)           { card3.setVisible(false);           card3.setManaged(false); }

        int nbOffres             = offreDAO.getByRecruteur(user.getId()).size();
        int nbCandidaturesRecues = getTotalCandidaturesForRecruteur(user.getId());
        int nbAcceptees          = getCandidaturesAccepteesForRecruteur(user.getId());

        nbCVLabel.setText("—");
        nbOffresLabel.setText(String.valueOf(nbOffres));
        nbCandidaturesLabel.setText(String.valueOf(nbCandidaturesRecues));

        if (offresCardLabel != null) offresCardLabel.setText(
                fr ? "Mes offres publiées" : "My published offers");
        if (titleLabel != null) titleLabel.setText(
                fr ? "Tableau de bord Recruteur" : "Recruiter Dashboard");
        if (subtitleLabel != null) subtitleLabel.setText(
                fr ? "Analysez vos offres et les candidatures reçues"
                        : "Analyze your offers and received applications");
        if (promoTitle != null) promoTitle.setText(
                fr ? "Gérez vos offres d'emploi" : "Manage your job offers");
        if (promoSub != null) promoSub.setText(
                fr ? "Publiez des annonces ciblées et trouvez les meilleurs talents."
                        : "Post targeted listings and find the best talent.");

        buildRecruteurPieChart(user.getId(), nbCandidaturesRecues, nbAcceptees);
        if (pieChart != null) pieChart.setVisible(true);
        if (barChartContainer != null) { barChartContainer.setVisible(false); barChartContainer.setManaged(false); }
        if (promoEtudiantButtons != null) { promoEtudiantButtons.setVisible(false); promoEtudiantButtons.setManaged(false); }
        if (promoRecruteurButtons != null) { promoRecruteurButtons.setVisible(true); promoRecruteurButtons.setManaged(true); }
    }

    // ── Dashboard Étudiant ────────────────────────────────────────────────────

    private void setupEtudiantDashboard(User user) {
        boolean fr = lang.isFrench();

        int nbCVs          = cvDAO.getByUserId(user.getId()).size();
        int nbOffres       = offreDAO.getAll().size();
        int nbCandidatures = candidatureDAO.getByUser(user.getId()).size();

        nbCVLabel.setText(String.valueOf(nbCVs));
        nbOffresLabel.setText(String.valueOf(nbOffres));
        nbCandidaturesLabel.setText(String.valueOf(nbCandidatures));

        if (titleLabel    != null) titleLabel.setText(
                fr ? "Tableau de bord" : "Dashboard");
        if (subtitleLabel != null) subtitleLabel.setText(
                fr ? "Bienvenue sur votre espace personnel" : "Welcome to your personal space");
        if (promoTitle    != null) promoTitle.setText(
                fr ? "Prêt à booster votre carrière ?" : "Ready to boost your career?");
        if (promoSub      != null) promoSub.setText(
                fr ? "Créez votre CV, explorez les offres et laissez l'IA vous guider !"
                        : "Create your CV, explore offers and let AI guide you!");

        buildPieChart(user.getId());
        if (barChartContainer != null) { barChartContainer.setVisible(false); barChartContainer.setManaged(false); }
        if (promoEtudiantButtons != null) { promoEtudiantButtons.setVisible(true); promoEtudiantButtons.setManaged(true); }
        if (promoRecruteurButtons != null) { promoRecruteurButtons.setVisible(false); promoRecruteurButtons.setManaged(false); }
    }

    // ── Charts ────────────────────────────────────────────────────────────────

    private void buildPieChart(int userId) {
        boolean fr = lang.isFrench();
        Map<Statut, Integer> counts = candidatureDAO.countByStatut(userId);
        int total = counts.values().stream().mapToInt(Integer::intValue).sum();
        if (total == 0) {
            pieChart.getData().add(new PieChart.Data(
                    fr ? "Aucune candidature" : "No applications", 1));
            pieChart.setOpacity(0.4);
            return;
        }
        String[] colors = {"#0d9488","#14b8a6","#f59e0b","#059669","#dc2626"};
        String[] labels = fr
                ? new String[]{"Intéressé","Postulé","Entretien","Accepté","Refusé"}
                : new String[]{"Interested","Applied","Interview","Accepted","Rejected"};
        Statut[] statuts = Statut.values();
        for (int i = 0; i < statuts.length; i++) {
            int val = counts.get(statuts[i]);
            if (val > 0) pieChart.getData().add(new PieChart.Data(labels[i] + " (" + val + ")", val));
        }
        javafx.application.Platform.runLater(() -> {
            int idx = 0;
            for (PieChart.Data d : pieChart.getData()) {
                d.getNode().setStyle("-fx-pie-color: " + colors[idx % colors.length] + ";");
                idx++;
            }
        });
    }

    private void buildRecruteurPieChart(int recruteurId, int total, int acceptees) {
        if (pieChart == null) return;
        boolean fr = lang.isFrench();
        if (total == 0) {
            pieChart.getData().add(new PieChart.Data(
                    fr ? "Aucune candidature reçue" : "No applications received", 1));
            pieChart.setOpacity(0.4);
            pieChart.setTitle(fr ? "Candidatures reçues" : "Received applications");
            return;
        }
        try {
            var conn  = com.jobprep.database.DatabaseConnection.getConnection();
            var stmt  = conn.prepareStatement(
                    "SELECT c.statut, COUNT(*) AS n FROM candidatures c " +
                            "JOIN offres o ON c.offre_id = o.id " +
                            "WHERE o.recruteur_id = ? GROUP BY c.statut");
            stmt.setInt(1, recruteurId);
            var rs = stmt.executeQuery();
            String[] colors = {"#0d9488","#14b8a6","#f59e0b","#059669","#dc2626"};
            Map<String, String> labelMapFr = Map.of(
                    "INTERESSE","Intéressés","POSTULE","Postulés",
                    "ENTRETIEN","En entretien","ACCEPTE","Acceptés","REFUSE","Refusés");
            Map<String, String> labelMapEn = Map.of(
                    "INTERESSE","Interested","POSTULE","Applied",
                    "ENTRETIEN","In interview","ACCEPTE","Accepted","REFUSE","Rejected");
            int idx = 0;
            while (rs.next()) {
                String statut = rs.getString("statut");
                int    count  = rs.getInt("n");
                String label  = (fr ? labelMapFr : labelMapEn).getOrDefault(statut, statut) + " (" + count + ")";
                pieChart.getData().add(new PieChart.Data(label, count));
                final int i = idx;
                javafx.application.Platform.runLater(() -> {
                    var data = pieChart.getData();
                    if (i < data.size())
                        data.get(i).getNode().setStyle("-fx-pie-color: " + colors[i % colors.length] + ";");
                });
                idx++;
            }
        } catch (Exception e) {
            pieChart.getData().add(new PieChart.Data("Total: " + total, total));
        }
        pieChart.setTitle(fr ? "Candidatures reçues par statut" : "Applications received by status");
    }

    private int getTotalCandidaturesForRecruteur(int recruteurId) {
        try {
            var conn = com.jobprep.database.DatabaseConnection.getConnection();
            var stmt = conn.prepareStatement(
                    "SELECT COUNT(*) FROM candidatures c JOIN offres o ON c.offre_id = o.id WHERE o.recruteur_id = ?");
            stmt.setInt(1, recruteurId);
            var rs = stmt.executeQuery();
            if (rs.next()) return rs.getInt(1);
        } catch (Exception e) { System.out.println("Erreur totalCandidatures: " + e.getMessage()); }
        return 0;
    }

    private int getCandidaturesAccepteesForRecruteur(int recruteurId) {
        try {
            var conn = com.jobprep.database.DatabaseConnection.getConnection();
            var stmt = conn.prepareStatement(
                    "SELECT COUNT(*) FROM candidatures c JOIN offres o ON c.offre_id = o.id WHERE o.recruteur_id = ? AND c.statut = 'ACCEPTE'");
            stmt.setInt(1, recruteurId);
            var rs = stmt.executeQuery();
            if (rs.next()) return rs.getInt(1);
        } catch (Exception e) { /* silencieux */ }
        return 0;
    }

    // ── Navigation ────────────────────────────────────────────────────────────

    @FXML private void showDashboard()    {}
    @FXML private void showProfil()       { nav("/views/Profil.fxml",       1100, 700); }
    @FXML private void showCVs()          { nav("/views/MesCVs.fxml",       1100, 680); }
    @FXML private void showOffres()       { nav("/views/Offres.fxml",       1100, 680); }
    @FXML private void showCandidatures() { nav("/views/Candidatures.fxml", 1200, 720); }
    @FXML private void showIA()           { nav("/views/IAAssistant.fxml",  1100, 680); }
    @FXML private void showBonus()        { nav("/views/Bonus.fxml",        1200, 750); }

    @FXML private void handleLogout() {
        SessionManager.getInstance().logout();
        nav("/views/Login.fxml", 920, 580);
    }

    private void nav(String fxml, double w, double h) {
        Stage stage = (Stage) rootPane.getScene().getWindow();
        NavigationManager.navigate(stage, fxml, w, h);
    }
}