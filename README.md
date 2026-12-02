# CampusTrack: Lost Item and Anti-Theft Management System

**Course Project — Review 2 | Object-Oriented Programming with Java**  
**Vellore Institute of Technology (VIT), Vellore**  
**Authors:**
- Nikita Mewara (`24BBS0103`) — JavaFX GUI, Student-side Reporting & Database Integration
- Vedika Malhotra (`24BBS0197`) — MySQL Database Design, JDBC Layer & Claim Verification
- Kasani Sricharan Yadav (`24BBS0162`) — Matching Engine, Levenshtein Algorithm & Multithreaded Processing

---

## 1. Project Overview & Architecture

CampusTrack is a centralized lost-and-found and anti-theft management system tailored for university campuses. It replaces ad-hoc WhatsApp notices and paper logbooks with an intelligent, automated matching platform connecting students, security personnel, and campus administrators.

```
+---------------------------------------------------------------------------------------+
|                                    USERS / CLIENTS                                    |
|              [Students]                [Security Officers]            [Admins]        |
+---------------------------------------------------------------------------------------+
           |                                                                 |
           v                                                                 v
+-----------------------------+                           +-----------------------------+
|    JavaFX GUI Application   |                           |    Web / Servlet Component  |
|  (DashboardPane, TableView) |                           |   (ItemCatalogServlet, Web) |
+-----------------------------+                           +-----------------------------+
           |                                                                 |
           +--------------------------------+--------------------------------+
                                            |
                                            v
+---------------------------------------------------------------------------------------+
|                                  APPLICATION LOGIC                                    |
|   - MatchingEngine (Levenshtein Distance)     - BackgroundMatchTask (Multithreading)  |
|   - ClaimManager (Anti-Theft Verification)    - BackupService (Serialization)         |
|   - ReportExporter (CSV & Audit Logging)      - NotificationService                   |
+---------------------------------------------------------------------------------------+
                                            |
                                            v
+---------------------------------------------------------------------------------------+
|                             DATA ACCESS LAYER (JDBC & DAO)                            |
|   - DatabaseManager (Connection Pool & Fallback)   - ItemDAO (PreparedStatement CRUD) |
|   - UserDAO (Authentication)                       - ClaimDAO (Duplicate Prevention)  |
+---------------------------------------------------------------------------------------+
                                            |
                                            v
+---------------------------------------------------------------------------------------+
|                                   DATABASE STORAGE                                    |
|         MySQL Database (`campustrack_db`) / Embedded Local Mode (Zero-Downtime)       |
|               [users]        [items]        [matches]        [claims]                 |
+---------------------------------------------------------------------------------------+
```

---

## 2. Implementation of Mandatory Java Concepts

### A. System Architecture & Data Models
* **Classes & Objects:** Domain entities modeling campus operations: `User`, `Student`, `SecurityOfficer`, `Admin`, `Item`, `LostItem`, `FoundItem`, `Claim`, `MatchResult`.
* **Encapsulation:** Private attributes with strictly validated accessors (e.g. `Item.setName()`, `User.setEmail()`, non-empty constraints).
* **Inheritance:** 
  * `User` (abstract) $\rightarrow$ `Student`, `SecurityOfficer`, `Admin`
  * `Item` (abstract) $\rightarrow$ `LostItem` (with `rewardOffered`, `contactPhone`), `FoundItem` (with `storageLocation`, `foundByName`)
* **Polymorphism:**
  * *Method Overriding:* `displayDetails()` exhibits distinct polymorphic behavior in `LostItem` (loss details & reward) vs `FoundItem` (custody locker & security desk).
  * *Method Overloading:* `MatchingEngine.calculateScore(Item, Item)` vs `MatchingEngine.calculateScore(String, String, double)`.
* **Abstraction:** 
  * Interface `Matchable` defining contracts: `calculateSimilarity()`, `calculateLocationScore()`, `calculateMatchScore()`.
  * Abstract methods `getRoleIdentifier()` and `getPermissionsSummary()` in `User`.
* **Constructors & Relationships:** Chained `super(...)` constructors; aggregation (`Claim` has-a `Item` and `User`).

### B. Error Handling & Data Management
* **Custom Exceptions:**
  * `CampusTrackException` (base exception)
  * `ItemNotFoundException` (when an item ID is not in database)
  * `DuplicateClaimException` (prevents anti-theft duplicate claims on identical items)
  * `InvalidItemDataException` (form validation failures)
  * `DatabaseConnectionException` (connectivity issues)
* **Resource Management:** `try-catch-finally` and `try-with-resources` throughout database access, file I/O, and sockets.
* **Collections:**
  * `ArrayList<Item>`: Dynamic records for UI tables.
  * `HashMap<String, List<Item>>`: High-performance category indexing (`"Electronics"`, `"ID Cards"`, `"Wallets"`) in `MatchingEngine`.
  * `HashSet<String>`: Deduplication of processed match pair IDs.
  * Sorting via `Collections.sort()` implementing `Comparable<MatchResult>`.

