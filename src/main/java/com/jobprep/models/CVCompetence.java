package com.jobprep.models;

public class CVCompetence {
    private int id;
    private int cvId;
    private String competence;
    private int niveau; // 1 à 5

    public CVCompetence() {}

    public CVCompetence(int id, int cvId, String competence, int niveau) {
        this.id = id;
        this.cvId = cvId;
        this.competence = competence;
        this.niveau = niveau;
    }

    public int getId() { return id; }
    public int getCvId() { return cvId; }
    public String getCompetence() { return competence; }
    public int getNiveau() { return niveau; }

    public void setId(int id) { this.id = id; }
    public void setCvId(int cvId) { this.cvId = cvId; }
    public void setCompetence(String competence) { this.competence = competence; }
    public void setNiveau(int niveau) { this.niveau = niveau; }
}