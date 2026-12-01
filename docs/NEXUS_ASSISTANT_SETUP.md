# NEXUS Assistant — Setup & Panduan

## Yang sudah ditambahkan pada source

1. **Push-to-talk**: tombol mikrofon memulai satu sesi pengenalan suara, lalu otomatis berhenti setelah hasil akhir/error. Tidak ada auto-start saat launcher dibuka.
2. **Bahasa pengenalan**: menggunakan `id-ID`.
3. **Perintah suara dasar**:
   - `next` / `lagu selanjutnya`
   - `previous` / `lagu sebelumnya`
   - `play` / `putar musik`
   - `pause` / `jeda musik`
   - `clear` / `bersihkan layar`
   - `time` / `jam berapa`
   - `date` / `tanggal`
   - `help` / `bantuan`
   - `apps` / `aplikasi`
   - `weather` / `cuaca`
4. **Robot state**: ditambahkan `EXECUTING` dan `SINGING`.
5. **Audio level**: nilai RMS dari SpeechRecognizer diteruskan ke robot; amplitudo acak yang sebelumnya dipakai sebagai simulasi dihapus.
6. **TTS**: jawaban yang masuk ke state `SPEAKING` dibacakan oleh Android TextToSpeech dengan bahasa Indonesia jika tersedia. Callback rentang kata menggerakkan mulut secara perkiraan.
7. **Local memory**: database Room terpisah `nexus_assistant_memory.db`, agar tidak bercampur dengan database Nexus-Net.
8. **Cloud memory sync**: sinkronisasi dua arah Room ↔ Firestore melalui Firebase Auth + WorkManager. Cloud sync tidak aktif sampai konfigurasi Firebase tersedia dan pengguna login.
9. **Privasi akun**: memori cloud ditandai dengan UID pemilik. Memori lokal tanpa akun tidak otomatis diunggah. Pengaitan memori lokal ke akun harus dilakukan secara eksplisit melalui `attachDeviceMemoriesToCurrentAccount()`.

## Bagian yang belum diimplementasikan

Ini adalah fondasi Assistant, bukan versi robot/AI lengkap. Belum ada model AI lokal, integrasi AI cloud, atau antarmuka chat. Aset karakter 2D baru dan rekaman suara karakter belum disediakan; robot Canvas yang ada dipertahankan dan diperluas dengan state baru. TTS sudah aktif, tetapi callback rentang kata hanya memberi lipsync perkiraan, bukan fonem linguistik presisi. `LipSyncEngine` adalah mapper dasar. Audio RMS yang sekarang terhubung berasal dari SpeechRecognizer saat pengguna berbicara, bukan dari musik eksternal.

## 1. Persiapan Firebase gratis

1. Buka Firebase Console dan buat project baru.
2. Tambahkan aplikasi Android dengan package name **`com.nexus.cli`**.
3. Buka Project settings → General → Your apps.
4. Salin nilai berikut dari konfigurasi aplikasi Firebase:
   - Web API Key
   - App ID (format `1:...:android:...`)
   - Project ID
   - Project number / Sender ID
5. Di Authentication → Sign-in method, aktifkan **Email/Password**.
6. Di Firestore Database, buat database.
7. Buka tab Rules dan tempel isi `docs/FIRESTORE_RULES.md`, lalu Publish.
8. Tetap gunakan paket Spark selama penggunaan masih dalam kuota gratis. Jangan menghubungkan billing account jika memang tidak ingin mengaktifkan penagihan.

Firestore Spark memiliki kuota gratis yang terbatas. Kuota yang dipublikasikan Firebase mencakup 1 GiB penyimpanan, 50.000 pembacaan dokumen/hari, 20.000 penulisan dokumen/hari, 20.000 penghapusan dokumen/hari, dan 10 GiB transfer keluar/bulan. Kuota Firestore direset setiap hari sekitar tengah malam waktu Pasifik; paket Spark juga membatasi penggunaan produk yang memiliki kuota gratis. Jika batas terlampaui, layanan dapat berhenti sampai kuota tersedia lagi. Periksa halaman harga Firebase terbaru sebelum rilis.

## 2. Konfigurasi Android Studio

Buka file `local.properties` pada root proyek. Jangan mengunggah file ini ke Git. Tambahkan baris berikut menggunakan nilai dari Firebase Console:

```properties
NEXUS_FIREBASE_API_KEY=ISI_WEB_API_KEY
NEXUS_FIREBASE_APP_ID=ISI_FIREBASE_APP_ID
NEXUS_FIREBASE_PROJECT_ID=ISI_PROJECT_ID
NEXUS_FIREBASE_SENDER_ID=ISI_PROJECT_NUMBER
```

Jangan menaruh password pengguna atau private service-account key di APK. API key Firebase Android adalah identifier konfigurasi aplikasi, bukan pengganti Firestore Security Rules.

