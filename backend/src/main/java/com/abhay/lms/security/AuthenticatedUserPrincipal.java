package com.abhay.lms.security;

import com.abhay.lms.entity.auth.PortalType;
import com.abhay.lms.entity.auth.Role;
import com.abhay.lms.entity.auth.UserEntity;

public record AuthenticatedUserPrincipal(
        Long id,
        String email,
        String fullName,
        Role role,
        PortalType assignedPortal
) {
    public static AuthenticatedUserPrincipal from(UserEntity user) {
        return new AuthenticatedUserPrincipal(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getRole(),
                user.getAssignedPortal()
        );
    }
}
