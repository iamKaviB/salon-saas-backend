package com.salonsaas.auth.infrastructure;

import com.salonsaas.auth.api.dto.*;
import com.salonsaas.auth.application.AuthService;
import com.salonsaas.auth.domain.RefreshToken;
import com.salonsaas.auth.domain.User;
import com.salonsaas.auth.domain.UserType;
import com.salonsaas.auth.events.UserLoggedInEvent;
import com.salonsaas.auth.events.UserRegisteredEvent;
import com.salonsaas.shared.events.DomainEventPublisher;
import com.salonsaas.shared.exception.BusinessException;
import com.salonsaas.shared.exception.NotFoundException;
import com.salonsaas.shared.exception.UnauthorizedException;
import com.salonsaas.shared.security.JwtTokenProvider;
import com.salonsaas.tenant.api.dto.CreateTenantRequest;
import com.salonsaas.tenant.api.dto.TenantResponse;
import com.salonsaas.tenant.application.TenantService;
import com.salonsaas.tenant.events.TenantCreatedEvent;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final TenantService tenantService;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final DomainEventPublisher eventPublisher;

    @Value("${app.jwt.refresh-token-ttl}")
    private Duration refreshTokenTtl;

    @Value("${app.jwt.access-token-ttl}")
    private Duration accessTokenTtl;

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    @Override
    @Transactional
    public AuthResponse register(RegisterRequest request, HttpServletResponse response) {
        if (tenantService.subdomainExists(request.subdomain())) {
            throw new BusinessException("Subdomain already taken", HttpStatus.CONFLICT);
        }

        TenantResponse tenant = tenantService.create(
                new CreateTenantRequest(request.subdomain(), request.businessName()));

        String passwordHash = passwordEncoder.encode(request.password());
        User user = User.create(tenant.id(), request.email(), passwordHash,
                request.firstName(), request.lastName(), UserType.OWNER);
        user = userRepository.save(user);

        eventPublisher.publish(
                TenantCreatedEvent.of(tenant.id(), tenant.subdomain(), tenant.businessName()),
                "Tenant", tenant.id().toString()
        );
        eventPublisher.publish(
                UserRegisteredEvent.of(tenant.id(), user.getId(), user.getEmail(), user.getUserType().name()),
                "User", user.getId().toString()
        );

        log.info("Registered new tenant {} and owner {}", tenant.id(), user.getId());

        String rawRefreshToken = generateRefreshToken();
        issueRefreshToken(tenant.id(), user.getId(), rawRefreshToken, response);
        String accessToken = jwtTokenProvider.generateAccessToken(
                user.getId(), tenant.id(), user.getEmail(), user.getUserType().name());

        return AuthResponse.of(accessToken, accessTokenTtl.toSeconds(),
                user.getId(), tenant.id(), user.getEmail(), user.getUserType().name());
    }

    @Override
    @Transactional(noRollbackFor = {UnauthorizedException.class, BusinessException.class})
    public AuthResponse login(LoginRequest request, HttpServletResponse response) {
        TenantResponse tenant = tenantService.getBySubdomain(request.subdomain());

        User user = userRepository.findByTenantIdAndEmail(tenant.id(), request.email())
                .orElseThrow(() -> new UnauthorizedException("Invalid credentials"));

        if (user.isLocked()) {
            throw new BusinessException("Account is temporarily locked. Try again later.", HttpStatus.LOCKED);
        }

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            user.recordFailedLogin();
            userRepository.save(user);
            throw new UnauthorizedException("Invalid credentials");
        }

        user.recordSuccessfulLogin();
        userRepository.save(user);

        eventPublisher.publish(
                UserLoggedInEvent.of(tenant.id(), user.getId(), user.getEmail()),
                "User", user.getId().toString()
        );

        String rawRefreshToken = generateRefreshToken();
        issueRefreshToken(tenant.id(), user.getId(), rawRefreshToken, response);
        String accessToken = jwtTokenProvider.generateAccessToken(
                user.getId(), tenant.id(), user.getEmail(), user.getUserType().name());

        return AuthResponse.of(accessToken, accessTokenTtl.toSeconds(),
                user.getId(), tenant.id(), user.getEmail(), user.getUserType().name());
    }

    @Override
    @Transactional
    public AuthResponse refresh(String rawRefreshToken, HttpServletResponse response) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            throw new UnauthorizedException("Refresh token missing");
        }
        String hash = hashToken(rawRefreshToken);
        RefreshToken existing = refreshTokenRepository.findByTokenHash(hash)
                .orElseThrow(() -> new UnauthorizedException("Invalid refresh token"));

        if (!existing.isValid()) {
            throw new UnauthorizedException("Refresh token is expired or revoked");
        }

        User user = userRepository.findById(existing.getUserId())
                .orElseThrow(() -> new NotFoundException("User", existing.getUserId()));

        String newRaw = generateRefreshToken();
        RefreshToken newToken = issueRefreshTokenEntity(
                existing.getTenantId(), existing.getUserId(), newRaw);
        existing.revoke(newToken.getId());
        refreshTokenRepository.save(existing);

        response.addCookie(buildRefreshCookie(newRaw));

        String accessToken = jwtTokenProvider.generateAccessToken(
                user.getId(), existing.getTenantId(), user.getEmail(), user.getUserType().name());

        return AuthResponse.of(accessToken, accessTokenTtl.toSeconds(),
                user.getId(), existing.getTenantId(), user.getEmail(), user.getUserType().name());
    }

    @Override
    @Transactional
    public void logout(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) return;
        String hash = hashToken(rawRefreshToken);
        refreshTokenRepository.findByTokenHash(hash).ifPresent(rt -> {
            rt.revoke();
            refreshTokenRepository.save(rt);
        });
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse getCurrentUser(UUID userId, UUID tenantId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("User", userId));
        if (!user.getTenantId().equals(tenantId)) {
            throw new UnauthorizedException("Token mismatch");
        }
        return toUserResponse(user);
    }

    private void issueRefreshToken(UUID tenantId, UUID userId, String rawToken, HttpServletResponse response) {
        issueRefreshTokenEntity(tenantId, userId, rawToken);
        response.addCookie(buildRefreshCookie(rawToken));
    }

    private RefreshToken issueRefreshTokenEntity(UUID tenantId, UUID userId, String rawToken) {
        String hash = hashToken(rawToken);
        RefreshToken rt = RefreshToken.create(tenantId, userId, hash, Instant.now().plus(refreshTokenTtl));
        return refreshTokenRepository.save(rt);
    }

    private Cookie buildRefreshCookie(String rawToken) {
        Cookie cookie = new Cookie("refresh_token", rawToken);
        cookie.setHttpOnly(true);
        cookie.setSecure(true);
        cookie.setPath("/api/v1/auth/refresh");
        cookie.setMaxAge((int) refreshTokenTtl.toSeconds());
        return cookie;
    }

    private String generateRefreshToken() {
        byte[] bytes = new byte[48];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String hashToken(String raw) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(raw.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(hash);
        } catch (Exception e) {
            throw new RuntimeException("Failed to hash token", e);
        }
    }

    private UserResponse toUserResponse(User u) {
        return new UserResponse(u.getId(), u.getTenantId(), u.getEmail(),
                u.getFirstName(), u.getLastName(), u.getUserType().name(),
                u.isEmailVerified(), u.getLastLoginAt(), u.getCreatedAt());
    }
}
