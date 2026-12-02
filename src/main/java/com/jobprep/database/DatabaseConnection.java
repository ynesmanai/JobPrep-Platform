package com.jobprep.database;

import com.jobprep.config.AppConfig;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DatabaseConnection {

    private static final String URL = AppConfig.get(
            "DB_URL",
            "jdbc:mysql://localhost:3306/jobprep_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
    );
    private static final String DB_USER = AppConfig.get("DB_USER", "root");
    private static final String DB_PASS = AppConfig.get("DB_PASS", "");

    private static Connection connection = null;

    public static synchronized Connection getConnection() {
        try {
            if (connection == null || connection.isClosed() || !connection.isValid(2)) {
                connection = DriverManager.getConnection(URL, DB_USER, DB_PASS);
                System.out.println("Connexion MySQL reussie !");
            }
        } catch (SQLException e) {
            System.out.println("Erreur connexion : " + e.getMessage());
            connection = null;
        }
        return connection;
    }

    public static synchronized void closeConnection() {
        if (connection != null) {
            try {
                connection.close();
            } catch (SQLException e) {
                System.out.println("Erreur fermeture : " + e.getMessage());
            } finally {
                connection = null;
            }
        }
    }
}