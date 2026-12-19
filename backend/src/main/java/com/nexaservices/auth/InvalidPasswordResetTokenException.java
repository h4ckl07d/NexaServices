package com.nexaservices.auth;

public class InvalidPasswordResetTokenException extends RuntimeException {
    public InvalidPasswordResetTokenException() {
        super("Reset token is invalid or expired");
    }
}
