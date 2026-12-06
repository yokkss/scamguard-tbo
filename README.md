# ScamGuard

**Periksa Sebelum Percaya.**

Aplikasi desktop untuk mendeteksi pola pesan mencurigakan menggunakan **Regular Expression** dan **Finite Automata**. Komputasinya berjalan dari Regex ke ε-NFA (Thompson Construction), lalu ke DFA (Subset Construction). Semua tahap itu diprogram sendiri, tanpa pustaka regex atau otomata untuk pencocokan, dan prosesnya bisa diamati langkah demi langkah.

Tugas Akhir Mata Kuliah **Teori Bahasa dan Otomata**. Program Studi Informatika, Fakultas Matematika dan Ilmu Pengetahuan Alam, Universitas Udayana, 2026.

## Kelompok 2

| NIM | Nama |
|---|---|
| 2508561141 | Solomon Waleleng |
| 2508561129 | Putu Bagas Prabawa |
| 2508561137 | I Made Arya Dananjaya |
| 2508561144 | Putu Suryanatha |

Dosen pengampu: Ir. I Komang Arya Ganda Wiguna, S.Kom., M.Cs.

---

## Masalah dan tujuan

Pesan berisi hadiah, permintaan kode OTP atau kata sandi, biaya di muka, dan ancaman pemblokiran akun sering mendorong penerima bertindak tanpa verifikasi. ScamGuard membantu memeriksa **indikasi leksikal** pada pesan, menjelaskan frasa yang ditemukan, dan memperlihatkan proses komputasinya.

Aplikasi tidak memastikan sebuah pesan merupakan penipuan. Skor yang dihasilkan adalah heuristik berbasis aturan, bukan probabilitas.

Model finite automata dipilih karena pola yang dibutuhkan membentuk bahasa reguler, fungsi transisinya dapat dijelaskan, dan hasilnya dapat direproduksi tanpa AI, ML, database eksternal, atau server.

## Tampilan aplikasi

| Dashboard | Message Scanner |
|---|---|
| ![Dashboard](docs/screenshots/dashboard.png) | ![Message Scanner](docs/screenshots/scanner.png) |

| Automata Visualizer: ε-NFA | Automata Visualizer: DFA |
|---|---|
| ![Epsilon-NFA](docs/screenshots/automata-nfa.png) | ![DFA](docs/screenshots/automata-dfa.png) |

| Pattern Library | Riwayat Analisis |
|---|---|
| ![Pattern Library](docs/screenshots/patterns.png) | ![Riwayat Analisis](docs/screenshots/history.png) |

## Fitur

1. **Dashboard**
   - Statistik dari riwayat tersimpan, jumlah kategori aktif, diagram distribusi tingkat risiko, dan aktivitas terakhir.
2. **Message Scanner**
   - Tempel pesan, lalu lihat skor 0–100, tingkat risiko, kontribusi tiap kategori, frasa yang disorot pada teks asli, rekomendasi, dan tabel posisi kecocokan.
   - Izin menyimpan isi pesan berlaku per analisis dan secara default tidak dicentang.
3. **Automata Visualizer**
   - Proses lengkap dapat diamati: tokenisasi, penyisipan concatenation eksplisit, postfix, langkah Thompson, diagram ε-NFA dan DFA, ε-closure, subset state, tabel transisi, serta trace simulasi.
   - Kontrol yang tersedia: Play, Pause, Next, Previous, Reset, kecepatan, zoom, fit, dan drag diagram.
4. **Pattern Library**
   - Tambah, edit, hapus, aktifkan, dan nonaktifkan aturan.
   - Uji pola dan pratinjau otomata.
   - Kembalikan enam aturan bawaan dan atur threshold risiko.
5. **Riwayat Analisis**
   - Filter berdasarkan tingkat risiko, lihat detail, hapus riwayat, dan ekspor ke CSV.

## Cara menjalankan

**Persyaratan:** **JDK 21** dan sistem operasi dengan GUI (Windows, macOS, atau Linux).

Maven dan JavaFX **tidak perlu dipasang**, karena Maven Wrapper akan mengunduh semua dependency secara otomatis saat build pertama. Build pertama memerlukan internet. Setelah itu, aplikasi memproses pesan secara lokal tanpa internet.

Dari direktori proyek, di PowerShell:

```powershell
.\mvnw.cmd clean javafx:run
```

Di Linux/macOS:

```bash
sh mvnw clean javafx:run
```

