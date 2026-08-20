package com.wmapplet.identity;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

@Service
public class AuthService {
    public AuthService() {
        register("demo-merchant", "demo123456", Role.MERCHANT_ADMIN,
                UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa"));
        register("demo-platform", "demo123456", Role.PLATFORM_ADMIN, null);
        register("demo-rider", "demo123456", Role.RIDER, null);
    }
    private final SecureRandom random = new SecureRandom();
    private final Map<String, User> users = new ConcurrentHashMap<>();
    private final Map<String, CurrentActor> sessions = new ConcurrentHashMap<>();

    public void register(String username, String password, Role role, UUID merchantId) {
        byte[] salt = new byte[16];
        random.nextBytes(salt);
        users.put(username, new User(username, hash(password, salt), salt, role, merchantId));
    }

    public AuthResult login(String username, String password) {
        User user = users.get(username);
        if (user == null || !MessageDigest.isEqual(user.passwordHash(), hash(password, user.salt()))) return null;
        String token = UUID.randomUUID().toString();
        sessions.put(token, new CurrentActor(UUID.nameUUIDFromBytes(username.getBytes(StandardCharsets.UTF_8)), user.role(), user.merchantId()));
        return new AuthResult(token, sessions.get(token));
    }

    public CurrentActor resolve(String token) { return sessions.get(token); }

    private byte[] hash(String password, byte[] salt) {
        try {
            var spec = new javax.crypto.spec.PBEKeySpec(password.toCharArray(), salt, 120_000, 256);
            return javax.crypto.SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (java.security.GeneralSecurityException e) {
            throw new IllegalStateException("password hashing unavailable", e);
        }
    }

    private record User(String username, byte[] passwordHash, byte[] salt, Role role, UUID merchantId) {}
    public record AuthResult(String token, CurrentActor actor) {}
}
