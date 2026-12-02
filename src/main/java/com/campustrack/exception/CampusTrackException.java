package com.campustrack.exception;

/**
 * ============================================================================
 * MANDATORY CONCEPT B: EXCEPTION HANDLING
 * Base checked exception for all CampusTrack business and system errors.
 * ============================================================================
 */
public class CampusTrackException extends Exception {
    private static final long serialVersionUID = 1L;

    public CampusTrackException(String message) {
        super(message);
    }

    public CampusTrackException(String message, Throwable cause) {
        super(message, cause);
    }
}
