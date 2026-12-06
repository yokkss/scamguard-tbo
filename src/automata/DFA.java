package automata;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * DFA  M = (Q, Σ, δ, q0, F).
 *
 * @param states      Q
 * @param alphabet    Σ
 * @param transitions δ dalam bentuk tabel: state → (simbol → state tujuan)
 * @param start       q0
 * @param accepting   F
 * @param subsets     himpunan state NFA yang diwakili tiap state DFA (hasil subset construction)
 * @param dead        dead state (subset kosong ∅), atau null bila tidak ada
 */
public record DFA(
    Set<State> states,
    Set<Character> alphabet,
    Map<State, Map<Character, State>> transitions,
    State start,
    Set<State> accepting,
    Map<State, Set<State>> subsets,
    State dead
) {
    public DFA {
        // Salin ke koleksi read-only supaya automata tidak bisa diubah setelah dibuat.
        states = Collections.unmodifiableSet(new LinkedHashSet<>(states));
        alphabet = Collections.unmodifiableSet(new LinkedHashSet<>(alphabet));
        accepting = Set.copyOf(accepting);

        Map<State, Map<Character, State>> rows = new LinkedHashMap<>();
        transitions.forEach((state, row) -> rows.put(state, Collections.unmodifiableMap(new LinkedHashMap<>(row))));
        transitions = Collections.unmodifiableMap(rows);

        Map<State, Set<State>> subsetCopy = new LinkedHashMap<>();
        subsets.forEach((state, subset) -> subsetCopy.put(state, Collections.unmodifiableSet(new LinkedHashSet<>(subset))));
        subsets = Collections.unmodifiableMap(subsetCopy);
    }

    /** δ(state, symbol). Mengembalikan null kalau simbol di luar alfabet. */
    public State next(State state, char symbol) {
        return transitions.getOrDefault(state, Map.of()).get(symbol);
    }

    /** Tabel transisi dalam bentuk daftar panah (untuk tabel dan diagram). */
    public List<Transition> edges() {
        List<Transition> result = new ArrayList<>();
        transitions.forEach((from, row) ->
            row.forEach((symbol, to) -> result.add(new Transition(from, symbol, to))));
        return result;
    }
}
