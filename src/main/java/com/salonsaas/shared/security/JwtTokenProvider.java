package com.salonsaas.shared.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.UUID;

@Component
@Slf4j
public class JwtTokenProvider {

    private final PrivateKey privateKey;
    private final PublicKey publicKey;
    private final Duration accessTokenTtl;
    private final String issuer;

    public JwtTokenProvider(
            @Value("${app.jwt.private-key-path}") String privateKeyPath,
            @Value("${app.jwt.public-key-path}") String publicKeyPath,
            @Value("${app.jwt.access-token-ttl}") Duration accessTokenTtl,
            @Value("${app.jwt.issuer}") String issuer
    ) throws Exception {
        this.accessTokenTtl = accessTokenTtl;
        this.issuer = issuer;

        Path privPath = Path.of(privateKeyPath);
        Path pubPath = Path.of(publicKeyPath);

        if (!Files.exists(privPath) || !Files.exists(pubPath)) {
            JwtKeyGenerator.generateAndSave(privPath, pubPath);
            log.info("Generated new RS256 key pair at {}", privPath.getParent());
        }

        KeyFactory kf = KeyFactory.getInstance("RSA");

        String privPem = cleanPem(Files.readString(privPath));
        byte[] privBytes = Base64.getDecoder().decode(privPem);
        this.privateKey = kf.generatePrivate(new PKCS8EncodedKeySpec(privBytes));

        String pubPem = cleanPem(Files.readString(pubPath));
        byte[] pubBytes = Base64.getDecoder().decode(pubPem);
        this.publicKey = kf.generatePublic(new X509EncodedKeySpec(pubBytes));
    }

    public String generateAccessToken(UUID userId, UUID tenantId, String email, String userType) {
        Instant now = Instant.now();
        return Jwts.builder()
                .id(UUID.randomUUID().toString())
                .issuer(issuer)
                .subject(userId.toString())
                .claim("tenant_id", tenantId.toString())
                .claim("email", email)
                .claim("user_type", userType)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(accessTokenTtl)))
                .signWith(privateKey)
                .compact();
    }

    public boolean validateToken(String token) {
        try {
            Jwts.parser().verifyWith(publicKey).build().parseSignedClaims(token);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            log.debug("Invalid JWT: {}", e.getMessage());
            return false;
        }
    }

    public Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(publicKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public UUID getUserId(String token) {
        return UUID.fromString(parseClaims(token).getSubject());
    }

    public UUID getTenantId(String token) {
        return UUID.fromString((String) parseClaims(token).get("tenant_id"));
    }

    public String getUserType(String token) {
        return (String) parseClaims(token).get("user_type");
    }

    private String cleanPem(String pem) {
        return pem.replaceAll("-----[^-]+-----", "").replaceAll("\\s", "");
    }
}
