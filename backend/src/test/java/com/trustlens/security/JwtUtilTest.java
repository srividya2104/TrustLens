package com.trustlens.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JwtUtilTest {

    private static final String SECRET = "UnitTestSecretKeyThatIsDefinitelyLongEnough32Bytes!";

    @Test
    void generateAndValidateToken_succeeds() {
        JwtUtil jwtUtil = new JwtUtil(SECRET, 60_000L);
        String token = jwtUtil.generateToken("student@trustlens.dev");

        assertTrue(jwtUtil.validateToken(token));
        assertEquals("student@trustlens.dev", jwtUtil.extractEmail(token));
    }

    @Test
    void validateToken_invalidTokenReturnsFalse() {
        JwtUtil jwtUtil = new JwtUtil(SECRET, 60_000L);
        assertFalse(jwtUtil.validateToken("not.a.valid.jwt.token"));
    }

    @Test
    void validateToken_expiredTokenReturnsFalse() {
        JwtUtil jwtUtil = new JwtUtil(SECRET, -1000L);
        String expired = jwtUtil.generateToken("student@trustlens.dev");
        assertFalse(jwtUtil.validateToken(expired));
    }
}
