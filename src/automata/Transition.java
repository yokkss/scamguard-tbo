package automata;

/**
 * Satu panah transisi: from --symbol--> to.
 * symbol == null berarti transisi epsilon (ε).
 */
public record Transition(State from, Character symbol, State to) {

    /** Label untuk tabel/diagram. Spasi ditampilkan sebagai ␠ agar terlihat. */
    public String label() {
        if (symbol == null) {
            return "ε";
        }
        if (symbol == ' ') {
            return "␠";
        }
        return symbol.toString();
    }
}
