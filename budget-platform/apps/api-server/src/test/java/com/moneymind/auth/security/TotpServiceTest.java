package com.moneymind.auth.security;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Validates the TOTP implementation against the official RFC 6238 Appendix B test vectors
 * (SHA1, secret "12345678901234567890"). The 6-digit codes are the low 6 digits of the
 * standard 8-digit vectors. If these pass, real authenticator apps will agree with us.
 */
class TotpServiceTest {

    private final TotpService totp = new TotpService();

    /** RFC 6238 SHA1 seed: the 20-byte ASCII secret used by all the published vectors. */
    private static byte[] rfcSecret() {
        return "12345678901234567890".getBytes(StandardCharsets.US_ASCII);
    }

    @Test
    void matchesRfc6238Vectors() {
        byte[] key = rfcSecret();
        // unixTime / 30 = step, then low 6 digits of the RFC 8-digit code.
        assertEquals("287082", totp.generateCode(key, 59L / 30));
        assertEquals("081804", totp.generateCode(key, 1111111109L / 30));
        assertEquals("050471", totp.generateCode(key, 1111111111L / 30));
        assertEquals("005924", totp.generateCode(key, 1234567890L / 30));
        assertEquals("279037", totp.generateCode(key, 2000000000L / 30));
        assertEquals("353130", totp.generateCode(key, 20000000000L / 30));
    }

    @Test
    void base32RoundTrips() {
        byte[] original = rfcSecret();
        String encoded = TotpService.base32Encode(original);
        assertArrayEquals(original, TotpService.base32Decode(encoded));
    }

    @Test
    void generatedSecretVerifiesAgainstItsCurrentCode() {
        String secret = totp.generateSecret();
        long step = System.currentTimeMillis() / 1000L / 30;
        String currentCode = totp.generateCode(TotpService.base32Decode(secret), step);
        assertTrue(totp.verifyCode(secret, currentCode));
    }

    @Test
    void rejectsWrongCodeAndMalformedInput() {
        String secret = totp.generateSecret();
        assertFalse(totp.verifyCode(secret, "000000"));   // (overwhelmingly) wrong code
        assertFalse(totp.verifyCode(secret, "12345"));    // too short
        assertFalse(totp.verifyCode(secret, "abcdef"));   // non-numeric
        assertFalse(totp.verifyCode(secret, null));
        assertFalse(totp.verifyCode(null, "123456"));
    }

    @Test
    void otpAuthUriContainsSecretAndIssuer() {
        String uri = totp.buildOtpAuthUri("priya@moneymind.local", "JBSWY3DPEHPK3PXP");
        assertTrue(uri.startsWith("otpauth://totp/"));
        assertTrue(uri.contains("secret=JBSWY3DPEHPK3PXP"));
        assertTrue(uri.contains("issuer=MoneyMind"));
    }
}
