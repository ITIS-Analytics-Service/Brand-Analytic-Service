package com.brandanalytics.authservice.services;

import com.brandanalytics.authservice.dto.TokenPair;
import com.brandanalytics.authservice.properties.JwtProperties;
import com.brandanalytics.authservice.security.CustomUserDetailsImpl;
import io.jsonwebtoken.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.time.Instant;
import java.util.*;

@Service
@Slf4j
public class JwtService {

    private static final String TOKEN_TYPE = "tokenType";
    private static final String ACCESS = "access";
    private static final String REFRESH = "refresh";
    private static final String RSA = "RSA";

    private final JwtProperties jwtProperties;

    private final PrivateKey privateKey;

    private final PublicKey publicKey;

    private final JwtParser parser;

    public JwtService(JwtProperties jwtProperties) {
        this.jwtProperties = jwtProperties;
        try {
            this.privateKey = loadPrivateKey();
            this.publicKey = loadPublicKey();

            this.parser = Jwts.parser()
                    .verifyWith(publicKey)
                    .build();
        } catch (Exception e) {
            throw new IllegalArgumentException(
                    "Failed to initialize JWT keys", e
            );
        }

    }

    public TokenPair generateTokenPair(Authentication authentication) {
        return new TokenPair(
                generateAccessToken(authentication),
                generateRefreshToken(authentication)
        );
    }

    public String generateAccessToken(Authentication authentication) {
        return generateToken(
                authentication,
                jwtProperties.accessExpiration(),
                ACCESS
        );
    }

    public String generateRefreshToken(Authentication authentication) {
        return generateToken(
                authentication,
                jwtProperties.refreshExpiration(),
                REFRESH
        );
    }

    private String generateToken(
            Authentication authentication,
            java.time.Duration expiration,
            String tokenType
    ) {
        CustomUserDetailsImpl userDetails =
                (CustomUserDetailsImpl) authentication.getPrincipal();

        Instant now = Instant.now();

        return Jwts.builder()
                .subject(userDetails.getUserId().toString())
                .id(UUID.randomUUID().toString())
                .claim(TOKEN_TYPE, tokenType)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(expiration)))
                .signWith(privateKey, Jwts.SIG.RS256)
                .compact();
    }

    public boolean isAccessToken(String token) {
        Claims claims = extractAllClaims(token);

        return claims != null
                && ACCESS.equals(claims.get(TOKEN_TYPE, String.class));
    }

    public boolean isRefreshToken(String token) {
        Claims claims = extractAllClaims(token);
        return claims != null
                && REFRESH.equals(claims.get(TOKEN_TYPE, String.class));
    }

    public boolean validateTokenForUser(String token, UserDetails userDetails) {
        Claims claims = extractAllClaims(token);

        if(claims == null || !(userDetails instanceof CustomUserDetailsImpl customUserDetails)) {
            return false;
        }

        return customUserDetails.getUserId().toString()
                .equals(claims.getSubject());
    }

    public String extractUserIdFromToken(String token) {
        Claims claims = extractAllClaims(token);
        return claims != null ? claims.getSubject() : null;
    }

    private Claims extractAllClaims(String token) {
        if (token == null || token.isBlank()) {
            return null;
        }

        try {
            var jws = parser.parseSignedClaims(token);

            if (!"RS256".equals(jws.getHeader().getAlgorithm())){
                return null;
            }

            return jws.getPayload();
        } catch (JwtException | IllegalArgumentException e) {
            return null;
        }
    }


    private PrivateKey loadPrivateKey() throws Exception {
        String pem;
        try(InputStream in = jwtProperties.privateKeyPath().getInputStream()) {
            pem = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        String privateKey = pem
                .replace("-----BEGIN PRIVATE KEY-----", "")
                .replace("-----END PRIVATE KEY-----", "")
                .replaceAll("\\s", "");

        byte[] decoded = Base64.getDecoder()
                .decode(privateKey);

        KeyFactory keyFactory = KeyFactory.getInstance(RSA);
        PKCS8EncodedKeySpec keySpec = new PKCS8EncodedKeySpec(decoded);

        return keyFactory.generatePrivate(keySpec);
    }

    private PublicKey loadPublicKey() throws Exception {
        String pem;
        try(InputStream is = jwtProperties.publicKeyPath().getInputStream()) {
            pem = new String(is.readAllBytes(), StandardCharsets.UTF_8);
        }

        String publicKey = pem
                .replace("-----BEGIN PUBLIC KEY-----", "")
                .replace("-----END PUBLIC KEY-----", "")
                .replaceAll("\\s", "");

        byte[] decoded = Base64.getDecoder()
                .decode(publicKey);

        X509EncodedKeySpec keySpec = new X509EncodedKeySpec(decoded);

        return KeyFactory.getInstance(RSA)
                .generatePublic(keySpec);
    }






}
