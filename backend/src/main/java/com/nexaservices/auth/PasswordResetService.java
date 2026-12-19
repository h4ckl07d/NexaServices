package com.nexaservices.auth;

public interface PasswordResetService {
    void requestReset(String email, String requestIp);
    void confirmReset(String token, String newPassword, String requestIp);
}
