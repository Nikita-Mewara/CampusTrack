package com.campustrack.model;

import java.io.Serializable;

/**
 * ============================================================================
 * MANDATORY CONCEPT A: OOP IMPLEMENTATION - AGGREGATION & ENCAPSULATION
 * Represents an ownership claim submitted by a student for a found item.
 * ============================================================================
 */
public class Claim implements Serializable {
    private static final long serialVersionUID = 1L;

    private int claimId;
    private int itemId;
    private int userId;
    private String proofDetails;
    private String proofPhotoPath;
    private String status; // 'PENDING', 'VERIFIED', 'REJECTED'
    private String verificationNotes;
    private int verifiedByUserId;
    private String createdAt;

    // Associated item and user representations
    private String itemName;
    private String userName;

    public Claim() {
        this.status = "PENDING";
    }

    public Claim(int claimId, int itemId, int userId, String proofDetails, String status, String verificationNotes) {
        this.claimId = claimId;
        this.itemId = itemId;
        this.userId = userId;
        this.proofDetails = proofDetails;
        this.status = (status != null) ? status : "PENDING";
        this.verificationNotes = verificationNotes;
    }

    // Encapsulation: Getters and Setters
    public int getClaimId() {
        return claimId;
    }

    public void setClaimId(int claimId) {
        this.claimId = claimId;
    }

    public int getItemId() {
        return itemId;
    }

    public void setItemId(int itemId) {
        this.itemId = itemId;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public String getProofDetails() {
        return proofDetails;
    }

    public void setProofDetails(String proofDetails) {
        this.proofDetails = proofDetails;
    }

    public String getProofPhotoPath() {
        return proofPhotoPath;
    }

    public void setProofPhotoPath(String proofPhotoPath) {
        this.proofPhotoPath = proofPhotoPath;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getVerificationNotes() {
        return verificationNotes;
    }

    public void setVerificationNotes(String verificationNotes) {
        this.verificationNotes = verificationNotes;
    }

    public int getVerifiedByUserId() {
        return verifiedByUserId;
    }

    public void setVerifiedByUserId(int verifiedByUserId) {
        this.verifiedByUserId = verifiedByUserId;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }

    public String getItemName() {
        return itemName;
    }

    public void setItemName(String itemName) {
        this.itemName = itemName;
    }

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    @Override
    public String toString() {
        return String.format("Claim #%d for Item #%d by User #%d [%s]", claimId, itemId, userId, status);
    }
}
