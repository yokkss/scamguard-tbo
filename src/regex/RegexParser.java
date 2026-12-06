package regex;

import static regex.RegexToken.Type.*;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * LANGKAH 2: Validasi + sisipkan concatenation (·).
 *
 * Di Regex, penyambungan tidak ditulis: "ab" artinya a lalu b.
 * Parser menambahkan operator · secara eksplisit: "ab" → 'a' · 'b'.
 * Sekaligus memeriksa kurung dan posisi operator.
 *
 * Hasil akhirnya diteruskan ke {@link PostfixConverter}.
 */
public final class RegexParser {

    /** Semua tahap hasil parsing, dipakai juga untuk ditampilkan di Visualizer. */
    public record ParsedRegex(
        String source,
        List<RegexToken> tokens,    // hasil tokenisasi
        List<RegexToken> explicit,  // setelah · disisipkan
        List<RegexToken> postfix    // hasil Shunting Yard
    ) {}

    public ParsedRegex parse(String source) {
        List<RegexToken> tokens = new RegexTokenizer().tokenize(source);
        List<RegexToken> explicit = new ArrayList<>();
        Deque<RegexToken> openGroups = new ArrayDeque<>();

        // true  = sedang menunggu operand (huruf atau kurung buka)
        // false = baru saja selesai satu operand
        boolean expectOperand = true;
        RegexToken previous = null;

        for (RegexToken token : tokens) {
            if (token.type() == LITERAL || token.type() == LEFT) {
                // Dua operand berdampingan → sisipkan concatenation.
                if (!expectOperand) {
                    explicit.add(new RegexToken(CONCAT, '·', token.position()));
                }
                if (token.type() == LEFT) {
                    openGroups.push(token);
                    expectOperand = true;
                } else {
                    expectOperand = false;
                }

            } else if (token.type() == RIGHT) {
                if (expectOperand || openGroups.isEmpty()) {
                    throw RegexTokenizer.error(token.position(), "Kurung tutup tidak sesuai atau grup kosong.");
                }
                openGroups.pop();
                expectOperand = false;

            } else if (token.type() == OR) {
                if (expectOperand) {
                    throw RegexTokenizer.error(token.position(), "Alternation memerlukan operand kiri.");
                }
                expectOperand = true;

            } else if (token.unary()) {
                boolean doubleUnary = previous != null && previous.unary();
                if (expectOperand || doubleUnary) {
                    throw RegexTokenizer.error(token.position(),
                        "Operator unary memerlukan satu operand; closure berulang/lazy tidak didukung.");
                }
            }

            explicit.add(token);
            previous = token;
        }

        if (expectOperand) {
            throw RegexTokenizer.error(source.length() - 1, "Ekspresi berakhir tanpa operand.");
        }
        if (!openGroups.isEmpty()) {
            throw RegexTokenizer.error(openGroups.peek().position(), "Kurung buka belum ditutup.");
        }

        List<RegexToken> postfix = new PostfixConverter().convert(explicit);
        return new ParsedRegex(source, tokens, List.copyOf(explicit), postfix);
    }
}
