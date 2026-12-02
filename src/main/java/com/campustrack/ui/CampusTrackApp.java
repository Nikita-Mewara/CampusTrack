package com.campustrack.ui;

import com.campustrack.dao.DatabaseManager;
import com.campustrack.dao.UserDAO;
import com.campustrack.model.Student;
import com.campustrack.model.User;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.File;

/**
 * ============================================================================
 * MANDATORY CONCEPT E: JAVAFX APPLICATION LAUNCHER
 * Main JavaFX entry point for the CampusTrack Desktop Application.
 * ============================================================================
 */
public class CampusTrackApp extends Application {

    @Override
    public void start(Stage primaryStage) {
        try {
            // Ensure Database schema is initialized
            DatabaseManager.getInstance().getConnection();

            // Default student user for immediate startup
            UserDAO userDAO = new UserDAO();
            User initialUser = userDAO.getUserById(1);
            if (initialUser == null) {
                initialUser = new Student(1, "Nikita Mewara", "nikita.mewara2024@vitstudent.ac.in",
                        "pass123", "9876543210", "Computer Science", "24BBS0103");
            }

            DashboardPane root = new DashboardPane(primaryStage, initialUser);
            Scene scene = new Scene(root, 1100, 700);

            // Load styling stylesheet
            File cssFile = new File("resources/styles.css");
            if (cssFile.exists()) {
                scene.getStylesheets().add(cssFile.toURI().toURL().toExternalForm());
            }

            primaryStage.setTitle("CampusTrack: Lost Item and Anti-Theft Management System");
            primaryStage.setScene(scene);
            primaryStage.setMinWidth(900);
            primaryStage.setMinHeight(600);
            primaryStage.show();

        } catch (Exception e) {
            e.printStackTrace();
            System.err.println("Fatal error starting CampusTrackApp: " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
