package com.abhay.lms.service;

import com.abhay.lms.dto.auth.AuthDtos.*;
import com.abhay.lms.entity.auth.*;
import com.abhay.lms.exception.ResourceNotFoundException;
import com.abhay.lms.repository.InvitationRepository;
import com.abhay.lms.repository.RefreshTokenRepository;
import com.abhay.lms.repository.UserRepository;
import com.abhay.lms.security.JwtService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Service
public class AdminUserService {

    private final UserRepository userRepository;
    private final InvitationRepository invitationRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final JwtService jwtService;
    private final EmailService emailService;
    private final long invitationExpirationHours;
    private final String frontendUrl;

    public AdminUserService(
            UserRepository userRepository,
            InvitationRepository invitationRepository,
            RefreshTokenRepository refreshTokenRepository,
            JwtService jwtService,
            EmailService emailService,
            @Value("${app.auth.invitation-expiration-hours:72}") long invitationExpirationHours,
            @Value("${app.frontend-url:http://localhost:5173}") String frontendUrl
    ) {
        this.userRepository = userRepository;
        this.invitationRepository = invitationRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.jwtService = jwtService;
        this.emailService = emailService;
        this.invitationExpirationHours = invitationExpirationHours;
        this.frontendUrl = frontendUrl.endsWith("/") ? frontendUrl.substring(0, frontendUrl.length() - 1) : frontendUrl;
    }

    public UserStatsResponse getStats() {
        long totalUsers = userRepository.count();
        long totalStudents = userRepository.countByRole(Role.STUDENT);
        long totalTeachers = userRepository.countByRole(Role.TEACHER);
        long totalAdmins = userRepository.countByRole(Role.ADMIN);
        long activeUsers = userRepository.countByAccountStatus(AccountStatus.ACTIVE);
        long pendingInvitations = invitationRepository.countByStatus(InvitationStatus.PENDING);
        long inactiveUsers = userRepository.countByAccountStatus(AccountStatus.INACTIVE)
                + userRepository.countByAccountStatus(AccountStatus.SUSPENDED);

        return new UserStatsResponse(
                totalUsers,
                totalStudents,
                totalTeachers,
                totalAdmins,
                activeUsers,
                pendingInvitations,
                inactiveUsers
        );
    }

