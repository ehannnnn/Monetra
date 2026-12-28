# Monetra 💰📱

## 📝 Deskripsi & Definisi Aplikasi
**Monetra** adalah aplikasi pencatatan dan pengelolaan keuangan pribadi berbasis Android yang dirancang dengan antarmuka modern, interaktif, dan intuitif. Monetra memanfaatkan kecerdasan buatan (**(Google Gemini API dan Groq API)**) serta **Rule-Based Parser** (Regex) untuk memungkinkan pengguna mencatat transaksi keuangan (pemasukan dan pengeluaran) secara instan dan natural hanya melalui percakapan teks (*chat*) atau suara (*voice input*). 

Dengan Monetra, pengguna dapat memantau kesehatan finansial mereka melalui ringkasan saldo, grafik statistik interaktif, manajemen kategori fleksibel (bawaan maupun kustom), serta fitur keamanan biometrik.

---

## ✨ Fitur Utama
1. **Pencatatan Transaksi Pintar (AI & Natural Language Processing)**
  - Ekstraksi otomatis nominal, kategori, dan tanggal dari kalimat sehari-hari (contoh: *"nasi padang 20rb"*, *"tadi beli bensin 30 ribu"*).
  - Mendukung input suara (*Voice Input*) dengan transkripsi otomatis ke dalam chat transaksi.
  - Multi-provider AI: Menggunakan Google Gemini API dan Groq API dengan mekanisme fallback antarpenyedia AI. Jika layanan AI tidak tersedia atau gagal memproses permintaan, aplikasi dapat menggunakan Rule-Based Parser sebagai alternatif pemrosesan lokal.
2. **Manajemen Kategori Kustom & Bawaan**
  - Menyediakan kategori bawaan (*pre-built*) untuk pengeluaran dan pemasukan.
  - Memungkinkan pengguna membuat kategori kustom baru lengkap dengan pilihan ikon dan warna aksen yang otomatis terintegrasi langsung ke sistem chat transaksi dan parser AI/Regex.
3. **Dashboard & Statistik Keuangan**
  - Menampilkan ringkasan total saldo, pemasukan, dan pengeluaran secara real-time.
  - Grafik interaktif (*Bar Chart*, *Donut Chart*, *Weekly Bar Chart*) untuk menganalisis tren pengeluaran dan kategori tertinggi.
4. **Riwayat & Laporan Transaksi**
  - Daftar riwayat transaksi lengkap dengan filter tanggal dan kategori, serta opsi pencarian dan penghapusan transaksi.
5. **Keamanan & Autentikasi**
  - Perlindungan data pribadi dan akses aplikasi menggunakan PIN serta autentikasi biometrik (*Fingerprint / Face Unlock* via AndroidX Biometric).
6. **Notifikasi & Pengingat Keuangan**
  - Sistem notifikasi dalam aplikasi untuk mencatat riwayat aktivitas dan konfirmasi penyimpanan transaksi.
7. **Backup & Restore Data**
  - Memungkinkan pengguna mengekspor data transaksi dan kategori kustom ke dalam file backup berformat JSON.
  - Menyimpan file backup melalui Android Storage Access Framework sehingga pengguna dapat menentukan lokasi penyimpanan.
  - Mendukung pemulihan data (*Import*) dari file backup Monetra.
  - Menyediakan dua mode pemulihan data:
    - **Merge**: Menggabungkan data dari backup dengan data yang sudah ada tanpa menghapus transaksi lama.
    - **Replace**: Menghapus transaksi dan kategori kustom yang ada, kemudian menggantinya dengan data dari backup. Kategori bawaan Monetra tetap dipertahankan.
  - Melakukan validasi identitas aplikasi, versi backup, serta struktur dan isi data sebelum proses pemulihan.

---

## 📸 Tampilan Aplikasi

| Beranda | Pencatatan Transaksi | Statistik | Profil |
| :---: | :---: | :---: | :---: |
| <img src="Screenshot/Beranda.png" alt="Beranda" width="200"/> | <img src="Screenshot/Pencatatan%20Transaksi.jpeg" alt="Pencatatan Transaksi" width="200"/> | <img src="Screenshot/Statistik.png" alt="Statistik" width="200"/> | <img src="Screenshot/Profil.jpeg" alt="Profil" width="200"/> |

