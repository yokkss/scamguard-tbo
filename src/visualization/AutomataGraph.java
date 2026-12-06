package visualization;

import automata.State;
import automata.Transition;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javafx.geometry.Point2D;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Line;
import javafx.scene.shape.Polygon;

/**
 * Diagram automata (NFA atau DFA): lingkaran untuk state, panah untuk transisi.
 * Dibuat langsung dari daftar state dan transisi milik automata yang sebenarnya.
 */
public final class AutomataGraph extends Pane {

    private record Pair(State from, State to) {}

    private final Map<State, StateNode> nodes = new LinkedHashMap<>();
    private final Map<Pair, TransitionEdge> edges = new LinkedHashMap<>();

    public AutomataGraph(Collection<State> states, List<Transition> transitions,
                         State start, Set<State> accepting, State dead) {
        Map<State, Point2D> positions = new GraphLayout().positions(states);

        // Beberapa simbol dengan asal-tujuan sama digabung jadi satu panah, misalnya "a,b".
        Map<Pair, List<String>> labels = new LinkedHashMap<>();
        for (Transition edge : transitions) {
            labels.computeIfAbsent(new Pair(edge.from(), edge.to()), key -> new ArrayList<>()).add(edge.label());
        }
        labels.forEach((pair, symbols) -> {
            TransitionEdge edge = new TransitionEdge(positions.get(pair.from), positions.get(pair.to), String.join(",", symbols));
            edge.secondary(pair.to.equals(dead));
            edges.put(pair, edge);
            getChildren().add(edge);
        });

        drawStartArrow(positions.get(start));

        positions.forEach((state, point) -> {
            StateNode node = new StateNode(state, accepting.contains(state), state.equals(dead));
            node.setLayoutX(point.getX());
            node.setLayoutY(point.getY());
            nodes.put(state, node);
            getChildren().add(node);
        });

        int rows = (states.size() + 7) / 8;
        setPrefSize(1310, Math.max(230, rows * 150 + 40));
        setMinSize(USE_PREF_SIZE, USE_PREF_SIZE);
        active(Set.of(start), Set.of());
    }

    /** Panah hijau kecil yang menunjuk state awal. */
    private void drawStartArrow(Point2D first) {
        Color green = Color.web("#1F6B52");
        Line line = new Line(first.getX() - 65, first.getY(), first.getX() - 28, first.getY());
        line.setStroke(green);
        Polygon head = new Polygon(
            first.getX() - 28, first.getY(),
            first.getX() - 38, first.getY() - 5,
            first.getX() - 38, first.getY() + 5);
        head.setFill(green);
        getChildren().addAll(line, head);
    }

    /** Menyorot state dan panah yang aktif pada langkah simulasi saat ini. */
    public void active(Set<State> activeStates, Set<Transition> activeTransitions) {
        nodes.forEach((state, node) -> node.active(activeStates.contains(state)));
        edges.values().forEach(edge -> edge.active(false));
        for (Transition transition : activeTransitions) {
            TransitionEdge edge = edges.get(new Pair(transition.from(), transition.to()));
            if (edge != null) {
                edge.active(true);
            }
        }
    }
}
