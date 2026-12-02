package com.jobprep.database;

import com.jobprep.models.Offre;
import com.jobprep.models.User;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class AdminDAO {

    // ── Statistiques globales ─────────────────────────────────────────────────

    public int countUsers()        { return countQuery("SELECT COUNT(*) FROM users"); }
    public int countEtudiants()    { return countQuery("SELECT COUNT(*) FROM users WHERE role='etudiant'"); }
    public int countRecruteurs()   { return countQuery("SELECT COUNT(*) FROM users WHERE role='recruteur'"); }
    public int countOffres()       { return countQuery("SELECT COUNT(*) FROM offres"); }
    public int countCandidatures() { return countQuery("SELECT COUNT(*) FROM candidatures"); }
    public int countCVs()          { return countQuery("SELECT COUNT(*) FROM cv"); }

    private int countQuery(String sql) {
        try {
            Connection conn = DatabaseConnection.getConnection();
            if (conn == null) return 0;
            ResultSet rs = conn.prepareStatement(sql).executeQuery();
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) {
            System.out.println("AdminDAO countQuery error: " + e.getMessage());
        }
        return 0;
    }

    // ── Utilisateurs ─────────────────────────────────────────────────────────

    public List<User> getAllUsers() {
        List<User> list = new ArrayList<>();
        String sql = "SELECT * FROM users ORDER BY created_at DESC";
        try {
            Connection conn = DatabaseConnection.getConnection();
            if (conn == null) return list;
            ResultSet rs = conn.prepareStatement(sql).executeQuery();
            while (rs.next()) list.add(mapUser(rs));
        } catch (SQLException e) {
            System.out.println("AdminDAO getAllUsers error: " + e.getMessage());
        }
        return list;
    }

    public boolean deleteUser(int id) {
        String sql = "DELETE FROM users WHERE id=?";
        try {
            Connection conn = DatabaseConnection.getConnection();
            if (conn == null) return false;
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, id);
            stmt.executeUpdate();
            return true;
        } catch (SQLException e) {
            System.out.println("AdminDAO deleteUser error: " + e.getMessage());
            return false;
        }
    }

    // ── Offres ────────────────────────────────────────────────────────────────

    public List<Offre> getAllOffres() {
        List<Offre> list = new ArrayList<>();
        String sql = "SELECT o.*, u.nom AS recruteur_nom, u.prenom AS recruteur_prenom "
                + "FROM offres o LEFT JOIN users u ON o.recruteur_id = u.id "
                + "ORDER BY o.created_at DESC";
        try {
            Connection conn = DatabaseConnection.getConnection();
            if (conn == null) return list;
            ResultSet rs = conn.prepareStatement(sql).executeQuery();
            while (rs.next()) {
                Offre o = mapOffre(rs);
                // Store recruiter name in salaire field for display (temporary join info)
                try {
                    String rNom = rs.getString("recruteur_nom");
                    String rPrenom = rs.getString("recruteur_prenom");
                    if (rNom != null)
                        o.setEntreprise(o.getEntreprise() != null ? o.getEntreprise() : "—");
                } catch (Exception ignored) {}
                list.add(o);
            }
        } catch (SQLException e) {
            System.out.println("AdminDAO getAllOffres error: " + e.getMessage());
        }
        return list;
    }

    // ── Dernières inscriptions ────────────────────────────────────────────────

    public List<User> getRecentUsers(int limit) {
        List<User> list = new ArrayList<>();
        String sql = "SELECT * FROM users WHERE role != 'admin' ORDER BY created_at DESC LIMIT ?";
        try {
            Connection conn = DatabaseConnection.getConnection();
            if (conn == null) return list;
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, limit);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) list.add(mapUser(rs));
        } catch (SQLException e) {
            System.out.println("AdminDAO getRecentUsers error: " + e.getMessage());
        }
        return list;
    }

    // ── Offres par type de contrat ────────────────────────────────────────────

    public java.util.Map<String, Integer> countOffresByContrat() {
        java.util.Map<String, Integer> map = new java.util.LinkedHashMap<>();
        String sql = "SELECT COALESCE(type_contrat, 'Non précisé') AS type, COUNT(*) AS nb "
                + "FROM offres GROUP BY type_contrat ORDER BY nb DESC";
        try {
            Connection conn = DatabaseConnection.getConnection();
            if (conn == null) return map;
            ResultSet rs = conn.prepareStatement(sql).executeQuery();
            while (rs.next()) map.put(rs.getString("type"), rs.getInt("nb"));
        } catch (SQLException e) {
            System.out.println("AdminDAO countOffresByContrat error: " + e.getMessage());
        }
        return map;
    }

    public boolean deleteOffre(int id) {
        String sql = "DELETE FROM offres WHERE id=?";
        try {
            Connection conn = DatabaseConnection.getConnection();
            if (conn == null) return false;
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, id);
            stmt.executeUpdate();
            return true;
        } catch (SQLException e) {
            System.out.println("AdminDAO deleteOffre error: " + e.getMessage());
            return false;
        }
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private User mapUser(ResultSet rs) throws SQLException {
        User u = new User(
                rs.getInt("id"),
                rs.getString("nom"),
                rs.getString("prenom"),
                rs.getString("email"),
                rs.getString("mot_de_passe"),
                rs.getString("formation"),
                rs.getString("titre"),
                rs.getString("bio"),
                rs.getString("competences")
        );
        try { u.setRole(rs.getString("role")); } catch (SQLException ignored) {}
        try { u.setPhotoPath(rs.getString("photo_path")); } catch (SQLException ignored) {}
        try { u.setCreatedAt(rs.getString("created_at")); } catch (SQLException ignored) {}
        return u;
    }

    private Offre mapOffre(ResultSet rs) throws SQLException {
        Offre o = new Offre(
                rs.getInt("id"),
                rs.getInt("recruteur_id"),
                rs.getString("titre"),
                rs.getString("entreprise"),
                rs.getString("localisation"),
                rs.getString("type_contrat"),
                rs.getString("description"),
                rs.getString("competences_requises"),
                rs.getString("salaire")
        );
        try { o.setCreatedAt(rs.getString("created_at")); } catch (Exception ignored) {}
        return o;
    }
}