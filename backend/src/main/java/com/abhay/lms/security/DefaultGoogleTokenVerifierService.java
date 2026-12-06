package com.abhay.lms.security;

import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;

@Service
public class DefaultGoogleTokenVerifierService implements GoogleTokenVerifierService {

    private static final List<String> VALID_ISSUERS = List.of(
            "https://accounts.google.com",
            "accounts.google.com"
    );

    private final String googleClientId;
    private final GoogleIdTokenVerifier verifier;

    public DefaultGoogleTokenVerifierService(@Value("${app.auth.google-client-id:}") String googleClientId) {
        this.googleClientId = googleClientId != null ? googleClientId.trim() : "";
        if (!this.googleClientId.isEmpty()) {
            this.verifier = new GoogleIdTokenVerifier.Builder(new NetHttpTransport(), GsonFactory.getDefaultInstance())
                    .setAudience(Collections.singletonList(this.googleClientId))
                    .build();
        } else {
            this.verifier = null;
        }
    }

    @Override
    public boolean isConfigured() {
        return verifier != null;
    }

    @Override
    public GoogleUserInfo verifyIdToken(String rawIdToken) {
        if (verifier == null) {
            throw new IllegalStateException("Google OAuth is not configured on the server. Set GOOGLE_CLIENT_ID.");
        }
        if (rawIdToken == null || rawIdToken.isBlank()) {
            throw new SecurityException("Missing Google identity token.");
        }

        try {
            GoogleIdToken idToken = verifier.verify(rawIdToken);
            if (idToken == null) {
                throw new SecurityException("Invalid or expired Google identity token.");
            }

            GoogleIdToken.Payload payload = idToken.getPayload();
            String issuer = payload.getIssuer();
            if (issuer == null || !VALID_ISSUERS.contains(issuer)) {
                throw new SecurityException("Untrusted Google token issuer.");
            }

            if (!Boolean.TRUE.equals(payload.getEmailVerified())) {
                throw new SecurityException("Google account email is not verified.");
            }

            String googleId = payload.getSubject();
            String email = payload.getEmail();
            if (googleId == null || googleId.isBlank() || email == null || email.isBlank()) {
                throw new SecurityException("Google token missing required identity claims.");
            }

            String name = (String) payload.get("name");
            if (name == null || name.isBlank()) {
                name = email.substring(0, email.indexOf('@'));
            }
            String picture = (String) payload.get("picture");

            return new GoogleUserInfo(
                    googleId,
                    email.trim().toLowerCase(),
                    name.trim(),
                    picture,
                    true
            );
        } catch (SecurityException se) {
            throw se;
        } catch (Exception e) {
            throw new SecurityException("Failed to verify Google identity token.", e);
        }
    }
}
