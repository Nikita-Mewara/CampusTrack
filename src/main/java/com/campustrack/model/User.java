package com.campustrack.model;

import java.io.Serializable;

/**
 * ============================================================================
 * MANDATORY CONCEPT A: OOP IMPLEMENTATION - ABSTRACTION & ENCAPSULATION
 * Base abstract class representing any registered user in CampusTrack.
 * Implements Serializable for Concept C (File Handling & Serialization).
 * ============================================================================
 */
public abstract class User implements Serializable {
    private static final long serialVersionUID = 1L;

    // Encapsulation: Private member variables
    private int userId;
    private String name;
    private String email;
    private String password;
    private String role;
    private String phone;
    private String department;

    // Default Constructor
    public User() {}

    // Parameterized Constructor
    public User(int userId, String name, String email, String password, String role, String phone, String department) {
        this.userId = userId;
        this.name = name;
        this.email = email;
        this.password = password;
        this.role = role;
        this.phone = phone;
        this.department = department;
    }

    // Abstraction: Abstract methods to be implemented differently by subclasses (Polymorphism)
    public abstract String getRoleIdentifier();
    public abstract String getPermissionsSummary();

    // Encapsulation: Getters and Setters with validation
    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("User name cannot be null or empty.");
        }
        this.name = name.trim();
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        if (email == null || !email.contains("@")) {
            throw new IllegalArgumentException("A valid email address is required.");
        }
        this.email = email.trim();
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    @Override
    public String toString() {
        return String.format("[%s] %s (%s)", role, name, email);
    }
}