    public Page<UserResponse> listUsers(String search, Role role, AccountStatus status, PortalType portal, int page, int size) {
        String normalizedSearch = (search != null && !search.isBlank()) ? search.trim() : null;
        PageRequest pageable = PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 100), Sort.by(Sort.Direction.DESC, "createdAt"));
        return userRepository.searchUsers(normalizedSearch, role, status, portal, pageable).map(UserResponse::from);
    }

    public UserResponse getUser(Long id) {
        UserEntity user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
        return UserResponse.from(user);
    }

    @Transactional
    public UserResponse updateUser(Long id, UserUpdateRequest req, Long actorUserId) {
        UserEntity user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));

        if (user.getId().equals(actorUserId)) {
            if (req.role() != null && req.role() != Role.ADMIN) {
                throw new IllegalArgumentException("You cannot demote your own administrator role.");
            }
            if (req.accountStatus() != null && req.accountStatus() != AccountStatus.ACTIVE) {
                throw new IllegalArgumentException("You cannot deactivate your own administrator account.");
            }
            if (Boolean.TRUE.equals(req.portalAccessRevoked())) {
                throw new IllegalArgumentException("You cannot revoke your own portal access.");
            }
        }

        if (req.fullName() != null && !req.fullName().isBlank()) {
            user.setFullName(req.fullName().trim());
        }
        if (req.role() != null) {
            user.setRole(req.role());
        }
        if (req.assignedPortal() != null) {
            user.setAssignedPortal(req.assignedPortal());
        } else if (req.role() != null) {
            user.setAssignedPortal(defaultPortalForRole(req.role()));
        }
        if (req.accountStatus() != null) {
            user.setAccountStatus(req.accountStatus());
            if (req.accountStatus() != AccountStatus.ACTIVE) {
                refreshTokenRepository.revokeAllByUser(user);
            }
        }
        if (req.portalAccessRevoked() != null) {
            user.setPortalAccessRevoked(req.portalAccessRevoked());
            if (Boolean.TRUE.equals(req.portalAccessRevoked())) {
                refreshTokenRepository.revokeAllByUser(user);
            }
        }

        return UserResponse.from(userRepository.save(user));
    }

    @Transactional
    public UserResponse updateUserStatus(Long id, AccountStatus newStatus, Long actorUserId) {
        return updateUser(id, new UserUpdateRequest(null, null, null, newStatus, null), actorUserId);
    }

    @Transactional
    public UserResponse updatePortalAccess(Long id, boolean revoked, Long actorUserId) {
        return updateUser(id, new UserUpdateRequest(null, null, null, null, revoked), actorUserId);
    }

    public Page<InvitationResponse> listInvitations(String search, InvitationStatus status, int page, int size) {
        String normalizedSearch = (search != null && !search.isBlank()) ? search.trim() : null;
        PageRequest pageable = PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 100), Sort.by(Sort.Direction.DESC, "createdAt"));
        return invitationRepository.searchInvitations(normalizedSearch, status, pageable).map(InvitationResponse::from);
    }

    @Transactional
    public Map<String, Object> createInvitation(InvitationCreateRequest req, String invitedByEmail) {
        String cleanEmail = req.email().trim().toLowerCase();
        PortalType portal = req.assignedPortal() != null ? req.assignedPortal() : defaultPortalForRole(req.role());

        // Revoke any prior pending invitations for this email so only the latest token is active
        invitationRepository.findByEmailIgnoreCaseOrderByCreatedAtDesc(cleanEmail).stream()
                .filter(i -> i.getStatus() == InvitationStatus.PENDING)
                .forEach(i -> {
                    i.setStatus(InvitationStatus.REVOKED);
                    invitationRepository.save(i);
                });

        String rawToken = jwtService.generateOpaqueToken();
        InvitationEntity invitation = InvitationEntity.builder()
                .email(cleanEmail)
                .fullName(req.fullName().trim())
                .role(req.role())
                .assignedPortal(portal)
                .tokenHash(jwtService.hashToken(rawToken))
                .status(InvitationStatus.PENDING)
                .expiresAt(LocalDateTime.now().plusHours(invitationExpirationHours))
                .invitedByEmail(invitedByEmail)
                .build();

        invitation = invitationRepository.save(invitation);
        boolean emailSent = emailService.sendInvitationEmail(invitation, rawToken);

        Map<String, Object> result = new HashMap<>();
        result.put("invitation", InvitationResponse.from(invitation));
        result.put("emailSent", emailSent);
        result.put("inviteLink", frontendUrl + "/accept-invitation?token=" + rawToken);
        return result;
    }

    @Transactional
    public Map<String, Object> resendInvitation(Long invitationId, String actorEmail) {
        InvitationEntity existing = invitationRepository.findById(invitationId)
                .orElseThrow(() -> new ResourceNotFoundException("Invitation not found with id: " + invitationId));

        if (existing.getStatus() == InvitationStatus.ACCEPTED) {
            throw new IllegalArgumentException("Cannot resend an invitation that has already been accepted.");
        }

        String rawToken = jwtService.generateOpaqueToken();
        existing.setTokenHash(jwtService.hashToken(rawToken));
        existing.setStatus(InvitationStatus.PENDING);
        existing.setExpiresAt(LocalDateTime.now().plusHours(invitationExpirationHours));
        existing.setInvitedByEmail(actorEmail);
        existing = invitationRepository.save(existing);

        boolean emailSent = emailService.sendInvitationEmail(existing, rawToken);
        Map<String, Object> result = new HashMap<>();
        result.put("invitation", InvitationResponse.from(existing));
        result.put("emailSent", emailSent);
        result.put("inviteLink", frontendUrl + "/accept-invitation?token=" + rawToken);
        return result;
    }

    @Transactional
    public InvitationResponse revokeInvitation(Long invitationId) {
        InvitationEntity existing = invitationRepository.findById(invitationId)
                .orElseThrow(() -> new ResourceNotFoundException("Invitation not found with id: " + invitationId));

        if (existing.getStatus() == InvitationStatus.ACCEPTED) {
            throw new IllegalArgumentException("Cannot revoke an invitation that has already been accepted.");
        }

        existing.setStatus(InvitationStatus.REVOKED);
        return InvitationResponse.from(invitationRepository.save(existing));
    }

    private PortalType defaultPortalForRole(Role role) {
        return switch (role) {
            case ADMIN -> PortalType.ADMIN;
            case TEACHER -> PortalType.TEACHER;
            case STUDENT -> PortalType.STUDENT;
        };
    }
}
