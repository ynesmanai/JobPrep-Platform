package com.jobprep.database;

import com.jobprep.models.Formation;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class FormationDAO {

    public List<Formation> getByUserId(int userId) {
        List<Formation> list = new ArrayList<>();
        String sql = "SELECT * FROM formations WHERE user_id = ? ORDER BY id DESC";
        try {
            Connection conn = DatabaseConnection.getConnection();
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, userId);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                list.add(new Formation(
                        rs.getInt("id"),
                        rs.getInt("user_id"),
                        rs.getString("diplome"),
                        rs.getString("etablissement"),
                        rs.getString("annee_debut"),
                        rs.getString("annee_fin"),
                        rs.getString("description")
                ));
            }
        } catch (SQLException e) {
            System.out.println("Erreur getFormations: " + e.getMessage());
        }
        return list;
    }

    public boolean add(Formation f) {
        String sql = "INSERT INTO formations (user_id, diplome, etablissement, annee_debut, annee_fin, description) VALUES (?, ?, ?, ?, ?, ?)";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, f.getUserId());
            stmt.setString(2, f.getDiplome());
            stmt.setString(3, f.getEtablissement());
            stmt.setString(4, f.getAnneeDebut());
            stmt.setString(5, f.getAnneeFin());
            stmt.setString(6, f.getDescription());

            int rows = stmt.executeUpdate();

            System.out.println("Formation inserted rows = " + rows);

            return rows > 0;

        } catch (SQLException e) {
            System.out.println("❌ ERROR addFormation: " + e.getMessage());
            return false;
        }
    }

    public boolean delete(int id) {
        String sql = "DELETE FROM formations WHERE id = ?";
        try {
            Connection conn = DatabaseConnection.getConnection();
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, id);
            stmt.executeUpdate();
            return true;
        } catch (SQLException e) {
            System.out.println("Erreur deleteFormation: " + e.getMessage());
            return false;
        }
    }
}