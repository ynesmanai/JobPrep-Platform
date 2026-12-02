package com.jobprep.controllers;

import com.jobprep.database.UserDAO;
import com.jobprep.models.User;
import com.jobprep.services.LanguageManager;
import com.jobprep.services.NavigationManager;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.Stage;
import com.jobprep.services.LanguageManager;
public class RegisterController {

    // Champs formulaire
    @FXML private TextField     nomField;
    @FXML private TextField     prenomField;
    @FXML private TextField     emailField;
    @FXML private TextField     formationField;
    @FXML private PasswordField passwordField;
    @FXML private PasswordField confirmPasswordField;
    @FXML private Label         errorLabel;
    @FXML private Label         leftSlogan;
    @FXML private Label         feat1;
    @FXML private Label         feat2;
    @FXML private Label         feat3;
    @FXML private Label         titleLabel;
    @FXML private Label         subtitleLabel;
    @FXML private Label         roleLabel;
    @FXML private Button        registerButton;
    @FXML private Button        loginButton;

    // Boutons role
    @FXML private ToggleButton btnEtudiant;
    @FXML private ToggleButton btnRecruteur;
    private final UserDAO userDAO = new UserDAO();
    private final LanguageManager lang = LanguageManager.getInstance();
    private String selectedRole = "etudiant";

    @FXML
    public void initialize() {
        applyLanguage();
        setRoleStyle();
    }

    // Traduction complete de la vue
    private void applyLanguage() {
        boolean fr = lang.isFrench();

        // Panneau gauche
        if (leftSlogan != null) leftSlogan.setText(fr
                ? "La plateforme intelligente\npour booster votre carriere."
                : "The smart platform\nto boost your career.");
        if (feat1 != null) feat1.setText(fr
                ? "\u2714  Creez votre CV professionnel"
                : "\u2714  Create your professional CV");
        if (feat2 != null) feat2.setText(fr
                ? "\u2714  Explorez les offres d'emploi"
                : "\u2714  Explore job offers");
        if (feat3 != null) feat3.setText(fr
                ? "\u2714  Assistant IA integre"
                : "\u2714  Built-in AI Assistant");

        // Titres
        if (titleLabel    != null) titleLabel.setText(lang.get("register.title"));
        if (subtitleLabel != null) subtitleLabel.setText(lang.get("register.subtitle"));
        if (roleLabel     != null) roleLabel.setText(lang.get("register.role"));

        // Boutons role
        if (btnEtudiant  != null) btnEtudiant.setText(lang.get("register.role.student"));
        if (btnRecruteur != null) btnRecruteur.setText(lang.get("register.role.recruiter"));

        // Champs
        if (prenomField          != null) prenomField.setPromptText(lang.get("register.firstname"));
        if (nomField             != null) nomField.setPromptText(lang.get("register.lastname"));
        if (emailField           != null) emailField.setPromptText(lang.get("register.email"));
        if (passwordField        != null) passwordField.setPromptText(lang.get("register.password"));
        if (confirmPasswordField != null) confirmPasswordField.setPromptText(
                fr ? "Confirmer le mot de passe" : "Confirm password");

        // Boutons action
        if (registerButton != null) registerButton.setText(lang.get("register.btn"));
        if (loginButton    != null) loginButton.setText(lang.get("register.login"));

        updateFormationPlaceholder();
    }

    private void updateFormationPlaceholder() {
        if (formationField == null) return;
        boolean fr = lang.isFrench();
        if ("etudiant".equals(selectedRole)) {
            formationField.setPromptText(fr
                    ? "Formation (ex: Licence Informatique)"
                    : "Education (e.g., Computer Science Degree)");
        } else {
            formationField.setPromptText(fr
                    ? "Entreprise / Organisation"
                    : "Company / Organization");
        }
    }

    @FXML
    private void handleRoleToggle(javafx.event.ActionEvent e) {
        ToggleButton clicked = (ToggleButton) e.getSource();
        selectedRole = (clicked == btnEtudiant) ? "etudiant" : "recruteur";
        btnEtudiant.setSelected(false);
        btnRecruteur.setSelected(false);
        setRoleStyle();
        updateFormationPlaceholder();
    }

    private void setRoleStyle() {
        String active   = "-fx-background-color: #0d9488; -fx-text-fill: white;"
                + "-fx-font-size: 13; -fx-padding: 10 18;"
                + "-fx-background-radius: 8; -fx-cursor: hand;";
        String inactive = "-fx-background-color: #ffffff; -fx-text-fill: #0d9488;"
                + "-fx-font-size: 13; -fx-padding: 10 18;"
                + "-fx-background-radius: 8; -fx-cursor: hand;"
                + "-fx-border-color: #0d9488; -fx-border-radius: 8;";
        if (btnEtudiant  != null) btnEtudiant.setStyle("etudiant".equals(selectedRole) ? active : inactive);
        if (btnRecruteur != null) btnRecruteur.setStyle("recruteur".equals(selectedRole) ? active : inactive);
    }

    @FXML
    private void handleRegister() {
        String nom      = nomField.getText().trim();
        String prenom   = prenomField.getText().trim();
        String email    = emailField.getText().trim();
        String formation= formationField.getText().trim();
        String password = passwordField.getText().trim();
        String confirm  = confirmPasswordField.getText().trim();

        if (nom.isEmpty() || prenom.isEmpty() || email.isEmpty() || password.isEmpty()) {
            errorLabel.setStyle("-fx-text-fill: #dc2626; -fx-font-size: 12;");
            errorLabel.setText(lang.get("register.error.empty"));
            return;
        }
        if (!password.equals(confirm)) {
            errorLabel.setStyle("-fx-text-fill: #dc2626; -fx-font-size: 12;");
            errorLabel.setText(lang.isFrench()
                    ? "Les mots de passe ne correspondent pas !"
                    : "Passwords do not match!");
            return;
        }
        if (password.length() < 6) {
            errorLabel.setStyle("-fx-text-fill: #dc2626; -fx-font-size: 12;");
            errorLabel.setText(lang.isFrench()
                    ? "Mot de passe trop court (min 6 caracteres) !"
                    : "Password too short (min 6 characters)!");
            return;
        }

        User user = new User(0, nom, prenom, email, password, formation, "", "", "");
        user.setRole(selectedRole);
        boolean success = userDAO.register(user);

        if (success) {
            errorLabel.setStyle("-fx-text-fill: #06d6a0; -fx-font-size: 12;");
            errorLabel.setText(lang.get("register.success") + (lang.isFrench()
                    ? " Redirection vers la connexion..."
                    : " Redirecting to login..."));
            new Thread(() -> {
                try { Thread.sleep(1800); Platform.runLater(this::goToLogin); }
                catch (InterruptedException ex) { ex.printStackTrace(); }
            }).start();
        } else {
            errorLabel.setStyle("-fx-text-fill: #dc2626; -fx-font-size: 12;");
            errorLabel.setText(lang.get("register.error.exists"));
        }
    }

    @FXML private void handleLogin() { goToLogin(); }

    private void goToLogin() {
        Stage stage = (Stage) nomField.getScene().getWindow();
        NavigationManager.navigate(stage, "/views/Login.fxml", 900, 580);
    }
}
