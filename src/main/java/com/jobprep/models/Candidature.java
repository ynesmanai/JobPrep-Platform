package com.jobprep.models;

public class Candidature {
    public enum Statut { INTERESSE, POSTULE, ENTRETIEN, ACCEPTE, REFUSE }

    private int id;
    private int userId;
    private int offreId;
    private Integer cvId;         // CV associé (nullable)
    private Statut statut;
    private String notes;
    private String createdAt;

    // Données dénormalisées pour affichage
    private String offreTitre;
    private String offreEntreprise;
    private String cvTitre;

    public Candidature() {}

    public Candidature(int id, int userId, int offreId, Integer cvId, Statut statut, String notes) {
        this.id = id; this.userId = userId; this.offreId = offreId;
        this.cvId = cvId; this.statut = statut; this.notes = notes;
    }

    public int getId() { return id; }
    public int getUserId() { return userId; }
    public int getOffreId() { return offreId; }
    public Integer getCvId() { return cvId; }
    public Statut getStatut() { return statut; }
    public String getNotes() { return notes; }
    public String getCreatedAt() { return createdAt; }
    public String getOffreTitre() { return offreTitre; }
    public String getOffreEntreprise() { return offreEntreprise; }
    public String getCvTitre() { return cvTitre; }

    public void setId(int id) { this.id = id; }
    public void setUserId(int userId) { this.userId = userId; }
    public void setOffreId(int offreId) { this.offreId = offreId; }
    public void setCvId(Integer cvId) { this.cvId = cvId; }
    public void setStatut(Statut statut) { this.statut = statut; }
    public void setNotes(String notes) { this.notes = notes; }
    public void setCreatedAt(String v) { this.createdAt = v; }
    public void setOffreTitre(String v) { this.offreTitre = v; }
    public void setOffreEntreprise(String v) { this.offreEntreprise = v; }
    public void setCvTitre(String v) { this.cvTitre = v; }

    public String getStatutLabel() {
        return switch (statut) {
            case INTERESSE -> "Intéressé";
            case POSTULE   -> "Postulé";
            case ENTRETIEN -> "Entretien";
            case ACCEPTE   -> "Accepté";
            case REFUSE    -> "Refusé";
        };
    }
}