package com.example.totptool;

import java.security.SecureRandom;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/** RFC 6238 TOTP (HMAC-SHA1, 30 seconds). */
public final class Totp {
    private static final String ABC = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";

    public static byte[] decode(String s) {
        s = s.replaceAll("[\\s=-]", "").toUpperCase(java.util.Locale.ROOT);
        byte[] out = new byte[s.length() * 5 / 8];
        int buf = 0, bits = 0, n = 0;
        for (char c : s.toCharArray()) {
            int v = ABC.indexOf(c);
            if (v < 0) throw new IllegalArgumentException("Invalid Base32");
            buf = (buf << 5) | v;
            bits += 5;
            if (bits >= 8) { bits -= 8; out[n++] = (byte) (buf >> bits); }
        }
        if (out.length == 0) throw new IllegalArgumentException("Secret too short");
        return out;
    }

    public static String code(byte[] key, long unixSeconds, int digits) {
        try {
            long counter = unixSeconds / 30;
            byte[] msg = java.nio.ByteBuffer.allocate(8).putLong(counter).array();
            Mac mac = Mac.getInstance("HmacSHA1");
            mac.init(new SecretKeySpec(key, "HmacSHA1"));
            byte[] h = mac.doFinal(msg);
            int o = h[h.length - 1] & 0x0f;
            int bin = ((h[o] & 0x7f) << 24) | ((h[o + 1] & 0xff) << 16)
                    | ((h[o + 2] & 0xff) << 8) | (h[o + 3] & 0xff);
            int mod = (int) Math.pow(10, digits);
            return String.format(java.util.Locale.ROOT, "%0" + digits + "d", bin % mod);
        } catch (java.security.GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    public static String randomSecret() {
        SecureRandom r = new SecureRandom();
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < 32; i++) b.append(ABC.charAt(r.nextInt(32)));
        return b.toString();
    }
}
