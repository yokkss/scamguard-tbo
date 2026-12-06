package controller;

import automata.DFA;
import automata.DFASimulator;
import automata.NFA;
import automata.NFASimulator;
import automata.State;
import automata.Transition;
import automata.TransitionStep;
import detector.TextNormalizer;
import model.ScamPattern;
import service.AppContext;
import service.CompiledPattern;
import visualization.AutomataGraph;
import visualization.SimulationPlayer;
import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Queue;
import java.util.Set;
import javafx.fxml.FXML;
import javafx.scene.Group;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Slider;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.util.StringConverter;

/**
 * Halaman Automata Visualizer.
 *
 * Tab Regex : token, concatenation eksplisit, postfix, langkah Thompson
 * Tab NFA   : diagram ε-NFA, epsilon closure, tabel transisi
 * Tab DFA   : diagram DFA, subset tiap state, tabel transisi
 * Simulasi  : Next/Previous/Play menjalankan input langkah demi langkah
 */
public final class AutomataController implements PageController {

    private static final int NFA_TAB = 1;

    private final AppContext app;
    private final SimulationPlayer player = new SimulationPlayer();

    @FXML private ComboBox<ScamPattern> category;
    @FXML private TextField testInput;
    @FXML private TextArea regexDetails;
    @FXML private TextArea nfaDetails;
    @FXML private TextArea dfaDetails;
    @FXML private TextArea transitionLog;
    @FXML private TabPane tabs;
    @FXML private ScrollPane nfaScroll;
    @FXML private ScrollPane dfaScroll;
    @FXML private TableView<Transition> nfaTable;
    @FXML private TableView<Transition> dfaTable;
    @FXML private Slider speed;
    @FXML private Label stateInfo;
    @FXML private Label verdict;

    private CompiledPattern compiled;
    private AutomataGraph nfaGraph;
    private AutomataGraph dfaGraph;
    private double zoom = 1;

    // Hasil simulasi yang sedang ditampilkan
    private String simulated = "";
    private List<TransitionStep> trace = List.of();   // langkah DFA
    private List<Set<State>> nfaTrace = List.of();    // state NFA aktif per langkah
    private int position;                             // langkah ke berapa yang sedang ditampilkan

    public AutomataController(AppContext app) {
        this.app = app;
    }

    @FXML
    public void initialize() {
        category.setConverter(new StringConverter<>() {
            @Override
            public String toString(ScamPattern p) {
                return p == null ? "" : p.id() + " · " + p.name();
            }

            @Override
            public ScamPattern fromString(String s) {
                return null;
            }
        });
        category.getItems().setAll(app.patterns.patterns());

        for (TableView<Transition> table : List.of(nfaTable, dfaTable)) {
            Ui.column(table, "Dari", 90, Transition::from);
            Ui.column(table, "Simbol", 120, Transition::label);
            Ui.column(table, "Ke", 90, Transition::to);
        }

        category.valueProperty().addListener((obs, old, value) -> load());
        testInput.textProperty().addListener((obs, old, value) -> clearTrace());
        speed.valueProperty().addListener((obs, old, value) -> player.pause());
        tabs.getSelectionModel().selectedItemProperty().addListener((obs, old, value) -> player.pause());

        if (category.getItems().isEmpty()) {
            verdict.setText("Belum ada pola. Tambahkan pola melalui Pattern Library.");
            return;
        }
        ScamPattern initial = category.getItems().stream()
            .filter(p -> p.id().equals(app.selectedPatternId))
            .findFirst()
            .orElse(category.getItems().getFirst());
        category.getSelectionModel().select(initial);
    }

    private void clearTrace() {
        player.pause();
        trace = List.of();
        nfaTrace = List.of();
        position = 0;
        transitionLog.clear();
        stateInfo.setText("Input berubah");
        verdict.setText("Input berubah • jalankan simulasi untuk memperbarui trace.");
    }

    // ------------------------------------------------------------------
    // Memuat pola: kompilasi lalu isi ketiga tab
    // ------------------------------------------------------------------

    private void load() {
        player.pause();
        ScamPattern pattern = category.getValue();
        if (pattern == null) {
            return;
        }
        Ui.work(app, "Membangun visualisasi", () -> app.patterns.compile(pattern.regex()), result -> {
            compiled = result;
            zoom = 1;
            NFA nfa = compiled.nfa();
            DFA dfa = compiled.dfa();

            regexDetails.setText(describeRegex(pattern));
            nfaDetails.setText(describeNfa(nfa));
            dfaDetails.setText(describeDfa(dfa));

            nfaGraph = new AutomataGraph(nfa.states(), nfa.transitions(), nfa.start(), nfa.accepting(), null);
            dfaGraph = new AutomataGraph(dfa.states(), dfa.edges(), dfa.start(), dfa.accepting(), dfa.dead());
            nfaScroll.setContent(new Group(nfaGraph));
            dfaScroll.setContent(new Group(dfaGraph));
            nfaTable.getItems().setAll(nfa.transitions());
            dfaTable.getItems().setAll(dfa.edges());

            // Input awal: frasa pertama yang ditemukan Scanner untuk pola ini,
            // atau contoh kata terpendek yang diterima DFA jika tidak ada.
            testInput.setText(firstScannerMatch(pattern).orElse(acceptedExample(dfa)));
            simulate();
        });
    }

