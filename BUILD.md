# Cara Build ZMatrix Burp Extension

## Prasyarat

1. **Java JDK 11 atau lebih tinggi**
   - Download dari: https://adoptium.net/
   - Pastikan `JAVA_HOME` sudah di-set

2. **Apache Maven**
   - Download dari: https://maven.apache.org/
   - Pastikan `mvn` ada di `PATH`

## Cara Build

### Menggunakan Maven

```powershell
# Clean dan Build extension
mvn clean package

# Hanya compile
mvn compile

# Clean build directory
mvn clean
```

### Output

Setelah build berhasil, file JAR akan ada di:
```
target/zmatrix-2.0.0.jar
```

## Struktur Proyek

```
burp/
├── src/
│   ├── main/java/burp/
│   │   ├── BurpExtender.java               # Entry point Montoya API
│   │   ├── ZMatrixHttpHandler.java         # Proxy & Repeater/Intruder handler
│   │   ├── ZMatrixContextMenuProvider.java # Menu Select Auth & Generate Auth Matrix
│   │   ├── ZMatrixTab.java                 # UI tab ZMatrix
│   │   ├── SessionManager.java             # Cache sesi per origin & warna
│   │   └── ColorDotIcon.java               # Swatch warna container
│   └── test/java/burp/
│       └── BridgeTest.java                 # Tes kontrak standalone
├── pom.xml                                 # File konfigurasi Maven
├── verify-bridge.ps1                       # Script kompilasi & tes kontrak
└── target/                                 # Direktori build (auto-generated)
```

## Instalasi di Burp Suite

1. Buka Burp Suite
2. Pergi ke tab **Extensions** (di Burp v2022+) atau **Extender** → **Extensions**
3. Hapus/nonaktifkan versi lama jika ada, lalu klik **Add**
4. Pilih file `target/zmatrix-2.0.0.jar`
5. Ekstensi akan ter-load dan menampilkan `ZMatrix - Loaded successfully with Montoya API` di output

Integrasi HadBrowser dan pengujian standalone: lihat [HADBROWSER.md](HADBROWSER.md).
