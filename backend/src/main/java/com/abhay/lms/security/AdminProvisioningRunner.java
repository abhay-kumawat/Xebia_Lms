package com.abhay.lms.security;

import com.abhay.lms.entity.auth.AccountStatus;
import com.abhay.lms.entity.auth.PortalType;
import com.abhay.lms.entity.auth.Role;
import com.abhay.lms.entity.auth.UserEntity;
import com.abhay.lms.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Arrays;

@Component
public class AdminProvisioningRunner implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final String bootstrapAdminEmails;
    private final boolean allowPasswordLogin;

    public AdminProvisioningRunner(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.auth.admin-bootstrap-emails:admin@xebia.com}") String bootstrapAdminEmails,
            @Value("${app.auth.allow-password-login:true}") boolean allowPasswordLogin
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.bootstrapAdminEmails = bootstrapAdminEmails;
        this.allowPasswordLogin = allowPasswordLogin;
    }

    @Override
    public void run(String... args) {
        try {
            Arrays.stream(bootstrapAdminEmails.split(","))
                    .map(String::trim)
                    .map(String::toLowerCase)
                    .filter(e -> !e.isEmpty())
                    .forEach(this::ensureAdminUser);

            if (allowPasswordLogin) {
                ensureSeedUser("teacher@xebia.com", "Priya Sharma", Role.TEACHER, PortalType.TEACHER, "teacher123");
                ensureSeedUser("abhay.kumawat@xebia.com", "Abhay Kumawat", Role.STUDENT, PortalType.STUDENT, "student123");
            }
            System.out.println("[AdminProvisioningRunner] Initial user provisioning complete.");
        } catch (Exception e) {
            System.err.println("[AdminProvisioningRunner] Skipped initial user provisioning: " + e.getMessage());
        }
    }

    private void ensureAdminUser(String email) {
        userRepository.findByEmailIgnoreCase(email).ifPresentOrElse(existing -> {
            boolean dirty = false;
            if (existing.getRole() != Role.ADMIN) {
                existing.setRole(Role.ADMIN);
                dirty = true;
            }
            if (existing.getAssignedPortal() != PortalType.ADMIN) {
                existing.setAssignedPortal(PortalType.ADMIN);
                dirty = true;
            }
            if (existing.getAccountStatus() != AccountStatus.ACTIVE) {
                existing.setAccountStatus(AccountStatus.ACTIVE);
                dirty = true;
            }
            if (Boolean.TRUE.equals(existing.getPortalAccessRevoked())) {
                existing.setPortalAccessRevoked(false);
                dirty = true;
            }
            if (allowPasswordLogin && "admin@xebia.com".equals(email)
                    && (existing.getPasswordHash() == null || existing.getPasswordHash().isBlank())) {
                existing.setPasswordHash(passwordEncoder.encode("admin123"));
                dirty = true;
            }
            if (dirty) {
                userRepository.save(existing);
            }
        }, () -> {
            String displayName = "admin@xebia.com".equals(email) ? "System Admin" : email.substring(0, email.indexOf('@'));
            UserEntity admin = UserEntity.builder()
                    .email(email)
                    .fullName(displayName)
                    .role(Role.ADMIN)
                    .assignedPortal(PortalType.ADMIN)
                    .accountStatus(AccountStatus.ACTIVE)
                    .emailVerified(true)
                    .portalAccessRevoked(false)
                    .profilePicture("https://api.dicebear.com/7.x/initials/svg?seed=" + displayName.replace(" ", "%20"))
                    .passwordHash(allowPasswordLogin && "admin@xebia.com".equals(email)
                            ? passwordEncoder.encode("admin123")
                            : null)
                    .build();
            userRepository.save(admin);
        });
    }

    private void ensureSeedUser(String email, String fullName, Role role, PortalType portal, String rawPassword) {
        userRepository.findByEmailIgnoreCase(email).ifPresentOrElse(existing -> {
            boolean dirty = false;
            if (existing.getRole() != role) {
                existing.setRole(role);
                dirty = true;
            }
            if (existing.getAssignedPortal() != portal) {
                existing.setAssignedPortal(portal);
                dirty = true;
            }
            if (existing.getAccountStatus() != AccountStatus.ACTIVE) {
                existing.setAccountStatus(AccountStatus.ACTIVE);
                dirty = true;
            }
            if (Boolean.TRUE.equals(existing.getPortalAccessRevoked())) {
                existing.setPortalAccessRevoked(false);
                dirty = true;
            }
            if (existing.getPasswordHash() == null || existing.getPasswordHash().isBlank()) {
                existing.setPasswordHash(passwordEncoder.encode(rawPassword));
                dirty = true;
            }
            if (dirty) {
                userRepository.save(existing);
            }
        }, () -> {
            UserEntity user = UserEntity.builder()
                    .email(email)
                    .fullName(fullName)
                    .role(role)
                    .assignedPortal(portal)
                    .accountStatus(AccountStatus.ACTIVE)
                    .emailVerified(true)
                    .portalAccessRevoked(false)
                    .profilePicture("https://api.dicebear.com/7.x/initials/svg?seed=" + fullName.replace(" ", "%20"))
                    .passwordHash(passwordEncoder.encode(rawPassword))
                    .build();
            userRepository.save(user);
        });
    }
}
