package com.campustrack.model;

/**
 * Lifecycle status of an item in CampusTrack.
 */
public enum ItemStatus {
    OPEN("Open / Unresolved"),
    MATCHED("Potential Match Found"),
    CLAIM_PENDING("Claim Under Verification"),
    VERIFIED("Ownership Verified"),
    RETURNED("Returned to Owner");

    private final String displayLabel;

    ItemStatus(String displayLabel) {
        this.displayLabel = displayLabel;
    }

    public String getDisplayLabel() {
        return displayLabel;
    }

    public static ItemStatus fromString(String text) {
        if (text == null) return OPEN;
        for (ItemStatus s : ItemStatus.values()) {
            if (s.name().equalsIgnoreCase(text) || s.displayLabel.equalsIgnoreCase(text)) {
                return s;
            }
        }
        return OPEN;
    }
}