---

## 🛠️ Tech Stack
- **Bahasa Pemrograman**: Kotlin
- **UI Framework & Design**: 
  - Android Views (XML layouts, ConstraintLayout, Material Design Components)
  - Custom Views (`DashboardBarChartView`, `DonutChartView`, `WeeklyBarChartView`, `VoiceVisualizer`)
  - Typography: Plus Jakarta Sans & Space Grotesk
- **Arsitektur & Pola Desain**: Repository Pattern, Layered Architecture
- **Database & Penyimpanan Lokal**: 
  - Room Database (`Room`, `Room KTX`, `KSP` for SQLite ORM)
  - SharedPreferences (untuk sesi pengguna, pengaturan AI, dan penyimpanan kategori kustom)
- **AI & NLP**:
    - Google Gemini API (HTTP client dengan JSON response parsing).
    - Groq API (HTTP client dengan JSON response parsing).
    - Rule-Based Parser (Regex dan Keyword Matching).
- **Keamanan**: AndroidX Biometric Library (`androidx.biometric`)
- **Build System**: Gradle with Kotlin DSL (`build.gradle.kts`), Android Gradle Plugin (AGP)
- **Backup & Data Serialization**:
  - Gson (JSON serialization dan deserialization).
  - Android Storage Access Framework (SAF) melalui `CreateDocument` dan `OpenDocument` untuk menyimpan dan memilih file backup.
  - Kotlin Coroutines untuk menjalankan proses backup dan restore secara asynchronous.

---

## 🏛️ Arsitektur Aplikasi
Monetra menggunakan **Layered Architecture (Arsitektur Berlapis)** dengan pemisahan tanggung jawab yang jelas:

```mermaid
graph TD
    UI[UI Layer: Activities & Fragments] --> Interactor[AI & Interpreter Layer: TransactionInterpreter]
    Interactor --> Parser[RuleBasedParser & GeminiClient]
    UI --> Repo[Data Layer: Repositories]
    Parser --> Repo
    Repo --> DB[(Room Database & SharedPreferences)]
```

1. **UI Layer (Presentation)**:
  - Terdiri dari `Activity` dan `Fragment` (`MainActivity`, `ChatFragment`, `DashboardFragment`, `StatistikFragment`, `RiwayatActivity`, `CategoryActivity`, `VoiceActivity`, `TransactionConfirmationSheet`, dll.) yang menangani interaksi pengguna dan pembaruan UI.
2. **AI & Interpreter Layer**:
  - `TransactionInterpreter`: Mengkoordinasikan pemrosesan teks input pengguna.
  - `GeminiClient`: Mengirimkan *prompt* ke Google Gemini API untuk ekstraksi data berbasis AI.
  - `RuleBasedParser`: Melakukan ekstraksi nominal, tanggal, dan deteksi kategori berbasis aturan (Regex & Keyword Matching), termasuk mendeteksi kategori kustom buatan pengguna.
3. **Data / Repository Layer**:
  - Berisi `TransactionRepository`, `AccountRepository`, `NotificationRepository`, serta DAO (`TransactionDao`, dll.) yang menjembatani akses ke **Room Database** dan SharedPreferences.

---

## 📂 Struktur Proyek
Struktur direktori utama proyek di dalam `app/src/main/java/app/project/monetra/`:

