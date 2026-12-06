package com.abhay.lms.dto.auth;

import com.abhay.lms.entity.auth.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

public class AuthDtos {

    public record GoogleAuthRequest(
            @NotBlank(message = "Google ID token is required") String idToken,
            PortalType portal,
            String inviteToken
    ) {}

    public record PasswordLoginRequest(
            @NotBlank(message = "Email is required") @Email String email,
            @NotBlank(message = "Password is required") String password,
            PortalType portal
    ) {}

    public record StudentRegisterRequest(
            @NotBlank(message = "Full name is required") String fullName,
            @NotBlank(message = "Email is required") @Email String email,
            @NotBlank(message = "Password is required") String password
    ) {}

    public record RefreshRequest(String refreshToken) {}

    public record PortalCheckRequest(@NotNull PortalType portal) {}

    public record UserResponse(
            Long id,
            String googleId,
            String fullName,
            String email,
            String profilePicture,
            Role role,
            PortalType assignedPortal,
            AccountStatus accountStatus,
            Boolean portalAccessRevoked,
            Boolean emailVerified,
            LocalDateTime createdAt,
            LocalDateTime lastLoginAt
    ) {
        public static UserResponse from(UserEntity u) {
            return new UserResponse(
                    u.getId(),
                    u.getGoogleId(),
                    u.getFullName(),
                    u.getEmail(),
                    u.getProfilePicture(),
                    u.getRole(),
                    u.getAssignedPortal(),
                    u.getAccountStatus(),
                    u.getPortalAccessRevoked(),
                    u.getEmailVerified(),
                    u.getCreatedAt(),
                    u.getLastLoginAt()
            );
        }
    }

    public record InvitationCreateRequest(
            @NotBlank(message = "Full name is required") String fullName,
            @NotBlank(message = "Email is required") @Email(message = "Valid email address is required") String email,
            @NotNull(message = "Role is required") Role role,
            PortalType assignedPortal
    ) {}

    public record UserUpdateRequest(
            String fullName,
            Role role,
            PortalType assignedPortal,
            AccountStatus accountStatus,
            Boolean portalAccessRevoked
    ) {}

    public record StatusUpdateRequest(@NotNull AccountStatus accountStatus) {}

    public record PortalRevokeRequest(@NotNull Boolean revoked) {}

    public record InvitationResponse(
            Long id,
            String email,
            String fullName,
            Role role,
            PortalType assignedPortal,
            InvitationStatus status,
            LocalDateTime expiresAt,
            LocalDateTime acceptedAt,
            String invitedByEmail,
            LocalDateTime createdAt
    ) {
        public static InvitationResponse from(InvitationEntity i) {
            return new InvitationResponse(
                    i.getId(),
                    i.getEmail(),
                    i.getFullName(),
                    i.getRole(),
                    i.getAssignedPortal(),
                    i.getStatus(),
                    i.getExpiresAt(),
                    i.getAcceptedAt(),
                    i.getInvitedByEmail(),
                    i.getCreatedAt()
            );
        }
    }

    public record UserStatsResponse(
            long totalUsers,
            long totalStudents,
            long totalTeachers,
            long totalAdmins,
            long activeUsers,
            long pendingInvitations,
            long inactiveUsers
    ) {}
}
