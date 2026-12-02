package com.campustrack.dao;

import com.campustrack.exception.CampusTrackException;
import com.campustrack.model.Notification;
import com.campustrack.model.User;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/**
 * ============================================================================
 * Data Access Object for Notifications. Persisting these to the database
 * (rather than holding them only in memory) means a user's alerts survive
 * application restarts, which an in-memory list cannot do.
 * ============================================================================
 */
public class NotificationDAO {

    public static final String ROLE_STAFF = "STAFF";

    private final DatabaseManager dbManager;

    public NotificationDAO() {
        this.dbManager = DatabaseManager.getInstance();
    }

    public int insert(Notification n) throws CampusTrackException {
        String sql = "INSERT INTO notifications (target_user_id, target_role, type, message, related_item_id, related_claim_id) " +
                     "VALUES (?, ?, ?, ?, ?, ?)";

        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            if (n.getTargetUserId() != null) {
                ps.setInt(1, n.getTargetUserId());
            } else {
                ps.setNull(1, Types.INTEGER);
            }
            ps.setString(2, n.getTargetRole());
            ps.setString(3, n.getType());
            ps.setString(4, n.getMessage());
            if (n.getRelatedItemId() != null) {
                ps.setInt(5, n.getRelatedItemId());
            } else {
                ps.setNull(5, Types.INTEGER);
            }
            if (n.getRelatedClaimId() != null) {
                ps.setInt(6, n.getRelatedClaimId());
            } else {
                ps.setNull(6, Types.INTEGER);
            }

            ps.executeUpdate();
            try (ResultSet gk = ps.getGeneratedKeys()) {
                if (gk.next()) {
                    int id = gk.getInt(1);
                    n.setNotificationId(id);
                    return id;
                }
            }
            return -1;

        } catch (SQLException e) {
            throw new CampusTrackException("Error saving notification: " + e.getMessage(), e);
        }
    }

    /** Notifications addressed directly to this user, or broadcast to their role (staff), newest first. */
    public List<Notification> getNotificationsFor(User user) throws CampusTrackException {
        boolean isStaff = "SECURITY".equalsIgnoreCase(user.getRole()) || "ADMIN".equalsIgnoreCase(user.getRole());
        String sql = isStaff
                ? "SELECT * FROM notifications WHERE target_user_id = ? OR target_role = ? ORDER BY notification_id DESC"
                : "SELECT * FROM notifications WHERE target_user_id = ? ORDER BY notification_id DESC";

        List<Notification> list = new ArrayList<>();
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, user.getUserId());
            if (isStaff) {
                ps.setString(2, ROLE_STAFF);
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;

        } catch (SQLException e) {
            throw new CampusTrackException("Error loading notifications: " + e.getMessage(), e);
        }
    }

    public void markAsRead(int notificationId) throws CampusTrackException {
        String sql = "UPDATE notifications SET is_read = TRUE WHERE notification_id = ?";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, notificationId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new CampusTrackException("Error marking notification as read: " + e.getMessage(), e);
        }
    }

    public void markAllAsReadFor(User user) throws CampusTrackException {
        boolean isStaff = "SECURITY".equalsIgnoreCase(user.getRole()) || "ADMIN".equalsIgnoreCase(user.getRole());
        String sql = isStaff
                ? "UPDATE notifications SET is_read = TRUE WHERE target_user_id = ? OR target_role = ?"
                : "UPDATE notifications SET is_read = TRUE WHERE target_user_id = ?";

        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, user.getUserId());
            if (isStaff) {
                ps.setString(2, ROLE_STAFF);
            }
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new CampusTrackException("Error marking notifications as read: " + e.getMessage(), e);
        }
    }

    private Notification mapRow(ResultSet rs) throws SQLException {
        Notification n = new Notification();
        n.setNotificationId(rs.getInt("notification_id"));
        int targetUserId = rs.getInt("target_user_id");
        n.setTargetUserId(rs.wasNull() ? null : targetUserId);
        n.setTargetRole(rs.getString("target_role"));
        n.setType(rs.getString("type"));
        n.setMessage(rs.getString("message"));
        int relatedItemId = rs.getInt("related_item_id");
        n.setRelatedItemId(rs.wasNull() ? null : relatedItemId);
        int relatedClaimId = rs.getInt("related_claim_id");
        n.setRelatedClaimId(rs.wasNull() ? null : relatedClaimId);
        n.setRead(rs.getBoolean("is_read"));
        n.setTimestamp(rs.getString("created_at"));
        return n;
    }
}
