package com.campustrack.model;

/**
 * ============================================================================
 * MANDATORY CONCEPT A: OOP IMPLEMENTATION - INHERITANCE & POLYMORPHISM
 * Subclass of User representing Campus Administrator / Student Welfare Office.
 * ============================================================================
 */
public class Admin extends User {
    private static final long serialVersionUID = 1L;

    private String adminId; // e.g., ADM-1002

    public Admin() {
        super();
        setRole("ADMIN");
    }

    public Admin(int userId, String name, String email, String password, String phone, String department, String adminId) {
        super(userId, name, email, password, "ADMIN", phone, department);
        this.adminId = adminId;
    }

    public String getAdminId() {
        return adminId;
    }

    public void setAdminId(String adminId) {
        this.adminId = adminId;
    }

    // Polymorphism: Method Overriding from User
    @Override
    public String getRoleIdentifier() {
        return "Admin Staff ID: " + (adminId != null ? adminId : "N/A");
    }

    @Override
    public String getPermissionsSummary() {
        return "Full administrative access: User management, data export/backup, audit logging, and oversight.";
    }
}
