package com.campustrack.service;

import com.campustrack.dao.ClaimDAO;
import com.campustrack.dao.ItemDAO;
import com.campustrack.exception.CampusTrackException;
import com.campustrack.model.Claim;
import com.campustrack.model.ItemStatus;

import java.util.List;

/**
 * ============================================================================
 * Key supporting class: ClaimManager (Slide 10)
 * Coordinates claim submission, anti-theft verification, and approval workflow.
 * ============================================================================
 */
public class ClaimManager {

    private final ClaimDAO claimDAO;
    private final ItemDAO itemDAO;

    public ClaimManager() {
        this.claimDAO = new ClaimDAO();
        this.itemDAO = new ItemDAO();
    }

    public int submitClaim(int itemId, int userId, String proofDetails) throws CampusTrackException {
        return submitClaim(itemId, userId, proofDetails, null);
    }

    // Overload accepting an optional proof-of-ownership photo path.
    public int submitClaim(int itemId, int userId, String proofDetails, String proofPhotoPath) throws CampusTrackException {
        if (proofDetails == null || proofDetails.trim().length() < 5) {
            throw new CampusTrackException("Sufficient ownership proof details (serial number, invoice, marks) must be provided.");
        }

        Claim claim = new Claim();
        claim.setItemId(itemId);
        claim.setUserId(userId);
        claim.setProofDetails(proofDetails.trim());
        claim.setProofPhotoPath(proofPhotoPath);
        claim.setStatus("PENDING");

        int claimId = claimDAO.insertClaim(claim);
        itemDAO.updateItemStatus(itemId, ItemStatus.CLAIM_PENDING);

        NotificationService.notifyStaff("CLAIM_SUBMITTED",
                "New ownership claim #" + claimId + " submitted for item #" + itemId + " - awaiting verification.",
                itemId, claimId);

        return claimId;
    }

    public boolean verifyClaim(int claimId, int officerUserId, String notes) throws CampusTrackException {
        return claimDAO.updateClaimStatus(claimId, "VERIFIED", notes, officerUserId);
    }

    public boolean approveClaim(int claimId, int itemId, int officerUserId, String finalRemarks) throws CampusTrackException {
        boolean verified = claimDAO.updateClaimStatus(claimId, "APPROVED", finalRemarks, officerUserId);
        if (verified) {
            itemDAO.updateItemStatus(itemId, ItemStatus.RETURNED);
        }
        return verified;
    }

    public List<Claim> getAllClaims() throws CampusTrackException {
        return claimDAO.getAllClaims();
    }
}
