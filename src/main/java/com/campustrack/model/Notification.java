package com.campustrack.model;

/**
 * ============================================================================
 * Represents a single in-app notification: either targeted at one specific
 * user (e.g. "your claim was approved") or broadcast to a role (e.g. "staff,
 * a new claim needs review"). Persisted via NotificationDAO so it survives
 * application restarts.
 * ============================================================================
 */
public class Notification {

    private int notificationId;
    private Integer targetUserId; // null when this is a role broadcast
    private String targetRole;    // e.g. "STAFF" (Security + Admin); null when user-targeted
    private String type;          // MATCH, CLAIM_SUBMITTED, CLAIM_APPROVED, CLAIM_REJECTED
    private String message;
    private Integer relatedItemId;
    private Integer relatedClaimId;
    private String timestamp;
    private boolean read;

    public Notification() {
    }

    public Notification(Integer targetUserId, String targetRole, String type, String message,
                         Integer relatedItemId, Integer relatedClaimId) {
        this.targetUserId = targetUserId;
        this.targetRole = targetRole;
        this.type = type;
        this.message = message;
        this.relatedItemId = relatedItemId;
        this.relatedClaimId = relatedClaimId;
        this.read = false;
    }

    public int getNotificationId() {
        return notificationId;
    }

    public void setNotificationId(int notificationId) {
        this.notificationId = notificationId;
    }

    public Integer getTargetUserId() {
        return targetUserId;
    }

    public void setTargetUserId(Integer targetUserId) {
        this.targetUserId = targetUserId;
    }

    public String getTargetRole() {
        return targetRole;
    }

    public void setTargetRole(String targetRole) {
        this.targetRole = targetRole;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public Integer getRelatedItemId() {
        return relatedItemId;
    }

    public void setRelatedItemId(Integer relatedItemId) {
        this.relatedItemId = relatedItemId;
    }

    public Integer getRelatedClaimId() {
        return relatedClaimId;
    }

    public void setRelatedClaimId(Integer relatedClaimId) {
        this.relatedClaimId = relatedClaimId;
    }

    public String getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(String timestamp) {
        this.timestamp = timestamp;
    }

    public boolean isRead() {
        return read;
    }

    public void setRead(boolean read) {
        this.read = read;
    }
}