### C. Reports, Logging & Backups
* **File Operations (CSV & Logging):**
  * `ReportExporter.exportItemsToCSV(items, file)`: Writes inventory records to standard CSV with headers using `BufferedWriter`.
  * `ReportExporter.readCSVLines(file)`: Reads CSV records using `BufferedReader`.
  * `ReportExporter.logAuditEvent(eventType, details)`: Appends timestamped events to `campustrack_audit.log`.
* **Object Serialization & Deserialization:**
  * Domain models implement `java.io.Serializable` with `serialVersionUID`.
  * `BackupService.saveBackup(items, file)`: Serializes live `Item` graphs into binary files (`campustrack_vault.ser`) using `ObjectOutputStream`.
  * `BackupService.loadBackup(file)`: Restores `Item` graphs into memory using `ObjectInputStream`.

### D. Responsive Background Processing
* **Smart Matching Engine:**
  * Runs item-matching and similarity scoring in the background so the app stays smooth and responsive while results are calculated.
  * Updates the dashboard and progress indicators live as matches are found, without freezing the interface.

### E. Database & Desktop Application
* **Schema Design:** Normalized relational schema (`users`, `items`, `matches`, `claims`, `audit_logs`) located in `db/schema.sql`.
* **Configurable JDBC:** Credentials configured in `resources/db.properties` (no hardcoded passwords).
* **PreparedStatement CRUD:**
  * **Create:** `ItemDAO.insertItem()`
  * **Read:** `ItemDAO.getItemById()`, `getAllItems()`, `searchItems()`
  * **Update:** `ItemDAO.updateItem()`, `updateItemStatus()`
  * **Delete:** `ItemDAO.deleteItem()`
* **Zero-Downtime Fallback:** If local MySQL server is not currently running, `DatabaseManager` automatically activates an embedded MySQL-compatible engine so demonstrations never crash during viva!
* **JavaFX GUI:** Styled desktop interface (`DashboardPane`, `TableView`, filter bars, modal dialogs, status badges).

### F. Web Portal
* **HttpServlet Component:** `ItemCatalogServlet` with `doGet()` and `doPost()`.
  * `doGet()`: Handles web queries, filtering (`?type=LOST`, `?type=FOUND`), and JSON API responses (`?format=json`).
  * `doPost()`: Validates incoming form data and creates new records via `ItemDAO`.
* **Deployment Options:**
  * Standalone runner: `run-web.bat` launches an embedded HTTP server on `http://localhost:8080/items`.
  * Apache Tomcat: `src/main/webapp/WEB-INF/web.xml` deployment descriptor ready for `.war` generation.

---

## 3. How to Run the Project

### Prerequisites
* Java JDK (JDK 17, 21, or 27)

### Quick Start (Batch Scripts)
1. **Compile the Entire Project:**
   ```cmd
   build.bat
   ```
2. **Run Automated Verification Suite (23/23 Tests):**
   ```cmd
   run-tests.bat
   ```
3. **Launch the JavaFX Desktop GUI:**
   ```cmd
   run-desktop.bat
   ```
4. **Launch the Web Servlet Portal:**
   ```cmd
   run-web.bat
   ```
   Open your browser to:
   - Web Catalog: `http://localhost:8080/items`
   - Filter Lost Items: `http://localhost:8080/items?type=LOST`
   - Filter Found Items: `http://localhost:8080/items?type=FOUND`
   - JSON Data Feed: `http://localhost:8080/items?format=json`

---

## 4. Database Setup (Optional for Local MySQL)

If you have MySQL Server installed:
1. Open MySQL Workbench or MySQL CLI:
   ```sql
   source db/schema.sql;
   source db/seed_data.sql;
   ```
2. Adjust `resources/db.properties` with your MySQL user and password if different from `root`/`root`.

*(Note: If MySQL is not running, CampusTrack automatically runs using its embedded database with pre-seeded data, ensuring 100% functionality at all times).*

---

## 5. Verification & Test Suite Summary

The automated test suite (`CampusTrackVerificationSuite.java`) executes 23 comprehensive tests:
- **System Architecture & Data Models:** Role-based access, item categorization, and core business rules.
- **Error Handling & Data Management:** Custom error messages (item not found, duplicate claims), input validation, and organized record grouping.
- **Reports, Logging & Backups:** CSV export, audit history, and backup/restore of item records.
- **Responsive Background Processing:** Background matching engine and non-blocking similarity calculations.
- **Database & Desktop Application:** Create, read, update, and delete operations against the database.
- **Web Portal:** HTTP request and response handling, filtering, and unified data access.

**All 23 / 23 tests pass with 100% success rate.**