    private Optional<String> firstScannerMatch(ScamPattern pattern) {
        if (app.lastAnalysis == null) {
            return Optional.empty();
        }
        String text = app.lastAnalysis.input().text();
        return app.lastAnalysis.matches().stream()
            .filter(m -> m.patternId().equals(pattern.id()))
            .findFirst()
            .map(m -> text.substring(m.normalizedStart(), m.normalizedEnd()));
    }

    private String describeRegex(ScamPattern pattern) {
        var parsed = compiled.parsed();
        return "Regex asli: " + pattern.regex()
            + "\nRegex mesin (lowercase): " + parsed.source()
            + "\n\nTokenisasi: " + parsed.tokens()
            + "\n\nInfix: " + parsed.source()
            + "\n\nConcatenation eksplisit: " + join(parsed.explicit())
            + "\n\nPostfix: " + join(parsed.postfix())
            + "\n\nTahapan Thompson:\n" + String.join("\n", compiled.nfa().constructionSteps());
    }

    private String describeNfa(NFA nfa) {
        StringBuilder text = new StringBuilder();
        text.append("M = (Q, Σ, δ, q0, F)\n");
        text.append("Q = ").append(nfa.states()).append('\n');
        text.append("Σ = ").append(nfa.alphabet()).append('\n');
        text.append("q0 = ").append(nfa.start()).append("; F = ").append(nfa.accepting()).append('\n');
        text.append("\nEpsilon closure tiap state:\n");
        NFASimulator simulator = new NFASimulator(nfa);
        for (State state : nfa.states()) {
            text.append("ε-closure(").append(state).append(") = ")
                .append(ordered(simulator.epsilonClosure(Set.of(state)))).append('\n');
        }
        return text.toString();
    }

    private String describeDfa(DFA dfa) {
        StringBuilder text = new StringBuilder();
        text.append("M = (Q, Σ, δ, q0, F)\n");
        text.append("Q = ").append(dfa.states()).append('\n');
        text.append("Σ = ").append(dfa.alphabet()).append('\n');
        text.append("q0 = ").append(dfa.start()).append("; F = ").append(dfa.accepting()).append('\n');
        text.append("Dead = ").append(dfa.dead()).append('\n');
        text.append("\nSubset Construction (urutan BFS):\n");
        dfa.subsets().forEach((state, set) -> text.append(state).append(" = ").append(ordered(set)).append('\n'));
        return text.toString();
    }

    private String join(List<?> tokens) {
        return String.join(" ", tokens.stream().map(Object::toString).toList());
    }

    /** Menampilkan himpunan state urut berdasarkan nomor: [q0, q1, q2]. */
    private String ordered(Set<State> states) {
        return states.stream().sorted(Comparator.comparingInt(State::id)).toList().toString();
    }

    // ------------------------------------------------------------------
    // Simulasi
    // ------------------------------------------------------------------

    private record Trace(List<TransitionStep> dfa, List<Set<State>> nfa, boolean accepted) {}

    @FXML
    private void simulate() {
        player.pause();
        if (compiled == null) {
            return;
        }
        String input = normalizedInput();
        if (input.length() > 10000) {
            Ui.error("Input terlalu panjang", new IllegalArgumentException("Maksimal 10000 karakter."));
            return;
        }
        Ui.work(app, "Menyiapkan trace", () -> new Trace(
            new DFASimulator(compiled.dfa()).trace(input),
            new NFASimulator(compiled.nfa()).trace(input),
            new DFASimulator(compiled.dfa()).accepts(input)
        ), result -> {
            simulated = input;
            trace = result.dfa();
            nfaTrace = result.nfa();
            position = 0;
            String status = result.accepted() ? "DITERIMA" : "DITOLAK";
            verdict.setText(status + " • seluruh input normalisasi \"" + input + "\" • " + trace.size() + " langkah DFA");
            render();
        });
    }

    private String normalizedInput() {
        return new TextNormalizer().normalize(testInput.getText()).text();
    }

