package com.novel.assistant.service;

import com.novel.assistant.entity.AppUser;
import com.novel.assistant.entity.AuthToken;
import com.novel.assistant.repository.AppUserRepository;
import com.novel.assistant.repository.AuthTokenRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Map;
import java.util.Optional;

/**
 * 账号与令牌。
 *
 * 规则：读接口不校验，游客可以看；写接口必须带有效令牌。
 * 同一账号可以签出多个令牌，对应多个设备同时在线。
 */
@Service
public class AuthService {

    private static final int ITERATIONS = 120_000;
    private static final String DEFAULT_USER = "admin";
    private static final String DEFAULT_PASSWORD = "reality2026";

    private final AppUserRepository userRepository;
    private final AuthTokenRepository tokenRepository;
    private final SecureRandom random = new SecureRandom();

    public AuthService(AppUserRepository userRepository, AuthTokenRepository tokenRepository) {
        this.userRepository = userRepository;
        this.tokenRepository = tokenRepository;
    }

    // ---------- 密码 ----------

    private String hash(String password, byte[] salt) {
        try {
            PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, ITERATIONS, 256);
            SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            byte[] raw = factory.generateSecret(spec).getEncoded();
            return "pbkdf2$" + ITERATIONS + "$"
                    + Base64.getEncoder().encodeToString(salt) + "$"
                    + Base64.getEncoder().encodeToString(raw);
        } catch (Exception e) {
            throw new IllegalStateException("密码加密失败", e);
        }
    }

    private boolean matches(String password, String stored) {
        try {
            String[] parts = stored.split("\\$");
            if (parts.length != 4) return false;
            byte[] salt = Base64.getDecoder().decode(parts[2]);
            String expected = parts[3];
            byte[] raw = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(new PBEKeySpec(password.toCharArray(), salt,
                            Integer.parseInt(parts[1]), 256))
                    .getEncoded();
            String actual = Base64.getEncoder().encodeToString(raw);
            return MessageDigest.isEqual(actual.getBytes(StandardCharsets.UTF_8),
                    expected.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            return false;
        }
    }

    public AppUser createUser(String username, String password) {
        AppUser user = new AppUser();
        user.setUsername(username.trim());
        byte[] salt = new byte[16];
        random.nextBytes(salt);
        user.setPasswordHash(hash(password, salt));
        user.setCreatedAt(System.currentTimeMillis());
        return userRepository.save(user);
    }

    /** 首次启动时若一个账号都没有，建一个默认账号，避免整个系统没人能写。 */
    @Transactional
    public void ensureDefaultUser() {
        if (userRepository.count() > 0) return;
        createUser(DEFAULT_USER, DEFAULT_PASSWORD);
    }

    public String defaultUsername() {
        return DEFAULT_USER;
    }

    public String defaultPassword() {
        return DEFAULT_PASSWORD;
    }

    // ---------- 令牌 ----------

    @Transactional
    public Optional<Map<String, Object>> login(String username, String password) {
        if (username == null || password == null) return Optional.empty();
        Optional<AppUser> found = userRepository.findByUsername(username.trim());
        if (found.isEmpty()) return Optional.empty();
        AppUser user = found.get();
        if (!matches(password, user.getPasswordHash())) return Optional.empty();

        byte[] buf = new byte[32];
        random.nextBytes(buf);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(buf);

        long now = System.currentTimeMillis();
        AuthToken row = new AuthToken();
        row.setUserId(user.getId());
        row.setToken(token);
        row.setCreatedAt(now);
        row.setLastUsedAt(now);
        tokenRepository.save(row);

        return Optional.of(Map.of(
                "token", token,
                "user", Map.of("id", user.getId(), "username", user.getUsername())
        ));
    }

    public Optional<AppUser> userOf(String token) {
        if (token == null || token.isBlank()) return Optional.empty();
        Optional<AuthToken> row = tokenRepository.findByToken(token);
        if (row.isEmpty()) return Optional.empty();
        return userRepository.findById(row.get().getUserId());
    }

    @Transactional
    public void logout(String token) {
        if (token != null && !token.isBlank()) {
            tokenRepository.deleteByToken(token);
        }
    }

    @Transactional
    public boolean changePassword(AppUser user, String oldPassword, String newPassword) {
        if (!matches(oldPassword, user.getPasswordHash())) return false;
        byte[] salt = new byte[16];
        random.nextBytes(salt);
        user.setPasswordHash(hash(newPassword, salt));
        userRepository.save(user);
        // 改完密码，其它设备的令牌全部失效，只保留当前这台
        tokenRepository.deleteByUserId(user.getId());
        return true;
    }
}
