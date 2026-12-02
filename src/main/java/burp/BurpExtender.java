package burp;

import burp.api.montoya.BurpExtension;
import burp.api.montoya.MontoyaApi;

public class BurpExtender implements BurpExtension {

    private MontoyaApi api;
    private SessionManager sessionManager;
    private ZMatrixHttpHandler httpHandler;
    private ZMatrixContextMenuProvider contextMenuProvider;
    private ZMatrixTab matrixTab;

    @Override
    public void initialize(MontoyaApi api) {
        this.api = api;
        this.sessionManager = new SessionManager();
        this.httpHandler = new ZMatrixHttpHandler(api, sessionManager);
        this.matrixTab = new ZMatrixTab(api);
        this.contextMenuProvider = new ZMatrixContextMenuProvider(api, sessionManager, matrixTab);

        api.extension().setName("ZMatrix");

        // Register HTTP / Proxy handlers
        api.http().registerHttpHandler(httpHandler);
        api.proxy().registerRequestHandler(httpHandler);

        // Register UI Components
        api.userInterface().registerContextMenuItemsProvider(contextMenuProvider);
        api.userInterface().registerSuiteTab("ZMatrix", matrixTab);

        api.logging().logToOutput("ZMatrix - Loaded successfully with Montoya API");
        api.logging().logToOutput("Session Bridge & Auto-Pilot Sync Ready");
        api.logging().logToOutput("Auth Matrix Generator Ready");
    }
}
