package com.moneymind.auth.security;

import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.ByteArrayOutputStream;
import java.net.URLEncoder;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Locale;

/**
 * Time-based one-time password (TOTP, RFC 6238) support for two-factor auth.
 *
 * <p>Deliberately dependency-free: the HMAC-SHA1 step uses the JDK's {@link Mac}, and base32
 * (RFC 4648) is implemented inline. Secrets are 160-bit, codes are 6 digits on a 30s period —
 * the defaults every authenticator app (Google Authenticator, Authy, 1Password) expects. A
 * ±1 step window absorbs reasonable client/server clock skew.
 */
@Component
public class TotpService {

    private static final String ISSUER = "MoneyMind";
    private static final int SECRET_BYTES = 20;   // 160-bit secret
    private static final int DIGITS = 6;
    private static final int PERIOD_SECONDS = 30;
    private static final int WINDOW = 1;          // accept the previous/next step for clock skew
    private static final String HMAC_ALGO = "HmacSHA1";

    private final SecureRandom random = new SecureRandom();

    /** Generate a fresh base32-encoded secret to hand to the authenticator app. */
    public String generateSecret() {
        byte[] buf = new byte[SECRET_BYTES];
        random.nextBytes(buf);
        return base32Encode(buf);
    }

    /** Build the {@code otpauth://} URI an authenticator app scans as a QR code. */
    public String buildOtpAuthUri(String accountEmail, String base32Secret) {
        String label = url(ISSUER + ":" + accountEmail);
        return "otpauth://totp/" + label
                + "?secret=" + base32Secret
                + "&issuer=" + url(ISSUER)
                + "&algorithm=SHA1&digits=" + DIGITS + "&period=" + PERIOD_SECONDS;
    }

    /** True if the supplied 6-digit code matches the secret within the allowed time window. */
    public boolean verifyCode(String base32Secret, String code) {
        if (base32Secret == null || code == null) {
            return false;
        }
        String trimmed = code.trim();
        if (!trimmed.matches("\\d{" + DIGITS + "}")) {
            return false;
        }
        byte[] key;
        try {
            key = base32Decode(base32Secret);
        } catch (RuntimeException e) {
            return false;
        }
        long step = System.currentTimeMillis() / 1000L / PERIOD_SECONDS;
        for (int w = -WINDOW; w <= WINDOW; w++) {
            if (generateCode(key, step + w).equals(trimmed)) {
                return true;
            }
        }
        return false;
    }

    String generateCode(byte[] key, long step) {
        try {
            byte[] data = ByteBuffer.allocate(8).putLong(step).array();
            Mac mac = Mac.getInstance(HMAC_ALGO);
            mac.init(new SecretKeySpec(key, HMAC_ALGO));
            byte[] hash = mac.doFinal(data);
            int offset = hash[hash.length - 1] & 0x0F;
            int binary = ((hash[offset] & 0x7F) << 24)
                    | ((hash[offset + 1] & 0xFF) << 16)
                    | ((hash[offset + 2] & 0xFF) << 8)
                    | (hash[offset + 3] & 0xFF);
            int otp = binary % (int) Math.pow(10, DIGITS);
            return String.format("%0" + DIGITS + "d", otp);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Failed to generate TOTP code", e);
        }
    }

    // ----- RFC 4648 base32 (no padding) -----
    private static final String B32 = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";

    static String base32Encode(byte[] data) {
        StringBuilder sb = new StringBuilder();
        int buffer = 0;
        int bits = 0;
        for (byte b : data) {
            buffer = (buffer << 8) | (b & 0xFF);
            bits += 8;
            while (bits >= 5) {
                bits -= 5;
                sb.append(B32.charAt((buffer >> bits) & 0x1F));
            }
        }
        if (bits > 0) {
            sb.append(B32.charAt((buffer << (5 - bits)) & 0x1F));
        }
        return sb.toString();
    }

    static byte[] base32Decode(String s) {
        String clean = s.trim().replace("=", "").toUpperCase(Locale.ROOT);
        int buffer = 0;
        int bits = 0;
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (char c : clean.toCharArray()) {
            int val = B32.indexOf(c);
            if (val < 0) {
                throw new IllegalArgumentException("Invalid base32 character: " + c);
            }
            buffer = (buffer << 5) | val;
            bits += 5;
            if (bits >= 8) {
                bits -= 8;
                out.write((buffer >> bits) & 0xFF);
            }
        }
        return out.toByteArray();
    }

    private static String url(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8);
    }
}
