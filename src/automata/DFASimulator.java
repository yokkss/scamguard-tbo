package automata;

import java.util.ArrayList;
import java.util.List;

/**
 * Menjalankan DFA karakter demi karakter: state = δ(state, c).
 */
public final class DFASimulator {

    private static final int MAX_INPUT = 10000;

    private final DFA dfa;

    public DFASimulator(DFA dfa) {
        this.dfa = dfa;
    }

    /** Simulasi lengkap dengan catatan tiap langkah (untuk log dan animasi). */
    public List<TransitionStep> trace(String input) {
        if (input.length() > MAX_INPUT) {
            throw new IllegalArgumentException("Input simulasi maksimal 10000 karakter.");
        }
        List<TransitionStep> trace = new ArrayList<>();
        State state = dfa.start();

        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            State target = dfa.next(state, c);
            boolean accepting = target != null && dfa.accepting().contains(target);
            trace.add(new TransitionStep(i, c, state, target, accepting));

            state = target;
            if (state == null) {
                break;  // simbol di luar alfabet → berhenti, input ditolak
            }
        }
        return List.copyOf(trace);
    }

    /** true jika seluruh input diterima (berakhir di accepting state). */
    public boolean accepts(String input) {
        State state = dfa.start();
        for (int i = 0; i < input.length(); i++) {
            state = dfa.next(state, input.charAt(i));
            if (state == null) {
                return false;
            }
        }
        return dfa.accepting().contains(state);
    }
}
