package com.jobprep.services;

import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.util.Locale;
import java.util.ResourceBundle;

/**
 * Utilitaire de navigation qui préserve la taille et l'état
 * (maximisé / plein écran) de la fenêtre lors des changements d'écran.
 *
 * CORRECTION : le ResourceBundle est maintenant toujours passé au FXMLLoader
 * afin que les clés %xxx dans les FXML soient correctement résolues.
 */
public class NavigationManager {

    public static void navigate(Stage stage, String fxml, double defaultW, double defaultH) {
        try {
            // 1. Mémoriser l'état AVANT le changement
            boolean wasMaximized  = stage.isMaximized();
            boolean wasFullScreen = stage.isFullScreen();
            double  currentW      = stage.getWidth();
            double  currentH      = stage.getHeight();
            double  currentX      = stage.getX();
            double  currentY      = stage.getY();

            double w = (currentW > 0 && !Double.isNaN(currentW)) ? currentW : defaultW;
            double h = (currentH > 0 && !Double.isNaN(currentH)) ? currentH : defaultH;

            // 2. Charger le ResourceBundle selon la langue active
            ResourceBundle bundle = loadBundle();

            // 3. Charger la nouvelle scène AVEC le ResourceBundle
            FXMLLoader loader = new FXMLLoader(
                    NavigationManager.class.getResource(fxml),
                    bundle
            );
            Scene scene = new Scene(loader.load(), w, h);
            ThemeManager.getInstance().setScene(scene);

            // 4. Appliquer la scène
            stage.setScene(scene);

            // 5. Si la fenêtre n'était PAS maximisée, forcer les dimensions exactes
            if (!wasMaximized && !wasFullScreen) {
                stage.setWidth(w);
                stage.setHeight(h);
                if (!Double.isNaN(currentX) && currentX > -10000) stage.setX(currentX);
                if (!Double.isNaN(currentY) && currentY > -10000) stage.setY(currentY);
            }

            // 6. Restaurer l'état maximisé si nécessaire
            if (wasMaximized && !stage.isMaximized()) {
                javafx.application.Platform.runLater(() -> stage.setMaximized(true));
            }
            if (wasFullScreen && !stage.isFullScreen()) {
                javafx.application.Platform.runLater(() -> stage.setFullScreen(true));
            }

        } catch (Exception e) {
            System.out.println("NavigationManager error [" + fxml + "]: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Charge le ResourceBundle correspondant à la langue active dans LanguageManager.
     */
    private static ResourceBundle loadBundle() {
        String lang = LanguageManager.getInstance().getCurrentLanguage();
        Locale locale = "en".equals(lang) ? Locale.ENGLISH : Locale.FRENCH;
        return ResourceBundle.getBundle("i18n.messages", locale);
    }
}
