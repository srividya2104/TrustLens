package com.trustlens.integration;

import com.trustlens.exception.BadRequestException;
import org.springframework.stereotype.Component;

import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.util.Locale;
import java.util.Set;

/**
 * Validates user-submitted URLs and defends against SSRF (Server-Side Request Forgery)
 * by blocking non-HTTP schemes, localhost, and private/internal IP addresses.
 */
@Component
public class UrlValidator {

    private static final Set<String> ALLOWED_SCHEMES = Set.of("http", "https");
    private static final int MAX_URL_LENGTH = 2048;

    /**
     * Validates that the URL is syntactically valid, uses http/https,
     * and does not resolve to a local, private, or internal network address.
     */
    public String validateAndNormalize(String rawUrl) {
        if (rawUrl == null || rawUrl.isBlank()) {
            throw new BadRequestException("Article URL cannot be empty.");
        }

        String trimmed = rawUrl.trim();
        if (trimmed.length() > MAX_URL_LENGTH) {
            throw new BadRequestException("URL is too long (maximum 2048 characters).");
        }

        URI uri;
        try {
            uri = URI.create(trimmed);
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Please enter a valid article URL (e.g., https://example.com/article).");
        }

        String scheme = uri.getScheme();
        if (scheme == null || !ALLOWED_SCHEMES.contains(scheme.toLowerCase(Locale.ROOT))) {
            throw new BadRequestException("Only http:// and https:// URLs are allowed.");
        }

        String host = uri.getHost();
        if (host == null || host.isBlank()) {
            throw new BadRequestException("URL must include a valid domain name.");
        }

        String lowerHost = host.toLowerCase(Locale.ROOT);
        if (lowerHost.equals("localhost")
                || lowerHost.endsWith(".localhost")
                || lowerHost.endsWith(".local")
                || lowerHost.endsWith(".internal")) {
            throw new BadRequestException("Local or internal URLs are not allowed.");
        }

        // Resolve DNS and block loopback, private, link-local, and multicast ranges.
        try {
            InetAddress[] addresses = InetAddress.getAllByName(host);
            for (InetAddress address : addresses) {
                if (isUnsafeAddress(address)) {
                    throw new BadRequestException("URL resolves to a restricted or private IP address.");
                }
            }
        } catch (UnknownHostException ex) {
            throw new BadRequestException("Could not resolve the domain name: " + host);
        }

        return uri.toString();
    }

    /**
     * Extracts a readable domain/publisher name from a URL (without leading "www.").
     */
    public static String extractDomain(String url) {
        if (url == null || url.isBlank()) {
            return "Unknown Source";
        }
        try {
            String host = URI.create(url.trim()).getHost();
            if (host == null || host.isBlank()) {
                return "Unknown Source";
            }
            host = host.toLowerCase(Locale.ROOT);
            return host.startsWith("www.") ? host.substring(4) : host;
        } catch (IllegalArgumentException ex) {
            return "Unknown Source";
        }
    }

    private boolean isUnsafeAddress(InetAddress address) {
        if (address.isAnyLocalAddress()
                || address.isLoopbackAddress()
                || address.isLinkLocalAddress()
                || address.isSiteLocalAddress()
                || address.isMulticastAddress()) {
            return true;
        }

        byte[] bytes = address.getAddress();
        if (bytes.length == 4) {
            int first = bytes[0] & 0xFF;
            int second = bytes[1] & 0xFF;
            // Block 0.0.0.0/8, 100.64.0.0/10 (carrier-grade NAT), and 169.254.0.0/16 (cloud metadata)
            if (first == 0 || (first == 100 && second >= 64 && second <= 127) || (first == 169 && second == 254)) {
                return true;
            }
        } else if (bytes.length == 16) {
            // Block IPv6 unique local addresses (fc00::/7)
            int first = bytes[0] & 0xFF;
            if ((first & 0xFE) == 0xFC) {
                return true;
            }
        }
        return false;
    }
}
