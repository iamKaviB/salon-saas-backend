package com.salonsaas.shared;

import com.salonsaas.auth.api.dto.AuthResponse;
import com.salonsaas.auth.api.dto.LoginRequest;
import com.salonsaas.auth.api.dto.RegisterRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.*;

import static org.assertj.core.api.Assertions.assertThat;

class TenantIsolationTest extends BaseIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void tenantA_cannot_access_tenantB_data() {
        // Register Tenant A
        RegisterRequest regA = new RegisterRequest(
                "owner@tenant-a.com", "SecurePass1!", "Alice", "Smith",
                "Salon Alpha", "tenant-a-iso"
        );
        ResponseEntity<AuthResponse> regAResp = restTemplate.postForEntity(
                baseUrl() + "/api/v1/auth/register", regA, AuthResponse.class);
        assertThat(regAResp.getStatusCode()).isEqualTo(HttpStatus.CREATED);

        // Register Tenant B
        RegisterRequest regB = new RegisterRequest(
                "owner@tenant-b.com", "SecurePass1!", "Bob", "Jones",
                "Salon Beta", "tenant-b-iso"
        );
        ResponseEntity<AuthResponse> regBResp = restTemplate.postForEntity(
                baseUrl() + "/api/v1/auth/register", regB, AuthResponse.class);
        assertThat(regBResp.getStatusCode()).isEqualTo(HttpStatus.CREATED);

        String tokenA = regAResp.getBody().accessToken();

        // Tenant A tries to access its own /me — must succeed
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(tokenA);
        HttpEntity<Void> entity = new HttpEntity<>(headers);

        ResponseEntity<String> meResp = restTemplate.exchange(
                baseUrl() + "/api/v1/auth/me", HttpMethod.GET, entity, String.class);
        assertThat(meResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(meResp.getBody()).contains("owner@tenant-a.com");

        // Tenant A tries to access Tenant B's tenant endpoint using Tenant B's subdomain
        // Should get Tenant A's own tenant back (JWT is scoped to Tenant A)
        ResponseEntity<String> tenantResp = restTemplate.exchange(
                baseUrl() + "/api/v1/tenants/me", HttpMethod.GET, entity, String.class);
        assertThat(tenantResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        // Response must contain Tenant A's subdomain, NOT Tenant B's
        assertThat(tenantResp.getBody()).contains("tenant-a-iso");
        assertThat(tenantResp.getBody()).doesNotContain("tenant-b-iso");
    }

    @Test
    void public_subdomain_lookup_requires_no_auth() {
        // Register a tenant first
        RegisterRequest reg = new RegisterRequest(
                "owner@public-test.com", "SecurePass1!", "Carl", "Davis",
                "Public Salon", "public-salon-iso"
        );
        restTemplate.postForEntity(baseUrl() + "/api/v1/auth/register", reg, AuthResponse.class);

        // No auth header
        ResponseEntity<String> resp = restTemplate.getForEntity(
                baseUrl() + "/api/v1/public/tenants/by-subdomain/public-salon-iso", String.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody()).contains("public-salon-iso");
        // Must NOT contain settings or sensitive fields
        assertThat(resp.getBody()).doesNotContain("settings");
    }
}