JDK 21 dapat diunduh dari <https://adoptium.net> (centang "Set JAVA_HOME" saat instalasi). JDK yang lebih baru juga dapat dipakai. Jika ada beberapa Java yang terpasang, arahkan `JAVA_HOME` ke JDK yang ingin dipakai:

```powershell
$env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-21.0.x-hotspot"
.\mvnw.cmd clean javafx:run
```

Jika Maven sudah terpasang dan memakai JDK 21, perintah `mvn clean javafx:run` juga dapat digunakan.

## Alur algoritma

```text
Regex ─► RegexTokenizer ─► RegexParser (sisip ·) ─► PostfixConverter (Shunting Yard)
      ─► ThompsonConstruction (ε-NFA) ─► SubsetConstruction (DFA total)

Pesan ─► TextNormalizer ─► PatternMatcher (simulasi DFA per awal kata) ─► RiskEngine (skor)
```

**Sintaks Regex yang didukung**
- Literal, concatenation, `|`, `*`, `+`, `?`, grouping `( )`, dan escape tanda baca seperti `\+` atau `\.`.
- Precedence: closure > concatenation > alternation.
- Spasi di dalam Regex diperlakukan sebagai literal.
- Sintaks yang ditolak: `.`, kelas `[]`, `\d` `\w` `\s`, `{m,n}`, anchor, lookaround, backreference, serta quantifier lazy/possessive.
- Aturan tidak boleh menerima string kosong.

**DFA**
- Setiap state DFA menyimpan subset state NFA pembentuknya.
- Himpunan kosong ∅ menjadi dead state, sehingga setiap simbol alfabet selalu memiliki tepat satu tujuan (DFA total). Simbol di luar alfabet membuat input ditolak.
- DFA sengaja tidak diminimisasi agar pemetaan antara state DFA dan subset NFA tetap terlihat.

**Pemindaian**
- DFA dijalankan dari setiap awal kata, berhenti saat masuk dead state, lalu kecocokan terpanjang yang berakhir di batas kata yang diambil.
- Posisi kecocokan dipetakan kembali ke teks asli dengan indeks UTF-16 `[start, end)`.

**Skor**
- Skor = `min(100, Σ bobot kategori unik yang terdeteksi)`.
- Tingkat risiko: tanpa indikator (0), rendah (1–34), sedang (35–69), tinggi (70–100).
- Pesan dinyatakan mencurigakan bila skor ≥ 35.

Contoh:

```text
Selamat! Anda memenangkan hadiah. Segera transfer biaya admin.
Hadiah +25; pembayaran +35; urgensi +15 = 75 (Risiko tinggi).
```

## Pola bawaan

| ID | Kategori | Bobot |
|---|---|---:|
| A | Penawaran hadiah | 25 |
| B | Permintaan pembayaran | 35 |
| C | Permintaan data pribadi | 50 |
| D | Tekanan waktu | 15 |
| E | Ajakan membuka tautan | 20 |
| F | Ancaman pemblokiran | 30 |

Regex lengkap setiap kategori ada di [`default-patterns.json`](resources/data/default-patterns.json) dan dapat diubah dari halaman Pattern Library.

## Hasil evaluasi

Evaluasi memakai 40 pesan sintetis (20 mencurigakan, 20 normal). Setiap pesan diberi label dan alasan **sebelum** algoritma dijalankan ([`test-cases.json`](resources/data/test-cases.json)). Pengujian memakai enam aturan bawaan dengan threshold 35.

| TP | TN | FP | FN | Accuracy | Precision | Recall | F1 |
|---:|---:|---:|---:|---:|---:|---:|---:|
| 16 | 15 | 5 | 4 | 77,50% | 76,19% | 80,00% | 78,05% |

- False positive: kasus 24, 25, 26, 33, 34.
- False negative: kasus 17, 18, 19, 20.

Analisis lengkap ada di [docs/evaluation.md](docs/evaluation.md), dan hasil per pesan ada di [docs/evaluation-results.csv](docs/evaluation-results.csv). Angka ini merupakan baseline pada dataset kecil, bukan klaim generalisasi. Angka tersebut adalah hasil pengujian yang sudah dicatat; kode pengujian otomatis tidak disertakan lagi agar proyek lebih ringkas.

## Struktur proyek

