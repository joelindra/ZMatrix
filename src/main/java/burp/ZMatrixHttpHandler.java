package burp;

import burp.api.montoya.MontoyaApi;
import burp.api.montoya.core.Annotations;
import burp.api.montoya.core.ToolType;
import burp.api.montoya.http.handler.*;
import burp.api.montoya.http.message.HttpHeader;
import burp.api.montoya.http.message.requests.HttpRequest;
import burp.api.montoya.proxy.http.*;
import java.util.regex.*;

public class ZMatrixHttpHandler implements HttpHandler, ProxyRequestHandler {
    private final SessionManager sessions;
    private static final Pattern MARKER = Pattern.compile("\\[(?:ZMatrix|ZeroX) container=([a-z]+)\\]");
    private static final String[] HEADERS = {"x-zerox-color", "x-container-color", "x-hadbrowser-color"};

    public ZMatrixHttpHandler(MontoyaApi api, SessionManager sessions) {
        this.sessions = sessions;
    }

    public static String container(Annotations annotations) {
        String notes = annotations.notes();
        Matcher matcher = MARKER.matcher(notes == null ? "" : notes);
        return matcher.find() ? SessionManager.normalizeColor(matcher.group(1)) : null;
    }

    public static HttpRequest stripMetadata(HttpRequest request) {
        for (String header : HEADERS) request = request.withRemovedHeader(header);
        return request;
    }

    @Override
    public ProxyRequestReceivedAction handleRequestReceived(InterceptedRequest request) {
        String color = null;
        for (HttpHeader header : request.headers()) {
            if (header.name().equalsIgnoreCase("x-zerox-color")) {
                color = SessionManager.normalizeColor(header.value());
                break;
            }
        }
        if (color != null) {
            Annotations annotations = request.annotations();
            annotations.setHighlightColor(sessions.fromColorName(color));
            String notes = annotations.notes();
            notes = MARKER.matcher(notes == null ? "" : notes).replaceAll("").trim();
            annotations.setNotes((notes.isEmpty() ? "" : notes + "\n") + "[ZMatrix container=" + color + "]");
            sessions.updateSession(color, SessionManager.origin(request.url()), request.headers());
        }
        return ProxyRequestReceivedAction.continueWith(stripMetadata(request), request.annotations());
    }

    @Override
    public ProxyRequestToBeSentAction handleRequestToBeSent(InterceptedRequest request) {
        return ProxyRequestToBeSentAction.continueWith(stripMetadata(request), request.annotations());
    }

    @Override
    public RequestToBeSentAction handleHttpRequestToBeSent(HttpRequestToBeSent request) {
        HttpRequest modified = stripMetadata(request);
        if (request.toolSource().isFromTool(ToolType.REPEATER, ToolType.INTRUDER)) {
            String color = container(request.annotations());
            String origin = SessionManager.origin(request.url());
            // Native highlights are ambiguous: only an exact container identity can select a session.
            if (color != null && sessions.hasSession(color, origin)) {
                String auth = sessions.getAuthorization(color, origin);
                String cookie = sessions.getCookie(color, origin);
                if (request.hasHeader("Authorization")) modified = auth == null
                    ? modified.withRemovedHeader("Authorization") : modified.withUpdatedHeader("Authorization", auth);
                if (request.hasHeader("Cookie")) modified = cookie == null
                    ? modified.withRemovedHeader("Cookie") : modified.withUpdatedHeader("Cookie", cookie);
            }
        }
        return RequestToBeSentAction.continueWith(modified, request.annotations());
    }

    @Override
    public ResponseReceivedAction handleHttpResponseReceived(HttpResponseReceived response) {
        return ResponseReceivedAction.continueWith(response);
    }
}
