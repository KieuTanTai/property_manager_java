package com.example.identity.infrastructure.credentials;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.security.SecureRandom;
import java.util.Base64;
import org.springframework.stereotype.Component;

/**
 * Reads and writes the ASP.NET Core Identity V3 password-hash format.
 */
@Component
public final class DotNetPasswordHasher {

    private static final int ITERATIONS = 100_000;
    private static final int SALT_BYTES = 16;
    private static final int SUBKEY_BYTES = 32;
    private final SecureRandom random = new SecureRandom();

    public String hash(String password) {
        byte[] salt = new byte[SALT_BYTES];
        random.nextBytes(salt);
        byte[] subkey = derive(password, salt, ITERATIONS, SUBKEY_BYTES);
        ByteBuffer payload = ByteBuffer.allocate(13 + salt.length + subkey.length).order(ByteOrder.BIG_ENDIAN);
        payload.put((byte) 1).putInt(2).putInt(ITERATIONS).putInt(SALT_BYTES).put(salt).put(subkey);
        return Base64.getEncoder().encodeToString(payload.array());
    }

    public boolean matches(String password, String encoded) {
        try {
            byte[] payload = Base64.getDecoder().decode(encoded);
            ByteBuffer input = ByteBuffer.wrap(payload).order(ByteOrder.BIG_ENDIAN);
            if (input.get() != 1 || input.getInt() != 2) {
                return false;
            }
            int iterations = input.getInt(), saltLength = input.getInt();
            if (iterations < 1 || saltLength < 16 || saltLength > input.remaining()) {
                return false;
            }
            byte[] salt = new byte[saltLength];
            input.get(salt);
            byte[] expected = new byte[input.remaining()];
            input.get(expected);
            return expected.length > 0 && java.security.MessageDigest.isEqual(expected, derive(password, salt, iterations, expected.length));
        } catch (RuntimeException ex) {
            return false;
        }
    }

    private static byte[] derive(String password, byte[] salt, int iterations, int length) {
        try {
            Mac mac = Mac.getInstance("HmacSHA512");
            mac.init(new SecretKeySpec(password.getBytes(java.nio.charset.StandardCharsets.UTF_8), "HmacSHA512"));
            int hLen = mac.getMacLength(), blocks = (length + hLen - 1) / hLen;
            byte[] output = new byte[length];
            for (int block = 1, offset = 0; block <= blocks; block++) {
                mac.update(salt);
                byte[] u = mac.doFinal(new byte[]{(byte) (block >>> 24), (byte) (block >>> 16), (byte) (block >>> 8), (byte) block});
                byte[] accumulator = u.clone();
                for (int round = 1; round < iterations; round++) {
                    u = mac.doFinal(u);
                    for (int i = 0; i < accumulator.length; i++) {
                        accumulator[i] ^= u[i];
                    }
                }
                int copy = Math.min(hLen, length - offset);
                System.arraycopy(accumulator, 0, output, offset, copy);
                offset += copy;
            }
            return output;
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to hash password", ex);
        }
    }
}
