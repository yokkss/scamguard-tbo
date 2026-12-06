# Tahap 3 — Algoritma dan Implementasi

## Parser Regex

Input: string Regex maksimal 400 karakter. Output: token dengan tipe/posisi, daftar infix dengan concatenation, dan postfix. Tokenizer membaca setiap karakter, menangani backslash, dan menolak sintaks yang tidak didukung. Parser melacak apakah operand sedang ditunggu dan stack kurung. Dua operand bersebelahan disisipkan CONCAT (`·`). Error menyebut posisi 1-based di Regex.

```text
untuk token infix tervalidasi:
  literal atau unary → output
  '(' → push operator
  ')' → pop sampai '(' lalu buang '('
  operator biner → pop operator dengan prioritas >= saat ini; push saat ini
pop sisa operator
```

Unary closure telah mengikuti operand dan dikeluarkan langsung. CONCAT berprioritas 2, OR 1. Deque digunakan sebagai stack tanpa kelas Stack lama. Input `(a|b)c+` menghasilkan postfix `'a' 'b' | 'c' + ·`.

## Thompson Construction

Input: postfix tervalidasi. Output: ε-NFA dan langkah konstruksi. Setiap fragmen mempunyai satu start/end.

```text
literal: buat s,t dan edge s—literal→t; push(s,t)
concat: pop kanan,kiri; edge akhir-kiri—ε→awal-kanan; push gabungan
OR: pop kanan,kiri; buat s,t; cabang ε dari s ke dua awal, dua akhir ke t
STAR: pop f; s—ε→f.start dan t; f.end—ε→f.start dan t
PLUS: STAR tanpa s—ε→t
OPTIONAL: STAR tanpa f.end—ε→f.start
```

State diberi ID saat dibuat. NFA tidak harus dimulai pada ID 0 jika operasi luar menambah start baru. Batas state diperiksa sebelum setiap penambahan.

## Epsilon closure dan move

Input closure: himpunan seed S. Output: semua state yang dapat dicapai hanya dengan ε, termasuk S. Map outgoing dibangun sekali per simulator sehingga tidak perlu memindai seluruh edge untuk setiap state.

```text
visited = salin S; pending = Deque(S)
selama pending tidak kosong:
  pop state
  untuk setiap edge epsilon keluar:
    jika tujuan baru: masukkan visited dan pending
return visited
```

`move(S,a)` menyatukan tujuan edge simbol a dari seluruh S. Set menghapus tujuan ganda. visited memastikan epsilon cycle berhenti. Simulasi NFA: aktif awal = closure(start), lalu aktif = closure(move(aktif,c)) tiap karakter. Menerima jika aktif akhir beririsan accepting. Trace menyimpan himpunan aktif tiap langkah.

## Subset Construction

Input: NFA. Output: DFA total dan pemetaan subset NFA.

```text
register closure({start}) sebagai q0, antrekan
selama antrean belum kosong:
  ambil subset S beserta nama state D
  jika S beririsan accepting NFA: tandai D accepting
  untuk a dalam alfabet:
    T = closure(move(S,a))
    bila T baru: beri ID berikutnya dan antrekan
    delta[D,a] = nama(T)
```

Queue BFS menghasilkan nama deterministik. Map<Set<State>,State> mendeteksi subset yang telah diproses. Subset kosong diregister secara normal dan menghasilkan dead state. Batas 512 mencegah ledakan eksponensial; pemrosesan juga memeriksa interrupt worker.

## Normalisasi dan pencarian substring

Input normalisasi: teks asli. Output: teks lowercase dengan whitespace gabungan serta arrays starts/ends. Lowercase manual memakai Character.toLowerCase(char), tanpa ketergantungan locale. Whitespace awal/akhir dibuang; rentang whitespace di tengah menjadi satu spasi yang dipetakan ke seluruh rentang aslinya.

```text
untuk posisi start yang memenuhi batas kiri:
  state = start DFA; longest = tidak ada
  untuk cursor dari start hingga akhir:
    gunakan satu langkah budget global
    state = delta[state, karakter]
    berhenti pada dead atau simbol luar alfabet
    jika accepting dan batas kanan valid: longest = cursor+1
  jika longest ada:
    originalStart = starts[start]
    originalEnd = ends[longest-1]
    simpan MatchResult dan trace DFA dari substring normalisasi
```

Satu hasil per awal per kategori; hasil lintas awal/kategori boleh overlap. Tidak ada hasil yang digandakan untuk acceptance pendek di awal yang sama. Batas kata berdasarkan huruf/angka/underscore/nonspacing mark. Highlight memakai indeks MatchResult dan menyatukan overlap dengan boolean mask, tanpa pencarian string bawaan.

Worst case pemindai O(k·n²), dibatasi 2 juta langkah total seluruh kategori. Penyusunan trace NFA dibatasi 200000 entri state untuk mencegah konsumsi memori berlebihan. Cache berisi automata immutable per Regex lowercase; paling banyak 64 entri, invalidasi ketika aturan disimpan.

## Risiko, evaluasi, dan GUI

Set ID kategori ditemukan menghindari pembobotan ulang. Skor dijumlahkan dari kategori aktif lalu dibatasi 100. Threshold di RiskEngine.Config tervalidasi. Evaluasi membandingkan prediksi biner dengan label yang disimpan terpisah dari aturan. Formula dan pembagi nol dijelaskan di evaluation.md.

JavaFX Task menggunakan worker daemon tunggal agar analisis/evaluasi/kompilasi tidak bersaing mengubah konfigurasi; navigasi dinonaktifkan selama Task. Callback UI dijalankan oleh JavaFX. Timeline hanya menggerakkan pointer di trace yang sudah dihitung. Previous/Reset mengubah pointer dan menggambar ulang state/edge aktif; tidak membuat transisi baru. Berpindah halaman, mengubah input, atau mengubah kecepatan menghentikan Timeline. Play membaca trace aktif; jika input berubah, simulasikan kembali.
