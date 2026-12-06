package automata;

/** Satu state automata. Ditampilkan sebagai q0, q1, q2, ... */
public record State(int id) {

    @Override
    public String toString() {
        return "q" + id;
    }
}
