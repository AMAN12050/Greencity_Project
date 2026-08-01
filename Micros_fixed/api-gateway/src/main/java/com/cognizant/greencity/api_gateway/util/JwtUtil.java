package com.cognizant.greencity.api_gateway.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.function.Function;

/**
 * JwtUtil — API Gateway
 *
 * Responsibility: Validate and parse JWT tokens that arrive with every
 * incoming HTTP request BEFORE the request is forwarded to any microservice.
 *
 * FIX APPLIED:
 *   - Secret key is now injected via @Value("${app.jwt.secret}") instead of
 *     being hardcoded as a static final String.
 *   - This allows the secret to be managed externally (application.properties,
 *     Config Server, or Vault) without recompiling code.
 *   - The SecretKey is built once in the constructor (eager init) rather than
 *     on every call to getSigningKey(), improving performance.
 */
@Component
public class JwtUtil {

    // Secret key object — built once at startup from the injected property
    private final SecretKey signingKey;

    /**
     * Constructor injection — @Value reads "app.jwt.secret" from
     * application.properties (or Config Server / environment variable).
     * MUST match the exact same secret used by authentication-service to sign tokens.
     */
    public JwtUtil(@Value("${app.jwt.secret}") String secret) {
        // Keys.hmacShaKeyFor creates a safe SecretKey from the raw string bytes
        this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Extract the email/username stored in the "sub" (subject) claim of the token.
     * This is the user's email set during login in AuthController.
     */
    public String extractUsername(String token) {
        return extractClaim(token, Claims::getSubject);
    }

    /**
     * Extract the "role" custom claim from the token payload.
     * e.g. "ROLE_ADMIN", "ROLE_CITIZEN", "ROLE_PLANNER"
     * This is set by AuthController during token generation.
     */
    public String extractRole(String token) {
        return extractClaim(token, claims -> claims.get("role", String.class));
    }

    /**
     * Extract the token expiry date from the "exp" claim.
     * Used by isTokenExpired() to check if the token has expired.
     */
    public Date extractExpiration(String token) {
        return extractClaim(token, Claims::getExpiration);
    }

    /**
     * Generic claim extractor — accepts a Function<Claims, T> resolver.
     * This pattern avoids duplicate parsing for every claim type.
     *
     * Example: extractClaim(token, Claims::getSubject) → returns subject string
     */
    public <T> T extractClaim(String token, Function<Claims, T> resolver) {
        final Claims claims = extractAllClaims(token);
        return resolver.apply(claims);
    }

    /**
     * Parse the JWT token and return all claims (payload).
     *
     * JJWT 0.13 API:
     *   - Jwts.parser()           — replaces deprecated parserBuilder()
     *   - .verifyWith(signingKey) — replaces deprecated setSigningKey()
     *   - .parseSignedClaims()    — replaces deprecated parseClaimsJws()
     *   - .getPayload()           — replaces deprecated getBody()
     *
     * If the token signature is invalid or tampered, JJWT throws JwtException
     * automatically — no manual signature check needed.
     */
    private Claims extractAllClaims(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)   // signature verification happens here
                .build()
                .parseSignedClaims(token) // throws if tampered or malformed
                .getPayload();
    }

    /**
     * Check if the token's expiry date is in the past.
     * Returns true if expired, false if still valid.
     */
    private Boolean isTokenExpired(String token) {
        return extractExpiration(token).before(new Date());
    }

    /**
     * Full token validation:
     *   1. Parses the token (signature is verified automatically by JJWT)
     *   2. Checks if the token has expired
     * Returns true only if the token is valid AND not expired.
     */
    public Boolean validateToken(String token) {
        return !isTokenExpired(token);
    }
}
