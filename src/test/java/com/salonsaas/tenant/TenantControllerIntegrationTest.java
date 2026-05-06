package com.salonsaas.tenant;

import com.salonsaas.auth.api.dto.AuthResponse;
import com.salonsaas.auth.api.dto.RegisterRequest;
import com.salonsaas.shared.BaseIntegrationTest;
import com.salonsaas.tenant.api.dto.PublicTenantResponse;
import com.salonsaas.tenant.api.dto.TenantResponse;
import com.salonsaas.tenant.api.dto.UpdateTenantRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.*;

import static org.assertj.core.api.Assertions.assertThat;

class TenantControllerIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    private AuthResponse registerAndGetToken(String email, String subdomain) {
        RegisterRequest reg = new RegisterRequest(
                email, "SecurePass1!", "Owner", "Name",
                "Test Salon", subdomain
        );
        return restTemplate.postForEntity(
                baseUrl() + "/api/v1/auth/register", reg, AuthResponse.class
        ).getBody();
    }

    @Test
    void public_subdomain_lookup_works_without_auth() {
        registerAndGetToken("pub@salon.com", "pub-tenant-ctrl-test");

        ResponseEntity<PublicTenantResponse> resp = restTemplate.getForEntity(
                baseUrl() + "/api/v1/public/tenants/by-subdomain/pub-tenant-ctrl-test",
                PublicTenantResponse.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody().subdomain()).isEqualTo("pub-tenant-ctrl-test");
    }

    @Test
    void public_lookup_of_nonexistent_subdomain_returns_404() {
        ResponseEntity<String> resp = restTemplate.getForEntity(
                baseUrl() + "/api/v1/public/tenants/by-subdomain/does-not-exist-xyz",
                String.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void authenticated_get_me_returns_correct_tenant() {
        AuthResponse auth = registerAndGetToken("me-tenant@salon.com", "me-tenant-ctrl-test");

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(auth.accessToken());
        HttpEntity<Void> entity = new HttpEntity<>(headers);

        ResponseEntity<TenantResponse> resp = restTemplate.exchange(
                baseUrl() + "/api/v1/tenants/me", HttpMethod.GET, entity, TenantResponse.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody().subdomain()).isEqualTo("me-tenant-ctrl-test");
        assertThat(resp.getBody().id()).isEqualTo(auth.tenantId());
    }

    @Test
    void unauthenticated_get_me_returns_401() {
        ResponseEntity<String> resp = restTemplate.getForEntity(
                baseUrl() + "/api/v1/tenants/me", String.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void owner_can_update_tenant_settings() {
        AuthResponse auth = registerAndGetToken("update-tenant@salon.com", "update-tenant-ctrl-test");

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(auth.accessToken());
        headers.setContentType(MediaType.APPLICATION_JSON);

        UpdateTenantRequest update = new UpdateTenantRequest(
                "Updated Salon Name", "America/New_York", "EUR", null);
        HttpEntity<UpdateTenantRequest> entity = new HttpEntity<>(update, headers);

        ResponseEntity<TenantResponse> resp = restTemplate.exchange(
                baseUrl() + "/api/v1/tenants/me", HttpMethod.PATCH, entity, TenantResponse.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody().businessName()).isEqualTo("Updated Salon Name");
        assertThat(resp.getBody().timezone()).isEqualTo("America/New_York");
        assertThat(resp.getBody().currency()).isEqualTo("EUR");
    }
}
