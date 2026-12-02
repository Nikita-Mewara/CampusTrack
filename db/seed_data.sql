-- ============================================================================
-- CampusTrack: Sample Seed Data for Testing & Demonstration
-- Campus: VIT University
-- ============================================================================

USE campustrack_db;

-- Insert Users (Students, Security, Admin)
INSERT INTO users (user_id, name, email, password, role, phone, department, registration_id) VALUES
(1, 'Nikita Mewara', 'nikita.mewara2024@vitstudent.ac.in', 'pass123', 'STUDENT', '9876543210', 'Computer Science', '24BBS0103'),
(2, 'Vedika Malhotra', 'vedika.malhotra2024@vitstudent.ac.in', 'pass123', 'STUDENT', '9876543211', 'Data Science', '24BBS0197'),
(3, 'Kasani Sricharan Yadav', 'sricharan.yadav2024@vitstudent.ac.in', 'pass123', 'STUDENT', '9876543212', 'Information Security', '24BBS0162'),
(4, 'Inspector Ramesh Kumar', 'ramesh.security@vit.ac.in', 'sec123', 'SECURITY', '9876543220', 'Campus Security', 'SEC-0881'),
(5, 'Dr. Sunita Sharma', 'sunita.admin@vit.ac.in', 'admin123', 'ADMIN', '9876543230', 'Student Welfare Office', 'ADM-1002');

-- Insert Initial Lost Items reported by students
INSERT INTO items (item_id, user_id, item_name, category, description, location, date_time, item_type, status, reward_offered, contact_phone) VALUES
(1, 1, 'Dell XPS 15 Laptop', 'Electronics', 'Silver Dell XPS laptop with a black carbon fiber palm rest and a GitHub sticker on the lid.', 'SJT Building Lab 402', '2026-10-12 14:30', 'LOST', 'OPEN', 1000.0, '9876543210'),
(2, 2, 'VIT Student ID Card', 'ID Cards', 'Blue lanyard with VIT ID card for Vedika Malhotra reg number 24BBS0197.', 'Central Library 2nd Floor', '2026-10-13 11:15', 'LOST', 'OPEN', 0.0, '9876543211'),
(3, 3, 'Titan Leather Wallet', 'Wallets', 'Brown leather folding wallet containing some cash, metro card, and hostel room key.', 'Foodys Food Court', '2026-10-14 19:45', 'LOST', 'OPEN', 500.0, '9876543212');

-- Insert Initial Found Items registered by security/finders
INSERT INTO items (item_id, user_id, item_name, category, description, location, date_time, item_type, status, storage_location, found_by_name) VALUES
(4, 4, 'Silver Dell Laptop', 'Electronics', 'Silver Dell XPS 15 found on SJT 4th floor corridor near lab 402 with stickers.', 'SJT 4th Floor', '2026-10-12 16:00', 'FOUND', 'OPEN', 'Main Security Post Locker 3', 'Guard Mohan'),
(5, 4, 'Student ID Card with Blue Lanyard', 'ID Cards', 'Student ID card found near central library reading hall.', 'Central Library Desk', '2026-10-13 12:30', 'FOUND', 'OPEN', 'Library Lost & Found Box', 'Librarian Peter'),
(6, 4, 'Key Ring with 3 Keys', 'Keys', 'Set of 3 Yale keys with a red Avengers keychain.', 'TT Building Lawn', '2026-10-14 09:00', 'FOUND', 'OPEN', 'TT Security Room', 'Campus Groundskeeper');

-- Attach bundled mock demo photos (see photos/items/, photos/claims/) so the
-- photo upload/view feature has sample content to show immediately.
UPDATE items SET image_path = 'photos/items/seed_item_1.png' WHERE item_id = 1;
UPDATE items SET image_path = 'photos/items/seed_item_2.png' WHERE item_id = 2;
UPDATE items SET image_path = 'photos/items/seed_item_3.png' WHERE item_id = 3;
UPDATE items SET image_path = 'photos/items/seed_item_4.png' WHERE item_id = 4;
UPDATE items SET image_path = 'photos/items/seed_item_5.png' WHERE item_id = 5;
UPDATE items SET image_path = 'photos/items/seed_item_6.png' WHERE item_id = 6;

-- Sample claim with a proof photo, demonstrating Claim Verification end-to-end
INSERT INTO claims (item_id, user_id, proof_details, proof_photo_path, status) VALUES
(4, 1, 'Purchase invoice DLX-98217-SJT, laptop has a GitHub sticker on the lid and a small scratch near the trackpad.', 'photos/claims/seed_claim_1.png', 'PENDING');
UPDATE items SET status = 'CLAIM_PENDING' WHERE item_id = 4;

-- Matching staff notification for the sample claim above, so Notifications has sample content too
INSERT INTO notifications (target_user_id, target_role, type, message, related_item_id, related_claim_id) VALUES
(NULL, 'STAFF', 'CLAIM_SUBMITTED', 'New ownership claim #1 submitted for item #4 - awaiting verification.', 4, 1);
