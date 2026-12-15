package nl.kadris.cloud.account;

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

/** Encrypts OAuth tokens with a non-exportable Android Keystore AES-GCM key. */
public final class SecureTokenStore {
    private static final String ALIAS = "kadris_cloud_oauth_v1";
    private static final String ACCESS = "access";
    private static final String REFRESH = "refresh";
    private static final String TOKEN_TYPE = "token_type";
    private static final String SCOPE = "scope";
    private static final String RECEIVED_AT = "received_at";
    private static final String EXPIRES_AT = "expires_at";
    private static final String XBOX_USER_TOKEN = "xbox_user_token";
    private static final String XBOX_XSTS_TOKEN = "xbox_xsts_token";
    private static final String CLOUD_XSTS_TOKEN = "cloud_xsts_token";
    private static final String XBOX_USER_HASH = "xbox_user_hash";
    private static final String XBOX_GAMERTAG = "xbox_gamertag";
    private static final String XBOX_XUID = "xbox_xuid";
    private final SharedPreferences prefs;

    public SecureTokenStore(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences("kadris_secure_tokens", Context.MODE_PRIVATE);
    }

    /** Legacy overload retained for callers that do not yet have OAuth metadata. */
    public synchronized void save(String accessToken, String refreshToken) throws Exception {
        save(accessToken, refreshToken, "Bearer", "", 0L, 0L);
    }

    public synchronized void save(String accessToken, String refreshToken, String tokenType,
                                  String scope, long receivedAtEpochMillis,
                                  long expiresInSeconds) throws Exception {
        if (accessToken == null || accessToken.isEmpty()) throw new IllegalArgumentException("Access token is required");
        String access = encrypt(accessToken);
        String refresh = refreshToken == null || refreshToken.isEmpty() ? "" : encrypt(refreshToken);
        SharedPreferences.Editor editor = prefs.edit()
            .putString(ACCESS, access)
            .putString(REFRESH, refresh)
            .putString(TOKEN_TYPE, tokenType == null ? "Bearer" : tokenType)
            .putString(SCOPE, scope == null ? "" : scope);
        if (receivedAtEpochMillis > 0L && expiresInSeconds > 0L) {
            OAuthTokenMetadata metadata = new OAuthTokenMetadata(tokenType, scope,
                receivedAtEpochMillis, expiresInSeconds);
            editor.putLong(RECEIVED_AT, metadata.getReceivedAtEpochMillis())
                .putLong(EXPIRES_AT, metadata.getExpiresAtEpochMillis());
        } else {
            editor.remove(RECEIVED_AT).remove(EXPIRES_AT);
        }
        editor.commit();
    }

