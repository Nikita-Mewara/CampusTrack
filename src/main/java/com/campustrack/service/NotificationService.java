package com.campustrack.service;

import com.campustrack.dao.NotificationDAO;
import com.campustrack.exception.CampusTrackException;
import com.campustrack.model.Notification;
import com.campustrack.model.User;

import java.util.Collections;
import java.util.List;

/**
 * ============================================================================
 * NotificationService handles alerting students and security/admin staff
 * about match discoveries and claim lifecycle events, and lets the UI query
 * "what's waiting for this user right now" so it can be surfaced directly.
 *
 * Backed by NotificationDAO (persisted to the database) rather than an
 * in-memory list, so notifications survive application restarts.
 * ============================================================================
 */
public class NotificationService {

    public static final String ROLE_STAFF = NotificationDAO.ROLE_STAFF;

    private static final NotificationDAO notificationDAO = new NotificationDAO();

    /** Notifies one specific user (e.g. the student whose claim was just approved). */
    public static void notifyUser(int userId, String type, String message, Integer relatedItemId, Integer relatedClaimId) {
        try {
            notificationDAO.insert(new Notification(userId, null, type, message, relatedItemId, relatedClaimId));
            System.out.println("[NotificationService] -> User #" + userId + ": " + message);
        } catch (CampusTrackException e) {
            System.err.println("[NotificationService] Failed to save notification: " + e.getMessage());
        }
    }

    /** Broadcasts to every Security/Admin staff member (e.g. a new claim needs review). */
    public static void notifyStaff(String type, String message, Integer relatedItemId, Integer relatedClaimId) {
        try {
            notificationDAO.insert(new Notification(null, ROLE_STAFF, type, message, relatedItemId, relatedClaimId));
            System.out.println("[NotificationService] -> Staff: " + message);
        } catch (CampusTrackException e) {
            System.err.println("[NotificationService] Failed to save notification: " + e.getMessage());
        }
    }

    /** Returns notifications addressed to this user directly, or to their role if staff, newest first. */
    public static List<Notification> getNotificationsFor(User user) {
        try {
            return notificationDAO.getNotificationsFor(user);
        } catch (CampusTrackException e) {
            System.err.println("[NotificationService] Failed to load notifications: " + e.getMessage());
            return Collections.emptyList();
        }
    }

    public static long getUnreadCountFor(User user) {
        return getNotificationsFor(user).stream().filter(n -> !n.isRead()).count();
    }

    public static void markAsRead(int notificationId) {
        try {
            notificationDAO.markAsRead(notificationId);
        } catch (CampusTrackException e) {
            System.err.println("[NotificationService] Failed to mark notification as read: " + e.getMessage());
        }
    }

    public static void markAllAsReadFor(User user) {
        try {
            notificationDAO.markAllAsReadFor(user);
        } catch (CampusTrackException e) {
            System.err.println("[NotificationService] Failed to mark notifications as read: " + e.getMessage());
        }
    }
}
