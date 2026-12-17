package com.brandanalytics.processing.service;

import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;

@Service
public class NormalizationService {

    /**
     * Нормализует URL: приводит к нижнему регистру схему и хост,
     * удаляет fragment и trailing slash.
     */
    public String normalizeUrl(String rawUrl) {
        if (rawUrl == null || rawUrl.isBlank()) {
            return rawUrl;
        }
        try {
            URI uri = new URI(rawUrl.trim());
            String scheme = uri.getScheme() != null
                    ? uri.getScheme().toLowerCase(Locale.ROOT) : "https";
            String host = uri.getHost() != null
                    ? uri.getHost().toLowerCase(Locale.ROOT) : "";
            String path = uri.getRawPath() != null ? uri.getRawPath() : "";
            // Убираем завершающий слэш, если путь не корневой
            if (path.length() > 1 && path.endsWith("/")) {
                path = path.substring(0, path.length() - 1);
            }
            int port = uri.getPort();
            String portPart = (port == -1 || (port == 80 && "http".equals(scheme))
                    || (port == 443 && "https".equals(scheme))) ? "" : ":" + port;
            String query = uri.getRawQuery() == null ? "" : "?" + uri.getRawQuery();
            return scheme + "://" + host + portPart + path + query;
        } catch (URISyntaxException e) {
            // Если URL невалидный, возвращаем trimmed-версию
            return rawUrl.trim();
        }
    }

    /**
     * Вычисляет SHA-256 хэш от нормализованного URL.
     * Используется как externalId, если источник не предоставил свой.
     */
    public String hashUrl(String normalizedUrl) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(normalizedUrl.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }
}
