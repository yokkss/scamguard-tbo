package automata;

import regex.RegexToken;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * LANGKAH 4: Postfix → ε-NFA (Thompson Construction).
 *
 * Postfix dibaca dari kiri ke kanan memakai stack berisi "fragmen".
 * Setiap fragmen adalah NFA kecil dengan SATU state awal dan SATU state akhir.
 *
 *   huruf a  : s --a--> t
 *   A · B    : akhir A --ε--> awal B
 *   A | B    : state baru s --ε--> A dan B, lalu A dan B --ε--> state baru t
 *   A*       : s --ε--> A,  s --ε--> t,  A --ε--> t,  A --ε--> kembali ke awal A
 *   A+       : seperti A* tetapi tanpa s --ε--> t (minimal sekali)
 *   A?       : seperti A* tetapi tanpa loop kembali (maksimal sekali)
 */
public final class ThompsonConstruction {

    public static final int MAX_STATES = 1000;

    /** NFA kecil: satu pintu masuk, satu pintu keluar. */
    private record Fragment(State start, State end) {}

    public NFA build(List<RegexToken> postfix) {
        Set<State> states = new LinkedHashSet<>();
        Set<Character> alphabet = new LinkedHashSet<>();
        List<Transition> edges = new ArrayList<>();
        List<String> steps = new ArrayList<>();
        Deque<Fragment> stack = new ArrayDeque<>();

        for (RegexToken token : postfix) {
            switch (token.type()) {
                case LITERAL -> {
                    State s = newState(states);
                    State t = newState(states);
                    alphabet.add(token.value());
                    edges.add(new Transition(s, token.value(), t));
                    stack.push(new Fragment(s, t));
                }
                case CONCAT -> {
                    Fragment right = stack.pop();
                    Fragment left = stack.pop();
                    edges.add(epsilon(left.end, right.start));
                    stack.push(new Fragment(left.start, right.end));
                }
                case OR -> {
                    Fragment right = stack.pop();
                    Fragment left = stack.pop();
                    State s = newState(states);
                    State t = newState(states);
                    edges.add(epsilon(s, left.start));
                    edges.add(epsilon(s, right.start));
                    edges.add(epsilon(left.end, t));
                    edges.add(epsilon(right.end, t));
                    stack.push(new Fragment(s, t));
                }
                case STAR, PLUS, OPTIONAL -> {
                    Fragment inner = stack.pop();
                    State s = newState(states);
                    State t = newState(states);
                    edges.add(epsilon(s, inner.start));
                    edges.add(epsilon(inner.end, t));
                    if (token.type() != RegexToken.Type.PLUS) {
                        edges.add(epsilon(s, t));                  // boleh dilewati (nol kali)
                    }
                    if (token.type() != RegexToken.Type.OPTIONAL) {
                        edges.add(epsilon(inner.end, inner.start)); // boleh diulang
                    }
                    stack.push(new Fragment(s, t));
                }
                default -> throw new IllegalArgumentException("Token postfix tidak valid.");
            }

            Fragment top = stack.peek();
            steps.add(token + " → fragmen " + top.start + " … " + top.end + "; total " + states.size() + " state");
        }

        if (stack.size() != 1) {
            throw new IllegalArgumentException("Postfix tidak membentuk satu automaton.");
        }
        Fragment result = stack.pop();
        return new NFA(states, alphabet, edges, result.start, Set.of(result.end), steps);
    }

    private State newState(Set<State> states) {
        if (states.size() >= MAX_STATES) {
            throw new IllegalArgumentException("Batas NFA 1000 state terlampaui.");
        }
        State state = new State(states.size());
        states.add(state);
        return state;
    }

    private Transition epsilon(State from, State to) {
        return new Transition(from, null, to);
    }
}
