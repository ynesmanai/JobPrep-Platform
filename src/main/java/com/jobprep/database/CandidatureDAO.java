package com.jobprep.database;

import com.jobprep.models.Candidature;
import com.jobprep.models.Candidature.Statut;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class CandidatureDAO {

    public int add(Candidature c) {
        String sql = "INSERT INTO candidatures (user_id, offre_id, cv_id, statut, notes) VALUES (?,?,?,?,?)";
        try {
            Connection conn = DatabaseConnection.getConnection();
            PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            stmt.setInt(1, c.getUserId());
            stmt.setInt(2, c.getOffreId());
            if (c.getCvId() != null) stmt.setInt(3, c.getCvId()); else stmt.setNull(3, Types.INTEGER);
            stmt.setString(4, c.getStatut().name());
            stmt.setString(5, c.getNotes());
            stmt.executeUpdate();
            ResultSet rs = stmt.getGeneratedKeys();
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) { System.out.println("Erreur addCandidature: " + e.getMessage()); }
        return -1;
    }

    public boolean updateStatut(int id, Statut statut) {
        String sql = "UPDATE candidatures SET statut=? WHERE id=?";
        try {
            Connection conn = DatabaseConnection.getConnection();
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setString(1, statut.name()); stmt.setInt(2, id);
            stmt.executeUpdate(); return true;
        } catch (SQLException e) { System.out.println("Erreur updateStatut: " + e.getMessage()); return false; }
    }

    public boolean updateNotes(int id, String notes) {
        String sql = "UPDATE candidatures SET notes=? WHERE id=?";
        try {
            Connection conn = DatabaseConnection.getConnection();
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setString(1, notes); stmt.setInt(2, id);
            stmt.executeUpdate(); return true;
        } catch (SQLException e) { return false; }
    }

    public boolean updateCv(int id, Integer cvId) {
        String sql = "UPDATE candidatures SET cv_id=? WHERE id=?";
        try {
            Connection conn = DatabaseConnection.getConnection();
            PreparedStatement stmt = conn.prepareStatement(sql);
            if (cvId != null) stmt.setInt(1, cvId); else stmt.setNull(1, Types.INTEGER);
            stmt.setInt(2, id);
            stmt.executeUpdate(); return true;
        } catch (SQLException e) { return false; }
    }

    public boolean delete(int id) {
        String sql = "DELETE FROM candidatures WHERE id=?";
        try {
            Connection conn = DatabaseConnection.getConnection();
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, id); stmt.executeUpdate(); return true;
        } catch (SQLException e) { return false; }
    }

    public List<Candidature> getByUser(int userId) {
        List<Candidature> list = new ArrayList<>();
        String sql = """
            SELECT c.*, o.titre AS offre_titre, o.entreprise AS offre_entreprise,
                   cv.titre AS cv_titre
            FROM candidatures c
            JOIN offres o ON c.offre_id = o.id
            LEFT JOIN cv ON c.cv_id = cv.id
            WHERE c.user_id = ?
            ORDER BY c.created_at DESC
        """;
        try {
            Connection conn = DatabaseConnection.getConnection();
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, userId);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                Candidature cand = new Candidature(
                        rs.getInt("id"), rs.getInt("user_id"), rs.getInt("offre_id"),
                        rs.getObject("cv_id") != null ? rs.getInt("cv_id") : null,
                        Statut.valueOf(rs.getString("statut")),
                        rs.getString("notes")
                );
                cand.setCreatedAt(rs.getString("created_at"));
                cand.setOffreTitre(rs.getString("offre_titre"));
                cand.setOffreEntreprise(rs.getString("offre_entreprise"));
                cand.setCvTitre(rs.getString("cv_titre"));
                list.add(cand);
            }
        } catch (SQLException e) { System.out.println("Erreur getByUser candidatures: " + e.getMessage()); }
        return list;
    }

    public boolean existsForUser(int userId, int offreId) {
        String sql = "SELECT id FROM candidatures WHERE user_id=? AND offre_id=?";
        try {
            Connection conn = DatabaseConnection.getConnection();
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, userId); stmt.setInt(2, offreId);
            return stmt.executeQuery().next();
        } catch (SQLException e) { return false; }
    }

    /** Compte par statut pour les stats */
    public java.util.Map<Statut, Integer> countByStatut(int userId) {
        java.util.Map<Statut, Integer> map = new java.util.LinkedHashMap<>();
        for (Statut s : Statut.values()) map.put(s, 0);
        String sql = "SELECT statut, COUNT(*) AS n FROM candidatures WHERE user_id=? GROUP BY statut";
        try {
            Connection conn = DatabaseConnection.getConnection();
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, userId);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                try { map.put(Statut.valueOf(rs.getString("statut")), rs.getInt("n")); }
                catch (IllegalArgumentException ignored) {}
            }
        } catch (SQLException e) { System.out.println("Erreur countByStatut: " + e.getMessage()); }
        return map;
    }

    /** Toutes les candidatures reçues sur les offres d'un recruteur */
    public List<Candidature> getByRecruteur(int recruteurId) {
        List<Candidature> list = new ArrayList<>();
        String sql = """
            SELECT c.*, o.titre AS offre_titre, o.entreprise AS offre_entreprise,
                   cv.titre AS cv_titre
            FROM candidatures c
            JOIN offres o ON c.offre_id = o.id
            LEFT JOIN cv ON c.cv_id = cv.id
            WHERE o.recruteur_id = ?
            ORDER BY c.created_at DESC
        """;
        try {
            Connection conn = DatabaseConnection.getConnection();
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, recruteurId);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                Candidature cand = new Candidature(
                        rs.getInt("id"), rs.getInt("user_id"), rs.getInt("offre_id"),
                        rs.getObject("cv_id") != null ? rs.getInt("cv_id") : null,
                        Statut.valueOf(rs.getString("statut")),
                        rs.getString("notes")
                );
                cand.setCreatedAt(rs.getString("created_at"));
                cand.setOffreTitre(rs.getString("offre_titre"));
                cand.setOffreEntreprise(rs.getString("offre_entreprise"));
                cand.setCvTitre(rs.getString("cv_titre"));
                list.add(cand);
            }
        } catch (SQLException e) { System.out.println("Erreur getByRecruteur: " + e.getMessage()); }
        return list;
    }
}