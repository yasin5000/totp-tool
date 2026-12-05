package com.example.totptool;

import android.content.Context;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/** Saves the account list encrypted with an Android Keystore key. */
final class Store {
    private static SecretKey key() throws Exception {
        KeyStore ks = KeyStore.getInstance("AndroidKeyStore");
        ks.load(null);
        if (!ks.containsAlias("totp")) {
            KeyGenerator g = KeyGenerator.getInstance("AES", "AndroidKeyStore");
            g.init(new KeyGenParameterSpec.Builder("totp",
                    KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .build());
            g.generateKey();
        }
        return (SecretKey) ks.getKey("totp", null);
    }

    static void save(Context c, String text) throws Exception { put(c, "accounts", text); }
    static String load(Context c) throws Exception { return get(c, "accounts", "[]"); }

    static void put(Context c, String name, String text) throws Exception {
        Cipher ci = Cipher.getInstance("AES/GCM/NoPadding");
        ci.init(Cipher.ENCRYPT_MODE, key());
        String v = Base64.encodeToString(ci.getIV(), Base64.NO_WRAP) + ":"
                + Base64.encodeToString(ci.doFinal(text.getBytes(StandardCharsets.UTF_8)), Base64.NO_WRAP);
        c.getSharedPreferences("data", 0).edit().putString(name, v).apply();
    }

    static String get(Context c, String name, String fallback) throws Exception {
        String v = c.getSharedPreferences("data", 0).getString(name, null);
        if (v == null) return fallback;
        String[] p = v.split(":");
        Cipher ci = Cipher.getInstance("AES/GCM/NoPadding");
        ci.init(Cipher.DECRYPT_MODE, key(), new GCMParameterSpec(128, Base64.decode(p[0], Base64.NO_WRAP)));
        return new String(ci.doFinal(Base64.decode(p[1], Base64.NO_WRAP)), StandardCharsets.UTF_8);
    }
}
