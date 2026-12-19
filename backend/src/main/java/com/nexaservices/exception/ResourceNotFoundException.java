package com.nexaservices.exception;

/**
 * Thrown when a requested resource does not exist or is not visible to
 * the caller (use sparingly — prefer {@link org.springframework.security.access.AccessDeniedException}
 * when the resource exists but the caller lacks permission).
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }

    public static ResourceNotFoundException of(String resourceType, Object id) {
        return new ResourceNotFoundException(resourceType + " not found: " + id);
    }
}
