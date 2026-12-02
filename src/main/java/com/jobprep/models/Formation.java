package com.jobprep.models;

public class Formation {
    private int id;
    private int userId;
    private String diplome;
    private String etablissement;
    private String anneeDebut;
    private String anneeFin;
    private String description;

    public Formation() {}

    public Formation(int id, int userId, String diplome, String etablissement,
                     String anneeDebut, String anneeFin, String description) {
        this.id = id;
        this.userId = userId;
        this.diplome = diplome;
        this.etablissement = etablissement;
        this.anneeDebut = anneeDebut;
        this.anneeFin = anneeFin;
        this.description = description;
    }

    public int getId() { return id; }
    public int getUserId() { return userId; }
    public String getDiplome() { return diplome; }
    public String getEtablissement() { return etablissement; }
    public String getAnneeDebut() { return anneeDebut; }
    public String getAnneeFin() { return anneeFin; }
    public String getDescription() { return description; }

    public void setId(int id) { this.id = id; }
    public void setUserId(int userId) { this.userId = userId; }
    public void setDiplome(String diplome) { this.diplome = diplome; }
    public void setEtablissement(String etablissement) { this.etablissement = etablissement; }
    public void setAnneeDebut(String anneeDebut) { this.anneeDebut = anneeDebut; }
    public void setAnneeFin(String anneeFin) { this.anneeFin = anneeFin; }
    public void setDescription(String description) { this.description = description; }
}