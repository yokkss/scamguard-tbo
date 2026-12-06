package detector;

import automata.DFA;
import automata.DFASimulator;
import automata.State;
import detector.TextNormalizer.NormalizedText;
import model.ScamPattern;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CancellationException;

/**
 * LANGKAH 6b: Mencari frasa di dalam pesan memakai DFA.
 *
 * DFA hanya bisa menjawab "seluruh string diterima atau tidak".
 * Untuk mencari frasa DI DALAM pesan, DFA dijalankan ulang dari setiap posisi awal:
 *
 *   untuk setiap posisi awal (yang merupakan awal kata):
 *       state = start DFA
 *       baca karakter satu per satu → state = δ(state, c)
 *       berhenti jika masuk dead state atau karakter di luar alfabet
 *       jika sampai di accepting state DAN di akhir kata → catat posisinya
 *   simpan kecocokan TERPANJANG dari posisi awal itu
 *
 * Batas kata membuat "segeralah" tidak dianggap sama dengan "segera".
 */
public final class PatternMatcher {

    public static final int MAX_MESSAGE_LENGTH = 10000;
    public static final int MAX_STEPS = 2_000_000;
    public static final int MAX_MATCHES = 2000;

    /** Penghitung langkah bersama untuk satu analisis, supaya tidak berjalan terlalu lama. */
    public static final class Budget {
        private int steps;

        public void step() {
            if (Thread.currentThread().isInterrupted()) {
                throw new CancellationException();
            }
            steps++;
            if (steps > MAX_STEPS) {
                throw new IllegalArgumentException("Batas 2 juta langkah analisis terlampaui. Pendekkan pesan/pola.");
            }
        }
    }

    public List<MatchResult> find(ScamPattern pattern, DFA dfa, NormalizedText input, Budget budget) {
        if (input.original().length() > MAX_MESSAGE_LENGTH) {
            throw new IllegalArgumentException("Pesan maksimal 10000 karakter.");
        }
        if (dfa.accepting().contains(dfa.start())) {
            throw new IllegalArgumentException("Pola pemindai tidak boleh menerima string kosong.");
        }

        List<MatchResult> results = new ArrayList<>();
        String text = input.text();

        for (int start = 0; start < text.length(); start++) {
            // Lewati posisi di tengah kata (karakter sebelumnya juga huruf/angka).
            boolean middleOfWord = start > 0 && isWordChar(text.charAt(start)) && isWordChar(text.charAt(start - 1));
            if (middleOfWord) {
                continue;
            }

            int longestEnd = runDfaFrom(dfa, text, start, budget);
            if (longestEnd < 0) {
                continue;  // tidak ada kecocokan dari posisi ini
            }

            if (results.size() >= MAX_MATCHES) {
                throw new IllegalArgumentException("Terlalu banyak kecocokan (maksimal 2000 per kategori).");
            }
            // Ubah posisi hasil normalisasi kembali ke posisi di teks asli.
            int originalStart = input.starts().get(start);
            int originalEnd = input.ends().get(longestEnd - 1);
            String matchedText = input.original().substring(originalStart, originalEnd);
            var trace = new DFASimulator(dfa).trace(text.substring(start, longestEnd));

            results.add(new MatchResult(pattern.id(), pattern.name(), originalStart, originalEnd,
                start, longestEnd, matchedText, trace));
        }
        return List.copyOf(results);
    }

    /**
     * Menjalankan DFA mulai dari posisi start.
     * @return posisi akhir (eksklusif) kecocokan terpanjang, atau -1 bila tidak ada
     */
    private int runDfaFrom(DFA dfa, String text, int start, Budget budget) {
        State state = dfa.start();
        int longestEnd = -1;

        for (int cursor = start; cursor < text.length(); cursor++) {
            budget.step();
            state = dfa.next(state, text.charAt(cursor));
            if (state == null || state.equals(dfa.dead())) {
                break;  // tidak mungkin diterima lagi
            }
            int end = cursor + 1;
            if (dfa.accepting().contains(state) && isEndOfWord(text, cursor, end)) {
                longestEnd = end;
            }
        }
        return longestEnd;
    }

    /** Kecocokan harus berakhir di batas kata (karakter berikutnya bukan huruf/angka). */
    private boolean isEndOfWord(String text, int cursor, int end) {
        return !isWordChar(text.charAt(cursor)) || end == text.length() || !isWordChar(text.charAt(end));
    }

    private boolean isWordChar(char c) {
        return Character.isLetterOrDigit(c) || c == '_' || Character.getType(c) == Character.NON_SPACING_MARK;
    }
}
