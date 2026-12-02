package com.jobprep.database;

import com.jobprep.models.CV;
import com.jobprep.models.CVCompetence;
import com.jobprep.models.CVLangue;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class CVDAO {

    // ---- CV ----
    public List<CV> getByUserId(int userId) {
        List<CV> list = new ArrayList<>();
        String sql = "SELECT * FROM cv WHERE user_id = ? ORDER BY updated_at DESC";
        try {
            Connection conn = DatabaseConnection.getConnection();
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, userId);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                list.add(mapCV(rs));
            }
        } catch (SQLException e) {
            System.out.println("Erreur getCV: " + e.getMessage());
        }
        return list;
    }

    public CV getById(int id) {
        String sql = "SELECT * FROM cv WHERE id = ?";
        try {
            Connection conn = DatabaseConnection.getConnection();
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, id);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) return mapCV(rs);
        } catch (SQLException e) {
            System.out.println("Erreur getCVById: " + e.getMessage());
        }
        return null;
    }

    public int add(CV cv) {
        String sql = "INSERT INTO cv (user_id, titre, template, resume_objectif, lien_github, lien_portfolio, lien_linkedin) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try {
            Connection conn = DatabaseConnection.getConnection();
            PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            stmt.setInt(1, cv.getUserId());
            stmt.setString(2, cv.getTitre());
            stmt.setString(3, cv.getTemplate());
            stmt.setString(4, cv.getResumeObjectif());
            stmt.setString(5, cv.getLienGithub());
            stmt.setString(6, cv.getLienPortfolio());
            stmt.setString(7, cv.getLienLinkedin());
            stmt.executeUpdate();
            ResultSet keys = stmt.getGeneratedKeys();
            if (keys.next()) return keys.getInt(1);
        } catch (SQLException e) {
            System.out.println("Erreur addCV: " + e.getMessage());
        }
        return -1;
    }

    public boolean update(CV cv) {
        String sql = "UPDATE cv SET titre=?, template=?, resume_objectif=?, lien_github=?, lien_portfolio=?, lien_linkedin=? WHERE id=?";
        try {
            Connection conn = DatabaseConnection.getConnection();
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setString(1, cv.getTitre());
            stmt.setString(2, cv.getTemplate());
            stmt.setString(3, cv.getResumeObjectif());
            stmt.setString(4, cv.getLienGithub());
            stmt.setString(5, cv.getLienPortfolio());
            stmt.setString(6, cv.getLienLinkedin());
            stmt.setInt(7, cv.getId());
            stmt.executeUpdate();
            return true;
        } catch (SQLException e) {
            System.out.println("Erreur updateCV: " + e.getMessage());
            return false;
        }
    }

    public boolean delete(int id) {
        String sql = "DELETE FROM cv WHERE id = ?";
        try {
            Connection conn = DatabaseConnection.getConnection();
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, id);
            stmt.executeUpdate();
            return true;
        } catch (SQLException e) {
            System.out.println("Erreur deleteCV: " + e.getMessage());
            return false;
        }
    }

    // ---- Compétences CV ----

    public List<CVCompetence> getCompetencesByCvId(int cvId) {
        return getCompetences(cvId);
    }

    public List<CVCompetence> getCompetences(int cvId) {
        List<CVCompetence> list = new ArrayList<>();
        String sql = "SELECT * FROM cv_competences WHERE cv_id = ?";
        try {
            Connection conn = DatabaseConnection.getConnection();
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, cvId);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                list.add(new CVCompetence(
                        rs.getInt("id"), rs.getInt("cv_id"),
                        rs.getString("competence"), rs.getInt("niveau")
                ));
            }
        } catch (SQLException e) {
            System.out.println("Erreur getCompetences: " + e.getMessage());
        }
        return list;
    }

    // FIX : uniquement le dernier CV pour éviter les doublons
    public List<CVCompetence> getCompetencesByUserId(int userId) {
        List<CVCompetence> list = new ArrayList<>();
        String sql = "SELECT cc.* FROM cv_competences cc " +
                "JOIN cv ON cc.cv_id = cv.id " +
                "WHERE cv.user_id = ? " +
                "AND cv.id = (SELECT id FROM cv WHERE user_id = ? ORDER BY id DESC LIMIT 1)";
        try {
            Connection conn = DatabaseConnection.getConnection();
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, userId);
            stmt.setInt(2, userId);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                list.add(new CVCompetence(
                        rs.getInt("id"), rs.getInt("cv_id"),
                        rs.getString("competence"), rs.getInt("niveau")
                ));
            }
        } catch (SQLException e) {
            System.out.println("Erreur getCompetencesByUserId: " + e.getMessage());
        }
        return list;
    }

    public void addCompetence(CVCompetence c) {
        String sql = "INSERT INTO cv_competences (cv_id, competence, niveau) VALUES (?, ?, ?)";
        try {
            Connection conn = DatabaseConnection.getConnection();
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, c.getCvId());
            stmt.setString(2, c.getCompetence());
            stmt.setInt(3, c.getNiveau());
            stmt.executeUpdate();
        } catch (SQLException e) {
            System.out.println("Erreur addCompetence: " + e.getMessage());
        }
    }

    public void deleteCompetencesByCvId(int cvId) {
        try {
            Connection conn = DatabaseConnection.getConnection();
            PreparedStatement stmt = conn.prepareStatement("DELETE FROM cv_competences WHERE cv_id = ?");
            stmt.setInt(1, cvId);
            stmt.executeUpdate();
        } catch (SQLException e) {
            System.out.println("Erreur deleteCompetences: " + e.getMessage());
        }
    }

    // ---- Langues CV ----

    public List<CVLangue> getLanguesByCvId(int cvId) {
        return getLangues(cvId);
    }

    public List<CVLangue> getLangues(int cvId) {
        List<CVLangue> list = new ArrayList<>();
        String sql = "SELECT * FROM cv_langues WHERE cv_id = ?";
        try {
            Connection conn = DatabaseConnection.getConnection();
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, cvId);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                list.add(new CVLangue(
                        rs.getInt("id"), rs.getInt("cv_id"),
                        rs.getString("langue"), rs.getString("niveau")
                ));
            }
        } catch (SQLException e) {
            System.out.println("Erreur getLangues: " + e.getMessage());
        }
        return list;
    }

    public void addLangue(CVLangue l) {
        String sql = "INSERT INTO cv_langues (cv_id, langue, niveau) VALUES (?, ?, ?)";
        try {
            Connection conn = DatabaseConnection.getConnection();
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, l.getCvId());
            stmt.setString(2, l.getLangue());
            stmt.setString(3, l.getNiveau());
            stmt.executeUpdate();
        } catch (SQLException e) {
            System.out.println("Erreur addLangue: " + e.getMessage());
        }
    }

    public void deleteLanguesByCvId(int cvId) {
        try {
            Connection conn = DatabaseConnection.getConnection();
            PreparedStatement stmt = conn.prepareStatement("DELETE FROM cv_langues WHERE cv_id = ?");
            stmt.setInt(1, cvId);
            stmt.executeUpdate();
        } catch (SQLException e) {
            System.out.println("Erreur deleteLangues: " + e.getMessage());
        }
    }

    private CV mapCV(ResultSet rs) throws SQLException {
        return new CV(
                rs.getInt("id"), rs.getInt("user_id"),
                rs.getString("titre"), rs.getString("template"),
                rs.getString("resume_objectif"), rs.getString("lien_github"),
                rs.getString("lien_portfolio"), rs.getString("lien_linkedin")
        );
    }
}