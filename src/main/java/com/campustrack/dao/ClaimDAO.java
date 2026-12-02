package com.campustrack.dao;

import com.campustrack.exception.CampusTrackException;
import com.campustrack.exception.DuplicateClaimException;
import com.campustrack.model.Claim;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * ============================================================================
 * MANDATORY CONCEPT E & B: JDBC CLAIM DAO WITH DUPLICATE CLAIM PREVENTION
 * Handles ownership verification claims using PreparedStatement queries.
 * ============================================================================
 */
public class ClaimDAO {

    private final DatabaseManager dbManager;

    public ClaimDAO() {
        this.dbManager = DatabaseManager.getInstance();
    }

    /**
     * Submits a new claim.
     * Prevents anti-theft duplicate claims via custom DuplicateClaimException.
     */
    public int insertClaim(Claim claim) throws CampusTrackException {
        // Concept B: Check for duplicate active claims
        if (hasPendingClaim(claim.getItemId(), claim.getUserId())) {
            throw new DuplicateClaimException(claim.getItemId(), claim.getUserId());
        }

        String sql = "INSERT INTO claims (item_id, user_id, proof_details, proof_photo_path, status, verification_notes) " +
                     "VALUES (?, ?, ?, ?, ?, ?)";

        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setInt(1, claim.getItemId());
            ps.setInt(2, claim.getUserId());
            ps.setString(3, claim.getProofDetails());
            ps.setString(4, claim.getProofPhotoPath());
            ps.setString(5, claim.getStatus());
            ps.setString(6, claim.getVerificationNotes());

            ps.executeUpdate();
            try (ResultSet gk = ps.getGeneratedKeys()) {
                if (gk.next()) {
                    int id = gk.getInt(1);
                    claim.setClaimId(id);
                    return id;
                }
            }
            return -1;

        } catch (SQLException e) {
            throw new CampusTrackException("Error submitting ownership claim: " + e.getMessage(), e);
        }
    }

    public boolean hasPendingClaim(int itemId, int userId) throws CampusTrackException {
        String sql = "SELECT COUNT(*) FROM claims WHERE item_id = ? AND user_id = ? AND status = 'PENDING'";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, itemId);
            ps.setInt(2, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1) > 0;
                }
            }
            return false;

        } catch (SQLException e) {
            throw new CampusTrackException("Error verifying existing claims: " + e.getMessage(), e);
        }
    }

    public List<Claim> getAllClaims() throws CampusTrackException {
        List<Claim> list = new ArrayList<>();
        String sql = "SELECT c.*, i.item_name, u.name as user_name FROM claims c " +
                     "LEFT JOIN items i ON c.item_id = i.item_id " +
                     "LEFT JOIN users u ON c.user_id = u.user_id " +
                     "ORDER BY c.claim_id DESC";

        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                Claim c = new Claim();
                c.setClaimId(rs.getInt("claim_id"));
                c.setItemId(rs.getInt("item_id"));
                c.setUserId(rs.getInt("user_id"));
                c.setProofDetails(rs.getString("proof_details"));
                c.setProofPhotoPath(rs.getString("proof_photo_path"));
                c.setStatus(rs.getString("status"));
                c.setVerificationNotes(rs.getString("verification_notes"));
                c.setVerifiedByUserId(rs.getInt("verified_by_user_id"));
                c.setCreatedAt(rs.getString("created_at"));
                c.setItemName(rs.getString("item_name"));
                c.setUserName(rs.getString("user_name"));
                list.add(c);
            }
            return list;

        } catch (SQLException e) {
            throw new CampusTrackException("Error loading all claims: " + e.getMessage(), e);
        }
    }

    public boolean updateClaimStatus(int claimId, String status, String notes, int verifiedByUserId) throws CampusTrackException {
        String sql = "UPDATE claims SET status = ?, verification_notes = ?, verified_by_user_id = ? WHERE claim_id = ?";

        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, status);
            ps.setString(2, notes);
            ps.setInt(3, verifiedByUserId);
            ps.setInt(4, claimId);

            int rows = ps.executeUpdate();
            return rows > 0;

        } catch (SQLException e) {
            throw new CampusTrackException("Failed to update claim status: " + e.getMessage(), e);
        }
    }
}
