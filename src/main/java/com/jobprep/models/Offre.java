package com.jobprep.models;

public class Offre {
    private int id;
    private Integer recruteurId;
    private String titre;
    private String entreprise;
    private String localisation;
    private String typeContrat; // CDI, CDD, Stage, Alternance, Freelance
    private String description;
    private String competencesRequises;
    private String salaire;
    private String createdAt;

    public Offre() {}

    public Offre(int id, int recruteurId, String titre, String entreprise,
                 String localisation, String typeContrat, String description,
                 String competencesRequises, String salaire) {
        this.id = id;
        this.recruteurId = recruteurId;
        this.titre = titre;
        this.entreprise = entreprise;
        this.localisation = localisation;
        this.typeContrat = typeContrat;
        this.description = description;
        this.competencesRequises = competencesRequises;
        this.salaire = salaire;
    }

    public int getId() { return id; }
    public Integer getRecruteurId() {
        return recruteurId;
    }    public String getTitre() { return titre; }
    public String getEntreprise() { return entreprise; }
    public String getLocalisation() { return localisation; }
    public String getTypeContrat() { return typeContrat; }
    public String getDescription() { return description; }
    public String getCompetencesRequises() { return competencesRequises; }
    public String getSalaire() { return salaire; }
    public String getCreatedAt() { return createdAt; }

    public void setId(int id) { this.id = id; }
    public void setRecruteurId(Integer recruteurId) {
        this.recruteurId = recruteurId;
    }    public void setTitre(String titre) { this.titre = titre; }
    public void setEntreprise(String entreprise) { this.entreprise = entreprise; }
    public void setLocalisation(String localisation) { this.localisation = localisation; }
    public void setTypeContrat(String typeContrat) { this.typeContrat = typeContrat; }
    public void setDescription(String description) { this.description = description; }
    public void setCompetencesRequises(String competencesRequises) { this.competencesRequises = competencesRequises; }
    public void setSalaire(String salaire) { this.salaire = salaire; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }

    @Override
    public String toString() { return titre + " — " + entreprise; }
}