```text
├── pom.xml, mvnw, mvnw.cmd, .mvn/wrapper/
├── src/                kode program
│   ├── Main.java, ScamGuardApplication.java
│   ├── regex/          1–3. Tokenizer → Parser (sisip ·) → Postfix (Shunting Yard)
│   ├── automata/       4–5. Thompson (ε-NFA) → Subset Construction (DFA) + simulator
│   ├── detector/       6–7. Normalisasi teks → cari frasa dengan DFA → skor risiko
│   ├── model/          data: pola, hasil analisis, riwayat
│   ├── service/        kompilasi pola, analisis, riwayat
│   ├── storage/        baca/tulis JSON dan ekspor CSV
│   ├── controller/     satu controller per halaman GUI
│   └── visualization/  diagram state, panah, dan animasi simulasi
├── resources/          file tampilan dan data
│   ├── fxml/           shell dan lima halaman
│   ├── css/main.css
│   └── data/           enam pola bawaan dan 40 pesan uji
└── docs/               dokumentasi tahap tugas akhir dan tangkapan layar
```

**Membaca kode inti**
- Algoritma inti ada di tiga package: `regex`, `automata`, dan `detector`. Baca sesuai urutan nomor langkah; setiap kelas diberi komentar "LANGKAH n" di bagian atasnya.
- Package inti tidak mengimpor JavaFX, jadi terpisah dari tampilan.

**Arsitektur aplikasi**
- Polanya mengikuti MVC: model dan mesin inti terpisah dari JavaFX, service mengoordinasikan data dan komputasi, dan controller menghubungkan FXML dengan service.
- Analisis dan kompilasi pola berjalan di worker thread (JavaFX `Task`), sehingga antarmuka tetap responsif.

## Teknologi

- Java 21 (compiler release 21)
- JavaFX Controls/FXML 21.0.6
- JavaFX Maven Plugin 0.0.8
- Jackson 2.18.3
- Maven Wrapper (Maven 3.9.9)

Konfigurasinya nonmodular (tanpa `module-info.java`) dan launcher mengikuti [panduan Maven OpenJFX](https://openjfx.io/openjfx-docs/maven). Seluruh versi tercantum di `pom.xml`.

## Penyimpanan, privasi, dan batas

**Lokasi data**
- Data disimpan di `${user.home}/.scamguard/`, yaitu `patterns.json`, `risk-config.json`, dan `history.json`.
- Lokasi lain dapat dipilih dengan properti JVM `scamguard.dataDir`.

**Privasi**
- Pesan tidak dikirim ke server mana pun.
- Secara default hanya metadata yang disimpan (waktu, skor, tingkat risiko, dan kategori).
- Isi pesan hanya disimpan bila diizinkan, dan disimpan sebagai teks biasa.

**File rusak dan penulisan**
- File JSON yang rusak tidak ditimpa. Aplikasi memakai data cadangan dan memperingatkan pengguna.
- Penulisan JSON dan CSV memakai file sementara dan atomic move bila didukung.

| Batas | Nilai |
|---|---:|
| Pesan / input simulasi | 10000 karakter UTF-16 |
| Regex | 400 karakter UTF-16 |
| NFA / DFA | 1000 / 512 state |
| Kategori / cache | 32 / 64 |
| Langkah per analisis (seluruh kategori) | 2000000 |
| Kecocokan per kategori | 2000 |
| Entri state dalam trace NFA | 200000 |
| Riwayat | 1000 (penuh menghasilkan peringatan, tidak menghapus otomatis) |

**Kompleksitas**
- Pemindaian worst case O(k·n²), dengan batas global langkah.
- Subset construction worst case eksponensial, dibatasi jumlah state.

**Keterbatasan**
- Diagram dapat menjadi padat pada pola besar; tabel transisi tetap menjadi referensi lengkap.
- Lowercase dilakukan per karakter UTF-16, bukan full case folding Unicode.
- Aplikasi tidak menganalisis negasi, niat, reputasi URL, leetspeak, stemming, atau kosakata yang belum didaftarkan.

## Dokumentasi tugas akhir

- [Tahap 1: perumusan masalah](docs/problem-formulation.md)
- [Tahap 2 dan 4: skenario serta hasil evaluasi](docs/evaluation.md)
- [Tahap 3: definisi formal dan tabel transisi](docs/formal-model.md)
- [Pseudocode dan penjelasan implementasi](docs/algorithm-explanation.md)
- [Batasan dan saran pengembangan](docs/limitations.md)
- [Panduan demonstrasi](docs/demo-guide.md)

Pengembangan berikutnya dapat mencakup dataset independen, aturan yang menangani konteks tertentu, evaluasi Unicode, layout graf yang lebih rapi, dan distribusi aplikasi melalui jpackage. Setiap perubahan aturan harus diukur terhadap FP/FN, tidak hanya menaikkan akurasi pada dataset yang sama.
