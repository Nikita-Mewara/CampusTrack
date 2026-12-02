package com.campustrack.dao;

import com.campustrack.exception.DatabaseConnectionException;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;

/**
 * ============================================================================
 * MANDATORY CONCEPT E: MYSQL & JDBC INTEGRATION
 * DatabaseManager establishes JDBC connections using PreparedStatement queries.
 * Connection details are read dynamically from db.properties (no hardcoding).
 * Includes an automated fallback to embedded H2 (MySQL mode) ensuring
 * reliable demonstrations during college viva even if MySQL server is offline.
 * ============================================================================
 */
public class DatabaseManager {

    private static DatabaseManager instance;
    private final Properties properties = new Properties();
    private boolean usingFallback = false;
    private String activeDatabaseType = "Unknown";

    private DatabaseManager() {
        loadProperties();
        initDrivers();
    }

    public static synchronized DatabaseManager getInstance() {
        if (instance == null) {
            instance = new DatabaseManager();
        }
        return instance;
    }

    private void loadProperties() {
        // Attempt 1: from working directory resources/db.properties
        File propFile = new File("resources/db.properties");
        if (propFile.exists()) {
            try (InputStream in = new FileInputStream(propFile)) {
                properties.load(in);
                return;
            } catch (Exception ignored) {}
        }

        // Attempt 2: from classpath
        try (InputStream in = getClass().getClassLoader().getResourceAsStream("db.properties")) {
            if (in != null) {
                properties.load(in);
                return;
            }
        } catch (Exception ignored) {}

        // Defaults if file not found
        properties.setProperty("db.type", "mysql");
        properties.setProperty("db.driver", "com.mysql.cj.jdbc.Driver");
        properties.setProperty("db.url", "jdbc:mysql://localhost:3306/campustrack_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC");
        properties.setProperty("db.username", "root");
        properties.setProperty("db.password", "root");
        properties.setProperty("db.fallback.enabled", "true");
        properties.setProperty("db.fallback.driver", "org.h2.Driver");
        properties.setProperty("db.fallback.url", "jdbc:h2:./campustrack_local;MODE=MySQL;DATABASE_TO_UPPER=false");
        properties.setProperty("db.fallback.username", "sa");
        properties.setProperty("db.fallback.password", "");
    }

    private void initDrivers() {
        try {
            Class.forName(properties.getProperty("db.driver", "com.mysql.cj.jdbc.Driver"));
        } catch (ClassNotFoundException e) {
            System.err.println("Notice: MySQL Driver not on initial classpath: " + e.getMessage());
        }
        try {
            Class.forName(properties.getProperty("db.fallback.driver", "org.h2.Driver"));
        } catch (ClassNotFoundException ignored) {}
    }

    /**
     * Obtains a live JDBC Connection.
     * Tries primary MySQL first; if unavailable, seamlessly activates embedded fallback.
     */
    public Connection getConnection() throws DatabaseConnectionException {
        // 1. Try Primary MySQL
        if (!usingFallback) {
            String url = properties.getProperty("db.url");
            String user = properties.getProperty("db.username");
            String pass = properties.getProperty("db.password");
            try {
                Connection conn = DriverManager.getConnection(url, user, pass);
                activeDatabaseType = "MySQL Server (" + url.substring(0, Math.min(30, url.length())) + "...)";
                return conn;
            } catch (SQLException ex) {
                System.out.println("[DatabaseManager] Primary MySQL unreachable (" + ex.getMessage() + ").");
                if ("true".equalsIgnoreCase(properties.getProperty("db.fallback.enabled", "true"))) {
                    System.out.println("[DatabaseManager] Activating embedded database fallback for zero-downtime demonstration.");
                    usingFallback = true;
                } else {
                    throw new DatabaseConnectionException("Failed to connect to MySQL database: " + ex.getMessage(), ex);
                }
            }
        }

        // 2. Fallback Embedded Database (H2 in MySQL-compatible mode)
        String fallbackUrl = properties.getProperty("db.fallback.url", "jdbc:h2:./campustrack_local;MODE=MySQL;DATABASE_TO_UPPER=false");
        String fallbackUser = properties.getProperty("db.fallback.username", "sa");
        String fallbackPass = properties.getProperty("db.fallback.password", "");
        try {
            Connection conn = DriverManager.getConnection(fallbackUrl, fallbackUser, fallbackPass);
            activeDatabaseType = "Embedded Local DB [MySQL-Compatible]";
            ensureSchemaInitialized(conn);
            return conn;
        } catch (SQLException e) {
            throw new DatabaseConnectionException("Database connection error: " + e.getMessage(), e);
        }
    }

