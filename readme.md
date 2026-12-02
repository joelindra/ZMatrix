# 🛡️ ZMatrix v2.0.0

> **Browser Container Highlight, Session Bridge & Auth Matrix for Burp Suite (Montoya API)**

[![Build](https://img.shields.io/badge/Build-Maven-orange.svg)](https://maven.apache.org/)
[![Java](https://img.shields.io/badge/Java-11%2B-red.svg)](https://adoptium.net/)
[![API](https://img.shields.io/badge/Burp-Montoya%20API-blue.svg)](https://portswigger.net/burp/documentation/desktop/extensions/creating)

**ZMatrix** is a Burp Suite extension built on the **PortSwigger Montoya API** that bridges **HadBrowser** color containers with Burp Suite's Proxy, Repeater, Intruder, and privilege-escalation testing workflows. It tracks per-container sessions (`Authorization` and `Cookie`) scoped by origin, keeps Repeater/Intruder requests synced automatically, and generates instant multi-role Auth Matrices in the **ZMatrix** tab.

---

## 🔗 HadBrowser Integration

See [HADBROWSER.md](HADBROWSER.md) for the full 14-color container mapping, origin-scoped session rules, metadata header stripping, and standalone verification instructions.

---

## ✨ Key Features

### 🎨 14-Color Container Highlighting & Exact Identity
- Detects the `x-zerox-color` container header injected by HadBrowser when **Inject Color** is enabled.
- Applies the matching native Burp highlight color and stores the exact container identity in request Notes as `[ZMatrix container=<color>]` (backward-compatible with legacy `[ZeroX container=<color>]` notes).
- Strips all container metadata headers (`x-zerox-color`, `x-container-color`, `x-hadbrowser-color`) before forwarding traffic upstream.

### 🔑 Origin-Scoped Session Bridge (`Select Auth`)
- Automatically caches the latest `Authorization` and/or `Cookie` headers per `(origin, color)` pair in memory while the extension is loaded.
- Sessions are strictly isolated by origin (`scheme://host:port`) and by exact container color (for example, `purple` and `magenta` never share tokens even though they share Burp's native Magenta highlight).
- Right-click any request in Burp → **Extensions** → **ZMatrix** → **Select Auth** → pick a color container to swap its cached credentials on the fly.

### 🚀 Auto-Pilot Session Sync
- When sending requests from **Repeater** or **Intruder**, if the request retains its `[ZMatrix container=<color>]` Notes marker, ZMatrix automatically refreshes existing `Authorization` and `Cookie` headers from the latest cached session for that container and origin.
- Changing only the native Burp highlight manually does not override the session.

### 📊 Instant Auth Matrix Generator
- Right-click any request → **Extensions** → **ZMatrix** → **Generate Auth Matrix**.
- Replays the request as **Unauthenticated** (baseline with `Authorization` and `Cookie` stripped) and as every active cached color container for that origin.
- Displays **Timestamp**, **Method**, **URL**, **Role (Color)** with color swatch icons, color-coded **Status Code**, **Response Length**, and **Similarity %** in the **ZMatrix** tab, complete with read-only Request/Response viewers.

---

## 🛠️ Getting Started

### Prerequisites
- **Java JDK 11** or higher
- **Apache Maven**
- **Burp Suite Professional / Community** (with Montoya API support)

### Building from Source

```powershell
mvn clean package
```

The compiled extension JAR will be generated at:
```
target/zmatrix-2.0.0.jar
```

See [BUILD.md](BUILD.md) for additional build options.

### Installation in Burp Suite

1. Open Burp Suite and go to **Extensions** → **Installed**.
2. Remove or unload any older version of the extension first.
3. Click **Add**, set **Extension type** to **Java**, and select `target/zmatrix-2.0.0.jar`.
4. Confirm `ZMatrix - Loaded successfully with Montoya API` appears in the extension output, and the **ZMatrix** tab is visible.

---

## 📖 Usage Guide

### 1. Populate Container Sessions
1. Configure HadBrowser (`HM → Interception`) to use your Burp Proxy listener (e.g. `127.0.0.1:8080`) with **Burp Proxy Server** and **Inject Color** enabled.
2. Open your target in different HadBrowser color containers (e.g., `red` for Admin, `blue` for User) and authenticate so requests include a `Cookie` or `Authorization` header.
3. Verify in **Proxy → HTTP history** that requests show the highlight color and `[ZMatrix container=<color>]` in Notes.

> **Note:** A container session is cached only after at least one request for that origin includes a non-empty `Authorization` or `Cookie` header. Sessions are stored in memory and cleared when the extension is reloaded.

### 2. Swap Credentials (`Select Auth`)
1. Open a request in **Repeater** (or another message editor).
2. Right-click → **Extensions** → **ZMatrix** → **Select Auth** → choose a container color.
3. ZMatrix updates the `Authorization` and/or `Cookie` headers, highlight color, and `[ZMatrix container=<color>]` note.

### 3. Generate an Auth Matrix
1. Select a request in **Proxy History** or **Repeater**.
2. Right-click → **Extensions** → **ZMatrix** → **Generate Auth Matrix**.
3. Open the **ZMatrix** tab to compare status codes, response lengths, similarity percentages, and full request/response pairs across all cached roles to spot IDORs or broken access controls.

---

## 🧪 Verification

Run the standalone Montoya contract test suite (compiles, runs `BridgeTest`, and packages `target/zmatrix-2.0.0.jar`):

```powershell
.\verify-bridge.ps1
```

---

## 🛡️ Disclaimer

This software is provided for **educational and authorized security testing** purposes only. Always obtain explicit written permission before testing any target.

## Application

1. https://addons.mozilla.org/en-US/firefox/addon/zmtrix/ Firefox extensions
2. HadBrowser Private Coming Soon
