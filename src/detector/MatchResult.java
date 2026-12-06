package detector;

import automata.TransitionStep;
import java.util.List;

/**
 * Satu frasa yang ditemukan di pesan.
 *
 * @param patternId       ID kategori, misalnya "A"
 * @param category        nama kategori, misalnya "Penawaran hadiah"
 * @param startIndex      posisi awal di teks ASLI (inklusif)
 * @param endIndex        posisi akhir di teks ASLI (eksklusif)
 * @param normalizedStart posisi awal di teks hasil normalisasi
 * @param normalizedEnd   posisi akhir di teks hasil normalisasi
 * @param text            potongan teks asli yang cocok
 * @param trace           langkah-langkah DFA saat menerima frasa ini
 */
public record MatchResult(
    String patternId,
    String category,
    int startIndex,
    int endIndex,
    int normalizedStart,
    int normalizedEnd,
    String text,
    List<TransitionStep> trace
) {
    @Override
    public String toString() {
        return category + " [" + startIndex + ", " + endIndex + "): " + text;
    }
}
