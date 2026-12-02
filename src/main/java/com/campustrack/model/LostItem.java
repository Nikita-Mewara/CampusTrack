package com.campustrack.model;

/**
 * ============================================================================
 * MANDATORY CONCEPT A: OOP IMPLEMENTATION - INHERITANCE & POLYMORPHISM
 * Subclass of Item representing an item reported lost by a student.
 * ============================================================================
 */
public class LostItem extends Item {
    private static final long serialVersionUID = 1L;

    // Encapsulation: Subclass-specific fields
    private double rewardOffered;
    private String contactPhone;

    public LostItem() {
        super();
        setItemType("LOST");
    }

    public LostItem(int itemId, int userId, String name, String category, String description,
                    String location, String dateTime, ItemStatus status, double rewardOffered, String contactPhone) {
        super(itemId, userId, name, category, description, location, dateTime, "LOST", status);
        this.rewardOffered = rewardOffered;
        this.contactPhone = contactPhone;
    }

    public double getRewardOffered() {
        return rewardOffered;
    }

    public void setRewardOffered(double rewardOffered) {
        this.rewardOffered = Math.max(0.0, rewardOffered);
    }

    public String getContactPhone() {
        return contactPhone;
    }

    public void setContactPhone(String contactPhone) {
        this.contactPhone = contactPhone;
    }

    // MANDATORY CONCEPT A: Polymorphism through Method Overriding
    @Override
    public String displayDetails() {
        StringBuilder sb = new StringBuilder();
        sb.append("=== [LOST ITEM REPORT] ===\n");
        sb.append("Item ID: ").append(getItemId()).append("\n");
        sb.append("Item Name: ").append(getName()).append("\n");
        sb.append("Category: ").append(getCategory()).append("\n");
        sb.append("Last Seen At: ").append(getLocation()).append("\n");
        sb.append("Date & Time Lost: ").append(getDateTime()).append("\n");
        sb.append("Description: ").append(getDescription()).append("\n");
        sb.append("Current Status: ").append(getStatus().getDisplayLabel()).append("\n");
        sb.append("Reward Offered: ₹").append(String.format("%.2f", rewardOffered)).append("\n");
        sb.append("Emergency Contact: ").append(contactPhone != null ? contactPhone : "Confidential").append("\n");
        return sb.toString();
    }
}
