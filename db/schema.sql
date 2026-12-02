-- ============================================================================
-- CampusTrack: Lost Item and Anti-Theft Management System
-- Database Schema for MySQL
-- Review 1 Design: Users, Items, Matches, Claims, and Audit Logs
-- ============================================================================

CREATE DATABASE IF NOT EXISTS campustrack_db;
USE campustrack_db;

-- 1. USERS TABLE
-- Stores student, security officer, and administrator details
CREATE TABLE IF NOT EXISTS users (
    user_id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(100) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    role VARCHAR(30) NOT NULL, -- 'STUDENT', 'SECURITY', 'ADMIN'
    phone VARCHAR(20),
    department VARCHAR(100),
    registration_id VARCHAR(50), -- Student ID or Employee ID
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 2. ITEMS TABLE
-- Stores both lost and found item records (Hierarchy mapped via item_type)
CREATE TABLE IF NOT EXISTS items (
    item_id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    item_name VARCHAR(150) NOT NULL,
    category VARCHAR(50) NOT NULL, -- 'Electronics', 'ID Cards', 'Wallets', 'Bags', 'Keys', 'Accessories', 'Other'
    description TEXT NOT NULL,
    location VARCHAR(150) NOT NULL, -- e.g., 'SJT 4th Floor', 'Central Library', 'Main Gate'
    date_time VARCHAR(50) NOT NULL,
    item_type VARCHAR(20) NOT NULL, -- 'LOST' or 'FOUND'
    status VARCHAR(30) NOT NULL DEFAULT 'OPEN', -- 'OPEN', 'MATCHED', 'CLAIM_PENDING', 'VERIFIED', 'RETURNED'
    image_path VARCHAR(255),
    
    -- Subclass-specific attributes
    reward_offered DOUBLE DEFAULT 0.0,       -- LostItem specific
    contact_phone VARCHAR(50),              -- LostItem specific
    storage_location VARCHAR(150),          -- FoundItem specific (e.g., 'Security Desk Lockbox A')
    found_by_name VARCHAR(100),             -- FoundItem specific
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
);

-- 3. MATCHES TABLE
-- Stores possible lost-found item matches calculated by MatchingEngine
CREATE TABLE IF NOT EXISTS matches (
    match_id INT AUTO_INCREMENT PRIMARY KEY,
    lost_item_id INT NOT NULL,
    found_item_id INT NOT NULL,
    match_score DOUBLE NOT NULL,            -- Similarity score from 0.0 to 100.0%
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING', -- 'PENDING', 'NOTIFIED', 'CONFIRMED', 'DISMISSED'
    match_timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (lost_item_id) REFERENCES items(item_id) ON DELETE CASCADE,
    FOREIGN KEY (found_item_id) REFERENCES items(item_id) ON DELETE CASCADE
);

-- 4. CLAIMS TABLE
-- Stores ownership claim and verification details
CREATE TABLE IF NOT EXISTS claims (
    claim_id INT AUTO_INCREMENT PRIMARY KEY,
    item_id INT NOT NULL,                   -- The found item being claimed
    user_id INT NOT NULL,                   -- The claimant (student)
    proof_details TEXT NOT NULL,            -- Unique serial number, invoice details, distinctive marks
    proof_photo_path VARCHAR(255),          -- Optional photo evidence of ownership
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING', -- 'PENDING', 'VERIFIED', 'REJECTED'
    verification_notes TEXT,
    verified_by_user_id INT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (item_id) REFERENCES items(item_id) ON DELETE CASCADE,
    FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
);

-- 5. NOTIFICATIONS TABLE
-- Per-user or per-role (STAFF) alerts: matches found, claims submitted/approved/rejected
CREATE TABLE IF NOT EXISTS notifications (
    notification_id INT AUTO_INCREMENT PRIMARY KEY,
    target_user_id INT,             -- set when addressed to one specific user
    target_role VARCHAR(30),        -- set when broadcast to a role, e.g. 'STAFF' (Security + Admin)
    type VARCHAR(30) NOT NULL,      -- 'MATCH', 'CLAIM_SUBMITTED', 'CLAIM_APPROVED', 'CLAIM_REJECTED'
    message TEXT NOT NULL,
    related_item_id INT,
    related_claim_id INT,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 6. AUDIT LOGS TABLE
-- Tracks system activity, status changes, and returns
CREATE TABLE IF NOT EXISTS audit_logs (
    log_id INT AUTO_INCREMENT PRIMARY KEY,
    event_type VARCHAR(50) NOT NULL,
    description TEXT NOT NULL,
    performed_by VARCHAR(100),
    timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
