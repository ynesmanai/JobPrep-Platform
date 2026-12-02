package com.jobprep.models;

public class User {
    private int id;
    private String nom;
    private String prenom;
    private String email;
    private String motDePasse;
    private String formation;
    private String titre;
    private String bio;
    private String certifications;
    private String competences;
    private String photoPath;
    private String role; // "etudiant" | "recruteur" | "admin"
    private String entreprise; // utilisé par les recruteurs
    private String createdAt;
    public User() {}

    public User(int id, String nom, String prenom, String email,
                String motDePasse, String formation,
                String titre, String bio, String competences) {
        this.id = id;
        this.nom = nom;
        this.prenom = prenom;
        this.email = email;
        this.motDePasse = motDePasse;
        this.formation = formation;
        this.titre = titre;
        this.bio = bio;
        this.competences = competences;
        this.role = "etudiant";
    }

    // ── Getters ───────────────────────────────────────────────────────────────
    public int    getId()          { return id; }
    public String getNom()         { return nom; }
    public String getPrenom()      { return prenom; }
    public String getEmail()       { return email; }
    public String getMotDePasse()  { return motDePasse; }
    public String getFormation()   { return formation; }
    public String getTitre()       { return titre; }
    public String getBio()         { return bio; }
    public String getCompetences() { return competences; }
    public String getPhotoPath()   { return photoPath; }
    public String getRole()        { return role != null ? role : "etudiant"; }
    public String getEntreprise()  { return entreprise; }
    public String getCreatedAt()   { return createdAt; }
    public String getCertifications() {
        return certifications;
    }
    // ── Setters ───────────────────────────────────────────────────────────────
    public void setId(int id)                    { this.id = id; }
    public void setNom(String nom)               { this.nom = nom; }
    public void setPrenom(String prenom)         { this.prenom = prenom; }
    public void setEmail(String email)           { this.email = email; }
    public void setMotDePasse(String motDePasse) { this.motDePasse = motDePasse; }
    public void setFormation(String formation)   { this.formation = formation; }
    public void setTitre(String titre)           { this.titre = titre; }
    public void setBio(String bio)               { this.bio = bio; }
    public void setCompetences(String comp)      { this.competences = comp; }
    public void setPhotoPath(String photoPath)   { this.photoPath = photoPath; }
    public void setRole(String role)             { this.role = role; }
    public void setEntreprise(String entreprise) { this.entreprise = entreprise; }
    public void setCreatedAt(String createdAt)   { this.createdAt = createdAt; }
    public void setCertifications(String certifications) {
        this.certifications = certifications;
    }
    // ── Role helpers ──────────────────────────────────────────────────────────
    public boolean isAdmin()     { return "admin".equals(role); }
    public boolean isRecruteur() { return "recruteur".equals(role); }
    public boolean isEtudiant()  { return "etudiant".equals(role) || role == null; }

    @Override
    public String toString() {
        return prenom + " " + nom + " (" + email + ")";
    }
}
