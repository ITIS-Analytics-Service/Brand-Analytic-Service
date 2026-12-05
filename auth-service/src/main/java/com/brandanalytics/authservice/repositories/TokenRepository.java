package com.brandanalytics.authservice.repositories;

import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Repository;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.Objects;

@Repository
public class TokenRepository {

    private final RedisTemplate<String, Object> redisTemplate;

    private static final String REFRESH_TOKEN_KEY_PREFIX = "user:refresh:";
    private static final String SHA256 = "SHA-256";

    public TokenRepository(RedisTemplate<String, Object> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public void storeRefreshToken(
            String userId,
            String refreshToken,
            Duration expiration
    ) {
        String key = REFRESH_TOKEN_KEY_PREFIX + userId;

        redisTemplate.opsForValue().set(
                key,
                hashToken(refreshToken),
                expiration
        );
    }

    public boolean isRefreshTokenValid(
            String userId,
            String refreshToken
    ) {
        String key = REFRESH_TOKEN_KEY_PREFIX + userId;

        Object storedHash = redisTemplate.opsForValue().get(key);

        if (storedHash == null) {
            return false;
        }

        String receivedHash = hashToken(refreshToken);

        return MessageDigest.isEqual(
                storedHash.toString().getBytes(StandardCharsets.UTF_8),
                receivedHash.getBytes(StandardCharsets.UTF_8)
        );
    }

    public void removeRefreshToken(String userId) {
        String key = REFRESH_TOKEN_KEY_PREFIX + userId;
        redisTemplate.delete(key);
    }

    private String hashToken(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance(SHA256);

            byte[] hash = digest.digest(
                    token.getBytes(StandardCharsets.UTF_8)
            );

            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(
                    "SHA-256 algorithm is unavailable", e
            );
        }
    }


}
