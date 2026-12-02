package com.campustrack.model;

/**
 * ============================================================================
 * MANDATORY CONCEPT A: OOP IMPLEMENTATION - INHERITANCE & POLYMORPHISM
 * Subclass of User representing Campus Security Personnel.
 * ============================================================================
 */
public class SecurityOfficer extends User {
    private static final long serialVersionUID = 1L;

    private String badgeNumber; // e.g., SEC-0881

    public SecurityOfficer() {
        super();
        setRole("SECURITY");
    }

    public SecurityOfficer(int userId, String name, String email, String password, String phone, String department, String badgeNumber) {
        super(userId, name, email, password, "SECURITY", phone, department);
        this.badgeNumber = badgeNumber;
    }

    public String getBadgeNumber() {
        return badgeNumber;
    }

    public void setBadgeNumber(String badgeNumber) {
        this.badgeNumber = badgeNumber;
    }

    // Polymorphism: Method Overriding from User
    @Override
    public String getRoleIdentifier() {
        return "Security Badge No: " + (badgeNumber != null ? badgeNumber : "N/A");
    }

    @Override
    public String getPermissionsSummary() {
        return "Can register found items, run similarity matching, verify claims, and mark items returned.";
    }
}
