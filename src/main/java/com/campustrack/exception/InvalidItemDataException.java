package com.campustrack.exception;

/**
 * ============================================================================
 * MANDATORY CONCEPT B: EXCEPTION HANDLING - CUSTOM EXCEPTION
 * Thrown when user inputs for reporting an item fail field validation rules.
 * ============================================================================
 */
public class InvalidItemDataException extends CampusTrackException {
    private static final long serialVersionUID = 1L;
    private final String fieldName;

    public InvalidItemDataException(String fieldName, String message) {
        super(String.format("Invalid data for field '%s': %s", fieldName, message));
        this.fieldName = fieldName;
    }

    public String getFieldName() {
        return fieldName;
    }
}
