package com.abhay.lms.security;

public interface GoogleTokenVerifierService {

    GoogleUserInfo verifyIdToken(String idToken);

    boolean isConfigured();

    record GoogleUserInfo(
            String googleId,
            String email,
            String fullName,
            String pictureUrl,
            boolean emailVerified
    ) {}
}
