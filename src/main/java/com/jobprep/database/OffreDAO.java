package com.jobprep.database;

import com.jobprep.models.Offre;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class OffreDAO {

    public int add(Offre offre) {
        String sql = "INSERT INTO offres (recruteur_id, titre, entreprise, localisation, type_contrat, description, competences_requises, salaire) VALUES (?,?,?,?,?,?,?,?)";
        try {
            Connection conn = DatabaseConnection.getConnection();
            if (conn == null) return -1;
            PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            stmt.setInt(1, offre.getRecruteurId());
            stmt.setString(2, offre.getTitre());
            stmt.setString(3, offre.getEntreprise());
            stmt.setString(4, offre.getLocalisation());
            stmt.setString(5, offre.getTypeContrat());
            stmt.setString(6, offre.getDescription());
            stmt.setString(7, offre.getCompetencesRequises());
            stmt.setString(8, offre.getSalaire());
            stmt.executeUpdate();
            ResultSet rs = stmt.getGeneratedKeys();
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) {
            System.out.println("Erreur addOffre: " + e.getMessage());
        }
        return -1;
    }

    public boolean update(Offre offre) {
        String sql = "UPDATE offres SET titre=?, entreprise=?, localisation=?, type_contrat=?, description=?, competences_requises=?, salaire=? WHERE id=?";
        try {
            Connection conn = DatabaseConnection.getConnection();
            if (conn == null) return false;
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setString(1, offre.getTitre());
            stmt.setString(2, offre.getEntreprise());
            stmt.setString(3, offre.getLocalisation());
            stmt.setString(4, offre.getTypeContrat());
            stmt.setString(5, offre.getDescription());
            stmt.setString(6, offre.getCompetencesRequises());
            stmt.setString(7, offre.getSalaire());
            stmt.setInt(8, offre.getId());
            stmt.executeUpdate();
            return true;
        } catch (SQLException e) {
            System.out.println("Erreur updateOffre: " + e.getMessage());
            return false;
        }
    }

    public boolean delete(int id) {
        String sql = "DELETE FROM offres WHERE id=?";
        try {
            Connection conn = DatabaseConnection.getConnection();
            if (conn == null) return false;
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, id);
            stmt.executeUpdate();
            return true;
        } catch (SQLException e) {
            System.out.println("Erreur deleteOffre: " + e.getMessage());
            return false;
        }
    }

    public List<Offre> getAll() {
        List<Offre> list = new ArrayList<>();
        String sql = "SELECT * FROM offres ORDER BY created_at DESC";
        try {
            Connection conn = DatabaseConnection.getConnection();
            if (conn == null) return list;
            ResultSet rs = conn.prepareStatement(sql).executeQuery();
            while (rs.next()) list.add(mapOffre(rs));
        } catch (SQLException e) {
            System.out.println("Erreur getAll offres: " + e.getMessage());
        }
        return list;
    }

    /** Récupérer une offre par son id */
    public Offre getById(int id) {
        String sql = "SELECT * FROM offres WHERE id = ?";
        try {
            Connection conn = DatabaseConnection.getConnection();
            if (conn == null) return null;
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, id);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) return mapOffre(rs);
        } catch (SQLException e) {
            System.out.println("Erreur getById offre: " + e.getMessage());
        }
        return null;
    }

    public List<Offre> getByRecruteur(int recruteurId) {
        List<Offre> list = new ArrayList<>();
        String sql = "SELECT * FROM offres WHERE recruteur_id=? ORDER BY created_at DESC";
        try {
            Connection conn = DatabaseConnection.getConnection();
            if (conn == null) return list;
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, recruteurId);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) list.add(mapOffre(rs));
        } catch (SQLException e) {
            System.out.println("Erreur getByRecruteur: " + e.getMessage());
        }
        return list;
    }

    public List<Offre> search(String keyword) {
        List<Offre> list = new ArrayList<>();
        String sql = "SELECT * FROM offres WHERE titre LIKE ? OR entreprise LIKE ? OR competences_requises LIKE ? ORDER BY created_at DESC";
        try {
            Connection conn = DatabaseConnection.getConnection();
            if (conn == null) return list;
            PreparedStatement stmt = conn.prepareStatement(sql);
            String kw = "%" + keyword + "%";
            stmt.setString(1, kw);
            stmt.setString(2, kw);
            stmt.setString(3, kw);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) list.add(mapOffre(rs));
        } catch (SQLException e) {
            System.out.println("Erreur search offres: " + e.getMessage());
        }
        return list;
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