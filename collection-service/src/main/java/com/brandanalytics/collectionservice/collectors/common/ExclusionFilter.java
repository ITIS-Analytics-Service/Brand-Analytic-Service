package com.brandanalytics.collectionservice.collectors.common;

import com.brandanalytics.collectionservice.dto.requests.ExclusionRequest;
import org.springframework.stereotype.Component;

import java.net.IDN;
import java.net.URI;
import java.util.List;
import java.util.Locale;

@Component
public class ExclusionFilter {

    public boolean isExcluded(
            String url,
            List<ExclusionRequest> exclusions
    ) {
        if (exclusions.isEmpty()) {
            return false;
        }

        URI uri;

        try {
            uri = URI.create(url);
        } catch (IllegalArgumentException e) {
            return true;
        }

        if (uri.getHost() == null) {
            return true;
        }

        for (ExclusionRequest exclusion: exclusions) {
            boolean matches = switch (exclusion.type()) {
                case DOMAIN -> matchesDomain(
                        uri.getHost(),
                        exclusion.value()
                );

                case URL_PREFIX -> matchesPrefix(
                        uri,
                        URI.create(exclusion.value())
                );

                case URL_EXACT -> uri.equals(
                        URI.create(exclusion.value())
                );
            };

            if (matches) {
                return true;
            }
        }

        return false;
    }

    private boolean matchesDomain(
            String host,
            String excludedDomain
    ) {
        String normalizedHost = host.toLowerCase(Locale.ROOT);
        String normalizedDomain = IDN.toASCII(excludedDomain)
                .toLowerCase(Locale.ROOT);

        return normalizedHost.equals(normalizedDomain)
                || normalizedHost.endsWith("." + normalizedDomain);
    }


    private boolean matchesPrefix(URI uri, URI prefix) {
        if (!uri.getScheme().equalsIgnoreCase(prefix.getScheme())
                || !uri.getHost().equalsIgnoreCase(prefix.getHost())
                || uri.getPort() != prefix.getPort()) {
            return false;
        }

        String path = uri.getRawPath();
        String prefixPath = prefix.getRawPath();

        if (uri.getRawQuery() != null) {
            path += "?" + uri.getRawQuery();
        }

        if (prefix.getRawQuery() != null) {
            prefixPath += "?" + prefix.getRawQuery();
        }

        return path.startsWith(prefixPath);
    }

}