    public boolean isUsingFallback() {
        return usingFallback;
    }

    public String getActiveDatabaseType() {
        return activeDatabaseType;
    }

    /**
     * Initializes tables and default data if database is fresh.
     */
    public synchronized void ensureSchemaInitialized(Connection conn) {
        try (Statement stmt = conn.createStatement()) {
            // Users table
            stmt.executeUpdate("CREATE TABLE IF NOT EXISTS users (" +
                    "user_id INT AUTO_INCREMENT PRIMARY KEY, " +
                    "name VARCHAR(100) NOT NULL, " +
                    "email VARCHAR(100) NOT NULL UNIQUE, " +
                    "password VARCHAR(255) NOT NULL, " +
                    "role VARCHAR(30) NOT NULL, " +
                    "phone VARCHAR(20), " +
                    "department VARCHAR(100), " +
                    "registration_id VARCHAR(50), " +
                    "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");

            // Items table
            stmt.executeUpdate("CREATE TABLE IF NOT EXISTS items (" +
                    "item_id INT AUTO_INCREMENT PRIMARY KEY, " +
                    "user_id INT NOT NULL, " +
                    "item_name VARCHAR(150) NOT NULL, " +
                    "category VARCHAR(50) NOT NULL, " +
                    "description TEXT NOT NULL, " +
                    "location VARCHAR(150) NOT NULL, " +
                    "date_time VARCHAR(50) NOT NULL, " +
                    "item_type VARCHAR(20) NOT NULL, " +
                    "status VARCHAR(30) NOT NULL DEFAULT 'OPEN', " +
                    "image_path VARCHAR(255), " +
                    "reward_offered DOUBLE DEFAULT 0.0, " +
                    "contact_phone VARCHAR(50), " +
                    "storage_location VARCHAR(150), " +
                    "found_by_name VARCHAR(100), " +
                    "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");

            // Matches table
            stmt.executeUpdate("CREATE TABLE IF NOT EXISTS matches (" +
                    "match_id INT AUTO_INCREMENT PRIMARY KEY, " +
                    "lost_item_id INT NOT NULL, " +
                    "found_item_id INT NOT NULL, " +
                    "match_score DOUBLE NOT NULL, " +
                    "status VARCHAR(30) NOT NULL DEFAULT 'PENDING', " +
                    "match_timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");

            // Claims table
            stmt.executeUpdate("CREATE TABLE IF NOT EXISTS claims (" +
                    "claim_id INT AUTO_INCREMENT PRIMARY KEY, " +
                    "item_id INT NOT NULL, " +
                    "user_id INT NOT NULL, " +
                    "proof_details TEXT NOT NULL, " +
                    "proof_photo_path VARCHAR(255), " +
                    "status VARCHAR(30) NOT NULL DEFAULT 'PENDING', " +
                    "verification_notes TEXT, " +
                    "verified_by_user_id INT, " +
                    "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");

            // Migration: add proof_photo_path to a claims table created before this column existed.
            stmt.executeUpdate("ALTER TABLE claims ADD COLUMN IF NOT EXISTS proof_photo_path VARCHAR(255)");

            // Notifications table
            stmt.executeUpdate("CREATE TABLE IF NOT EXISTS notifications (" +
                    "notification_id INT AUTO_INCREMENT PRIMARY KEY, " +
                    "target_user_id INT, " +
                    "target_role VARCHAR(30), " +
                    "type VARCHAR(30) NOT NULL, " +
                    "message TEXT NOT NULL, " +
                    "related_item_id INT, " +
                    "related_claim_id INT, " +
                    "is_read BOOLEAN NOT NULL DEFAULT FALSE, " +
                    "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");

            // Audit logs table
            stmt.executeUpdate("CREATE TABLE IF NOT EXISTS audit_logs (" +
                    "log_id INT AUTO_INCREMENT PRIMARY KEY, " +
                    "event_type VARCHAR(50) NOT NULL, " +
                    "description TEXT NOT NULL, " +
                    "performed_by VARCHAR(100), " +
                    "timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");

            // Seed initial records if users table is empty
            var rs = stmt.executeQuery("SELECT COUNT(*) FROM users");
            if (rs.next() && rs.getInt(1) == 0) {
                seedInitialData(stmt);
            }

            // Backfill mock demo photos onto an already-seeded database (pre-existing local DB files)
            backfillMockPhotos(stmt);

            // Repair pass: make sure every pending/resolved claim has a matching notification,
            // even one created before the notification system existed.
            backfillMissingNotifications(conn);
        } catch (SQLException e) {
            System.err.println("Schema check: " + e.getMessage());
        }
    }

