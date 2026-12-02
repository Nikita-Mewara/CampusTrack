package com.campustrack.model;

/**
 * ============================================================================
 * MANDATORY CONCEPT A: OOP IMPLEMENTATION - INHERITANCE & POLYMORPHISM
 * Subclass of User representing a Campus Student.
 * ============================================================================
 */
public class Student extends User {
    private static final long serialVersionUID = 1L;

    private String studentId; // e.g., 24BBS0103

    public Student() {
        super();
        setRole("STUDENT");
    }

    public Student(int userId, String name, String email, String password, String phone, String department, String studentId) {
        super(userId, name, email, password, "STUDENT", phone, department);
        this.studentId = studentId;
    }

    public String getStudentId() {
        return studentId;
    }

    public void setStudentId(String studentId) {
        this.studentId = studentId;
    }

    // Polymorphism: Method Overriding from User
    @Override
    public String getRoleIdentifier() {
        return "Student Reg No: " + (studentId != null ? studentId : "N/A");
    }

    @Override
    public String getPermissionsSummary() {
        return "Can report lost items, view public found items, and submit ownership claims.";
    }
}