    /** Menggambar ulang diagram dan log sesuai langkah ke-{position}. */
    private void render() {
        if (compiled == null || nfaTrace.isEmpty()) {
            return;
        }
        State activeDfa = position == 0 ? compiled.dfa().start() : trace.get(position - 1).to();
        Set<State> activeNfa = nfaTrace.get(Math.min(position, nfaTrace.size() - 1));

        // Panah yang baru saja dilewati
        Set<Transition> dfaEdges = new HashSet<>();
        Set<Transition> nfaEdges = new HashSet<>();
        if (position > 0) {
            TransitionStep step = trace.get(position - 1);
            if (step.to() != null) {
                dfaEdges.add(new Transition(step.from(), step.symbol(), step.to()));
            }
            Set<State> before = nfaTrace.get(position - 1);
            for (Transition edge : compiled.nfa().transitions()) {
                boolean symbolEdge = edge.symbol() != null && edge.symbol() == step.symbol()
                    && before.contains(edge.from()) && activeNfa.contains(edge.to());
                boolean epsilonEdge = edge.symbol() == null
                    && activeNfa.contains(edge.from()) && activeNfa.contains(edge.to());
                if (symbolEdge || epsilonEdge) {
                    nfaEdges.add(edge);
                }
            }
        }
        dfaGraph.active(activeDfa == null ? Set.of() : Set.of(activeDfa), dfaEdges);
        nfaGraph.active(activeNfa, nfaEdges);

        String info = "Langkah " + position + " / " + trace.size()
            + "   • DFA: " + (activeDfa == null ? "∅" : activeDfa)
            + "   • NFA aktif: " + ordered(activeNfa);
        if (position > 0) {
            TransitionStep step = trace.get(position - 1);
            info += "   • karakter '" + step.symbol() + "' pada indeks " + step.index();
        }
        stateInfo.setText(info);

        StringBuilder log = new StringBuilder();
        log.append("Awal DFA = ").append(compiled.dfa().start())
            .append("; NFA = ").append(ordered(nfaTrace.getFirst())).append('\n');
        for (int i = 0; i < position; i++) {
            log.append(trace.get(i)).append("; NFA aktif = ").append(ordered(nfaTrace.get(i + 1))).append('\n');
        }
        transitionLog.setText(log.toString());
        transitionLog.positionCaret(transitionLog.getLength());
    }

    @FXML
    private void play() {
        if (!normalizedInput().equals(simulated)) {
            simulate();
            return;
        }
        if (position >= trace.size()) {
            position = 0;
        }
        player.play(1.0 / speed.getValue(), this::next);
    }

    @FXML
    private void pause() {
        player.pause();
    }

    @FXML
    private void next() {
        if (position < trace.size()) {
            position++;
            render();
        } else {
            player.pause();
        }
    }

    @FXML
    private void previous() {
        player.pause();
        if (position > 0) {
            position--;
            render();
        }
    }

    @FXML
    private void reset() {
        player.pause();
        position = 0;
        render();
    }

    // ------------------------------------------------------------------
    // Contoh input
    // ------------------------------------------------------------------

    @FXML
    private void accepted() {
        if (compiled != null) {
            testInput.setText(acceptedExample(compiled.dfa()));
            simulate();
        }
    }

    /** Contoh ditolak: karakter pertama (mulai dari '!') yang tidak ada di alfabet. */
    @FXML
    private void rejected() {
        if (compiled != null) {
            char c = 33;
            while (compiled.dfa().alphabet().contains(c)) {
                c++;
            }
            testInput.setText(Character.toString(c));
            simulate();
        }
    }

    /** Mencari kata terpendek yang diterima DFA dengan BFS dari state awal. */
    private String acceptedExample(DFA dfa) {
        record Path(State state, String word) {}
        Queue<Path> pending = new ArrayDeque<>();
        Set<State> visited = new HashSet<>();
        pending.add(new Path(dfa.start(), ""));
        visited.add(dfa.start());

        while (!pending.isEmpty()) {
            Path path = pending.remove();
            if (dfa.accepting().contains(path.state())) {
                return path.word();
            }
            dfa.transitions().get(path.state()).forEach((symbol, target) -> {
                if (visited.add(target)) {
                    pending.add(new Path(target, path.word() + symbol));
                }
            });
        }
        return "";
    }

    // ------------------------------------------------------------------
    // Zoom
    // ------------------------------------------------------------------

    @FXML
    private void zoomIn() {
        scale(Math.min(2.5, zoom * 1.2));
    }

    @FXML
    private void zoomOut() {
        scale(Math.max(.15, zoom / 1.2));
    }

    @FXML
    private void fit() {
        ScrollPane scroll = tabs.getSelectionModel().getSelectedIndex() == NFA_TAB ? nfaScroll : dfaScroll;
        if (dfaGraph != null) {
            double width = scroll.getViewportBounds().getWidth();
            scale(Math.max(.15, Math.min(1, width / 1320)));
        }
    }

    private void scale(double value) {
        zoom = value;
        if (nfaGraph != null) {
            nfaGraph.setScaleX(zoom);
            nfaGraph.setScaleY(zoom);
            dfaGraph.setScaleX(zoom);
            dfaGraph.setScaleY(zoom);
        }
    }

    @Override
    public void close() {
        player.pause();
    }
}
