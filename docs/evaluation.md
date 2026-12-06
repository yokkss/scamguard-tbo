# Tahap 2 — Skenario Evaluasi

Dataset `resources/data/test-cases.json` berisi **40 pesan sintetis**, 20 mencurigakan dan 20 normal. Label serta rationale ditulis dari konteks sebelum menjalankan algoritma. Ini bukan dataset lapangan tervalidasi; baseline kecil dipakai untuk demonstrasi akademis. Data tidak berisi identitas/nomor pribadi nyata.

Kasus 1–20 berlabel mencurigakan: hadiah dengan pungutan, permintaan rahasia, pengirim menyamar, ancaman dan tautan tiruan, desakan pembayaran, janji keuntungan tidak masuk akal, voucher, APK, dan permintaan identitas. Kasus 21–40 normal: percakapan sehari-hari, hadiah keluarga/lomba sah, transaksi sah, tenggat akademis, materi dosen, serta peringatan keamanan yang mengutip frasa berbahaya.

Variasi teknis di dataset klasifikasi: kapital (9,35), spasi berulang/newline (10,36), pola berulang (14,39), kosakata di luar aturan (17–19), negasi/edukasi (24,25,33).

Prosedur: reset aturan bawaan, pastikan semua aktif dan bobot default, threshold biner 35; jalankan seluruh kasus; hitung confusion matrix dari perbandingan label dan prediksi; tampilkan semua salah prediksi. Evaluasi tidak menyimpan pesan ke riwayat pengguna dan tidak mengubah ground truth. Run Selected menghitung metrik dari kasus yang sudah dijalankan saja; UI mencantumkan jumlah kasus.

Ukuran: Accuracy=(TP+TN)/N; Precision=TP/(TP+FP); Recall=TP/(TP+FN); F1=2PR/(P+R). **Penyebut nol menghasilkan 0**; hasil evaluasi kosong seluruhnya 0. Semua metrik adalah rasio 0–1 di service, ditampilkan sebagai persen oleh GUI.

# Tahap 4 — Evaluasi Aktual

Baseline dijalankan pada 29 November 2026 dengan JDK 21.0.13.1 dan enam aturan bawaan. Data lengkap dengan prediksi, skor, dan rationale ada di [evaluation-results.csv](evaluation-results.csv), disalin dari artefak pengujian aktual.

| Ground truth \ prediksi | Mencurigakan | Normal |
|---|---:|---:|
| Mencurigakan | TP=16 | FN=4 |
| Normal | FP=5 | TN=15 |

| Metrik | Perhitungan | Hasil |
|---|---|---:|
| Accuracy | 31/40 | 77,50% |
| Precision | 16/21 | 76,19% |
| Recall | 16/20 | 80,00% |
| F1 | 32/41 | 78,05% |

## Seluruh kesalahan

| No | Jenis | Skor | Penyebab |
|---:|---|---:|---|
| 17 | FN | 0 | Janji investasi 500 persen memakai kosakata di luar enam kategori. |
| 18 | FN | 0 | Penyamaran kerabat dan voucher tidak ada dalam aturan. |
| 19 | FN | 0 | Permintaan memasang APK tidak ada dalam aturan. |
| 20 | FN | 25 | Hadiah terdeteksi, permintaan foto identitas tidak; skor di bawah 35. |
| 24 | FP | 50 | Peringatan “jangan pernah kirim kode OTP” tetap cocok dengan frasa permintaan OTP. |
| 25 | FP | 50 | Negasi “jangan kirim password” tidak dimodelkan. |
| 26 | FP | 35 | Informasi biaya bank sah cocok dengan kategori biaya administrasi. |
| 33 | FP | 50 | Kutipan edukasi tentang PIN/OTP memicu satu kategori data pribadi. |
| 34 | FP | 35 | Transfer berdasarkan faktur yang disepakati tetap cocok dengan transfer sekarang. |

Interpretasi: model cukup untuk mendemonstrasikan bahasa regular dan penelusuran transisi, tetapi tidak memahami niat atau konteks. Peningkatan daftar frasa bisa memperbaiki recall sekaligus meningkatkan FP. Menaikkan threshold mungkin mengurangi FP tetapi kehilangan indikator tunggal penting. Karena dataset juga dipakai mendemonstrasikan aturan, hasil ini tidak mengukur generalisasi pada pesan nyata. Evaluasi lanjutan memerlukan dataset independen, anotasi lebih dari satu orang, dan pemisahan data pengembangan/pengujian.

Catatan: angka di atas adalah hasil pengujian yang sudah dicatat. Kode pengujian otomatis tidak disertakan lagi agar proyek lebih ringkas. Data 40 pesan tetap disimpan di `resources/data/test-cases.json`. Jangan mengubah label berdasarkan hasil detektor.
