package burp;

import burp.api.montoya.MontoyaApi;
import burp.api.montoya.http.message.HttpRequestResponse;
import burp.api.montoya.http.message.requests.HttpRequest;
import burp.api.montoya.http.message.responses.HttpResponse;
import burp.api.montoya.ui.contextmenu.ContextMenuEvent;
import burp.api.montoya.ui.contextmenu.ContextMenuItemsProvider;

import java.awt.Component;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.swing.JMenuItem;
import javax.swing.JMenu;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

public class ZMatrixContextMenuProvider implements ContextMenuItemsProvider {

    private final MontoyaApi api;
    private final SessionManager sessionManager;
    private final ZMatrixTab matrixTab;
    private final ExecutorService executor = Executors.newFixedThreadPool(10);

    public ZMatrixContextMenuProvider(MontoyaApi api, SessionManager sessionManager, ZMatrixTab matrixTab) {
        this.api = api;
        this.sessionManager = sessionManager;
        this.matrixTab = matrixTab;
    }

    @Override
    public List<Component> provideMenuItems(ContextMenuEvent event) {
        List<Component> menuItems = new ArrayList<>();

        // --- "Select Auth" Submenu ---
        JMenu selectAuthMenu = new JMenu("Select Auth");
        HttpRequestResponse selected = event.messageEditorRequestResponse().map(ref -> ref.requestResponse())
            .orElse(event.selectedRequestResponses().isEmpty() ? null : event.selectedRequestResponses().get(0));
        String origin = selected == null ? null : SessionManager.origin(selected.request().url());
        for (String color : sessionManager.activeColors(origin)) {

            JMenuItem item = new JMenuItem(color, new ColorDotIcon(color));
            item.addActionListener(e -> {
                event.messageEditorRequestResponse().ifPresent(ref -> {
                    HttpRequest updated = applySession(ref.requestResponse().request(), color, origin);
                    ref.setRequest(updated);
                    String notes = ref.requestResponse().annotations().notes();
                    notes = (notes == null ? "" : notes).replaceAll("\\[(?:ZMatrix|ZeroX) container=[a-z]+\\]", "").trim();
                    ref.requestResponse().annotations().setNotes((notes.isEmpty() ? "" : notes + "\n") + "[ZMatrix container=" + color + "]");
                    ref.requestResponse().annotations().setHighlightColor(sessionManager.fromColorName(color));
                });
            });
            selectAuthMenu.add(item);
        }

        if (selectAuthMenu.getItemCount() > 0 && event.messageEditorRequestResponse().isPresent()) {
            menuItems.add(selectAuthMenu);
        }

        // --- Generate Auth Matrix Action ---
        JMenuItem matrixItem = new JMenuItem("Generate Auth Matrix");
        matrixItem.addActionListener(e -> generateAuthMatrix(event));
        menuItems.add(matrixItem);

        return menuItems;
    }

    private void generateAuthMatrix(ContextMenuEvent event) {
        // Get the selected request/response
        HttpRequestResponse baseReqRes = event.messageEditorRequestResponse()
                .map(ref -> ref.requestResponse())
                .orElse(null);

        if (baseReqRes == null && !event.selectedRequestResponses().isEmpty()) {
            baseReqRes = event.selectedRequestResponses().get(0);
        }

        if (baseReqRes == null || baseReqRes.request() == null) {
            api.logging().logToOutput("[ZMatrix] No request selected for Auth Matrix generation.");
            return;
        }

        HttpRequest baseRequest = baseReqRes.request();
        String originalColor = ZMatrixHttpHandler.container(baseReqRes.annotations());
        String origin = SessionManager.origin(baseRequest.url());

        matrixTab.setStatus("Generating Auth Matrix...");

        // Determine active sessions (colors that have tokens)
        List<String> activeColors = sessionManager.activeColors(origin);

        if (activeColors.isEmpty()) {
            matrixTab.setStatus("No cached sessions found. Browse with HadBrowser color containers first.");
            JOptionPane.showMessageDialog(matrixTab, "No cached sessions found.\n\nBrowse with HadBrowser color containers (x-zerox-color) with an Authorization or Cookie header to populate sessions.", "ZMatrix Info", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        // Send original request (Unauthenticated / Baseline)
        // We remove Authorization and Cookie headers to simulate unauthenticated access
        HttpRequest unauthRequest = ZMatrixHttpHandler.stripMetadata(baseRequest).withRemovedHeader("Authorization").withRemovedHeader("Cookie");
        String unauthName = originalColor == null ? "Unauthenticated (original)" : "Unauthenticated";
        sendAndRecord(unauthRequest, null, unauthName, baseRequest);

        // Send requests for each active role
        for (String color : activeColors) {
            HttpRequest modifiedRequest = applySession(baseRequest, color, origin);

            String roleName = color;
            if (color.equals(originalColor)) {
                roleName += " (original)";
            }

            sendAndRecord(modifiedRequest, color, roleName, baseRequest);
        }
    }

    private HttpRequest applySession(HttpRequest request, String color, String origin) {
        HttpRequest updated = ZMatrixHttpHandler.stripMetadata(request).withRemovedHeader("Authorization").withRemovedHeader("Cookie");
        String auth = sessionManager.getAuthorization(color, origin);
        String cookie = sessionManager.getCookie(color, origin);
        if (auth != null) updated = updated.withUpdatedHeader("Authorization", auth);
        if (cookie != null) updated = updated.withUpdatedHeader("Cookie", cookie);
        return updated;
    }

    private void sendAndRecord(HttpRequest request, String color, String roleName, HttpRequest baselineRequest) {
        matrixTab.setStatus("Sending as " + roleName + "...");

        CompletableFuture.runAsync(() -> {
            try {
                HttpRequestResponse httpReqRes = api.http().sendRequest(request);
                HttpResponse response = httpReqRes.response();

                int statusCode = response != null ? response.statusCode() : 0;
                int length = response != null ? response.body().length() : 0;

                // Calculate similarity against baseline response (if available)
                int similarity = 0;
                if (baselineRequest != null) {
                    HttpRequestResponse baselineHttpReqRes = api.http().sendRequest(ZMatrixHttpHandler.stripMetadata(baselineRequest).withRemovedHeader("Authorization").withRemovedHeader("Cookie"));
                    HttpResponse baselineResponse = baselineHttpReqRes.response();
                    int baselineLength = baselineResponse != null ? baselineResponse.body().length() : 0;
                    if (baselineLength > 0) {
                        similarity = Math.round((float) length / baselineLength * 100);
                        if (similarity > 100) similarity = 200 - similarity; // clamp logic for overflow
                        if (similarity < 0) similarity = 0;
                    } else {
                        similarity = 100;
                    }
                } else {
                    similarity = 100;
                }

                String methodStr = request.method();
                String urlStr = request.path();
                if (request.httpService() != null) {
                    urlStr = request.httpService().host() + urlStr;
                }

                final String finalMethod = methodStr;
                final String finalUrl = urlStr;
                final int finalSimilarity = similarity;

                SwingUtilities.invokeLater(() -> {
                    // Update: pass the HttpRequestResponse object so the UI viewers can display it
                    matrixTab.addResult(httpReqRes, finalMethod, finalUrl, color, roleName, statusCode, length, finalSimilarity);
                    matrixTab.setStatus("Ready");
                });

            } catch (Exception ex) {
                api.logging().logToOutput("[ZMatrix] Error sending request for " + roleName + ": " + ex.getMessage());
            }
        }, executor);
    }
}
