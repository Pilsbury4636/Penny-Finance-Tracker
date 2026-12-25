package com.penuel.finance.auth;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Creates the signed token a user gets when they log in, and cancels tokens early. */
@Service
public class TokenService {

    private final JwtEncoder encoder;
    private final LoginSessionRepository sessions;
    private final Duration expiry;

    public TokenService(JwtEncoder encoder, LoginSessionRepository sessions,
                        @Value("${app.jwt.expiry}") Duration expiry) {
        this.encoder = encoder;
        this.sessions = sessions;
        this.expiry = expiry;
    }

    /**
     * The token holds only the user's id and the login session's id. Anyone can read a token, so never
     * put private data in it.
     */
    @Transactional
    public LoginResponse createToken(Long userId) {
        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        Instant expiresAt = now.plus(expiry);
        sessions.deleteExpiredBefore(now);
        LoginSession session = sessions.save(new LoginSession(UUID.randomUUID(), userId, expiresAt));
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .id(session.getId().toString())
                .subject(userId.toString())
                .issuedAt(now)
                .expiresAt(expiresAt)
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new LoginResponse(token, expiresAt);
    }

    /** Cancels one token. */
    @Transactional
    public void cancel(UUID sessionId) {
        sessions.deleteSession(sessionId);
    }

    /** Cancels every token the user has, on all devices. */
    @Transactional
    public void cancelAll(Long userId) {
        sessions.deleteAllForUser(userId);
    }
}
