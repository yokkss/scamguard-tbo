package visualization;

import javafx.geometry.Point2D;
import javafx.scene.Group;
import javafx.scene.control.Tooltip;
import javafx.scene.paint.Color;
import javafx.scene.shape.CubicCurveTo;
import javafx.scene.shape.MoveTo;
import javafx.scene.shape.Path;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.QuadCurveTo;
import javafx.scene.text.Text;

/** Panah transisi di diagram, lengkap dengan label simbolnya. */
public final class TransitionEdge extends Group {

    private static final Color NORMAL = Color.web("#A3A39C");
    private static final Color ACTIVE = Color.web("#1F6B52");

    private final Path path = new Path();
    private final Polygon arrow;
    /** Panah menuju dead state dibuat samar supaya diagram tidak ramai. */
    private boolean secondary;

    public TransitionEdge(Point2D from, Point2D to, String label) {
        Point2D end;
        Point2D control;
        Point2D labelAt;

        if (from.equals(to)) {
            // Self-loop: lengkungan di atas lingkaran.
            Point2D start = from.add(-18, -19);
            end = from.add(18, -19);
            path.getElements().addAll(
                new MoveTo(start.getX(), start.getY()),
                new CubicCurveTo(from.getX() - 65, from.getY() - 85, from.getX() + 65, from.getY() - 85, end.getX(), end.getY()));
            control = from.add(65, -85);
            labelAt = from.add(-15, -67);
        } else {
            // Panah biasa: garis melengkung dari tepi lingkaran asal ke tepi lingkaran tujuan.
            Point2D direction = to.subtract(from).normalize();
            Point2D start = from.add(direction.multiply(28));
            end = to.subtract(direction.multiply(30));
            double bend = to.getX() < from.getX() ? 45 : -24;
            control = start.midpoint(end).add(-direction.getY() * bend, direction.getX() * bend);
            path.getElements().addAll(
                new MoveTo(start.getX(), start.getY()),
                new QuadCurveTo(control.getX(), control.getY(), end.getX(), end.getY()));
            labelAt = start.multiply(.25).add(control.multiply(.5)).add(end.multiply(.25)).add(0, -7);
        }
        path.setFill(null);
        path.setStrokeWidth(1.3);

        // Kepala panah (segitiga kecil) di ujung garis.
        Point2D tangent = end.subtract(control).normalize();
        Point2D side = new Point2D(-tangent.getY(), tangent.getX());
        Point2D back = end.subtract(tangent.multiply(9));
        arrow = new Polygon(
            end.getX(), end.getY(),
            back.getX() + side.getX() * 4, back.getY() + side.getY() * 4,
            back.getX() - side.getX() * 4, back.getY() - side.getY() * 4);

        String visible = label.length() > 24 ? label.substring(0, 22) + "…" : label;
        Text text = new Text(visible);
        text.setX(labelAt.getX());
        text.setY(labelAt.getY());
        text.setFill(Color.web("#55554F"));
        text.setStyle("-fx-font-size: 11px;");

        getChildren().addAll(path, arrow, text);
        Tooltip.install(this, new Tooltip(label));
        active(false);
    }

    public void secondary(boolean value) {
        secondary = value;
        setOpacity(value ? .2 : 1);
    }

    /** Menyorot panah yang baru saja dilewati dalam simulasi. */
    public void active(boolean value) {
        Color color = value ? ACTIVE : NORMAL;
        path.setStroke(color);
        arrow.setFill(color);
        path.setStrokeWidth(value ? 3 : 1.3);
        setOpacity(value ? 1 : secondary ? .2 : 1);
    }
}
