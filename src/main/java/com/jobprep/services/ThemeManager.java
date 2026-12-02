package com.jobprep.services;

import javafx.scene.Scene;

/**
 * ThemeManager — palette fixe blanc + teal #0d9488.
 */
public class ThemeManager {

    private static volatile ThemeManager instance;
    private Scene currentScene;

    // ── Palette ──────────────────────────────────────────────────────────────
    public static final String BG        = "#f0fafa";   // fond général légèrement tealé
    public static final String CARD      = "#ffffff";
    public static final String TEXT      = "#134e4a";   // texte foncé teal
    public static final String SUB       = "#5f7f7d";   // sous-texte
    public static final String INPUT     = "#f8fffe";
    public static final String BORDER    = "#99d6d0";
    public static final String ACCENT    = "#0d9488";   // teal principal
    public static final String ACCENT2   = "#0f766e";   // teal foncé (hover)
    public static final String ACCENT_BG = "#e6f7f5";   // teal très clair (badges)
    public static final String SUCCESS   = "#059669";
    public static final String DANGER    = "#dc2626";
    public static final String WARN      = "#d97706";

    private ThemeManager() {}

    public static ThemeManager getInstance() {
        if (instance == null) {
            synchronized (ThemeManager.class) {
                if (instance == null) instance = new ThemeManager();
            }
        }
        return instance;
    }

    public void setScene(Scene scene) { this.currentScene = scene; }
    public Scene getScene() { return currentScene; }

    // Compatibilité legacy
    public boolean isDarkMode()   { return false; }
    public String getBg()         { return BG; }
    public String getCard()       { return CARD; }
    public String getText()       { return TEXT; }
    public String getSub()        { return SUB; }
    public String getInput()      { return INPUT; }
    public String getBorder()     { return BORDER; }
    public String getAccent()     { return ACCENT; }
    public String getAccentText() { return "#ffffff"; }
}