package com.salonsaas.auth;

import com.salonsaas.auth.api.dto.*;
import com.salonsaas.shared.BaseIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.*;

import static org.assertj.core.api.Assertions.assertThat;

class AuthControllerIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void register_creates_tenant_and_user_returns_token() {
        RegisterRequest request = new RegisterRequest(
                "owner@mysalon.com", "SecurePass1!", "Jane", "Doe",
                "My Salon", "my-salon-auth-test"
        );

        ResponseEntity<AuthResponse> response = restTemplate.postForEntity(
                baseUrl() + "/api/v1/auth/register", request, AuthResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        AuthResponse body = response.getBody();
        assertThat(body).isNotNull();
        assertThat(body.accessToken()).isNotBlank();
        assertThat(body.tokenType()).isEqualTo("Bearer");
        assertThat(body.userType()).isEqualTo("OWNER");
        assertThat(body.userId()).isNotNull();
        assertThat(body.tenantId()).isNotNull();
    }

    @Test
    void login_returns_valid_jwt_with_correct_claims() {
        // Register first
        RegisterRequest reg = new RegisterRequest(
                "login@mysalon.com", "SecurePass1!", "John", "Smith",
                "Login Salon", "login-salon-auth-test"
        );
        restTemplate.postForEntity(baseUrl() + "/api/v1/auth/register", reg, AuthResponse.class);

        // Login
        LoginRequest login = new LoginRequest("login@mysalon.com", "SecurePass1!", "login-salon-auth-test");
        ResponseEntity<AuthResponse> resp = restTemplate.postForEntity(
                baseUrl() + "/api/v1/auth/login", login, AuthResponse.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody().accessToken()).isNotBlank();
        assertThat(resp.getBody().email()).isEqualTo("login@mysalon.com");
    }

    @Test
    void failed_logins_increment_counter_and_lock_account() {
        RegisterRequest reg = new RegisterRequest(
                "lockme@salon.com", "SecurePass1!", "Lock", "Me",
                "Lock Salon", "lock-me-auth-test"
        );
        restTemplate.postForEntity(baseUrl() + "/api/v1/auth/register", reg, AuthResponse.class);

        LoginRequest badLogin = new LoginRequest("lockme@salon.com", "WrongPassword!", "lock-me-auth-test");

        // 5 failed attempts
        for (int i = 0; i < 5; i++) {
            ResponseEntity<String> r = restTemplate.postForEntity(
                    baseUrl() + "/api/v1/auth/login", badLogin, String.class);
            assertThat(r.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        }

        // 6th attempt — account locked
        ResponseEntity<String> lockedResp = restTemplate.postForEntity(
                baseUrl() + "/api/v1/auth/login", badLogin, String.class);
        assertThat(lockedResp.getStatusCode()).isEqualTo(HttpStatus.LOCKED);
    }

    @Test
    void me_endpoint_returns_user_info_with_valid_token() {
        RegisterRequest reg = new RegisterRequest(
                "me@salon.com", "SecurePass1!", "Me", "User",
                "Me Salon", "me-salon-auth-test"
        );
        ResponseEntity<AuthResponse> regResp = restTemplate.postForEntity(
                baseUrl() + "/api/v1/auth/register", reg, AuthResponse.class);
        String token = regResp.getBody().accessToken();

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        HttpEntity<Void> entity = new HttpEntity<>(headers);

        ResponseEntity<UserResponse> meResp = restTemplate.exchange(
                baseUrl() + "/api/v1/auth/me", HttpMethod.GET, entity, UserResponse.class);

        assertThat(meResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(meResp.getBody().email()).isEqualTo("me@salon.com");
        assertThat(meResp.getBody().userType()).isEqualTo("OWNER");
    }

    @Test
    void expired_or_invalid_token_is_rejected() {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth("not.a.valid.token");
        HttpEntity<Void> entity = new HttpEntity<>(headers);

        ResponseEntity<String> resp = restTemplate.exchange(
                baseUrl() + "/api/v1/auth/me", HttpMethod.GET, entity, String.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void duplicate_subdomain_registration_is_rejected() {
        RegisterRequest reg1 = new RegisterRequest(
                "first@salon.com", "SecurePass1!", "First", "Owner",
                "First Salon", "dup-subdomain-test"
        );
        RegisterRequest reg2 = new RegisterRequest(
                "second@salon.com", "SecurePass1!", "Second", "Owner",
                "Second Salon", "dup-subdomain-test"
        );

        ResponseEntity<AuthResponse> r1 = restTemplate.postForEntity(
                baseUrl() + "/api/v1/auth/register", reg1, AuthResponse.class);
        assertThat(r1.getStatusCode()).isEqualTo(HttpStatus.CREATED);

        ResponseEntity<String> r2 = restTemplate.postForEntity(
                baseUrl() + "/api/v1/auth/register", reg2, String.class);
        assertThat(r2.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }
}
