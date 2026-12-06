package automata;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * ε-NFA  M = (Q, Σ, δ, q0, F).
 *
 * @param states            Q, semua state
 * @param alphabet          Σ, semua simbol yang dipakai
 * @param transitions       δ, daftar panah (symbol null = ε)
 * @param start             q0
 * @param accepting         F
 * @param constructionSteps catatan langkah Thompson (untuk ditampilkan)
 */
public record NFA(
    Set<State> states,
    Set<Character> alphabet,
    List<Transition> transitions,
    State start,
    Set<State> accepting,
    List<String> constructionSteps
) {
    public NFA {
        // Salin ke koleksi read-only supaya automata tidak bisa diubah setelah dibuat.
        states = Collections.unmodifiableSet(new LinkedHashSet<>(states));
        alphabet = Collections.unmodifiableSet(new LinkedHashSet<>(alphabet));
        transitions = List.copyOf(transitions);
        accepting = Set.copyOf(accepting);
        constructionSteps = List.copyOf(constructionSteps);
    }
}
