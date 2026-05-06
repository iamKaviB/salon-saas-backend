package com.salonsaas.auth.application;

import com.salonsaas.auth.api.dto.*;
import jakarta.servlet.http.HttpServletResponse;

import java.util.UUID;

public interface AuthService {

    AuthResponse register(RegisterRequest request, HttpServletResponse response);

    AuthResponse login(LoginRequest request, HttpServletResponse response);

    AuthResponse refresh(String refreshToken, HttpServletResponse response);

    void logout(String refreshToken);

    UserResponse getCurrentUser(UUID userId, UUID tenantId);
}
