package burp;

import burp.api.montoya.core.HighlightColor;
import burp.api.montoya.http.message.HttpHeader;
import java.net.URI;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/** Container identity is independent of Burp's smaller highlight palette. */
public class SessionManager {
    public static final List<String> COLORS = Collections.unmodifiableList(Arrays.asList(
        "red", "orange", "yellow", "green", "teal", "mint", "cyan", "blue", "navy",
        "indigo", "purple", "magenta", "coral", "amber"));
    private final Map<String, Map<String, String>> sessions = new ConcurrentHashMap<>();
    public static String normalizeColor(String value) {
        if (value == null) return null;
        String color = value.trim().toLowerCase(Locale.ROOT);
        return COLORS.contains(color) || color.equals("pink") ? color : null;
    }
    public static String origin(String url) {
        try {
            URI uri = URI.create(url);
            String scheme = uri.getScheme().toLowerCase(Locale.ROOT);
            if (!scheme.equals("http") && !scheme.equals("https")) return null;
            String host = uri.getHost().toLowerCase(Locale.ROOT);
            int port = uri.getPort() < 0 ? (scheme.equals("https") ? 443 : 80) : uri.getPort();
            return scheme + "://" + host + ":" + port;
        } catch (RuntimeException e) { return null; }
    }
    private String key(String color, String origin) {
        String normalized = normalizeColor(color);
        return normalized == null || origin == null ? null : origin + "\n" + normalized;
    }
    public boolean updateSession(String color, String origin, List<HttpHeader> headers) {
        String key = key(color, origin);
        if (key == null) return false;
        Map<String, String> observed = new HashMap<>();
        for (HttpHeader header : headers) {
            String name = header.name().toLowerCase(Locale.ROOT);
            if (name.equals("authorization") || name.equals("cookie")) observed.put(name, header.value());
        }
        // Images/documents often omit Authorization; they must not erase an API token.
        if (observed.isEmpty()) return false;
        sessions.compute(key, (k, previous) -> {
            Map<String,String> snapshot = new HashMap<>();
            if (previous != null) snapshot.putAll(previous);
            observed.forEach((name, value) -> {
                if (value.trim().isEmpty()) snapshot.remove(name); else snapshot.put(name, value);
            });
            return Collections.unmodifiableMap(snapshot);
        });
        return true;
    }
    private String get(String color, String origin, String header) {
        String key = key(color, origin);
        Map<String, String> data = key == null ? null : sessions.get(key);
        return data == null ? null : data.get(header);
    }
    public String getAuthorization(String color, String origin) { return get(color, origin, "authorization"); }
    public String getCookie(String color, String origin) { return get(color, origin, "cookie"); }
    public boolean hasSession(String color, String origin) { String key = key(color, origin); return key != null && sessions.containsKey(key); }
    public boolean hasToken(String color, String origin) {
        return getAuthorization(color, origin) != null || getCookie(color, origin) != null;
    }
    public List<String> activeColors(String origin) {
        List<String> colors = new ArrayList<>();
        for (String color : COLORS) if (hasToken(color, origin)) colors.add(color);
        if (hasToken("pink", origin)) colors.add("pink");
        return colors;
    }
    public HighlightColor fromColorName(String name) {
        String color = normalizeColor(name);
        if (color == null) return HighlightColor.NONE;
        switch (color) {
            case "red": return HighlightColor.RED;
            case "orange": case "amber": return HighlightColor.ORANGE;
            case "yellow": return HighlightColor.YELLOW;
            case "green": case "mint": return HighlightColor.GREEN;
            case "cyan": case "teal": return HighlightColor.CYAN;
            case "blue": case "navy": case "indigo": return HighlightColor.BLUE;
            case "purple": case "magenta": return HighlightColor.MAGENTA;
            case "coral": case "pink": return HighlightColor.PINK;
            default: return HighlightColor.NONE;
        }
    }
}
