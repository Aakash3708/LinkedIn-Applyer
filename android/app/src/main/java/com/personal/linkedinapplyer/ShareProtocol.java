package com.personal.linkedinapplyer;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/** Pure Java: same signing protocol as Apps Script, independently testable. */
final class ShareProtocol {
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Pattern URL = Pattern.compile("https://[^\\s<>\\\"'\\]\\)]+", Pattern.CASE_INSENSITIVE);
    private static final Pattern DEPLOYMENT = Pattern.compile("https://script\\.google\\.com/macros/s/[A-Za-z0-9_-]{10,}/exec");
    static String deployment(String text) {
        String s = text == null ? "" : text.trim();
        if (!DEPLOYMENT.matcher(s).matches()) throw new IllegalArgumentException("Paste the private Apps Script web app URL ending in /exec.");
        return s;
    }
    static String link(String text) {
        if (text == null || text.length() > 60000) throw new IllegalArgumentException("Share one LinkedIn link.");
        Set<String> links = new LinkedHashSet<>();
        Matcher m = URL.matcher(text);
        while (m.find()) {
            try {
                URI u = URI.create(m.group().replaceAll("[.,;:!?]+$", ""));
                String host = u.getHost();
                if (host == null || u.getUserInfo() != null || (u.getPort() != -1 && u.getPort() != 443)) continue;
                host = host.toLowerCase(Locale.ROOT);
                String path = u.getRawPath();
                if (path == null) continue;
                if (host.equals("lnkd.in")) {
                    if (path.matches("/(?:p/)?[A-Za-z0-9_-]+/?")) links.add("https://lnkd.in" + path);
                    continue;
                }
                if (!host.equals("linkedin.com") && !host.endsWith(".linkedin.com")) continue;
                if (!path.matches("(?i)/(?:posts|feed/update|(?:comm/)?jobs)(?:/.*)?")) continue;
                String canonical = "https://www.linkedin.com" + path;
                // Preserve only job identifiers needed for job search links; discard tracking.
                String query = u.getRawQuery();
                if (query != null && path.matches("(?i)/(?:comm/)?jobs(?:/.*)?")) {
                    Matcher id = Pattern.compile("(?:^|&)(?:currentJobId|jobId)=(\\d{6,15})(?:&|$)").matcher(query);
                    if (id.find()) canonical += "?currentJobId=" + id.group(1);
                }
                if (canonical.length() <= 600) links.add(canonical);
            } catch (IllegalArgumentException ignored) { }
        }
        if (links.size() != 1) throw new IllegalArgumentException(links.isEmpty() ? "No supported LinkedIn link found." : "Share exactly one LinkedIn link at a time.");
        return links.iterator().next();
    }
    static String randomHex(int bytes) { byte[] b = new byte[bytes]; RANDOM.nextBytes(b); return hex(b); }
    static String signature(String key, String timestamp, String nonce, String link) throws Exception {
        if (!key.matches("[a-f0-9]{64}")) throw new IllegalArgumentException("Invalid pairing key.");
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return hex(mac.doFinal(("v1\n" + timestamp + "\n" + nonce + "\n" + link).getBytes(StandardCharsets.UTF_8)));
    }
    static String request(String endpoint, String key, String link) throws Exception {
        String ts = Long.toString(System.currentTimeMillis());
        String nonce = randomHex(16);
        return deployment(endpoint) + "?shareVersion=1&link=" + URLEncoder.encode(link, "UTF-8") + "&ts=" + ts + "&nonce=" + nonce + "&sig=" + signature(key, ts, nonce, link);
    }
    private static String hex(byte[] bytes) {
        StringBuilder out = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) { out.append(Character.forDigit((b >> 4) & 15, 16)); out.append(Character.forDigit(b & 15, 16)); }
        return out.toString();
    }
}
