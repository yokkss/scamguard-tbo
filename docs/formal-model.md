# Tahap 3 — Model Formal

Automata adalah M = (Q, Σ, δ, q₀, F). `State(id)` dinamai `q{id}` secara konsisten di kode, diagram, tabel, dan log. Masing-masing NFA/DFA mempunyai ruang nama sendiri; q1 pada DFA berarti subset NFA, bukan objek semantik q1 NFA.

ε-NFA: δN: Q × (Σ ∪ {ε}) → P(Q). Transisi ε direpresentasikan `Transition.symbol == null`, sedangkan karakter 'ε' literal tetap merupakan simbol alfabet biasa. NFA mempunyai satu awal dan satu akhir pada konstruksi Thompson. Model menyimpan himpunan state, alfabet, daftar edge, awal, dan accepting set.

DFA: δD: QD × Σ → QD. Awal = ε-closure({q₀N}); setiap tujuan = ε-closure(move(S,a)). FD berisi semua subset yang beririsan dengan FN. Subset kosong ∅ adalah dead state, looping untuk semua simbol. `next` untuk simbol di luar alfabet mengembalikan null dan simulasi menolak; null tersebut bukan state di Q. Tidak ada simbol OTHER. DFA tidak diminimasi agar bukti subset construction tetap terlihat.

## Contoh implementasi: a(b|c)

NFA:

| Dari | Simbol | Ke |
|---|---|---|
| q0 | a | q1 |
| q2 | b | q3 |
| q4 | c | q5 |
| q6 | ε | q2 |
| q6 | ε | q4 |
| q3 | ε | q7 |
| q5 | ε | q7 |
| q1 | ε | q6 |

QN={q0,…,q7}; Σ={a,b,c}; awal q0; FN={q7}. ε-closure({q1})={q1,q2,q4,q6}.

Subset BFS mengikuti urutan alfabet a,b,c:

| State DFA | Subset NFA | a | b | c | Accepting |
|---|---|---|---|---|---|
| q0 | {q0} | q1 | q2 | q2 | tidak |
| q1 | {q1,q2,q4,q6} | q2 | q3 | q4 | tidak |
| q2 | ∅ | q2 | q2 | q2 | tidak |
| q3 | {q3,q7} | q2 | q2 | q2 | ya |
| q4 | {q5,q7} | q2 | q2 | q2 | ya |

QD={q0,q1,q2,q3,q4}; awal q0; FD={q3,q4}; dead q2. Input `ab` diterima dengan q0—a→q1—b→q3. Input `aa` ditolak di q2. Input `az` ditolak pada z di luar Σ. Input kosong tidak diterima.

Ilustrasi teks NFA: q0—a→q1—ε→q6; q6 bercabang ε menuju q2—b→q3 dan q4—c→q5; kedua akhir cabang menuju q7 lewat ε. Visualizer menghasilkan diagram bentuk lingkaran/panah dari daftar transisi yang sama, bukan dari ilustrasi ini. Urutan render state tidak mengubah fungsi transisi.

Kelas `DFA` menyimpan setiap baris transisi dan `Map<State,Set<State>> subsets`. Immutability salinan koleksi menjaga agar tabel/UI tidak mengubah mesin setelah kompilasi. Q dan Σ memakai urutan LinkedHashSet/LinkedHashMap untuk penamaan yang stabil; kesamaan subset berdasarkan isi Set, bukan urutan tampil.