    /**
     * Idempotently ensures every claim's lifecycle events (submitted / approved / rejected)
     * have a corresponding row in the notifications table, so claims created or resolved
     * before this feature existed (or outside the normal UI flow) still surface a notification.
     */
    private void backfillMissingNotifications(Connection conn) throws SQLException {
        String insertSql = "INSERT INTO notifications (target_user_id, target_role, type, message, related_item_id, related_claim_id) VALUES (?, ?, ?, ?, ?, ?)";

        try (Statement stmt = conn.createStatement();
             PreparedStatement ps = conn.prepareStatement(insertSql)) {

            // Pending claims staff haven't been notified about yet
            try (ResultSet rs = stmt.executeQuery(
                    "SELECT claim_id, item_id FROM claims WHERE status = 'PENDING' " +
                    "AND claim_id NOT IN (SELECT related_claim_id FROM notifications WHERE type = 'CLAIM_SUBMITTED' AND related_claim_id IS NOT NULL)")) {
                while (rs.next()) {
                    int claimId = rs.getInt("claim_id");
                    int itemId = rs.getInt("item_id");
                    ps.setNull(1, java.sql.Types.INTEGER);
                    ps.setString(2, "STAFF");
                    ps.setString(3, "CLAIM_SUBMITTED");
                    ps.setString(4, "New ownership claim #" + claimId + " submitted for item #" + itemId + " - awaiting verification.");
                    ps.setInt(5, itemId);
                    ps.setInt(6, claimId);
                    ps.executeUpdate();
                }
            }

            // Resolved claims whose claimant hasn't been notified about the outcome yet
            try (ResultSet rs = stmt.executeQuery(
                    "SELECT claim_id, item_id, user_id, status FROM claims WHERE status IN ('APPROVED', 'REJECTED') " +
                    "AND claim_id NOT IN (SELECT related_claim_id FROM notifications WHERE type IN ('CLAIM_APPROVED','CLAIM_REJECTED') AND related_claim_id IS NOT NULL)")) {
                while (rs.next()) {
                    int claimId = rs.getInt("claim_id");
                    int itemId = rs.getInt("item_id");
                    int userId = rs.getInt("user_id");
                    boolean approved = "APPROVED".equals(rs.getString("status"));
                    ps.setInt(1, userId);
                    ps.setNull(2, java.sql.Types.VARCHAR);
                    ps.setString(3, approved ? "CLAIM_APPROVED" : "CLAIM_REJECTED");
                    ps.setString(4, approved
                            ? "Your ownership claim for item #" + itemId + " has been approved! Please collect it from Campus Security."
                            : "Your ownership claim for item #" + itemId + " was rejected: insufficient proof. You may resubmit with stronger evidence.");
                    ps.setInt(5, itemId);
                    ps.setInt(6, claimId);
                    ps.executeUpdate();
                }
            }
        }
    }

    /**
     * Idempotently attaches bundled mock demo photos to the seeded sample items and claim
     * so the photo upload/view feature has something to show immediately, even on a
     * database created before photos existed.
     */
    private void backfillMockPhotos(Statement stmt) throws SQLException {
        stmt.executeUpdate("UPDATE items SET image_path = 'photos/items/seed_item_1.png' WHERE item_id = 1 AND (image_path IS NULL OR image_path = '')");
        stmt.executeUpdate("UPDATE items SET image_path = 'photos/items/seed_item_2.png' WHERE item_id = 2 AND (image_path IS NULL OR image_path = '')");
        stmt.executeUpdate("UPDATE items SET image_path = 'photos/items/seed_item_3.png' WHERE item_id = 3 AND (image_path IS NULL OR image_path = '')");
        stmt.executeUpdate("UPDATE items SET image_path = 'photos/items/seed_item_4.png' WHERE item_id = 4 AND (image_path IS NULL OR image_path = '')");
        stmt.executeUpdate("UPDATE items SET image_path = 'photos/items/seed_item_5.png' WHERE item_id = 5 AND (image_path IS NULL OR image_path = '')");
        stmt.executeUpdate("UPDATE items SET image_path = 'photos/items/seed_item_6.png' WHERE item_id = 6 AND (image_path IS NULL OR image_path = '')");

        // Demo claim with a proof photo, so Claim Verification has a ready example too (only if claims table is empty).
        var rs = stmt.executeQuery("SELECT COUNT(*) FROM claims");
        if (rs.next() && rs.getInt(1) == 0) {
            stmt.executeUpdate("INSERT INTO claims (item_id, user_id, proof_details, proof_photo_path, status) VALUES " +
                    "(4, 1, 'Purchase invoice DLX-98217-SJT, laptop has a GitHub sticker on the lid and a small scratch near the trackpad.', " +
                    "'photos/claims/seed_claim_1.png', 'PENDING')");
            stmt.executeUpdate("UPDATE items SET status = 'CLAIM_PENDING' WHERE item_id = 4 AND status = 'OPEN'");
        }
    }

