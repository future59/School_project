package com.evaluation.security;

import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/** Pure unit tests for JwtUtil - no Spring context, no database. */
class JwtUtilTest {

    private static final String SECRET = "test-secret-0123456789abcdef0123456789abcdef";

    @Test
    void roundTrip_returnsSubjectAndRole() {
        JwtUtil jwtUtil = new JwtUtil(SECRET, 24);
        String token = jwtUtil.createToken("stu1", "STUDENT");

        Claims claims = jwtUtil.parseToken(token);

        assertNotNull(claims);
        assertEquals("stu1", claims.getSubject());
        assertEquals("STUDENT", claims.get("role", String.class));
    }

    @Test
    void tamperedToken_isRejected() {
        JwtUtil jwtUtil = new JwtUtil(SECRET, 24);
        String token = jwtUtil.createToken("stu1", "STUDENT");
        String tampered = token.substring(0, token.length() - 3) + "xyz";

        assertNull(jwtUtil.parseToken(tampered));
    }

    @Test
    void expiredToken_isRejected() {
        // Negative hours: tokens are already expired the moment they are created.
        JwtUtil jwtUtil = new JwtUtil(SECRET, -1);
        String token = jwtUtil.createToken("stu1", "STUDENT");

        assertNull(jwtUtil.parseToken(token));
    }

    @Test
    void tokenSignedWithDifferentKey_isRejected() {
        JwtUtil signer = new JwtUtil(SECRET, 24);
        JwtUtil verifier = new JwtUtil("another-secret-0123456789abcdef0123456789abcdef", 24);
        String token = signer.createToken("stu1", "STUDENT");

        assertNull(verifier.parseToken(token));
    }
}
