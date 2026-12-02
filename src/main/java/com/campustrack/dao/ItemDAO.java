package com.campustrack.dao;

import com.campustrack.exception.CampusTrackException;
import com.campustrack.exception.DatabaseConnectionException;
import com.campustrack.exception.ItemNotFoundException;
import com.campustrack.model.FoundItem;
import com.campustrack.model.Item;
import com.campustrack.model.ItemStatus;
import com.campustrack.model.LostItem;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * ============================================================================
 * MANDATORY CONCEPT E: JDBC & PREPAREDSTATEMENT CRUD OPERATIONS
 * MANDATORY CONCEPT B: COLLECTIONS (ArrayList) & EXCEPTION HANDLING
 * Data Access Object for Items, demonstrating Create, Read, Update, Delete
 * using parameterized PreparedStatement queries to avoid SQL Injection.
 * ============================================================================
 */
public class ItemDAO {

    private final DatabaseManager dbManager;

    public ItemDAO() {
        this.dbManager = DatabaseManager.getInstance();
    }

    /**
     * CRUD: CREATE
     * Inserts a new LostItem or FoundItem into the database using PreparedStatement.
     */
    public int insertItem(Item item) throws CampusTrackException {
        if (item == null) {
            throw new IllegalArgumentException("Item object cannot be null.");
        }

        String sql = "INSERT INTO items (user_id, item_name, category, description, location, " +
                     "date_time, item_type, status, image_path, reward_offered, contact_phone, " +
                     "storage_location, found_by_name) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        // Concept B & E: Try-with-resources resource management with PreparedStatement
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setInt(1, item.getUserId());
            ps.setString(2, item.getName());
            ps.setString(3, item.getCategory());
            ps.setString(4, item.getDescription());
            ps.setString(5, item.getLocation());
            ps.setString(6, item.getDateTime());
            ps.setString(7, item.getItemType());
            ps.setString(8, item.getStatus().name());
            ps.setString(9, item.getImagePath());

            if (item instanceof LostItem lost) {
                ps.setDouble(10, lost.getRewardOffered());
                ps.setString(11, lost.getContactPhone());
                ps.setNull(12, java.sql.Types.VARCHAR);
                ps.setNull(13, java.sql.Types.VARCHAR);
            } else if (item instanceof FoundItem found) {
                ps.setDouble(10, 0.0);
                ps.setNull(11, java.sql.Types.VARCHAR);
                ps.setString(12, found.getStorageLocation());
                ps.setString(13, found.getFoundByName());
            } else {
                ps.setDouble(10, 0.0);
                ps.setNull(11, java.sql.Types.VARCHAR);
                ps.setNull(12, java.sql.Types.VARCHAR);
                ps.setNull(13, java.sql.Types.VARCHAR);
            }

            int affectedRows = ps.executeUpdate();
            if (affectedRows == 0) {
                throw new CampusTrackException("Creating item record failed; no rows affected.");
            }

            try (ResultSet generatedKeys = ps.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    int id = generatedKeys.getInt(1);
                    item.setItemId(id);
                    return id;
                } else {
                    throw new CampusTrackException("Creating item succeeded, but failed to obtain generated ID.");
                }
            }

        } catch (SQLException e) {
            throw new CampusTrackException("Database error during item insertion: " + e.getMessage(), e);
        }
    }

    /**
     * CRUD: READ (Single Item by ID)
     * Demonstrates custom exception ItemNotFoundException when record is missing.
     */
    public Item getItemById(int itemId) throws CampusTrackException {
        String sql = "SELECT * FROM items WHERE item_id = ?";

        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, itemId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRowToItem(rs);
                } else {
                    // Concept B: Throw custom exception for missing records
                    throw new ItemNotFoundException(itemId);
                }
            }

        } catch (SQLException e) {
            throw new CampusTrackException("Database query error: " + e.getMessage(), e);
        }
    }

    /**
     * CRUD: READ (All Items)
     * Returns dynamic ArrayList of Item objects.
     */
    public List<Item> getAllItems() throws CampusTrackException {
        List<Item> items = new ArrayList<>();
        String sql = "SELECT * FROM items ORDER BY item_id DESC";

        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                items.add(mapRowToItem(rs));
            }
            return items;

        } catch (SQLException e) {
            throw new CampusTrackException("Failed to fetch all items: " + e.getMessage(), e);
        }
    }

    /**
     * CRUD: READ (Filter by Type: 'LOST' or 'FOUND')
     */
    public List<Item> getItemsByType(String type) throws CampusTrackException {
        List<Item> items = new ArrayList<>();
        String sql = "SELECT * FROM items WHERE item_type = ? ORDER BY item_id DESC";

        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, type);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    items.add(mapRowToItem(rs));
                }
            }
            return items;

        } catch (SQLException e) {
            throw new CampusTrackException("Failed to fetch items by type: " + e.getMessage(), e);
        }
    }

    /**
     * CRUD: READ (Filter by Category)
     */
    public List<Item> getItemsByCategory(String category) throws CampusTrackException {
        List<Item> items = new ArrayList<>();
        String sql = "SELECT * FROM items WHERE category = ? ORDER BY item_id DESC";

        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, category);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    items.add(mapRowToItem(rs));
                }
            }
            return items;

        } catch (SQLException e) {
            throw new CampusTrackException("Failed to fetch items by category: " + e.getMessage(), e);
        }
    }

    /**
     * CRUD: READ (Search keyword across name, description, and location)
     */
    public List<Item> searchItems(String keyword) throws CampusTrackException {
        List<Item> items = new ArrayList<>();
        String sql = "SELECT * FROM items WHERE LOWER(item_name) LIKE ? OR LOWER(description) LIKE ? OR LOWER(location) LIKE ? ORDER BY item_id DESC";

        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            String term = "%" + keyword.toLowerCase().trim() + "%";
            ps.setString(1, term);
            ps.setString(2, term);
            ps.setString(3, term);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    items.add(mapRowToItem(rs));
                }
            }
            return items;

        } catch (SQLException e) {
            throw new CampusTrackException("Failed to search items: " + e.getMessage(), e);
        }
    }

    /**
     * CRUD: UPDATE (Update Status)
     */
    public boolean updateItemStatus(int itemId, ItemStatus newStatus) throws CampusTrackException {
        String sql = "UPDATE items SET status = ? WHERE item_id = ?";

        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, newStatus.name());
            ps.setInt(2, itemId);
            int rows = ps.executeUpdate();
            if (rows == 0) {
                throw new ItemNotFoundException(itemId);
            }
            return true;

        } catch (SQLException e) {
            throw new CampusTrackException("Failed to update item status: " + e.getMessage(), e);
        }
    }

    /**
     * CRUD: UPDATE (Attach/replace an item's photo)
     */
    public boolean updateItemImagePath(int itemId, String imagePath) throws CampusTrackException {
        String sql = "UPDATE items SET image_path = ? WHERE item_id = ?";

        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, imagePath);
            ps.setInt(2, itemId);
            int rows = ps.executeUpdate();
            if (rows == 0) {
                throw new ItemNotFoundException(itemId);
            }
            return true;

        } catch (SQLException e) {
            throw new CampusTrackException("Failed to update item photo: " + e.getMessage(), e);
        }
    }

    /**
     * CRUD: UPDATE (Full Item Edit)
     */
    public boolean updateItem(Item item) throws CampusTrackException {
        if (item == null) return false;

        String sql = "UPDATE items SET item_name = ?, category = ?, description = ?, location = ?, " +
                     "date_time = ?, status = ?, reward_offered = ?, contact_phone = ?, " +
                     "storage_location = ?, found_by_name = ? WHERE item_id = ?";

        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, item.getName());
            ps.setString(2, item.getCategory());
            ps.setString(3, item.getDescription());
            ps.setString(4, item.getLocation());
            ps.setString(5, item.getDateTime());
            ps.setString(6, item.getStatus().name());

            if (item instanceof LostItem lost) {
                ps.setDouble(7, lost.getRewardOffered());
                ps.setString(8, lost.getContactPhone());
                ps.setNull(9, java.sql.Types.VARCHAR);
                ps.setNull(10, java.sql.Types.VARCHAR);
            } else if (item instanceof FoundItem found) {
                ps.setDouble(7, 0.0);
                ps.setNull(8, java.sql.Types.VARCHAR);
                ps.setString(9, found.getStorageLocation());
                ps.setString(10, found.getFoundByName());
            } else {
                ps.setDouble(7, 0.0);
                ps.setNull(8, java.sql.Types.VARCHAR);
                ps.setNull(9, java.sql.Types.VARCHAR);
                ps.setNull(10, java.sql.Types.VARCHAR);
            }

            ps.setInt(11, item.getItemId());
            int rows = ps.executeUpdate();
            if (rows == 0) {
                throw new ItemNotFoundException(item.getItemId());
            }
            return true;

        } catch (SQLException e) {
            throw new CampusTrackException("Failed to update item: " + e.getMessage(), e);
        }
    }

    /**
     * CRUD: DELETE
     * Deletes an item by ID using PreparedStatement.
     */
    public boolean deleteItem(int itemId) throws CampusTrackException {
        String sql = "DELETE FROM items WHERE item_id = ?";

        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, itemId);
            int rows = ps.executeUpdate();
            if (rows == 0) {
                throw new ItemNotFoundException(itemId);
            }
            return true;

        } catch (SQLException e) {
            throw new CampusTrackException("Failed to delete item: " + e.getMessage(), e);
        }
    }

    /**
     * Helper to map a JDBC ResultSet row to the appropriate polymorphic Item subclass.
     */
    private Item mapRowToItem(ResultSet rs) throws SQLException {
        int id = rs.getInt("item_id");
        int userId = rs.getInt("user_id");
        String name = rs.getString("item_name");
        String category = rs.getString("category");
        String desc = rs.getString("description");
        String location = rs.getString("location");
        String dt = rs.getString("date_time");
        String type = rs.getString("item_type");
        String statusStr = rs.getString("status");
        ItemStatus status = ItemStatus.fromString(statusStr);
        String imagePath = rs.getString("image_path");

        if ("LOST".equalsIgnoreCase(type)) {
            double reward = rs.getDouble("reward_offered");
            String contact = rs.getString("contact_phone");
            LostItem lost = new LostItem(id, userId, name, category, desc, location, dt, status, reward, contact);
            lost.setImagePath(imagePath);
            return lost;
        } else {
            String storage = rs.getString("storage_location");
            String foundBy = rs.getString("found_by_name");
            FoundItem found = new FoundItem(id, userId, name, category, desc, location, dt, status, storage, foundBy);
            found.setImagePath(imagePath);
            return found;
        }
    }
}
