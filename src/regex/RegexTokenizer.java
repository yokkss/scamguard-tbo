package regex;

import static regex.RegexToken.Type.*;

import java.util.ArrayList;
import java.util.List;

/**
 * LANGKAH 1: Tokenisasi.
 *
 * Membaca Regex karakter demi karakter dan mengubahnya menjadi daftar token.
 * Contoh: "a(b|c)" → 'a' ( 'b' | 'c' )
 *
 * Sintaks yang tidak didukung (., [], {}, ^, $, \d, dll.) langsung ditolak.
 */
public final class RegexTokenizer {

    public static final int MAX_PATTERN_LENGTH = 400;

    public List<RegexToken> tokenize(String regex) {
        if (regex == null || regex.isEmpty()) {
            throw new IllegalArgumentException("Regex tidak boleh kosong.");
        }
        if (regex.length() > MAX_PATTERN_LENGTH) {
            throw new IllegalArgumentException("Regex maksimal 400 karakter.");
        }

        List<RegexToken> tokens = new ArrayList<>();

        for (int i = 0; i < regex.length(); i++) {
            char c = regex.charAt(i);

            if (Character.isSurrogate(c) || Character.isISOControl(c)) {
                throw error(i, "Karakter kontrol/surrogate belum didukung.");
            }

            // Escape: "\+" berarti karakter '+' biasa, bukan operator.
            if (c == '\\') {
                int position = i;
                i++;
                if (i == regex.length()) {
                    throw error(position, "Escape tanpa karakter berikutnya.");
                }
                c = regex.charAt(i);
                if (Character.isLetterOrDigit(c) || Character.isISOControl(c) || Character.isSurrogate(c)) {
                    throw error(position, "Escape kelas seperti \\d belum didukung; escape hanya tanda baca/spasi.");
                }
                tokens.add(new RegexToken(LITERAL, c, position));
                continue;
            }

            RegexToken.Type type = switch (c) {
                case '(' -> LEFT;
                case ')' -> RIGHT;
                case '|' -> OR;
                case '*' -> STAR;
                case '+' -> PLUS;
                case '?' -> OPTIONAL;
                case '.', '[', ']', '{', '}', '^', '$' ->
                    throw error(i, "Sintaks ini belum didukung; gunakan escape untuk literal.");
                default -> LITERAL;
            };
            tokens.add(new RegexToken(type, c, i));
        }
        return List.copyOf(tokens);
    }

    /** Membuat pesan error dengan posisi 1-based supaya mudah dibaca pengguna. */
    public static IllegalArgumentException error(int position, String reason) {
        return new IllegalArgumentException("Posisi " + (position + 1) + ": " + reason);
    }
}
