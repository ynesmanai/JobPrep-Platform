package com.jobprep.controllers;

import com.jobprep.services.LanguageManager;
import com.jobprep.services.NavigationManager;
import com.jobprep.services.SessionManager;
import com.jobprep.database.UserDAO;
import com.jobprep.models.User;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.stage.Stage;
import java.net.URL;
import java.util.ResourceBundle;

public class LoginController implements Initializable {

    // ── Champs formulaire ─────────────────────────────────────────────────────
    @FXML private TextField     emailField;
    @FXML private PasswordField passwordField;
    @FXML private Label         errorLabel;

    // ── Boutons langue ────────────────────────────────────────────────────────
    @FXML private ToggleButton btnFr;
    @FXML private ToggleButton btnEn;

    // ── Labels droite ─────────────────────────────────────────────────────────
    @FXML private Label  labelWelcome;
    @FXML private Label  labelSubtitle;
    @FXML private Button loginButton;
    @FXML private Button registerButton;

    // ── Labels panneau gauche ─────────────────────────────────────────────────
    @FXML private Label leftSlogan;
    @FXML private Label feat1;
    @FXML private Label feat2;
    @FXML private Label feat3;
    @FXML private Label feat4;

    private final UserDAO         userDAO = new UserDAO();
    private final LanguageManager lang    = LanguageManager.getInstance();

    // ── Styles boutons langue ─────────────────────────────────────────────────
    private static final String STYLE_ACTIVE =
            "-fx-background-color: #0d9488; -fx-text-fill: white;" +
                    "-fx-font-size: 12; -fx-font-weight: bold; -fx-padding: 6 14; -fx-cursor: hand;";
    private static final String STYLE_INACTIVE =
            "-fx-background-color: transparent; -fx-text-fill: #0d9488;" +
                    "-fx-font-size: 12; -fx-font-weight: bold; -fx-padding: 6 14; -fx-cursor: hand;" +
                    "-fx-border-color: #0d9488;";

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        applyLanguage();
    }

    // ── Changement de langue ──────────────────────────────────────────────────

    @FXML
    private void switchToFr() {
        lang.setLanguage("fr");
        applyLanguage();
    }

    @FXML
    private void switchToEn() {
        lang.setLanguage("en");
        applyLanguage();
    }

    /**
     * Traduit TOUS les textes visibles : panneau gauche + panneau droit.
     */
    private void applyLanguage() {
        boolean fr = lang.isFrench();

        // ── Boutons langue : feedback visuel ──
        if (btnFr != null) {
            btnFr.setSelected(fr);
            btnFr.setStyle(STYLE_ACTIVE + "-fx-background-radius: 8 0 0 8; -fx-border-radius: 8 0 0 8;");
        }
        if (btnEn != null) {
            btnEn.setSelected(!fr);
            btnEn.setStyle((fr ? STYLE_INACTIVE : STYLE_ACTIVE) +
                    "-fx-background-radius: 0 8 8 0; -fx-border-radius: 0 8 8 0;");
        }

        // ── Panneau gauche ──
        if (leftSlogan != null) leftSlogan.setText(fr
                ? "Préparez votre carrière avec\nl'intelligence artificielle."
                : "Prepare your career with\nartificial intelligence.");
        if (feat1 != null) feat1.setText(fr ? "✔  CV bilingue FR / EN"       : "✔  Bilingual CV FR / EN");
        if (feat2 != null) feat2.setText(fr ? "✔  Offres d'emploi filtrées"  : "✔  Filtered job offers");
        if (feat3 != null) feat3.setText(fr ? "✔  Assistant IA Gemini"       : "✔  Gemini AI Assistant");
        if (feat4 != null) feat4.setText(fr ? "✔  Suivi de candidatures"     : "✔  Application tracking");

        // ── Panneau droit ──
        if (labelWelcome  != null) labelWelcome.setText(lang.get("login.welcome"));
        if (labelSubtitle != null) labelSubtitle.setText(lang.get("login.subtitle2"));
        if (emailField    != null) emailField.setPromptText(lang.get("login.email"));
        if (passwordField != null) passwordField.setPromptText(lang.get("login.password"));
        if (loginButton   != null) loginButton.setText(lang.get("login.btn"));
        if (registerButton!= null) registerButton.setText(lang.get("login.register"));
        if (errorLabel    != null) errorLabel.setText("");
    }

    // ── Connexion ─────────────────────────────────────────────────────────────

    @FXML
    private void handleLogin() {
        String email    = emailField.getText().trim();
        String password = passwordField.getText().trim();

        if (email.isEmpty() || password.isEmpty()) {
            errorLabel.setText(lang.get("login.error.empty"));
            return;
        }

        User user = userDAO.login(email, password);
        if (user != null) {
            SessionManager.getInstance().setCurrentUser(user);
            Stage stage = (Stage) emailField.getScene().getWindow();
            if ("admin".equals(user.getRole())) {
                NavigationManager.navigate(stage, "/views/AdminDashboard.fxml", 1280, 800);
            } else {
                NavigationManager.navigate(stage, "/views/Dashboard.fxml", 1100, 680);
            }
        } else {
            errorLabel.setText(lang.get("login.error.invalid"));
        }
    }

    @FXML
    private void handleRegister() {
        Stage stage = (Stage) emailField.getScene().getWindow();
        NavigationManager.navigate(stage, "/views/Register.fxml", 900, 620);
    }
}