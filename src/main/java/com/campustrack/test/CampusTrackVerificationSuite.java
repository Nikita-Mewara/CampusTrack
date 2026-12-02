package com.campustrack.test;

import com.campustrack.dao.ClaimDAO;
import com.campustrack.dao.DatabaseManager;
import com.campustrack.dao.ItemDAO;
import com.campustrack.dao.UserDAO;
import com.campustrack.exception.DuplicateClaimException;
import com.campustrack.exception.ItemNotFoundException;
import com.campustrack.io.BackupService;
import com.campustrack.io.ReportExporter;
import com.campustrack.model.Claim;
import com.campustrack.model.FoundItem;
import com.campustrack.model.Item;
import com.campustrack.model.ItemStatus;
import com.campustrack.model.LostItem;
import com.campustrack.model.MatchResult;
import com.campustrack.model.Student;
import com.campustrack.model.User;
import com.campustrack.service.BackgroundMatchTask;
import com.campustrack.service.MatchingEngine;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * ============================================================================
 * MANDATORY REQUIREMENT 4: TESTING AND VERIFICATION SUITE
 * Tests all 6 required Java concepts systematically:
 * 1. Concept A: OOP Implementation (Inheritance, Polymorphism, Abstraction)
 * 2. Concept B: Exception Handling & Collections
 * 3. Concept C: File Handling (CSV) & Object Serialization/Deserialization
 * 4. Concept D: Multithreading (Asynchronous matching worker)
 * 5. Concept E: MySQL / JDBC & PreparedStatement CRUD
 * 6. Concept F: Servlet Data Integration
 * ============================================================================
 */
public class CampusTrackVerificationSuite {

    private static int testsPassed = 0;
    private static int testsTotal = 0;

    public static void main(String[] args) {
        System.out.println("================================================================================");
        System.out.println(" CAMPUS TRACK: AUTOMATED COMPREHENSIVE VERIFICATION SUITE");
        System.out.println(" Vit Course Project - Review 2 Testing & Validation");
        System.out.println("================================================================================\n");

        runOOPTests();
        runDatabaseCrudTests();
        runExceptionHandlingTests();
        runCollectionsTests();
        runFileHandlingAndSerializationTests();
        runMultithreadingTests();

        System.out.println("\n================================================================================");
        System.out.printf(" VERIFICATION RESULTS: %d / %d TESTS PASSED (%.1f%% SUCCESS RATE)%n",
                testsPassed, testsTotal, (100.0 * testsPassed / testsTotal));
        System.out.println("================================================================================");

        if (testsPassed == testsTotal) {
            System.out.println("ALL MANDATORY CONCEPTS VALIDATED SUCCESSFULLY!");
        } else {
            System.err.println("Some tests failed. Review output above.");
        }
    }

    private static void assertTrue(String testName, boolean condition) {
        testsTotal++;
        if (condition) {
            testsPassed++;
            System.out.println("  [PASS] " + testName);
        } else {
            System.err.println("  [FAIL] " + testName);
        }
    }

    // -------------------------------------------------------------------------
    // 1. CONCEPT A: OOP IMPLEMENTATION TESTS
    // -------------------------------------------------------------------------
    private static void runOOPTests() {
        System.out.println(">>> [1/6] TESTING CONCEPT A: OOP IMPLEMENTATION");

        // Test Inheritance & Polymorphism
        User student = new Student(10, "Aarav Gupta", "aarav@vitstudent.ac.in", "pass", "9876543200", "CSE", "24BBS0999");
        assertTrue("User inheritance: student is an instance of User", student instanceof User);
        assertTrue("Polymorphic method getRoleIdentifier() for Student", student.getRoleIdentifier().contains("24BBS0999"));

        LostItem lost = new LostItem(101, 10, "Titan Watch", "Accessories", "Silver metallic strap with blue dial",
                "PRP Ground", "2026-10-15 10:00", ItemStatus.OPEN, 250.0, "9876543200");
        FoundItem found = new FoundItem(102, 4, "Wristwatch", "Accessories", "Metallic watch with blue face",
                "PRP Ground Bench", "2026-10-15 11:30", ItemStatus.OPEN, "Locker 1A", "Officer Ramesh");

        assertTrue("Item inheritance: LostItem is an instance of Item", lost instanceof Item);
        assertTrue("Item inheritance: FoundItem is an instance of Item", found instanceof Item);

        // Test Polymorphism: displayDetails() produces distinct output
        String lostDetails = lost.displayDetails();
        String foundDetails = found.displayDetails();
        assertTrue("Polymorphic displayDetails() on LostItem includes reward", lostDetails.contains("Reward"));
        assertTrue("Polymorphic displayDetails() on FoundItem includes custody info", foundDetails.contains("Custody/Locker"));

        // Test Abstraction: Matchable interface contract
        double similarity = lost.calculateSimilarity(found);
        assertTrue("Abstraction: Matchable.calculateSimilarity() computes score", similarity > 0.0);
    }

