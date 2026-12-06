package detector;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * LANGKAH 6a: Normalisasi pesan sebelum dicek oleh DFA.
 *
 *   - huruf besar → huruf kecil
 *   - spasi/tab/newline berurutan → satu spasi
 *   - spasi di awal dan akhir dibuang
 *
 * Untuk setiap karakter hasil normalisasi, posisi aslinya disimpan di starts/ends.
 * Dengan begitu highlight di layar tetap tepat pada teks asli.
 */
public final class TextNormalizer {

    /**
     * @param original teks asli dari pengguna
     * @param text     teks hasil normalisasi
     * @param starts   starts[i] = indeks awal (di teks asli) untuk karakter ke-i hasil normalisasi
     * @param ends     ends[i]   = indeks akhir (eksklusif) untuk karakter ke-i
     */
    public record NormalizedText(String original, String text, List<Integer> starts, List<Integer> ends) {}

    public NormalizedText normalize(String original) {
        Objects.requireNonNull(original, "Pesan wajib diisi.");
        StringBuilder text = new StringBuilder();
        List<Integer> starts = new ArrayList<>();
        List<Integer> ends = new ArrayList<>();
        int whitespaceStart = -1;  // -1 = sedang tidak berada di deretan spasi

        for (int i = 0; i < original.length(); i++) {
            char c = original.charAt(i);

            if (Character.isWhitespace(c) || Character.isSpaceChar(c)) {
                if (whitespaceStart < 0) {
                    whitespaceStart = i;
                }
                continue;
            }

            // Deretan spasi di tengah teks → satu spasi yang mewakili seluruh deretan itu.
            boolean afterWhitespace = whitespaceStart >= 0;
            if (afterWhitespace && !text.isEmpty()) {
                text.append(' ');
                starts.add(whitespaceStart);
                ends.add(i);
            }
            whitespaceStart = -1;

            // Lowercase per karakter supaya 1 karakter hasil = 1 karakter asli.
            text.append(Character.toLowerCase(c));
            starts.add(i);
            ends.add(i + 1);
        }
        return new NormalizedText(original, text.toString(), List.copyOf(starts), List.copyOf(ends));
    }

    /** Lowercase sederhana per karakter, tidak bergantung pada locale komputer. */
    public static String lowercase(String input) {
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < input.length(); i++) {
            result.append(Character.toLowerCase(input.charAt(i)));
        }
        return result.toString();
    }
}
