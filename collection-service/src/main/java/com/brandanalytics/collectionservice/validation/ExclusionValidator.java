package com.brandanalytics.collectionservice.validation;

import com.brandanalytics.collectionservice.dto.requests.ExclusionRequest;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.net.IDN;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.regex.Pattern;

public class ExclusionValidator implements ConstraintValidator<ValidExclusion, ExclusionRequest>{

    private static final Pattern DOMAIN_LABEL_PATTERN =
            Pattern.compile("^[a-zA-Z0-9](?:[a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?$");

    @Override
    public boolean isValid(ExclusionRequest request, ConstraintValidatorContext context) {
        if (request == null) {
            return true;
        }
        if (request.value() == null || request.type() == null
                || request.value().isBlank()) {
            return false;
        }
        return switch (request.type()) {
            case DOMAIN -> isValidDomain(request.value());
            case URL_PREFIX, URL_EXACT -> isValidUrl(request.value());
        };
    }

    private boolean isValidDomain(String value) {
        if (value.contains("://") || value.contains("/")
                || value.contains(":") || value.contains("?")
                || value.contains("#") || value.contains("@")
        ) {
            return false;
        }

        if (value.endsWith(".")) {
            return false;
        }
        try {
            String asciiDomain = IDN.toASCII(value);

            if (asciiDomain.length() > 253 || asciiDomain.isBlank()) {
                return false;
            }

            String[] labels = asciiDomain.split("\\.", -1);

            if (labels.length < 2) {
                return false;
            }

            for (String label: labels) {
                if (label.length() > 63
                        || !DOMAIN_LABEL_PATTERN.matcher(label).matches()) {
                    return false;
                }
            }
            return true;
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    private boolean isValidUrl(String value) {
        try {
            URI uri = new URI(value);

            if (!uri.isAbsolute()) {
                return false;
            }

            String scheme = uri.getScheme();

            if (scheme == null
                    || !(scheme.equalsIgnoreCase("http")
                    || scheme.equalsIgnoreCase("https"))) {
                return false;
            }

            return uri.getHost() != null && !uri.getHost().isBlank();

        } catch (URISyntaxException ex) {
            return false;
        }
    }

}
