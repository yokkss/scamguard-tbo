package visualization;

import automata.State;
import javafx.scene.Group;
import javafx.scene.control.Tooltip;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.text.Text;

/** Lingkaran state di diagram. Accepting state digambar dengan lingkaran ganda. */
public final class StateNode extends Group {

    // Warna mengikuti tema terang di main.css: putih, tinta, aksen hijau, stabilo kuning.
    private static final Color NORMAL_STROKE = Color.web("#8A8A83");
    private static final Color ACTIVE_FILL = Color.web("#FFE58A");
    private static final Color ACTIVE_STROKE = Color.web("#1C1C1A");

    private final Circle circle = new Circle(26);
    private final Color normalFill;

    public StateNode(State state, boolean accepting, boolean dead) {
        normalFill = dead ? Color.web("#EDEDEA") : Color.WHITE;
        circle.setFill(normalFill);
        circle.setStroke(NORMAL_STROKE);
        circle.setStrokeWidth(1.5);
        getChildren().add(circle);

        if (accepting) {
            Circle inner = new Circle(21);
            inner.setFill(Color.TRANSPARENT);
            inner.setStroke(Color.web("#1F6B52"));
            inner.setStrokeWidth(1.5);
            getChildren().add(inner);
        }

        Text label = new Text(state.toString());
        label.setFill(Color.web("#1C1C1A"));
        label.setX(-label.getLayoutBounds().getWidth() / 2);
        label.setY(5);
        getChildren().add(label);

        String tooltip = state + (accepting ? " • accepting" : "") + (dead ? " • dead" : "");
        Tooltip.install(this, new Tooltip(tooltip));
    }

    /** Menyorot state yang sedang aktif dalam simulasi. */
    public void active(boolean value) {
        circle.setFill(value ? ACTIVE_FILL : normalFill);
        circle.setStroke(value ? ACTIVE_STROKE : NORMAL_STROKE);
    }
}