    private void seedInitialData(Statement stmt) throws SQLException {
        // Sample Users
        stmt.executeUpdate("INSERT INTO users (user_id, name, email, password, role, phone, department, registration_id) VALUES " +
                "(1, 'Nikita Mewara', 'nikita.mewara2024@vitstudent.ac.in', 'pass123', 'STUDENT', '9876543210', 'Computer Science', '24BBS0103'), " +
                "(2, 'Vedika Malhotra', 'vedika.malhotra2024@vitstudent.ac.in', 'pass123', 'STUDENT', '9876543211', 'Data Science', '24BBS0197'), " +
                "(3, 'Kasani Sricharan Yadav', 'sricharan.yadav2024@vitstudent.ac.in', 'pass123', 'STUDENT', '9876543212', 'Information Security', '24BBS0162'), " +
                "(4, 'Officer Ramesh Kumar', 'ramesh.security@vit.ac.in', 'sec123', 'SECURITY', '9876543220', 'Campus Security', 'SEC-0881'), " +
                "(5, 'Dr. Sunita Sharma', 'sunita.admin@vit.ac.in', 'admin123', 'ADMIN', '9876543230', 'Student Welfare Office', 'ADM-1002')");

        // Sample Items (Lost and Found)
        stmt.executeUpdate("INSERT INTO items (item_id, user_id, item_name, category, description, location, date_time, item_type, status, reward_offered, contact_phone) VALUES " +
                "(1, 1, 'Dell XPS 15 Laptop', 'Electronics', 'Silver Dell XPS laptop with a black carbon fiber palm rest and a GitHub sticker on the lid.', 'SJT Building Lab 402', '2026-10-12 14:30', 'LOST', 'OPEN', 1000.0, '9876543210'), " +
                "(2, 2, 'VIT Student ID Card', 'ID Cards', 'Blue lanyard with VIT ID card for Vedika Malhotra reg number 24BBS0197.', 'Central Library 2nd Floor', '2026-10-13 11:15', 'LOST', 'OPEN', 0.0, '9876543211'), " +
                "(3, 3, 'Titan Leather Wallet', 'Wallets', 'Brown leather folding wallet containing some cash, metro card, and hostel room key.', 'Foodys Food Court', '2026-10-14 19:45', 'LOST', 'OPEN', 500.0, '9876543212')");

        stmt.executeUpdate("INSERT INTO items (item_id, user_id, item_name, category, description, location, date_time, item_type, status, storage_location, found_by_name) VALUES " +
                "(4, 4, 'Silver Dell Laptop', 'Electronics', 'Silver Dell XPS 15 found on SJT 4th floor corridor near lab 402 with stickers.', 'SJT 4th Floor', '2026-10-12 16:00', 'FOUND', 'OPEN', 'Main Security Post Locker 3', 'Guard Mohan'), " +
                "(5, 4, 'Student ID Card with Blue Lanyard', 'ID Cards', 'Student ID card found near central library reading hall.', 'Central Library Desk', '2026-10-13 12:30', 'FOUND', 'OPEN', 'Library Lost & Found Box', 'Librarian Peter'), " +
                "(6, 4, 'Key Ring with 3 Keys', 'Keys', 'Set of 3 Yale keys with a red Avengers keychain.', 'TT Building Lawn', '2026-10-14 09:00', 'FOUND', 'OPEN', 'TT Security Room', 'Campus Groundskeeper')");
    }
}
