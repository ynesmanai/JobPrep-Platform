package com.jobprep.services;

import java.util.Locale;
import java.util.ResourceBundle;

/**
 * LanguageManager — gestion de la langue de l'interface.
 * Singleton thread-safe. La langue choisie sur l'écran de connexion
 * se propage à TOUTE l'application (UI + IA).
 *
 * Deux langues supportées : "fr" (français) et "en" (anglais).
 */
public class LanguageManager {

    private static volatile LanguageManager instance;

    /** Langue active : "fr" ou "en" */
    private String currentLanguage = "fr"; // défaut : français

    private ResourceBundle bundle;

    private LanguageManager() {
        loadBundle();
    }

    public static LanguageManager getInstance() {
        if (instance == null) {
            synchronized (LanguageManager.class) {
                if (instance == null) {
                    instance = new LanguageManager();
                }
            }
        }
        return instance;
    }

    // ── Changement de langue ─────────────────────────────────────────────────

    public void setLanguage(String lang) {
        if ("fr".equals(lang) || "en".equals(lang)) {
            this.currentLanguage = lang;
            loadBundle();
        }
    }

    public String getCurrentLanguage() {
        return currentLanguage;
    }

    public boolean isFrench() {
        return "fr".equals(currentLanguage);
    }

    public boolean isEnglish() {
        return "en".equals(currentLanguage);
    }

    // ── Accès aux traductions ────────────────────────────────────────────────

    /**
     * Retourne la traduction d'une clé.
     * Ex : LanguageManager.getInstance().get("login.title")
     */
    public String get(String key) {
        try {
            return bundle.getString(key);
        } catch (Exception e) {
            return "[" + key + "]"; // clé manquante visible en dev
        }
    }

    // ── Chargement du ResourceBundle ─────────────────────────────────────────

    private void loadBundle() {
        Locale locale = "en".equals(currentLanguage) ? Locale.ENGLISH : Locale.FRENCH;
        bundle = ResourceBundle.getBundle("i18n.messages", locale);
    }
}