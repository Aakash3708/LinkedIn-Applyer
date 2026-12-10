package com.personal.linkedinapplyer;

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

/** Local encrypted secret; excluded from backup. The secret never goes in a browser URL. */
final class PairingStore {
    private static final String ALIAS = "linkedin-applyer-pairing-v1";
    private final SharedPreferences prefs;
    PairingStore(Context context) { prefs = context.getSharedPreferences("pairing", Context.MODE_PRIVATE); }
    String endpoint() { return prefs.getString("endpoint", ""); }
    boolean auto() { return prefs.getBoolean("auto", false); }
    String key() throws Exception {
        String blob = prefs.getString("secret", "");
        if (blob.isEmpty()) return "";
        String[] parts = blob.split(":", -1);
        if (parts.length != 2) throw new IllegalStateException("Invalid stored key");
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, getKey(), new GCMParameterSpec(128, Base64.decode(parts[0], Base64.NO_WRAP)));
        return new String(cipher.doFinal(Base64.decode(parts[1], Base64.NO_WRAP)), StandardCharsets.UTF_8);
    }
    void save(String endpoint, String secret, boolean auto) throws Exception {
        ShareProtocol.deployment(endpoint);
        if (!secret.matches("[a-f0-9]{64}")) throw new IllegalArgumentException("Invalid pairing key.");
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, getKey());
        String blob = Base64.encodeToString(cipher.getIV(), Base64.NO_WRAP) + ":" + Base64.encodeToString(cipher.doFinal(secret.getBytes(StandardCharsets.UTF_8)), Base64.NO_WRAP);
        if (!prefs.edit().putString("endpoint", endpoint).putString("secret", blob).putBoolean("auto", auto).commit()) throw new IllegalStateException("Settings could not be saved.");
    }
    private SecretKey getKey() throws Exception {
        KeyStore store = KeyStore.getInstance("AndroidKeyStore"); store.load(null);
        if (store.containsAlias(ALIAS)) return (SecretKey) store.getKey(ALIAS, null);
        KeyGenerator gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
        gen.init(new KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());
        return gen.generateKey();
    }
}
