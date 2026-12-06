package automata;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CancellationException;

/**
 * Operasi dasar ε-NFA: epsilon closure, move, dan simulasi.
 * Dipakai oleh {@link SubsetConstruction} dan oleh Visualizer.
 */
public final class NFASimulator {

    private static final int MAX_INPUT = 10000;
    private static final int MAX_TRACE_ENTRIES = 200000;

    private final NFA nfa;
    /** Panah keluar tiap state, disiapkan sekali supaya pencarian cepat. */
    private final Map<State, List<Transition>> outgoing = new LinkedHashMap<>();

    public NFASimulator(NFA nfa) {
        this.nfa = nfa;
        for (Transition edge : nfa.transitions()) {
            outgoing.computeIfAbsent(edge.from(), key -> new ArrayList<>()).add(edge);
        }
    }

    /**
     * ε-closure(S): semua state yang bisa dicapai dari S hanya lewat panah ε (termasuk S sendiri).
     * Himpunan "reached" mencegah loop tak berujung pada siklus ε.
     */
    public Set<State> epsilonClosure(Set<State> seeds) {
        Set<State> reached = new LinkedHashSet<>(seeds);
        Deque<State> pending = new ArrayDeque<>(seeds);

        while (!pending.isEmpty()) {
            State current = pending.pop();
            for (Transition edge : outgoing.getOrDefault(current, List.of())) {
                boolean isEpsilon = edge.symbol() == null;
                if (isEpsilon && reached.add(edge.to())) {
                    pending.push(edge.to());
                }
            }
        }
        return reached;
    }

    /** move(S, a): semua state tujuan panah berlabel a dari state-state di S. */
    public Set<State> move(Set<State> states, char symbol) {
        Set<State> targets = new LinkedHashSet<>();
        for (State state : states) {
            for (Transition edge : outgoing.getOrDefault(state, List.of())) {
                if (edge.symbol() != null && edge.symbol() == symbol) {
                    targets.add(edge.to());
                }
            }
        }
        return targets;
    }

    /**
     * Simulasi NFA: himpunan state aktif sebelum karakter pertama dan setelah tiap karakter.
     * aktif = ε-closure(move(aktif, c))
     */
    public List<Set<State>> trace(String input) {
        if (input.length() > MAX_INPUT) {
            throw new IllegalArgumentException("Input simulasi maksimal 10000 karakter.");
        }
        List<Set<State>> trace = new ArrayList<>();
        Set<State> active = epsilonClosure(Set.of(nfa.start()));
        trace.add(Set.copyOf(active));
        int recordedStates = active.size();

        for (int i = 0; i < input.length(); i++) {
            if (Thread.currentThread().isInterrupted()) {
                throw new CancellationException();
            }
            active = epsilonClosure(move(active, input.charAt(i)));
            trace.add(Set.copyOf(active));

            recordedStates += active.size();
            if (recordedStates > MAX_TRACE_ENTRIES) {
                throw new IllegalArgumentException("Trace NFA melampaui 200000 entri state; pendekkan input simulasi.");
            }
        }
        return trace;
    }

    /** Diterima jika himpunan aktif terakhir memuat accepting state. */
    public boolean accepts(String input) {
        Set<State> last = trace(input).getLast();
        return last.stream().anyMatch(nfa.accepting()::contains);
    }
}
