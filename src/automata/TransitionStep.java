package automata;

/**
 * Satu langkah simulasi DFA: δ(from, symbol) = to.
 * to == null berarti simbol berada di luar alfabet sehingga input ditolak.
 */
public record TransitionStep(int index, char symbol, State from, State to, boolean accepting) {

    @Override
    public String toString() {
        String shownSymbol = symbol == ' ' ? "␠" : Character.toString(symbol);
        String target = to == null ? "∅ (di luar alfabet)" : to.toString();
        String mark = accepting ? " ✓" : "";
        return "Step " + (index + 1) + ": δ(" + from + ", " + shownSymbol + ") = " + target + mark;
    }
}
