package com.jobprep.database;

import com.jobprep.models.User;
import java.sql.*;

public class UserDAO {

    public User login(String email, String motDePasse) {
        String sql = "SELECT * FROM users WHERE email = ? AND mot_de_passe = ?";
        try {
            Connection conn = DatabaseConnection.getConnection();
            if (conn == null) return null;
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setString(1, email);
            stmt.setString(2, motDePasse);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) return mapUser(rs);
        } catch (SQLException e) {
            System.out.println("Erreur login: " + e.getMessage());
        }
        return null;
    }

    public boolean register(User user) {
        String sql = "INSERT INTO users (nom, prenom, email, mot_de_passe, formation, role) VALUES (?, ?, ?, ?, ?, ?)";
        try {
            Connection conn = DatabaseConnection.getConnection();
            if (conn == null) return false;
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setString(1, user.getNom());
            stmt.setString(2, user.getPrenom());
            stmt.setString(3, user.getEmail());
            stmt.setString(4, user.getMotDePasse());
            stmt.setString(5, user.getFormation());
            stmt.setString(6, user.getRole());
            stmt.executeUpdate();
            return true;
        } catch (SQLException e) {
            System.out.println("Erreur register: " + e.getMessage());
            return false;
        }
    }

    public boolean updateUser(User user) {
        String sql = "UPDATE users SET nom=?, prenom=?, email=?, mot_de_passe=?, formation=?, titre=?, bio=?, competences=?, photo_path=?, entreprise=? WHERE id=?";
        try {
            Connection conn = DatabaseConnection.getConnection();
            if (conn == null) return false;
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setString(1, user.getNom());
            stmt.setString(2, user.getPrenom());
            stmt.setString(3, user.getEmail());
            stmt.setString(4, user.getMotDePasse());
            stmt.setString(5, user.getFormation());
            stmt.setString(6, user.getTitre());
            stmt.setString(7, user.getBio());
            stmt.setString(8, user.getCompetences());
            stmt.setString(9, user.getPhotoPath());
            stmt.setString(10, user.getEntreprise());
            stmt.setInt(11, user.getId());
            stmt.executeUpdate();
            return true;
        } catch (SQLException e) {
            System.out.println("Erreur updateUser: " + e.getMessage());
            return false;
        }
    }

    public User getById(int id) {
        String sql = "SELECT * FROM users WHERE id = ?";
        try {
            Connection conn = DatabaseConnection.getConnection();
            if (conn == null) return null;
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, id);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) return mapUser(rs);
        } catch (SQLException e) {
            System.out.println("Erreur getById: " + e.getMessage());
        }
        return null;
    }

    private User mapUser(ResultSet rs) throws SQLException {
        User user = new User(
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
        user.setPhotoPath(rs.getString("photo_path"));
        try { user.setRole(rs.getString("role")); } catch (SQLException ignored) {}
        try { user.setEntreprise(rs.getString("entreprise")); } catch (SQLException ignored) {}
        return user;
    }
}
