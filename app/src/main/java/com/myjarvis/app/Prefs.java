package com.myjarvis.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import java.nio.charset.StandardCharsets;
import java.security.KeyStore;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/** Settings. API key phone ke Keystore se encrypt hokar save hoti hai. */
final class Prefs {
    private static final String KEY_ALIAS = "jarvis_vault";

    private Prefs() {
    }

    static SharedPreferences get(Context c) {
        return c.getSharedPreferences("jarvis", Context.MODE_PRIVATE);
    }

    static String text(Context c, String key, String fallback) {
        return get(c).getString(key, fallback);
    }

    static boolean flag(Context c, String key, boolean fallback) {
        return get(c).getBoolean(key, fallback);
    }

    static void set(Context c, String key, String value) {
        get(c).edit().putString(key, value).apply();
    }

    static void set(Context c, String key, boolean value) {
        get(c).edit().putBoolean(key, value).apply();
    }

    static void set(Context c, String key, float value) {
        get(c).edit().putFloat(key, value).apply();
    }

    static String name(Context c) {
        String n = text(c, "name", "Jarvis").trim();
        return n.isEmpty() ? "Jarvis" : n;
    }

    static String language(Context c) {
        return text(c, "language", "hi-IN");
    }

    private static SecretKey vaultKey() throws Exception {
        KeyStore store = KeyStore.getInstance("AndroidKeyStore");
        store.load(null);
        if (store.containsAlias(KEY_ALIAS)) {
            return (SecretKey) store.getKey(KEY_ALIAS, null);
        }
        KeyGenerator generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
        generator.init(new KeyGenParameterSpec.Builder(KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build());
        return generator.generateKey();
    }

    static boolean setApiKey(Context c, String key) {
        try {
            if (key == null || key.trim().isEmpty()) {
                get(c).edit().remove("api").apply();
                return true;
            }
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, vaultKey());
            byte[] data = cipher.doFinal(key.trim().getBytes(StandardCharsets.UTF_8));
            set(c, "api", Base64.encodeToString(cipher.getIV(), Base64.NO_WRAP) + ":"
                    + Base64.encodeToString(data, Base64.NO_WRAP));
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    static String apiKey(Context c) {
        try {
            String saved = text(c, "api", "");
            if (saved.isEmpty()) return "";
            String[] parts = saved.split(":");
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, vaultKey(),
                    new GCMParameterSpec(128, Base64.decode(parts[0], Base64.NO_WRAP)));
            return new String(cipher.doFinal(Base64.decode(parts[1], Base64.NO_WRAP)), StandardCharsets.UTF_8);
        } catch (Exception e) {
            return "";
        }
    }
}
