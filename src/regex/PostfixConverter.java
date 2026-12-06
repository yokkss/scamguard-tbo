package regex;

import static regex.RegexToken.Type.*;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * LANGKAH 3: Infix → Postfix (algoritma Shunting Yard).
 *
 * Postfix memudahkan Thompson Construction karena operator selalu
 * muncul SETELAH operandnya. Contoh: (a|b)c+  →  'a' 'b' | 'c' + ·
 *
 * Urutan prioritas: closure (* + ?) > concatenation (·) > alternation (|)
 */
public final class PostfixConverter {

    public List<RegexToken> convert(List<RegexToken> infix) {
        List<RegexToken> output = new ArrayList<>();
        Deque<RegexToken> operators = new ArrayDeque<>();  // dipakai sebagai stack

        for (RegexToken token : infix) {
            if (token.type() == LITERAL || token.unary()) {
                // Huruf langsung keluar. Closure juga langsung keluar
                // karena sudah berada tepat setelah operandnya.
                output.add(token);

            } else if (token.type() == LEFT) {
                operators.push(token);

            } else if (token.type() == RIGHT) {
                // Keluarkan semua operator sampai ketemu '('.
                while (operators.peek().type() != LEFT) {
                    output.add(operators.pop());
                }
                operators.pop();  // buang '('

            } else {
                // Operator biner (· atau |): keluarkan operator lain yang prioritasnya >= token ini.
                while (!operators.isEmpty()
                        && operators.peek().type() != LEFT
                        && precedence(operators.peek()) >= precedence(token)) {
                    output.add(operators.pop());
                }
                operators.push(token);
            }
        }

        while (!operators.isEmpty()) {
            output.add(operators.pop());
        }
        return List.copyOf(output);
    }

    /** Concatenation = 2, alternation = 1. */
    private int precedence(RegexToken token) {
        return token.type() == CONCAT ? 2 : 1;
    }
}
