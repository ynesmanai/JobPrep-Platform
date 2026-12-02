package com.jobprep.database;

import com.jobprep.models.Certification;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class CertificationDAO {

    public List<Certification> getByUserId(int userId) {
        List<Certification> list = new ArrayList<>();
        String sql = "SELECT * FROM certifications WHERE user_id = ? ORDER BY id DESC";
        try {
            Connection conn = DatabaseConnection.getConnection();
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, userId);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                list.add(new Certification(
                        rs.getInt("id"),
                        rs.getInt("user_id"),
                        rs.getString("titre"),
                        rs.getString("organisme"),
                        rs.getString("date_obtention"),
                        rs.getString("fichier_path")
                ));
            }
        } catch (SQLException e) {
            System.out.println("Erreur getCertifications: " + e.getMessage());
        }
        return list;
    }

    public boolean add(Certification c) {
        String sql = "INSERT INTO certifications (user_id, titre, organisme, date_obtention, fichier_path) VALUES (?, ?, ?, ?, ?)";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, c.getUserId());
            stmt.setString(2, c.getTitre());
            stmt.setString(3, c.getOrganisme());
            stmt.setString(4, c.getDateObtention());
            stmt.setString(5, c.getFichierPath());

            int rows = stmt.executeUpdate();

            System.out.println("Certification inserted rows = " + rows);

            return rows > 0;

        } catch (SQLException e) {
            System.out.println("❌ ERROR addCertification: " + e.getMessage());
            return false;
        }
    }

    public boolean delete(int id) {
        String sql = "DELETE FROM certifications WHERE id = ?";
        try {
            Connection conn = DatabaseConnection.getConnection();
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, id);
            stmt.executeUpdate();
            return true;
        } catch (SQLException e) {
            System.out.println("Erreur deleteCertification: " + e.getMessage());
            return false;
        }
    }
}