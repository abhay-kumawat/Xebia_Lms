package com.abhay.lms.controller;

import com.abhay.lms.dto.auth.AuthDtos.*;
import com.abhay.lms.entity.auth.AccountStatus;
import com.abhay.lms.entity.auth.InvitationStatus;
import com.abhay.lms.entity.auth.PortalType;
import com.abhay.lms.entity.auth.Role;
import com.abhay.lms.response.ApiResponse;
import com.abhay.lms.security.AuthenticatedUserPrincipal;
import com.abhay.lms.service.AdminUserService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminUserController {

    private final AdminUserService adminUserService;

    public AdminUserController(AdminUserService adminUserService) {
        this.adminUserService = adminUserService;
    }

    @GetMapping("/users/stats")
    public ResponseEntity<ApiResponse> getStats() {
        return ResponseEntity.ok(new ApiResponse("User statistics retrieved", adminUserService.getStats()));
    }

    @GetMapping("/users")
    public ResponseEntity<ApiResponse> listUsers(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Role role,
            @RequestParam(required = false) AccountStatus status,
            @RequestParam(required = false) PortalType portal,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        Page<UserResponse> users = adminUserService.listUsers(search, role, status, portal, page, size);
        return ResponseEntity.ok(new ApiResponse("Users retrieved successfully", users));
    }

    @GetMapping("/users/{id}")
    public ResponseEntity<ApiResponse> getUser(@PathVariable Long id) {
        return ResponseEntity.ok(new ApiResponse("User retrieved successfully", adminUserService.getUser(id)));
    }

    @PutMapping("/users/{id}")
    public ResponseEntity<ApiResponse> updateUser(
            @PathVariable Long id,
            @RequestBody UserUpdateRequest request,
            Authentication authentication
    ) {
        Long actorId = extractActorId(authentication);
        UserResponse updated = adminUserService.updateUser(id, request, actorId);
        return ResponseEntity.ok(new ApiResponse("User updated successfully", updated));
    }

    @PatchMapping("/users/{id}/status")
    public ResponseEntity<ApiResponse> updateUserStatus(
            @PathVariable Long id,
            @Valid @RequestBody StatusUpdateRequest request,
            Authentication authentication
    ) {
        Long actorId = extractActorId(authentication);
        UserResponse updated = adminUserService.updateUserStatus(id, request.accountStatus(), actorId);
        return ResponseEntity.ok(new ApiResponse("User status updated", updated));
    }

    @PatchMapping("/users/{id}/portal-access")
    public ResponseEntity<ApiResponse> updatePortalAccess(
            @PathVariable Long id,
            @Valid @RequestBody PortalRevokeRequest request,
            Authentication authentication
    ) {
        Long actorId = extractActorId(authentication);
        UserResponse updated = adminUserService.updatePortalAccess(id, request.revoked(), actorId);
        return ResponseEntity.ok(new ApiResponse("Portal access updated", updated));
    }

    @GetMapping("/invitations")
    public ResponseEntity<ApiResponse> listInvitations(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) InvitationStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        Page<InvitationResponse> invitations = adminUserService.listInvitations(search, status, page, size);
        return ResponseEntity.ok(new ApiResponse("Invitations retrieved successfully", invitations));
    }

    @PostMapping("/invitations")
    public ResponseEntity<ApiResponse> createInvitation(
            @Valid @RequestBody InvitationCreateRequest request,
            Authentication authentication
    ) {
        String actorEmail = extractActorEmail(authentication);
        Map<String, Object> result = adminUserService.createInvitation(request, actorEmail);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new ApiResponse("Invitation created successfully", result));
    }

    @PostMapping("/invitations/{id}/resend")
    public ResponseEntity<ApiResponse> resendInvitation(
            @PathVariable Long id,
            Authentication authentication
    ) {
        String actorEmail = extractActorEmail(authentication);
        Map<String, Object> result = adminUserService.resendInvitation(id, actorEmail);
        return ResponseEntity.ok(new ApiResponse("Invitation resent successfully", result));
    }

    @DeleteMapping("/invitations/{id}")
    public ResponseEntity<ApiResponse> revokeInvitation(@PathVariable Long id) {
        InvitationResponse revoked = adminUserService.revokeInvitation(id);
        return ResponseEntity.ok(new ApiResponse("Invitation revoked", revoked));
    }

    private Long extractActorId(Authentication auth) {
        if (auth != null && auth.getPrincipal() instanceof AuthenticatedUserPrincipal p) {
            return p.id();
        }
        return null;
    }

    private String extractActorEmail(Authentication auth) {
        if (auth != null && auth.getPrincipal() instanceof AuthenticatedUserPrincipal p) {
            return p.email();
        }
        return "admin@xebia.com";
    }
}
