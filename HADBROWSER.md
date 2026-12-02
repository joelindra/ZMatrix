# HadBrowser → Burp Suite → ZMatrix

## Penggunaan

1. Muat `target/zmatrix-2.0.0.jar` melalui Burp → Extensions → Add → Java. Hapus/nonaktifkan versi ZMatrix/ZeroX lama sebelum memuat penggantinya.
2. Aktifkan listener Burp, misalnya `127.0.0.1:8080`.
3. Pada HadBrowser → HM → Interception, gunakan host/port yang sama, aktifkan **Burp Proxy Server** dan **Inject Color**. Dengan **Proxy only Container** aktif, tab biasa tetap direct.
4. Klik warna container lalu buka website dari tab tersebut. Proxy history menampilkan highlight dan Notes seperti `[ZMatrix container=purple]`.
5. Untuk HTTPS, pasang CA Burp pada lingkungan pengujian melalui alur sertifikat HadBrowser/Burp. Implementasi tidak melewati validasi sertifikat.
6. Kirim request ke Repeater/Intruder dengan Notes tetap disertakan. Auto-Pilot memilih sesi dari identitas container dalam Notes dan origin request. Mengganti highlight secara manual saja tidak memilih sesi, karena beberapa container berbagi highlight native Burp.

## Identitas dan sesi

Semua 14 warna HadBrowser memiliki kunci sesi berbeda. Origin mencakup scheme, host, dan port; token tidak dipilih dari origin berbeda. Select Auth dan tab ZMatrix menampilkan nama serta swatch warna asli HadBrowser. `pink` dari integrasi lama tetap diterima sebagai identitas tersendiri.

| Container | Highlight native Burp |
|---|---|
| red | Red |
| orange, amber | Orange |
| yellow | Yellow |
| green, mint | Green |
| cyan, teal | Cyan |
| blue, navy, indigo | Blue |
| purple, magenta | Magenta |
| coral, pink | Pink |

Highlight adalah petunjuk visual; Notes menyimpan identitas tepat. Purple dan magenta tidak berbagi token meskipun highlight native sama.

HadBrowser menambahkan `x-zerox-color` melalui WebResourceRequested sebelum navigasi pertama, hanya pada tab container yang memakai proxy dan saat Inject Color aktif. Fetch/XHR tidak dibungkus atau diubah oleh JavaScript. ZMatrix membaca penanda, menyimpan identitas dalam Notes (`[ZMatrix container=<color>]`), dan menghapus ketiga header metadata (`x-zerox-color`, `x-container-color`, `x-hadbrowser-color`) sebelum forwarding. Plugin harus aktif agar metadata tidak diteruskan ke server tujuan.

Sesi menyimpan nilai Authorization/Cookie terakhir yang terlihat pada request, di memori selama extension aktif. Request gambar tanpa Authorization tidak menghapus token API. Nilai header kosong menghapus credential tersebut; logout tanpa header kosong tidak otomatis mengosongkan cache. Reload extension untuk menghapus seluruh cache. Auto-Pilot memperbarui jenis credential yang sudah ada pada request; Select Auth/Matrix memasang credential sesi pilihan. Baseline Matrix menghapus Authorization dan Cookie.

Profil browser dipisah berdasarkan warna dan routing proxy. Berpindah direct/proxy atau endpoint memakai profil terpisah sehingga login mungkin perlu dilakukan kembali. Pergantian routing memuat ulang tab terdampak, termasuk tab latar belakang.

## Validasi

- `cargo test --workspace`: 8 tes lulus.
- `node tools/check-burp-bridge.mjs <path-had-app.exe>` dari repo HadBrowser: pengujian browser nyata melalui proxy HTTP lokal, navigasi/fetch/XHR/gambar/iframe, cookie terisolasi, Inject Color off, pergantian port pada tab latar belakang, dan direct tanpa metadata.
- `src/test/java/burp/BridgeTest.java`: kontrak Montoya memakai mock untuk 14 warna, anotasi, penghapusan metadata, pemisahan origin, dan pemilihan sesi Repeater.
- Belum diuji langsung pada instalasi Burp Suite pengguna atau koneksi HTTPS melalui CA Burp.

Build Maven standar: `mvn package`. Tes kontrak standalone dapat dijalankan memakai `verify-bridge.ps1 -ApiJar <montoya-api-2023.12.1.jar> -JavaBin <folder-bin-JDK>`; script juga menghasilkan JAR.

Referensi API: [WebView2 WebResourceRequested](https://learn.microsoft.com/en-us/microsoft-edge/webview2/how-to/webresourcerequested), [Montoya Annotations](https://portswigger.github.io/burp-extensions-montoya-api/javadoc/burp/api/montoya/core/Annotations.html).
