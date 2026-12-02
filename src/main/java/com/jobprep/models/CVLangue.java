package com.jobprep.models;

public class CVLangue {
    private int id;
    private int cvId;
    private String langue;
    private String niveau;

    public CVLangue() {}

    public CVLangue(int id, int cvId, String langue, String niveau) {
        this.id = id;
        this.cvId = cvId;
        this.langue = langue;
        this.niveau = niveau;
    }

    public int getId() { return id; }
    public int getCvId() { return cvId; }
    public String getLangue() { return langue; }
    public String getNiveau() { return niveau; }

    public void setId(int id) { this.id = id; }
    public void setCvId(int cvId) { this.cvId = cvId; }
    public void setLangue(String langue) { this.langue = langue; }
    public void setNiveau(String niveau) { this.niveau = niveau; }
}