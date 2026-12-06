# Asumsi, Batasan, dan Pengembangan

- ScamGuard mencocokkan bahasa regular melalui DFA buatan sendiri. Tidak ada pemahaman semantik, niat, negasi, maupun reputasi pengirim/URL. Skor tidak menunjukkan probabilitas dan tidak memastikan penipuan.
- Enam kategori adalah aturan awal. Penyamaran kerabat, APK, manipulasi karakter, ejaan tidak baku, bahasa lain, dan kosakata baru dapat lolos. Transaksi sah atau edukasi keamanan bisa memicu false positive.
- Lowercase memakai pemetaan satu UTF-16 char; Unicode supplementary pada Regex, full case folding dengan ekspansi, dan normalisasi Unicode NFC/NFKC belum didukung. Indeks GUI/substring tetap UTF-16 [awal,akhir).
- Pola spasi bersifat literal. Pesan menggabungkan whitespace menjadi satu spasi; masukkan aturan dengan spasi tunggal. Wildcard, character class, rentang jumlah, anchor, lookaround, backreference, dan quantifier lazy/possessive ditolak. Regex yang menerima string kosong dilarang pada pemindai.
- Kategori unik diidentifikasi melalui ID, bukan makna frasa. Pengguna dapat membuat kategori berbeda yang maknanya tumpang tindih; keduanya akan menambah bobot. Atur kategori dengan hati-hati dan evaluasi ulang setelah perubahan.
- Batas aman: pesan/simulasi 10000 karakter, Regex 400, NFA 1000 state, DFA 512 state, 32 kategori, cache 64, 2 juta langkah per analisis, 2000 match per kategori, 200000 entri state trace NFA, 1000 riwayat. Melebihi batas menghasilkan error, bukan hasil parsial yang dianggap lengkap.
- GraphLayout memakai grid berkelok. Graf besar dapat memiliki edge saling melintas; zoom/pan/scroll dan tabel membantu pemeriksaan. Fit to View menyesuaikan lebar; tinggi graf besar tetap diakses lewat scroll. Tidak ada minimisasi DFA, agar subset asli mudah dijelaskan.
- Riwayat hanya metadata secara default; isi pesan yang pernah diizinkan tetap berupa teks biasa lokal. Tidak ada enkripsi atau login. Lindungi akun pengguna dan berhati-hati saat membagikan CSV. Ekspor menetralkan awalan formula spreadsheet dengan apostrof.
- Dashboard merupakan ringkasan **riwayat tersimpan**, bukan penghitung seumur hidup. Hapus riwayat mengurangi statistik. Bila penyimpanan gagal, hasil analisis tetap tampil tetapi tidak menambah statistik riwayat.
- JSON invalid tidak ditimpa. Aplikasi memperingatkan pengguna, memakai default/riwayat kosong sebagai fallback, dan memblokir penulisan file terkait sampai file diperbaiki/dipindahkan lalu aplikasi dimulai ulang. File rusak tidak dihapus diam-diam.
- Package Maven menghasilkan JAR biasa dengan dependency eksternal. Belum ada installer native, runtime jpackage, atau pengujian lintas OS. Build awal dan pengunduhan dependency memerlukan internet; pemrosesan pesan tidak.
- Dataset sintetis 40 kasus bukan sampel representatif. Tidak ada klaim akurasi lapangan; label kontekstual diasumsikan benar untuk demonstrasi, belum ditinjau oleh anotator independen.

Saran pengembangan: dataset lapangan berizin dan dianonimkan, anotasi independen, evaluasi held-out, aturan konteks terbatas yang tetap formal, dukungan Unicode code point, serta layout graf berdasarkan struktur. Pertahankan mesin automata manual dan audit FP/FN setiap menambah aturan.
