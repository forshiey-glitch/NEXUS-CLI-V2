# NEXUS-CLI — Network Security Notes

## Modul yang sudah ada sebelum perubahan

Folder `app/src/main/java/nexusnet/` telah berisi modul Wi-Fi (`NexusNetCommand`,
`WifiScanner`, `WifiLiveScanner`, `WifiConnector`), penjaga prasyarat (`LabGuard`),
pencatatan (`LabLogger`), dan penyimpanan riwayat menggunakan Room.

Modul Wi-Fi tersebut dipertahankan. Tidak ada file lama yang ditimpa.

## Modul baru: NEXUS-DIAG

File implementasi:
`app/src/main/java/nexusnet/NexusDiagCommand.kt`

Integrasi terminal:
`app/src/main/java/com/nexus/cli/ShellEngine.kt`

Perintah:
- `nexus-diag interfaces`
- `nexus-diag dns <hostname>`
- `nexus-diag ping <host>`
- `nexus-diag tcp <host> <port>`
- `nexus-diag help`

### Fungsi dan batasan

- `interfaces`: membaca interface aktif dan alamat IP lokal melalui Java Networking API.
- `dns`: melakukan resolusi nama host dengan `InetAddress`.
- `ping`: satu percobaan `InetAddress.isReachable`; ini bukan implementasi ICMP murni dan
  dapat memberi hasil negatif ketika firewall atau Android membatasi probe.
- `tcp`: mencoba satu koneksi TCP ke host dan port yang ditentukan, dengan timeout 1,5 detik.
- Tidak ada pemindaian subnet/rentang alamat, pemindaian port massal, pengambilan kredensial,
  cracking Wi-Fi, brute force, atau eksploitasi.

Gunakan hanya untuk perangkat/jaringan yang dimiliki atau yang secara eksplisit memberi izin.
Port yang menerima koneksi tidak otomatis berarti terdapat kerentanan.

## Lokasi perubahan

| Path | Status |
|---|---|
| `app/src/main/java/nexusnet/NexusDiagCommand.kt` | File baru |
| `app/src/main/java/com/nexus/cli/ShellEngine.kt` | Diubah untuk mendaftarkan `nexus-diag` |
| `README.md` | Ditambahkan dokumentasi perintah |
| `docs/NETWORK_SECURITY.md` | File dokumentasi baru |

Tidak ada dependensi Gradle baru dan tidak ada perubahan pada `AndroidManifest.xml`.


## NEXUS-SEC

`NEXUS-SEC` menambahkan pemeriksaan defensif yang tidak mengubah konfigurasi target:

| Perintah | Kegunaan | Batasan |
|---|---|---|
| `nexus-sec headers <url>` | Memeriksa enam header keamanan HTTP umum | Indikator konfigurasi; tidak membuktikan ada/tidaknya seluruh kerentanan |
| `nexus-sec tls <host> [port]` | Memeriksa negosiasi TLS dan sertifikat peer | Satu host dan satu port per eksekusi |
| `nexus-sec sha256 <teks>` | Menghasilkan digest SHA-256 | Meng-hash teks argumen, bukan file |
| `nexus-sec subnet <IPv4>/<prefix>` | Menghitung informasi subnet secara lokal | Tidak mengirim paket jaringan |

Contoh pada aset yang diizinkan:

```text
nexus-sec headers https://example.com
nexus-sec tls example.com 443
nexus-sec sha256 nexus-lab
nexus-sec subnet 192.168.1.10/24
```

Pemeriksaan header tidak mengaudit isi aplikasi, autentikasi, atau konfigurasi server di belakang proxy. Hasil TLS menampilkan parameter koneksi yang dinegosiasikan pada saat pemeriksaan. SHA-256 cocok untuk integritas/checksum, bukan untuk menyimpan password. Untuk password gunakan algoritma password hashing khusus seperti Argon2id, scrypt, atau bcrypt pada sistem yang sesuai.