```text
app/src/main/java/app/project/monetra/
├── ai/
│   ├── GeminiClient.kt              # Klien API Google Gemini untuk ekstraksi transaksi AI
│   ├── GroqClient.kt                # Klien API Groq
│   ├── RuleBasedParser.kt           # Parser berbasis aturan & regex untuk ekstraksi teks
│   ├── TransactionDraft.kt          # Model data draf hasil ekstraksi teks/suara
│   └── TransactionInterpreter.kt    # Koordinator pemrosesan teks (AI + Rule-Based)
├── data/
│   ├── AccountDatabase.kt           # Room Database untuk akun/pengguna
│   ├── AccountRepository.kt         # Repository data akun
│   ├── BackupCategoryMapper.kt      # Mapping ikon dan warna kategori untuk format backup
│   ├── BackupExportManager.kt       # Pengelola proses ekspor data backup
│   ├── BackupImportManager.kt       # Pengelola validasi dan pemulihan data backup
│   ├── BackupJsonManager.kt         # Serialisasi dan deserialisasi JSON
│   ├── BackupMapper.kt              # Mapping transaksi ke dan dari format backup
│   ├── BackupModels.kt              # Model data backup
│   ├── BackupRepository.kt          # Pengambilan data transaksi dan kategori kustom
│   ├── CategoryCatalog.kt           # Katalog kategori default & kustom (SharedPreferences)
│   ├── FormatUtils.kt               # Utilitas formatting Rupiah & tanggal
│   ├── MonetraDatabase.kt           # Room Database utama transaksi
│   ├── NotificationDao.kt           # Data Access Object untuk notifikasi
│   ├── NotificationEntity.kt        # Entitas tabel notifikasi
│   ├── NotificationRepository.kt    # Repository notifikasi
│   ├── PinHasher.kt                 # Utilitas hashing PIN keamanan
│   ├── SessionManager.kt            # Manajemen sesi & preferensi AI
│   ├── TransactionDao.kt            # Data Access Object untuk transaksi
│   ├── TransactionEntity.kt         # Entitas tabel transaksi keuangan
│   ├── TransactionRepository.kt     # Repository transaksi
│   ├── UserDao.kt                   # Data Access Object untuk user
│   └── UserEntity.kt                # Entitas tabel user
├── CategoryActivity.kt              # Aktivitas manajemen kategori & kategori kustom
├── ChatFragment.kt                  # Fragment utama pencatatan transaksi via chat/AI
├── DashboardBarChartView.kt         # Custom View grafik bar dashboard
├── DashboardFragment.kt             # Fragment beranda/dashboard keuangan
├── DonutChartView.kt                # Custom View grafik donut persentase kategori
├── LoginActivity.kt                 # Aktivitas login & autentikasi biometrik/PIN
├── MainActivity.kt                  # Aktivitas utama wadah navigasi bottom bar
├── NotificationAdapter.kt           # Adapter RecyclerView notifikasi
├── NotificationDialog.kt            # Dialog daftar notifikasi
├── ProfileFragment.kt               # Fragment profil & pengaturan akun/AI
├── RegistrasiActivity.kt            # Aktivitas pendaftaran akun baru
├── RiwayatActivity.kt               # Aktivitas daftar riwayat seluruh transaksi
├── StatistikFragment.kt             # Fragment analisis & statistik keuangan
├── TransactionAdapter.kt            # Adapter RecyclerView transaksi
├── TransactionConfirmationSheet.kt  # BottomSheet konfirmasi draf transaksi sebelum disimpan
├── VoiceActivity.kt                 # Aktivitas perekaman suara untuk pencatatan audio
├── VoiceVisualizer.kt               # Custom View visualizer gelombang suara
└── WeeklyBarChartView.kt            # Custom View grafik mingguan
```

---

## 🔒 Data Deletion Policy / Kebijakan Penghapusan Data

Monetra is a local-first personal finance application. Financial records, account profiles, and custom categories are primarily stored locally on your device using Room Database and SharedPreferences.

When AI-powered transaction processing is enabled, transaction input text may be sent to third-party AI providers, such as Google Gemini or Groq, to extract transaction information. Data processing by these providers is subject to their respective privacy policies and terms of service.

Monetra does not operate its own external server to store users' financial records.

**How to delete your data:**

- **In-App Deletion**: You can delete your locally stored financial data and reset your account through Profile -> Hapus Semua Data (Delete All Data).
- **Device Settings**: You can also delete local application data through Android Settings -> Apps -> Monetra -> Storage -> Clear Data, or by uninstalling the application.
- **Backup Files**: JSON backup files previously exported by users are not automatically deleted when application data is cleared. These files must be deleted manually from their storage location.
- **Privacy Inquiries**: For privacy or data-related inquiries, please open an issue or contact us through our GitHub repository.
