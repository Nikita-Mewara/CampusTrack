package com.campustrack.exception;

/**
 * ============================================================================
 * MANDATORY CONCEPT B: EXCEPTION HANDLING - CUSTOM EXCEPTION
 * Thrown when database connectivity or low-level JDBC driver initialization fails.
 * ============================================================================
 */
public class DatabaseConnectionException extends CampusTrackException {
    private static final long serialVersionUID = 1L;

    public DatabaseConnectionException(String message) {
        super(message);
    }

    public DatabaseConnectionException(String message, Throwable cause) {
        super(message, cause);
    }
}
