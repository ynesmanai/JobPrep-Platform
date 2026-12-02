package com.jobprep.models;

public class Certification {
    private int id;
    private int userId;
    private String titre;
    private String organisme;
    private String dateObtention;
    private String fichierPath;

    public Certification() {}

    public Certification(int id, int userId, String titre, String organisme,
                         String dateObtention, String fichierPath) {
        this.id = id;
        this.userId = userId;
        this.titre = titre;
        this.organisme = organisme;
        this.dateObtention = dateObtention;
        this.fichierPath = fichierPath;
    }

    public int getId() { return id; }
    public int getUserId() { return userId; }
    public String getTitre() { return titre; }
    public String getOrganisme() { return organisme; }
    public String getDateObtention() { return dateObtention; }
    public String getFichierPath() { return fichierPath; }

    public void setId(int id) { this.id = id; }
    public void setUserId(int userId) { this.userId = userId; }
    public void setTitre(String titre) { this.titre = titre; }
    public void setOrganisme(String organisme) { this.organisme = organisme; }
    public void setDateObtention(String dateObtention) { this.dateObtention = dateObtention; }
    public void setFichierPath(String fichierPath) { this.fichierPath = fichierPath; }
}