package com.campustrack.exception;

/**
 * ============================================================================
 * MANDATORY CONCEPT B: EXCEPTION HANDLING - CUSTOM EXCEPTION
 * Thrown to prevent anti-theft abuse when a user attempts to submit multiple
 * active claims for the exact same found item.
 * ============================================================================
 */
public class DuplicateClaimException extends CampusTrackException {
    private static final long serialVersionUID = 1L;
    private final int itemId;
    private final int userId;

    public DuplicateClaimException(int itemId, int userId) {
        super(String.format("User #%d already has an active pending claim on item #%d. Duplicate claims are prohibited.", userId, itemId));
        this.itemId = itemId;
        this.userId = userId;
    }

    public int getItemId() {
        return itemId;
    }

    public int getUserId() {
        return userId;
    }
}
