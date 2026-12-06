package automata;

import java.util.ArrayDeque;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.CancellationException;

/**
 * LANGKAH 5: ε-NFA → DFA (Subset Construction).
 *
 * Setiap state DFA mewakili SATU HIMPUNAN state NFA.
 *   1. State awal DFA = ε-closure({start NFA})
 *   2. Untuk tiap state DFA S dan tiap simbol a:
 *        tujuan = ε-closure(move(S, a))
 *      Jika himpunan tujuan belum pernah ada, buat state DFA baru.
 *   3. State DFA accepting jika himpunannya memuat accepting state NFA.
 *
 * Himpunan kosong ∅ menjadi dead state. Karena itu DFA-nya TOTAL:
 * setiap state punya tepat satu tujuan untuk setiap simbol alfabet.
 */
public final class SubsetConstruction {

    public static final int MAX_STATES = 512;

    private final int stateLimit;

    public SubsetConstruction() {
        this(MAX_STATES);
    }

    public SubsetConstruction(int stateLimit) {
        this.stateLimit = stateLimit;
    }

    public DFA build(NFA nfa) {
        NFASimulator simulator = new NFASimulator(nfa);

        Map<Set<State>, State> nameOf = new LinkedHashMap<>();       // himpunan NFA → state DFA
        Map<State, Set<State>> subsetOf = new LinkedHashMap<>();     // state DFA → himpunan NFA
        Map<State, Map<Character, State>> table = new LinkedHashMap<>();
        Set<State> accepting = new LinkedHashSet<>();
        Queue<Set<State>> pending = new ArrayDeque<>();              // antrean BFS

        Set<State> initial = Set.copyOf(simulator.epsilonClosure(Set.of(nfa.start())));
        State start = register(initial, nameOf, subsetOf, pending);

        // BFS memberi nama q0, q1, q2, ... dengan urutan yang selalu sama.
        while (!pending.isEmpty()) {
            if (Thread.currentThread().isInterrupted()) {
                throw new CancellationException();
            }
            Set<State> subset = pending.remove();
            State from = nameOf.get(subset);

            boolean containsAccepting = subset.stream().anyMatch(nfa.accepting()::contains);
            if (containsAccepting) {
                accepting.add(from);
            }

            Map<Character, State> row = new LinkedHashMap<>();
            for (char symbol : nfa.alphabet()) {
                Set<State> target = Set.copyOf(simulator.epsilonClosure(simulator.move(subset, symbol)));
                State to = nameOf.get(target);
                if (to == null) {
                    to = register(target, nameOf, subsetOf, pending);
                }
                row.put(symbol, to);
            }
            table.put(from, row);
        }

        State dead = nameOf.get(Set.of());
        return new DFA(new LinkedHashSet<>(nameOf.values()), nfa.alphabet(), table, start, accepting, subsetOf, dead);
    }

    /** Mendaftarkan himpunan NFA baru sebagai state DFA berikutnya. */
    private State register(Set<State> subset, Map<Set<State>, State> nameOf,
                           Map<State, Set<State>> subsetOf, Queue<Set<State>> pending) {
        if (nameOf.size() >= stateLimit) {
            throw new IllegalArgumentException("Batas DFA " + stateLimit + " state terlampaui.");
        }
        State state = new State(nameOf.size());
        nameOf.put(subset, state);
        subsetOf.put(state, subset);
        pending.add(subset);
        return state;
    }
}
