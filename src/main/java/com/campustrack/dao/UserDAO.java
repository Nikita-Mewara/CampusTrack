package com.campustrack.dao;

import com.campustrack.exception.CampusTrackException;
import com.campustrack.model.Admin;
import com.campustrack.model.SecurityOfficer;
import com.campustrack.model.Student;
import com.campustrack.model.User;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * ============================================================================
 * MANDATORY CONCEPT E: JDBC USER DAO WITH PREPAREDSTATEMENT
 * Handles authentication, user retrieval, and role mapping.
 * ============================================================================
 */
public class UserDAO {

    private final DatabaseManager dbManager;

    public UserDAO() {
        this.dbManager = DatabaseManager.getInstance();
    }

    public User authenticate(String email, String password) throws CampusTrackException {
        if (email == null || password == null) return null;

        String sql = "SELECT * FROM users WHERE LOWER(email) = ? AND password = ?";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, email.toLowerCase().trim());
            ps.setString(2, password.trim());

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRowToUser(rs);
                }
            }
            return null; // Invalid credentials

        } catch (SQLException e) {
            throw new CampusTrackException("Database authentication failed: " + e.getMessage(), e);
        }
    }

    public User getUserById(int userId) throws CampusTrackException {
        String sql = "SELECT * FROM users WHERE user_id = ?";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRowToUser(rs);
                }
            }
            return null;

        } catch (SQLException e) {
            throw new CampusTrackException("Error fetching user #" + userId + ": " + e.getMessage(), e);
        }
    }

    public List<User> getAllUsers() throws CampusTrackException {
        List<User> list = new ArrayList<>();
        String sql = "SELECT * FROM users ORDER BY user_id ASC";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                list.add(mapRowToUser(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new CampusTrackException("Error fetching all users: " + e.getMessage(), e);
        }
    }

    public int registerUser(User user) throws CampusTrackException {
        String sql = "INSERT INTO users (name, email, password, role, phone, department, registration_id) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, user.getName());
            ps.setString(2, user.getEmail());
            ps.setString(3, user.getPassword());
            ps.setString(4, user.getRole());
            ps.setString(5, user.getPhone());
            ps.setString(6, user.getDepartment());

            String regId = null;
            if (user instanceof Student s) regId = s.getStudentId();
            else if (user instanceof SecurityOfficer sec) regId = sec.getBadgeNumber();
            else if (user instanceof Admin a) regId = a.getAdminId();
            ps.setString(7, regId);

            ps.executeUpdate();
            try (ResultSet gk = ps.getGeneratedKeys()) {
                if (gk.next()) {
                    int id = gk.getInt(1);
                    user.setUserId(id);
                    return id;
                }
            }
            return -1;
        } catch (SQLException e) {
            throw new CampusTrackException("User registration error: " + e.getMessage(), e);
        }
    }

    private User mapRowToUser(ResultSet rs) throws SQLException {
        int id = rs.getInt("user_id");
        String name = rs.getString("name");
        String email = rs.getString("email");
        String pass = rs.getString("password");
        String role = rs.getString("role");
        String phone = rs.getString("phone");
        String dept = rs.getString("department");
        String regId = rs.getString("registration_id");

        if ("STUDENT".equalsIgnoreCase(role)) {
            return new Student(id, name, email, pass, phone, dept, regId);
        } else if ("SECURITY".equalsIgnoreCase(role)) {
            return new SecurityOfficer(id, name, email, pass, phone, dept, regId);
        } else {
            return new Admin(id, name, email, pass, phone, dept, regId);
        }
    }
}
