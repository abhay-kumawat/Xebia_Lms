package com.abhay.lms.service;

import com.abhay.lms.dto.auth.AuthDtos.*;
import com.abhay.lms.entity.auth.*;
import com.abhay.lms.repository.InvitationRepository;
import com.abhay.lms.repository.RefreshTokenRepository;
import com.abhay.lms.repository.UserRepository;
import com.abhay.lms.security.GoogleTokenVerifierService;
import com.abhay.lms.security.GoogleTokenVerifierService.GoogleUserInfo;
import com.abhay.lms.security.JwtService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final InvitationRepository invitationRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final GoogleTokenVerifierService googleTokenVerifier;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;
    private final boolean allowPasswordLogin;
    private final boolean studentAutoActivate;

    public AuthService(
            UserRepository userRepository,
            InvitationRepository invitationRepository,
            RefreshTokenRepository refreshTokenRepository,
            GoogleTokenVerifierService googleTokenVerifier,
            JwtService jwtService,
            PasswordEncoder passwordEncoder,
            @Value("${app.auth.allow-password-login:true}") boolean allowPasswordLogin,
            @Value("${app.auth.student-auto-activate:true}") boolean studentAutoActivate
    ) {
        this.userRepository = userRepository;
        this.invitationRepository = invitationRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.googleTokenVerifier = googleTokenVerifier;
        this.jwtService = jwtService;
        this.passwordEncoder = passwordEncoder;
        this.allowPasswordLogin = allowPasswordLogin;
        this.studentAutoActivate = studentAutoActivate;
    }

    public record AuthSessionPayload(
            String accessToken,
            String refreshToken,
            long expiresIn,
            UserResponse user
    ) {}

    @Transactional
    public AuthSessionPayload authenticateWithGoogle(GoogleAuthRequest request) {
        GoogleUserInfo googleUser = googleTokenVerifier.verifyIdToken(request.idToken());
        PortalType requestedPortal = request.portal() != null ? request.portal() : PortalType.STUDENT;

        Optional<UserEntity> existingByGoogle = userRepository.findByGoogleId(googleUser.googleId());
        Optional<UserEntity> existingByEmail = existingByGoogle.isPresent()
                ? existingByGoogle
                : userRepository.findByEmailIgnoreCase(googleUser.email());

        UserEntity user;
        if (existingByEmail.isPresent()) {
            user = existingByEmail.get();

            // Prevent duplicate account / bind Google ID safely on first Google login
            if (user.getGoogleId() != null && !user.getGoogleId().equals(googleUser.googleId())) {
                throw new AccessDeniedException("This email is already linked to a different Google identity.");
            }
            if (user.getGoogleId() == null) {
                user.setGoogleId(googleUser.googleId());
            }
            if (googleUser.pictureUrl() != null && !googleUser.pictureUrl().isBlank()) {
                user.setProfilePicture(googleUser.pictureUrl());
            }
            if (user.getFullName() == null || user.getFullName().isBlank()) {
                user.setFullName(googleUser.fullName());
            }
            user.setEmailVerified(true);

            // If a pending user signs in via a valid invitation link, promote/activate according to invitation
            if (request.inviteToken() != null && !request.inviteToken().isBlank()) {
                InvitationEntity inv = validateAndConsumeInvitationByToken(request.inviteToken(), googleUser.email());
                user.setRole(inv.getRole());
                user.setAssignedPortal(inv.getAssignedPortal());
                user.setAccountStatus(AccountStatus.ACTIVE);
                user.setPortalAccessRevoked(false);
            }

            validateAccountActive(user);
            validatePortalAuthorization(user, requestedPortal);

            user.setLastLoginAt(LocalDateTime.now());
            user = userRepository.save(user);
        } else {
            user = provisionNewGoogleUser(googleUser, requestedPortal, request.inviteToken());
        }

        return issueSessionTokens(user);
    }

    private UserEntity provisionNewGoogleUser(GoogleUserInfo googleUser, PortalType requestedPortal, String rawInviteToken) {
        InvitationEntity validInvitation = null;

        if (rawInviteToken != null && !rawInviteToken.isBlank()) {
            validInvitation = validateAndConsumeInvitationByToken(rawInviteToken, googleUser.email());
        } else if (requestedPortal == PortalType.TEACHER || requestedPortal == PortalType.ADMIN) {
            Optional<InvitationEntity> pendingOpt = invitationRepository
                    .findFirstByEmailIgnoreCaseAndStatusOrderByCreatedAtDesc(googleUser.email(), InvitationStatus.PENDING);
            if (pendingOpt.isPresent()) {
                InvitationEntity inv = pendingOpt.get();
                if (inv.getExpiresAt().isBefore(LocalDateTime.now())) {
                    inv.setStatus(InvitationStatus.EXPIRED);
                    invitationRepository.save(inv);
                    throw new AccessDeniedException("Your invitation has expired. Please request a new invitation from an administrator.");
                }
                inv.setStatus(InvitationStatus.ACCEPTED);
                inv.setAcceptedAt(LocalDateTime.now());
                validInvitation = invitationRepository.save(inv);
            }
        }

        if (validInvitation != null) {
            UserEntity invitedUser = UserEntity.builder()
                    .googleId(googleUser.googleId())
                    .email(googleUser.email())
                    .fullName(googleUser.fullName())
                    .profilePicture(googleUser.pictureUrl())
                    .role(validInvitation.getRole())
                    .assignedPortal(validInvitation.getAssignedPortal())
                    .accountStatus(AccountStatus.ACTIVE)
                    .portalAccessRevoked(false)
                    .emailVerified(true)
                    .lastLoginAt(LocalDateTime.now())
                    .build();

            validatePortalAuthorization(invitedUser, requestedPortal);
            return userRepository.save(invitedUser);
        }

        // Public self-registration is strictly restricted to STUDENT role on STUDENT portal
        if (requestedPortal == PortalType.STUDENT) {
            AccountStatus status = studentAutoActivate ? AccountStatus.ACTIVE : AccountStatus.PENDING;
            UserEntity student = UserEntity.builder()
                    .googleId(googleUser.googleId())
                    .email(googleUser.email())
                    .fullName(googleUser.fullName())
                    .profilePicture(googleUser.pictureUrl())
                    .role(Role.STUDENT)
                    .assignedPortal(PortalType.STUDENT)
                    .accountStatus(status)
                    .portalAccessRevoked(false)
                    .emailVerified(true)
                    .lastLoginAt(LocalDateTime.now())
                    .build();
            student = userRepository.save(student);
            validateAccountActive(student);
            return student;
        }

        if (requestedPortal == PortalType.TEACHER) {
            throw new AccessDeniedException("Teacher registration requires an administrator invitation.");
        }
        throw new AccessDeniedException("Administrator access required.");
    }

    private InvitationEntity validateAndConsumeInvitationByToken(String rawToken, String googleEmail) {
        String hash = jwtService.hashToken(rawToken.trim());
        InvitationEntity inv = invitationRepository.findByTokenHash(hash)
                .orElseThrow(() -> new AccessDeniedException("Invalid invitation token."));

        if (inv.getStatus() == InvitationStatus.REVOKED) {
            throw new AccessDeniedException("This invitation has been revoked by an administrator.");
        }
        if (inv.getStatus() == InvitationStatus.ACCEPTED) {
            throw new AccessDeniedException("This invitation has already been used.");
        }
        if (inv.getStatus() == InvitationStatus.EXPIRED || inv.getExpiresAt().isBefore(LocalDateTime.now())) {
            inv.setStatus(InvitationStatus.EXPIRED);
            invitationRepository.save(inv);
            throw new AccessDeniedException("This invitation has expired. Please contact an administrator.");
        }
        if (!inv.getEmail().equalsIgnoreCase(googleEmail)) {
            throw new AccessDeniedException(
                    "Google account email (" + googleEmail + ") does not match the invited email (" + inv.getEmail() + ")."
            );
        }

        inv.setStatus(InvitationStatus.ACCEPTED);
        inv.setAcceptedAt(LocalDateTime.now());
        return invitationRepository.save(inv);
    }

    @Transactional
    public AuthSessionPayload loginWithPassword(PasswordLoginRequest request) {
        if (!allowPasswordLogin) {
            throw new AccessDeniedException("Password sign-in is disabled. Please continue with Google.");
        }
        String email = request.email().trim().toLowerCase();
        UserEntity user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new IllegalArgumentException("Invalid email or password"));

        if (user.getPasswordHash() == null || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new IllegalArgumentException("Invalid email or password");
        }

        validateAccountActive(user);
        if (request.portal() != null) {
            validatePortalAuthorization(user, request.portal());
        }

        user.setLastLoginAt(LocalDateTime.now());
        user = userRepository.save(user);
        return issueSessionTokens(user);
    }

    @Transactional
    public UserResponse registerStudentWithPassword(StudentRegisterRequest request) {
        String email = request.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new IllegalArgumentException("An account with this email already exists.");
        }

        // Never trust frontend role — always assign STUDENT
        UserEntity student = UserEntity.builder()
                .email(email)
                .fullName(request.fullName().trim())
                .role(Role.STUDENT)
                .assignedPortal(PortalType.STUDENT)
                .accountStatus(studentAutoActivate ? AccountStatus.ACTIVE : AccountStatus.PENDING)
                .portalAccessRevoked(false)
                .emailVerified(false)
                .profilePicture("https://api.dicebear.com/7.x/initials/svg?seed=" + request.fullName().trim().replace(" ", "%20"))
                .passwordHash(passwordEncoder.encode(request.password()))
                .build();

        return UserResponse.from(userRepository.save(student));
    }

    @Transactional
    public AuthSessionPayload refreshAccessToken(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            throw new SecurityException("Missing refresh token");
        }
        String hash = jwtService.hashToken(rawRefreshToken);
        RefreshTokenEntity stored = refreshTokenRepository.findByTokenHash(hash)
                .orElseThrow(() -> new SecurityException("Invalid refresh token"));

        if (Boolean.TRUE.equals(stored.getRevoked()) || stored.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new SecurityException("Refresh token expired or revoked");
        }

        UserEntity user = stored.getUser();
        validateAccountActive(user);

        String newAccessToken = jwtService.generateAccessToken(user);
        return new AuthSessionPayload(
                newAccessToken,
                rawRefreshToken,
                jwtService.getAccessExpirationSeconds(),
                UserResponse.from(user)
        );
    }

    @Transactional
    public void logout(String rawRefreshToken) {
        if (rawRefreshToken != null && !rawRefreshToken.isBlank()) {
            String hash = jwtService.hashToken(rawRefreshToken);
            refreshTokenRepository.findByTokenHash(hash).ifPresent(token -> {
                token.setRevoked(true);
                refreshTokenRepository.save(token);
            });
        }
    }

    @Transactional
    public InvitationResponse verifyInvitation(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new IllegalArgumentException("Invitation token is required.");
        }
        String hash = jwtService.hashToken(rawToken.trim());
        InvitationEntity inv = invitationRepository.findByTokenHash(hash)
                .orElseThrow(() -> new IllegalArgumentException("Invitation not found or invalid."));

        if (inv.getStatus() == InvitationStatus.PENDING && inv.getExpiresAt().isBefore(LocalDateTime.now())) {
            inv.setStatus(InvitationStatus.EXPIRED);
            inv = invitationRepository.save(inv);
        }
        return InvitationResponse.from(inv);
    }

    public UserResponse getUserProfile(Long userId) {
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        validateAccountActive(user);
        return UserResponse.from(user);
    }

    public void verifyPortalAccessForUser(Long userId, PortalType targetPortal) {
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new AccessDeniedException("User account not found."));
        validateAccountActive(user);
        validatePortalAuthorization(user, targetPortal);
    }

    public void validateAccountActive(UserEntity user) {
        if (user.getAccountStatus() == AccountStatus.INACTIVE || user.getAccountStatus() == AccountStatus.SUSPENDED) {
            throw new AccessDeniedException("Your account has been deactivated. Contact an administrator.");
        }
        if (user.getAccountStatus() == AccountStatus.PENDING) {
            throw new AccessDeniedException("Your account is pending activation.");
        }
        if (Boolean.TRUE.equals(user.getPortalAccessRevoked())) {
            throw new AccessDeniedException("Your portal access has been revoked. Contact an administrator.");
        }
    }

    public void validatePortalAuthorization(UserEntity user, PortalType targetPortal) {
        if (targetPortal == null) return;

        Role role = user.getRole();
        if (role == Role.ADMIN) {
            return; // Administrators have access across authorized areas
        }
        if (targetPortal == PortalType.ADMIN) {
            throw new AccessDeniedException("Administrator access required.");
        }
        if (role == Role.STUDENT && targetPortal != PortalType.STUDENT) {
            throw new AccessDeniedException("You don't have permission to access this portal.");
        }
        if (role == Role.TEACHER && targetPortal != PortalType.TEACHER) {
            throw new AccessDeniedException("You don't have permission to access this portal.");
        }
        if (user.getAssignedPortal() != targetPortal) {
            throw new AccessDeniedException("You don't have permission to access this portal.");
        }
    }

    private AuthSessionPayload issueSessionTokens(UserEntity user) {
        String accessToken = jwtService.generateAccessToken(user);
        String rawRefreshToken = jwtService.generateOpaqueToken();

        RefreshTokenEntity refreshEntity = RefreshTokenEntity.builder()
                .user(user)
                .tokenHash(jwtService.hashToken(rawRefreshToken))
                .expiresAt(LocalDateTime.now().plusSeconds(jwtService.getRefreshExpirationSeconds()))
                .revoked(false)
                .build();
        refreshTokenRepository.save(refreshEntity);

        return new AuthSessionPayload(
                accessToken,
                rawRefreshToken,
                jwtService.getAccessExpirationSeconds(),
                UserResponse.from(user)
        );
    }
}
