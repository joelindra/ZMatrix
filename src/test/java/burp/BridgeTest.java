package burp;

import burp.api.montoya.core.*;
import burp.api.montoya.http.handler.*;
import burp.api.montoya.http.message.HttpHeader;
import burp.api.montoya.http.message.requests.HttpRequest;
import burp.api.montoya.proxy.http.*;
import burp.api.montoya.internal.*;
import java.lang.reflect.*;
import java.util.*;

/** Standalone contract tests; no Burp installation or credentials required. */
public class BridgeTest {
    static void check(boolean value, String message) { if (!value) throw new AssertionError(message); }
    @SuppressWarnings("unchecked")
    static <T> T mock(Class<T> type, InvocationHandler handler) {
        return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, handler);
    }
    static HttpHeader header(String name, String value) {
        return mock(HttpHeader.class, (p,m,a) -> m.getName().equals("name") ? name : value);
    }
    static Annotations notes() {
        final String[] text = {"User note"};
        final HighlightColor[] color = {HighlightColor.NONE};
        return mock(Annotations.class, (p,m,a) -> {
            switch (m.getName()) {
                case "notes": return text[0];
                case "setNotes": text[0] = (String)a[0]; return null;
                case "highlightColor": return color[0];
                case "setHighlightColor": color[0] = (HighlightColor)a[0]; return null;
                default: throw new AssertionError(m);
            }
        });
    }
    static <T extends HttpRequest> T request(Class<T> type, Map<String,String> headers, Annotations notes, String url) {
        return mock(type, (p,m,a) -> {
            switch (m.getName()) {
                case "headers":
                    List<HttpHeader> list = new ArrayList<>();
                    headers.forEach((n,v) -> list.add(header(n,v))); return list;
                case "annotations": return notes;
                case "url": return url;
                case "hasHeader": return headers.containsKey(((String)a[0]).toLowerCase());
                case "headerValue": return headers.get(((String)a[0]).toLowerCase());
                case "withRemovedHeader": case "withUpdatedHeader":
                    Map<String,String> updated = new HashMap<>(headers);
                    String key = ((String)a[0]).toLowerCase();
                    if (m.getName().equals("withRemovedHeader")) updated.remove(key); else updated.put(key, (String)a[1]);
                    return request(HttpRequest.class, updated, notes, url);
                case "toolSource":
                    return mock(m.getReturnType(), (x,y,z) -> y.getName().equals("isFromTool") ? true : null);
                default: throw new AssertionError(m);
            }
        });
    }
    public static void main(String[] args) {
        ObjectFactoryLocator.FACTORY = mock(MontoyaObjectFactory.class, (p,m,a) -> {
            if (m.getReturnType().getSimpleName().endsWith("Action")) return mock(m.getReturnType(), (x,y,z) -> {
                if (y.getName().equals("request")) return a[0];
                if (y.getName().equals("annotations")) return a[1];
                throw new AssertionError(y);
            });
            throw new AssertionError(m);
        });
        SessionManager sessions = new SessionManager();
        ZMatrixHttpHandler handler = new ZMatrixHttpHandler(null, sessions);
        String origin = SessionManager.origin("https://example.test/path");
        check(origin.equals(SessionManager.origin("https://EXAMPLE.test:443/other")), "canonical origin");
        for (String color : SessionManager.COLORS) {
            Annotations notes = notes();
            Map<String,String> headers = new HashMap<>();
            headers.put("x-zerox-color", color);
            headers.put("x-container-color", color);
            headers.put("x-hadbrowser-color", color);
            headers.put("authorization", "Bearer " + color);
            headers.put("cookie", "session=" + color);
            ProxyRequestReceivedAction result = handler.handleRequestReceived(request(InterceptedRequest.class, headers, notes, "https://example.test/"));
            check(color.equals(ZMatrixHttpHandler.container(result.annotations())), "exact color " + color);
            check(notes.notes().startsWith("User note"), "preserve notes");
            check(notes.highlightColor() != HighlightColor.NONE, "highlight " + color);
            check(result.request().headers().size() == 2, "strip three metadata headers");
        }
        check(sessions.activeColors(origin).size() == 14, "all colors remain separate");
        for (String color : SessionManager.COLORS) {
            check(("Bearer " + color).equals(sessions.getAuthorization(color, origin)), "isolated auth " + color);
            check(sessions.getAuthorization(color, SessionManager.origin("https://other.test/")) == null, "origin isolation");
        }
        Annotations purple = notes(); purple.setNotes("[ZMatrix container=purple]");
        HttpRequestToBeSent repeater = request(HttpRequestToBeSent.class,
            Map.of("authorization", "old", "cookie", "old", "x-zerox-color", "purple"), purple, "https://example.test/");
        HttpRequest synced = handler.handleHttpRequestToBeSent(repeater).request();
        check("Bearer purple".equals(synced.headerValue("Authorization")), "exact session sync");
        check(!synced.hasHeader("x-zerox-color"), "repeater strips metadata");
        Annotations legacyPurple = notes(); legacyPurple.setNotes("[ZeroX container=purple]");
        check("purple".equals(ZMatrixHttpHandler.container(legacyPurple)), "legacy marker compatibility");
        sessions.updateSession("purple", origin, Collections.emptyList());
        check("Bearer purple".equals(sessions.getAuthorization("purple", origin)), "subresource preserves API token");
        sessions.updateSession("purple", origin, List.of(header("Authorization", "")));
        check(!handler.handleHttpRequestToBeSent(repeater).request().hasHeader("Authorization"), "clear stale credentials");
        check(sessions.hasToken("magenta", origin), "purple logout preserves magenta");
        check(SessionManager.normalizeColor("not-a-color") == null, "reject unknown color");
        System.out.println("PASS: 14 colors, native highlight mapping, session/origin isolation, annotations, header stripping, Repeater sync and explicit credential clearing.");
    }
}
