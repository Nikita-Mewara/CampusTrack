package com.campustrack.exception;

/**
 * ============================================================================
 * MANDATORY CONCEPT B: EXCEPTION HANDLING - CUSTOM EXCEPTION
 * Thrown when an item query by ID fails to find any matching record.
 * ============================================================================
 */
public class ItemNotFoundException extends CampusTrackException {
    private static final long serialVersionUID = 1L;
    private final int missingItemId;

    public ItemNotFoundException(int missingItemId) {
        super("Item with ID #" + missingItemId + " was not found in the campus inventory system.");
        this.missingItemId = missingItemId;
    }

    public ItemNotFoundException(String message) {
        super(message);
        this.missingItemId = -1;
    }

    public int getMissingItemId() {
        return missingItemId;
    }
}
