package com.abhay.lms.controller;

import com.abhay.lms.dto.auth.AuthDtos.*;
import com.abhay.lms.response.ApiResponse;
import com.abhay.lms.security.AuthenticatedUserPrincipal;
import com.abhay.lms.security.JwtAuthenticationFilter;
import com.abhay.lms.service.AuthService;
import com.abhay.lms.service.AuthService.AuthSessionPayload;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private static final String REFRESH_COOKIE_NAME = "xebia_refresh_token";

    private final AuthService authService;
    private final String googleClientId;
    private final boolean allowPasswordLogin;
    private final boolean cookieSecure;

    public AuthController(
            AuthService authService,
            @Value("${app.auth.google-client-id:}") String googleClientId,
            @Value("${app.auth.allow-password-login:true}") boolean allowPasswordLogin,
            @Value("${app.auth.cookie-secure:false}") boolean cookieSecure
    ) {
        this.authService = authService;
        this.googleClientId = googleClientId != null ? googleClientId.trim() : "";
        this.allowPasswordLogin = allowPasswordLogin;
        this.cookieSecure = cookieSecure;
    }

    @GetMapping("/config")
    public ResponseEntity<ApiResponse> getAuthConfig() {
        Map<String, Object> config = new HashMap<>();
        config.put("googleClientId", googleClientId);
        config.put("googleEnabled", !googleClientId.isEmpty());
        config.put("passwordLoginEnabled", allowPasswordLogin);
        return ResponseEntity.ok(new ApiResponse("Auth configuration loaded", config));
    }

    @PostMapping("/google")
    public ResponseEntity<ApiResponse> googleSignIn(
            @Valid @RequestBody GoogleAuthRequest request,
            HttpServletResponse response
    ) {
        try {
            AuthSessionPayload session = authService.authenticateWithGoogle(request);
            attachSessionCookies(response, session);
            return ResponseEntity.ok(new ApiResponse("Google authentication successful", toPayloadMap(session)));
        } catch (AccessDeniedException ade) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(new ApiResponse(ade.getMessage(), null));
        } catch (SecurityException se) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(new ApiResponse(se.getMessage(), null));
        } catch (IllegalStateException ise) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(new ApiResponse(ise.getMessage(), null));
        }
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse> login(
            @Valid @RequestBody PasswordLoginRequest request,
            HttpServletResponse response
    ) {
        try {
            AuthSessionPayload session = authService.loginWithPassword(request);
            attachSessionCookies(response, session);
            return ResponseEntity.ok(new ApiResponse("Login successful", toPayloadMap(session)));
        } catch (AccessDeniedException ade) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(new ApiResponse(ade.getMessage(), null));
        } catch (IllegalArgumentException iae) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(new ApiResponse(iae.getMessage(), null));
        }
    }

    @PostMapping("/register")
    public ResponseEntity<ApiResponse> registerStudent(@Valid @RequestBody StudentRegisterRequest request) {
        UserResponse user = authService.registerStudentWithPassword(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new ApiResponse("Student registered successfully", user));
    }

    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse> refresh(
            @RequestBody(required = false) RefreshRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse response
    ) {
        String rawRefreshToken = (request != null && request.refreshToken() != null && !request.refreshToken().isBlank())
                ? request.refreshToken()
                : extractCookie(httpRequest, REFRESH_COOKIE_NAME);

        try {
            AuthSessionPayload session = authService.refreshAccessToken(rawRefreshToken);
            attachAccessCookie(response, session.accessToken(), session.expiresIn());
            return ResponseEntity.ok(new ApiResponse("Token refreshed successfully", toPayloadMap(session)));
        } catch (AccessDeniedException ade) {
            clearSessionCookies(response);
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(new ApiResponse(ade.getMessage(), null));
        } catch (SecurityException se) {
            clearSessionCookies(response);
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(new ApiResponse(se.getMessage(), null));
        }
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiResponse> logout(
            @RequestBody(required = false) RefreshRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse response
    ) {
        String rawRefreshToken = (request != null && request.refreshToken() != null && !request.refreshToken().isBlank())
                ? request.refreshToken()
                : extractCookie(httpRequest, REFRESH_COOKIE_NAME);
        authService.logout(rawRefreshToken);
        clearSessionCookies(response);
        return ResponseEntity.ok(new ApiResponse("Logged out successfully", null));
    }

    @GetMapping({"/me", "/profile"})
    public ResponseEntity<ApiResponse> getCurrentUser(Authentication authentication) {
        if (authentication == null || !(authentication.getPrincipal() instanceof AuthenticatedUserPrincipal principal)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new ApiResponse("Authentication required", null));
        }
        try {
            UserResponse profile = authService.getUserProfile(principal.id());
            return ResponseEntity.ok(new ApiResponse("Profile retrieved successfully", profile));
        } catch (AccessDeniedException ade) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(new ApiResponse(ade.getMessage(), null));
        }
    }

    @PostMapping("/portal-check")
    public ResponseEntity<ApiResponse> checkPortalAccess(
            @Valid @RequestBody PortalCheckRequest request,
            Authentication authentication
    ) {
        if (authentication == null || !(authentication.getPrincipal() instanceof AuthenticatedUserPrincipal principal)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new ApiResponse("Authentication required", null));
        }
        authService.verifyPortalAccessForUser(principal.id(), request.portal());
        return ResponseEntity.ok(new ApiResponse("Portal access authorized", Map.of("authorized", true, "portal", request.portal())));
    }

    @GetMapping("/invitations/verify")
    public ResponseEntity<ApiResponse> verifyInvitation(@RequestParam String token) {
        InvitationResponse invitation = authService.verifyInvitation(token);
        return ResponseEntity.ok(new ApiResponse("Invitation verified", invitation));
    }

    private void attachSessionCookies(HttpServletResponse response, AuthSessionPayload session) {
        attachAccessCookie(response, session.accessToken(), session.expiresIn());
        ResponseCookie refreshCookie = ResponseCookie.from(REFRESH_COOKIE_NAME, session.refreshToken())
                .httpOnly(true)
                .secure(cookieSecure)
                .path("/api/auth")
                .sameSite("Lax")
                .maxAge(7 * 24 * 3600L)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, refreshCookie.toString());
    }

    private void attachAccessCookie(HttpServletResponse response, String accessToken, long maxAgeSeconds) {
        ResponseCookie accessCookie = ResponseCookie.from(JwtAuthenticationFilter.ACCESS_COOKIE_NAME, accessToken)
                .httpOnly(true)
                .secure(cookieSecure)
                .path("/")
                .sameSite("Lax")
                .maxAge(maxAgeSeconds)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, accessCookie.toString());
    }

    private void clearSessionCookies(HttpServletResponse response) {
        ResponseCookie clearAccess = ResponseCookie.from(JwtAuthenticationFilter.ACCESS_COOKIE_NAME, "")
                .httpOnly(true)
                .secure(cookieSecure)
                .path("/")
                .sameSite("Lax")
                .maxAge(0)
                .build();
        ResponseCookie clearRefresh = ResponseCookie.from(REFRESH_COOKIE_NAME, "")
                .httpOnly(true)
                .secure(cookieSecure)
                .path("/api/auth")
                .sameSite("Lax")
                .maxAge(0)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, clearAccess.toString());
        response.addHeader(HttpHeaders.SET_COOKIE, clearRefresh.toString());
    }

    private String extractCookie(HttpServletRequest request, String name) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) return null;
        for (Cookie cookie : cookies) {
            if (name.equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }

    private Map<String, Object> toPayloadMap(AuthSessionPayload session) {
        Map<String, Object> data = new HashMap<>();
        data.put("accessToken", session.accessToken());
        data.put("refreshToken", session.refreshToken());
        data.put("expiresIn", session.expiresIn());
        data.put("user", session.user());
        return data;
    }
}
