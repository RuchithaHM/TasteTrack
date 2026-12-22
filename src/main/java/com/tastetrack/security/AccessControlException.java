package com.tastetrack.security;

/**
 * Thrown when an authorization, status, or hostel-membership check fails in the service layer.
 */
public class AccessControlException extends RuntimeException {
    public AccessControlException(String message) {
        super(message);
    }
}
