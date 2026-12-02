package com.jobprep.database;

import com.jobprep.models.Experience;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ExperienceDAO {

    public List<Experience> getByUserId(int userId) {
        List<Experience> list = new ArrayList<>();
        String sql = "SELECT * FROM experiences WHERE user_id = ? ORDER BY id DESC";
        try {
            Connection conn = DatabaseConnection.getConnection();
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, userId);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                list.add(new Experience(
                        rs.getInt("id"),
                        rs.getInt("user_id"),
                        rs.getString("poste"),
                        rs.getString("entreprise"),
                        rs.getString("date_debut"),
                        rs.getString("date_fin"),
                        rs.getString("description")
                ));
            }
        } catch (SQLException e) {
            System.out.println("Erreur getExperiences: " + e.getMessage());
        }
        return list;
    }

    public boolean add(Experience exp) {
        String sql = "INSERT INTO experiences (user_id, poste, entreprise, date_debut, date_fin, description) VALUES (?, ?, ?, ?, ?, ?)";
        try {
            Connection conn = DatabaseConnection.getConnection();
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, exp.getUserId());
            stmt.setString(2, exp.getPoste());
            stmt.setString(3, exp.getEntreprise());
            stmt.setString(4, exp.getDateDebut());
            stmt.setString(5, exp.getDateFin());
            stmt.setString(6, exp.getDescription());
            stmt.executeUpdate();
            return true;
        } catch (SQLException e) {
            System.out.println("Erreur addExperience: " + e.getMessage());
            return false;
        }
    }

    public boolean delete(int id) {
        String sql = "DELETE FROM experiences WHERE id = ?";
        try {
            Connection conn = DatabaseConnection.getConnection();
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, id);
            stmt.executeUpdate();
            return true;
        } catch (SQLException e) {
            System.out.println("Erreur deleteExperience: " + e.getMessage());
            return false;
        }
    }
}