package com.jobprep.models;

public class Experience {
    private int id;
    private int userId;
    private String poste;
    private String entreprise;
    private String dateDebut;
    private String dateFin;
    private String description;

    public Experience() {}

    public Experience(int id, int userId, String poste, String entreprise,
                      String dateDebut, String dateFin, String description) {
        this.id = id;
        this.userId = userId;
        this.poste = poste;
        this.entreprise = entreprise;
        this.dateDebut = dateDebut;
        this.dateFin = dateFin;
        this.description = description;
    }

    public int getId() { return id; }
    public int getUserId() { return userId; }
    public String getPoste() { return poste; }
    public String getEntreprise() { return entreprise; }
    public String getDateDebut() { return dateDebut; }
    public String getDateFin() { return dateFin; }
    public String getDescription() { return description; }

    public void setId(int id) { this.id = id; }
    public void setUserId(int userId) { this.userId = userId; }
    public void setPoste(String poste) { this.poste = poste; }
    public void setEntreprise(String entreprise) { this.entreprise = entreprise; }
    public void setDateDebut(String dateDebut) { this.dateDebut = dateDebut; }
    public void setDateFin(String dateFin) { this.dateFin = dateFin; }
    public void setDescription(String description) { this.description = description; }
}