    public synchronized boolean hasTokens() { return !prefs.getString(ACCESS, "").isEmpty(); }
    public synchronized String readAccessToken() throws Exception {
        String value = prefs.getString(ACCESS, ""); return value.isEmpty() ? "" : decrypt(value);
    }
    public synchronized String readRefreshToken() throws Exception {
        String value = prefs.getString(REFRESH, ""); return value.isEmpty() ? "" : decrypt(value);
    }
    public synchronized OAuthTokenMetadata readMetadata() {
        long received = prefs.getLong(RECEIVED_AT, 0L);
        long expires = prefs.getLong(EXPIRES_AT, 0L);
        if (received <= 0L || expires <= received) return null;
        return new OAuthTokenMetadata(prefs.getString(TOKEN_TYPE, "Bearer"),
            prefs.getString(SCOPE, ""), received, (expires - received) / 1000L);
    }
    public synchronized void saveXboxIdentity(String userToken, String xstsToken, String userHash,
                                              String gamertag, String xuid) throws Exception {
        if (userToken == null || userToken.isEmpty() || xstsToken == null || xstsToken.isEmpty()
                || userHash == null || userHash.isEmpty()) {
            throw new IllegalArgumentException("Complete Xbox identity tokens and user hash are required");
        }
        prefs.edit().putString(XBOX_USER_TOKEN, encrypt(userToken))
            .putString(XBOX_XSTS_TOKEN, encrypt(xstsToken))
            .putString(XBOX_USER_HASH, userHash)
            .putString(XBOX_GAMERTAG, gamertag == null ? "" : gamertag)
            .putString(XBOX_XUID, xuid == null ? "" : xuid).commit();
    }
    public synchronized void saveExperimentalCloudXstsToken(String token) throws Exception {
        if (token == null || token.trim().isEmpty()) throw new IllegalArgumentException("Cloud XSTS token is required");
        prefs.edit().putString(CLOUD_XSTS_TOKEN, encrypt(token)).commit();
    }
    public synchronized boolean hasExperimentalCloudXstsToken() {
        return !prefs.getString(CLOUD_XSTS_TOKEN, "").isEmpty();
    }
    /** Removes a prior experimental token before a fresh authorization attempt. */
    public synchronized void clearExperimentalCloudXstsToken() {
        prefs.edit().remove(CLOUD_XSTS_TOKEN).commit();
    }
    public synchronized String readExperimentalCloudXstsToken() throws Exception {
        String value = prefs.getString(CLOUD_XSTS_TOKEN, "");
        return value.isEmpty() ? "" : decrypt(value);
    }
    public synchronized void clearXboxIdentity() {
        prefs.edit().remove(XBOX_USER_TOKEN).remove(XBOX_XSTS_TOKEN).remove(XBOX_USER_HASH)
            .remove(XBOX_GAMERTAG).remove(XBOX_XUID).remove(CLOUD_XSTS_TOKEN).commit();
    }
    public synchronized boolean hasXboxIdentity() {
        return !prefs.getString(XBOX_USER_TOKEN, "").isEmpty()
            && !prefs.getString(XBOX_XSTS_TOKEN, "").isEmpty()
            && !prefs.getString(XBOX_USER_HASH, "").isEmpty();
    }
    public synchronized String readXboxUserHash() { return prefs.getString(XBOX_USER_HASH, ""); }
    public synchronized String readXboxGamertag() { return prefs.getString(XBOX_GAMERTAG, ""); }
    public synchronized String readXboxXuid() { return prefs.getString(XBOX_XUID, ""); }
    public synchronized String readXboxUserToken() throws Exception {
        String value = prefs.getString(XBOX_USER_TOKEN, ""); return value.isEmpty() ? "" : decrypt(value);
    }
    public synchronized String readXboxXstsToken() throws Exception {
        String value = prefs.getString(XBOX_XSTS_TOKEN, ""); return value.isEmpty() ? "" : decrypt(value);
    }
    /** Clears local ciphertext and metadata; does not revoke tokens remotely. */
    public synchronized void clear() {
        prefs.edit().remove(ACCESS).remove(REFRESH).remove(TOKEN_TYPE).remove(SCOPE)
            .remove(RECEIVED_AT).remove(EXPIRES_AT)
            .remove(XBOX_USER_TOKEN).remove(XBOX_XSTS_TOKEN).remove(XBOX_USER_HASH)
            .remove(XBOX_GAMERTAG).remove(XBOX_XUID).remove(CLOUD_XSTS_TOKEN).commit();
    }

    private String encrypt(String value) throws Exception {
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, key());
        byte[] encrypted = cipher.doFinal(value.getBytes(StandardCharsets.UTF_8));
        return Base64.encodeToString(cipher.getIV(), Base64.NO_WRAP) + ":"
            + Base64.encodeToString(encrypted, Base64.NO_WRAP);
    }
    private String decrypt(String value) throws Exception {
        String[] parts = value.split(":", 2);
        if (parts.length != 2) throw new IllegalStateException("Invalid encrypted token");
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, key(),
            new GCMParameterSpec(128, Base64.decode(parts[0], Base64.NO_WRAP)));
        return new String(cipher.doFinal(Base64.decode(parts[1], Base64.NO_WRAP)), StandardCharsets.UTF_8);
    }
    private SecretKey key() throws Exception {
        KeyStore store = KeyStore.getInstance("AndroidKeyStore"); store.load(null);
        java.security.Key existing = store.getKey(ALIAS, null);
        if (existing instanceof SecretKey) return (SecretKey) existing;
        KeyGenerator generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
        generator.init(new KeyGenParameterSpec.Builder(ALIAS,
            KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setRandomizedEncryptionRequired(true).build());
        return generator.generateKey();
    }
}