Lakukan **File → Sync Project with Gradle Files**. Firebase SDK dikonfigurasi manual melalui `FirebaseOptions`, jadi file `google-services.json` tidak wajib untuk implementasi ini.

## 3. Membuat akun cloud

Kelas `FirebaseAccountRepository` menyediakan fungsi suspend:

```kotlin
val accounts = FirebaseAccountRepository(applicationContext)

// Jalankan di lifecycleScope / coroutine:
accounts.register("email@example.com", "password-minimal-8-karakter")
// atau:
accounts.signIn("email@example.com", "password-minimal-8-karakter")

// Untuk logout:
accounts.signOut()
```

Aktifkan Email/Password di Firebase Authentication terlebih dahulu. Jangan menyimpan password di SharedPreferences, Room, log, atau file konfigurasi. Buat UI login/register sebelum mendistribusikan aplikasi ke pengguna lain.

## 4. Menyimpan memori

`AssistantMemoryRepository` menyediakan API lokal:

```kotlin
val memories = AssistantMemoryRepository(applicationContext)

lifecycleScope.launch {
    memories.remember(
        title = "Preferensi NEXUS",
        content = "Gunakan bahasa Indonesia untuk respons.",
        category = "preferences"
    )
}
```

Jika pengguna sudah login, item baru ditautkan ke UID akun dan WorkManager mengantrekan sinkronisasi dua arah. Data cloud milik akun yang sama dapat diunduh ke Room pada perangkat lain. Jika belum login atau Firebase belum dikonfigurasi, data tetap lokal.

Memori lokal yang dibuat sebelum login tidak otomatis diunggah. Jika pengguna memang ingin mengaitkannya dengan akun yang sedang login, panggil secara eksplisit:

```kotlin
lifecycleScope.launch {
    memories.attachDeviceMemoriesToCurrentAccount()
}
```

Penghapusan disinkronkan sebagai tombstone (`deletedAt`) agar perangkat lain menerima informasi penghapusan juga.

## 5. Menguji fitur

### Push-to-talk

1. Install dan buka NEXUS.
2. Tekan ikon mikrofon satu kali.
3. Berikan izin mikrofon jika diminta.
4. Ucapkan satu perintah, misalnya `jam berapa` atau `lagu selanjutnya`.
5. Pastikan ikon mikrofon kembali nonaktif setelah hasil akhir.
6. Tutup dan buka ulang launcher; mikrofon seharusnya tidak menyala otomatis.

Pengenalan suara Android dapat memerlukan layanan speech recognition dan paket bahasa pada perangkat. Ketersediaan pengenalan offline tergantung perangkat/layanan yang terpasang.

### Local memory

Simpan memori melalui API `remember()`, tutup aplikasi, lalu baca lagi melalui `getMemories()`. Data disimpan di Room terpisah dari Nexus-Net.

### Cloud sync

1. Lengkapi konfigurasi Firebase dan aktifkan Email/Password.
2. Buat akun / login.
3. Simpan memori baru.
4. Pastikan dokumen muncul di `users/{uid}/memories/{memoryId}`.
5. Login dengan akun yang sama di perangkat kedua; data cloud akan diambil ke Room.
6. Putuskan koneksi, simpan memori lain, lalu sambungkan kembali.
7. Pastikan worker mencoba sinkronisasi lagi.
8. Uji logout/login dengan akun lain dan pastikan dokumen tidak tercampur.

## 6. Jika build gagal

- Pastikan Android Studio menggunakan JDK 21.
- Pastikan Gradle wrapper dapat mengunduh Gradle 9.6.0.
- Jalankan `./gradlew :app:compileDebugKotlin` (Windows: `gradlew.bat :app:compileDebugKotlin`).
- Jika dependency WorkManager/Firebase tidak ditemukan, periksa akses ke Google Maven dan Maven Central.
- Jika Firebase tidak dikonfigurasi, source tetap dapat dikompilasi; cloud sync hanya akan menjadi no-op sampai empat nilai `NEXUS_FIREBASE_*` diisi.

## 7. Batasan teknis

- Push-to-talk sekarang memakai SpeechRecognizer Android. Perangkat bisa memakai layanan pengenalan online meskipun aplikasi tidak meminta cloud AI.
- Firebase Cloud Firestore adalah penyimpanan memori cloud, bukan mesin AI. Firebase Auth/Firestore tidak menyediakan model AI percakapan dalam implementasi ini.
- Firebase Spark bukan jaminan tanpa batas; kuota dan kebijakan dapat berubah.
- WorkManager menjalankan sinkronisasi saat syarat terpenuhi, tetapi Android dapat menundanya untuk optimasi baterai.
- MediaSession tidak menyediakan audio mentah dari semua aplikasi musik. Lipsync musik eksternal belum aktif.
- Login/register Firebase sudah disediakan sebagai repository Kotlin, tetapi layar login belum dibuat; perlu UI sebelum dipakai pengguna umum.
