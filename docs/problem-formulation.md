# Tahap 1 — Perumusan Masalah

Judul: Pengembangan Aplikasi Deteksi Pola Pesan Mencurigakan Menggunakan Regular Expression dan Finite Automata.

Pengguna sasaran adalah penerima pesan WhatsApp, SMS, email, dan media sosial yang membutuhkan penjelasan awal sebelum mengambil tindakan. Masalah dibatasi pada indikasi frasa yang sudah didefinisikan, bukan pembuktian penipuan atau identifikasi pelaku.

Tujuan fungsional: menerima pesan, menormalkan tanpa kehilangan posisi asli, menemukan substring memakai DFA, menghitung risiko per kategori unik, memberikan penjelasan dan rekomendasi, memvisualisasikan NFA/DFA beserta jejak aktual, serta mengukur hasil pada ground truth kontekstual.

Tujuan akademis: mendemonstrasikan tokenisasi, precedence, Shunting Yard, Thompson Construction, ε-closure, move, subset construction, total transition function, dead state, dan simulasi karakter demi karakter yang diprogram sendiri.

Finite automata dipilih karena seluruh aturan dinyatakan dengan operator bahasa regular. ε-NFA memudahkan komposisi fragmen dari Regex, sedangkan DFA memberikan satu transisi pasti per simbol dan state. Pemetaan subset menunjukkan keterkaitan kedua model secara langsung. Regex hanya deskripsi masukan; pencocokan dilakukan oleh fungsi transisi buatan sendiri.

Asumsi: pesan berbahasa Indonesia dapat diwakili oleh frasa aturan; perbedaan kapital/whitespace tidak bermakna bagi indikator; batas kata diperlukan agar “segeralah” tidak sama dengan “segera”. Label dataset ditentukan dari konteks pesan, termasuk transaksi sah dan edukasi keamanan.

Batasan: tanpa AI, ML, API eksternal, database eksternal, login, analisis semantik, atau klaim kepastian penipuan. Pesan diproses lokal. Metadata riwayat digunakan untuk statistik; isi pesan hanya disimpan dengan izin per analisis. Tidak ada identitas anggota atau sumber akademis yang direkayasa.

Ukuran keberhasilan: algoritma dapat diuji tanpa GUI; NFA dan DFA konsisten pada kumpulan input; posisi highlight benar; lima halaman memiliki tindakan nyata; minimal 40 data klasifikasi tersedia; FP/FN dan metrik dilaporkan apa adanya. Tidak ditetapkan target akurasi 100% pada model leksikal yang terbatas ini.