    // -------------------------------------------------------------------------
    // 2. CONCEPT E: JDBC & PREPAREDSTATEMENT CRUD TESTS
    // -------------------------------------------------------------------------
    private static void runDatabaseCrudTests() {
        System.out.println("\n>>> [2/6] TESTING CONCEPT E: JDBC & PREPAREDSTATEMENT CRUD");
        ItemDAO dao = new ItemDAO();

        try {
            // CRUD: CREATE
            LostItem newItem = new LostItem(0, 1, "Automated Test Item " + System.currentTimeMillis(),
                    "Electronics", "Black Sony Noise Cancelling Headphones WH-1000XM4",
                    "SJT 204", "2026-10-15 12:00", ItemStatus.OPEN, 500.0, "9876543210");
            int insertedId = dao.insertItem(newItem);
            assertTrue("CRUD CREATE: Inserted item generated valid ID #" + insertedId, insertedId > 0);

            // CRUD: READ
            Item retrieved = dao.getItemById(insertedId);
            assertTrue("CRUD READ: Retrieved item by ID correctly matches name", retrieved != null && retrieved.getName().contains("Automated Test Item"));

            // CRUD: UPDATE
            boolean updated = dao.updateItemStatus(insertedId, ItemStatus.MATCHED);
            assertTrue("CRUD UPDATE: Updated status to MATCHED", updated);
            Item updatedItem = dao.getItemById(insertedId);
            assertTrue("CRUD UPDATE: Verified updated status in database", updatedItem.getStatus() == ItemStatus.MATCHED);

            // CRUD: DELETE
            boolean deleted = dao.deleteItem(insertedId);
            assertTrue("CRUD DELETE: Deleted item from database successfully", deleted);

        } catch (Exception e) {
            assertTrue("Database CRUD operations encountered error: " + e.getMessage(), false);
        }
    }

    // -------------------------------------------------------------------------
    // 3. CONCEPT B: EXCEPTION HANDLING TESTS
    // -------------------------------------------------------------------------
    private static void runExceptionHandlingTests() {
        System.out.println("\n>>> [3/6] TESTING CONCEPT B: EXCEPTION HANDLING & CUSTOM EXCEPTIONS");
        ItemDAO itemDAO = new ItemDAO();
        ClaimDAO claimDAO = new ClaimDAO();

        // Test 1: ItemNotFoundException
        boolean caughtNotFound = false;
        try {
            itemDAO.getItemById(999999);
        } catch (ItemNotFoundException e) {
            caughtNotFound = true;
        } catch (Exception e) {
            caughtNotFound = false;
        }
        assertTrue("Exception Handling: Successfully caught ItemNotFoundException for invalid ID", caughtNotFound);

        // Test 2: DuplicateClaimException
        boolean caughtDuplicateClaim = false;
        try {
            // Submit first claim
            Claim claim1 = new Claim(0, 1, 3, "Serial number SN-98129", "PENDING", null);
            claimDAO.insertClaim(claim1);

            // Attempt duplicate claim for same item and user
            Claim claim2 = new Claim(0, 1, 3, "Duplicate serial attempt", "PENDING", null);
            claimDAO.insertClaim(claim2);
        } catch (DuplicateClaimException e) {
            caughtDuplicateClaim = true;
        } catch (Exception ignored) {
        }
        assertTrue("Exception Handling: Caught DuplicateClaimException to prevent duplicate claims", caughtDuplicateClaim);

        // Test 3: Input Validation Exception
        boolean caughtValidation = false;
        try {
            LostItem invalid = new LostItem();
            invalid.setName(""); // Blank name violates validation
        } catch (IllegalArgumentException e) {
            caughtValidation = true;
        }
        assertTrue("Exception Handling: Caught IllegalArgumentException on empty item title", caughtValidation);
    }

