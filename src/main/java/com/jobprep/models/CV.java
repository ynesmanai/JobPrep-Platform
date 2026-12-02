package com.jobprep.models;

public class CV {
    private int id;
    private int userId;
    private String titre;
    private String template;
    private String resumeObjectif;
    private String lienGithub;
    private String lienPortfolio;
    private String lienLinkedin;

    public CV() {}

    public CV(int id, int userId, String titre, String template,
              String resumeObjectif, String lienGithub,
              String lienPortfolio, String lienLinkedin) {
        this.id = id;
        this.userId = userId;
        this.titre = titre;
        this.template = template;
        this.resumeObjectif = resumeObjectif;
        this.lienGithub = lienGithub;
        this.lienPortfolio = lienPortfolio;
        this.lienLinkedin = lienLinkedin;
    }

    public int getId() { return id; }
    public int getUserId() { return userId; }
    public String getTitre() { return titre; }
    public String getTemplate() { return template; }
    public String getResumeObjectif() { return resumeObjectif; }
    public String getLienGithub() { return lienGithub; }
    public String getLienPortfolio() { return lienPortfolio; }
    public String getLienLinkedin() { return lienLinkedin; }

    public void setId(int id) { this.id = id; }
    public void setUserId(int userId) { this.userId = userId; }
    public void setTitre(String titre) { this.titre = titre; }
    public void setTemplate(String template) { this.template = template; }
    public void setResumeObjectif(String resumeObjectif) { this.resumeObjectif = resumeObjectif; }
    public void setLienGithub(String lienGithub) { this.lienGithub = lienGithub; }
    public void setLienPortfolio(String lienPortfolio) { this.lienPortfolio = lienPortfolio; }
    public void setLienLinkedin(String lienLinkedin) { this.lienLinkedin = lienLinkedin; }

    @Override
    public String toString() {
        String t = (titre != null && !titre.isEmpty()) ? titre : "CV sans titre";
        String tpl = (template != null && !template.isEmpty()) ? " [" + template + "]" : "";
        return t + tpl;
    }
}