package visualization;

import automata.State;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import javafx.geometry.Point2D;

/**
 * Menentukan posisi lingkaran state di diagram.
 * State disusun dalam grid 8 kolom secara berkelok (baris ganjil dibalik arahnya)
 * supaya state yang berurutan tetap berdekatan.
 */
public final class GraphLayout {

    private static final int COLUMNS = 8;

    public Map<State, Point2D> positions(Collection<State> states) {
        Map<State, Point2D> result = new LinkedHashMap<>();
        int i = 0;
        for (State state : states) {
            int row = i / COLUMNS;
            int column = i % COLUMNS;
            if (row % 2 == 1) {
                column = COLUMNS - 1 - column;
            }
            result.put(state, new Point2D(85 + column * 160, 90 + row * 150));
            i++;
        }
        return result;
    }
}