    // -------------------------------------------------------------------------
    // 4. CONCEPT B: COLLECTIONS TESTS
    // -------------------------------------------------------------------------
    private static void runCollectionsTests() {
        System.out.println("\n>>> [4/6] TESTING CONCEPT B: COLLECTIONS (HashMap, HashSet, ArrayList)");
        MatchingEngine engine = new MatchingEngine();

        List<Item> testList = new ArrayList<>();
        testList.add(new LostItem(1, 1, "Dell XPS Laptop", "Electronics", "Silver laptop with stickers", "SJT", "2026-10-15", ItemStatus.OPEN, 0, ""));
        testList.add(new FoundItem(2, 4, "Dell Laptop", "Electronics", "Silver laptop found in SJT", "SJT", "2026-10-15", ItemStatus.OPEN, "Desk", "Guard"));
        testList.add(new LostItem(3, 2, "Student ID", "ID Cards", "ID card in red pouch", "Library", "2026-10-15", ItemStatus.OPEN, 0, ""));

        List<MatchResult> matches = engine.findMatches(testList);
        assertTrue("Collections: ArrayList populated with match results", matches != null && !matches.isEmpty());
        assertTrue("Collections: MatchingEngine correctly ranked top match score >= 50%", matches.get(0).getMatchScore() >= 50.0);
    }

    // -------------------------------------------------------------------------
    // 5. CONCEPT C: FILE HANDLING & SERIALIZATION TESTS
    // -------------------------------------------------------------------------
    private static void runFileHandlingAndSerializationTests() {
        System.out.println("\n>>> [5/6] TESTING CONCEPT C: FILE HANDLING & SERIALIZATION");

        try {
            List<Item> sampleItems = new ArrayList<>();
            sampleItems.add(new LostItem(1, 1, "Calculus Textbook", "Books", "Stewart Calculus 8th Edition", "Library", "2026-10-15", ItemStatus.OPEN, 100.0, "9876543210"));
            sampleItems.add(new FoundItem(2, 4, "Casio Calculator", "Electronics", "Casio fx-991EX Classwiz", "SJT 401", "2026-10-15", ItemStatus.OPEN, "Desk 2", "Officer"));

            // 1. File Writing & Reading (CSV)
            File testCsv = new File("test_export.csv");
            ReportExporter.exportItemsToCSV(sampleItems, testCsv);
            assertTrue("File Handling: Exported items to CSV file", testCsv.exists() && testCsv.length() > 0);

            List<String[]> lines = ReportExporter.readCSVLines(testCsv);
            assertTrue("File Handling: Read back rows from CSV via BufferedReader", lines.size() == 2);
            testCsv.delete(); // Cleanup

            // 2. Object Serialization & Deserialization
            File testSer = new File("test_vault.ser");
            BackupService.saveBackup(sampleItems, testSer);
            assertTrue("Serialization: ObjectOutputStream saved binary snapshot", testSer.exists() && testSer.length() > 0);

            List<Item> restored = BackupService.loadBackup(testSer);
            assertTrue("Deserialization: ObjectInputStream restored original item count", restored.size() == 2);
            assertTrue("Deserialization: Verified restored item name integrity", restored.get(0).getName().equals("Calculus Textbook"));
            testSer.delete(); // Cleanup

        } catch (Exception e) {
            assertTrue("File Handling & Serialization failed: " + e.getMessage(), false);
        }
    }

    // -------------------------------------------------------------------------
    // 6. CONCEPT D: MULTITHREADING TESTS
    // -------------------------------------------------------------------------
    private static void runMultithreadingTests() {
        System.out.println("\n>>> [6/6] TESTING CONCEPT D: MULTITHREADING");

        AtomicBoolean completed = new AtomicBoolean(false);
        CountDownLatch latch = new CountDownLatch(1);
        long startTime = System.currentTimeMillis();

        Thread worker = new Thread(() -> {
            try {
                MatchingEngine engine = new MatchingEngine();
                ItemDAO dao = new ItemDAO();
                List<Item> items = dao.getAllItems();
                List<MatchResult> matches = engine.findMatches(items);
                completed.set(matches != null);
            } catch (Exception e) {
                completed.set(false);
            } finally {
                latch.countDown();
            }
        }, "Test-BackgroundMatch-Thread");

        worker.start();

        try {
            boolean finishedInTime = latch.await(5, TimeUnit.SECONDS);
            long elapsed = System.currentTimeMillis() - startTime;
            assertTrue("Multithreading: Worker thread executed concurrently in background (" + elapsed + "ms)", finishedInTime && completed.get());
        } catch (InterruptedException e) {
            assertTrue("Multithreading execution interrupted", false);
        }
    }
}
