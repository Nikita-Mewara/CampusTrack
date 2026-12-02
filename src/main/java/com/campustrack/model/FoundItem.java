package com.campustrack.model;

/**
 * ============================================================================
 * MANDATORY CONCEPT A: OOP IMPLEMENTATION - INHERITANCE & POLYMORPHISM
 * Subclass of Item representing an item recovered and logged by security/finders.
 * ============================================================================
 */
public class FoundItem extends Item {
    private static final long serialVersionUID = 1L;

    // Encapsulation: Subclass-specific fields
    private String storageLocation; // e.g. "Security Desk Locker #4"
    private String foundByName;     // e.g. "Guard Mohan"

    public FoundItem() {
        super();
        setItemType("FOUND");
    }

    public FoundItem(int itemId, int userId, String name, String category, String description,
                     String location, String dateTime, ItemStatus status, String storageLocation, String foundByName) {
        super(itemId, userId, name, category, description, location, dateTime, "FOUND", status);
        this.storageLocation = storageLocation;
        this.foundByName = foundByName;
    }

    public String getStorageLocation() {
        return storageLocation;
    }

    public void setStorageLocation(String storageLocation) {
        this.storageLocation = storageLocation;
    }

    public String getFoundByName() {
        return foundByName;
    }

    public void setFoundByName(String foundByName) {
        this.foundByName = foundByName;
    }

    // MANDATORY CONCEPT A: Polymorphism through Method Overriding
    @Override
    public String displayDetails() {
        StringBuilder sb = new StringBuilder();
        sb.append("=== [FOUND ITEM RECORD] ===\n");
        sb.append("Item ID: ").append(getItemId()).append("\n");
        sb.append("Item Name: ").append(getName()).append("\n");
        sb.append("Category: ").append(getCategory()).append("\n");
        sb.append("Discovered At: ").append(getLocation()).append("\n");
        sb.append("Date & Time Found: ").append(getDateTime()).append("\n");
        sb.append("Description: ").append(getDescription()).append("\n");
        sb.append("Current Status: ").append(getStatus().getDisplayLabel()).append("\n");
        sb.append("Custody/Locker: ").append(storageLocation != null ? storageLocation : "Central Security Vault").append("\n");
        sb.append("Reported By: ").append(foundByName != null ? foundByName : "Campus Personnel").append("\n");
        sb.append("Notice: Please present proof of ownership to claim.\n");
        return sb.toString();
    }
}
