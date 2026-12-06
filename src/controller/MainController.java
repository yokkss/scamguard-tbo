package controller;

import service.AppContext;
import java.util.LinkedHashMap;
import java.util.Map;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.SVGPath;

/** Kerangka aplikasi: menu di kiri dan area halaman di kanan. */
public final class MainController {

    /** Daftar halaman: {nama file fxml, judul menu, ikon SVG}. */
    private static final String[][] PAGES = {
        {"dashboard",  "Dashboard",            "M2 2h7v7H2z M13 2h7v7h-7z M2 13h7v7H2z M13 13h7v7h-7z"},
        {"scanner",    "Message Scanner",      "M4 2h12v13H4z M16 14l6 6 M7 6h6 M7 10h4"},
        {"automata",   "Automata Visualizer",  "M3 11a3 3 0 1 0 6 0a3 3 0 1 0 -6 0 M15 11a3 3 0 1 0 6 0a3 3 0 1 0 -6 0 M9 11h6"},
        {"patterns",   "Pattern Library",      "M4 3h16v18H4z M8 7h8 M8 12h8 M8 17h5"},
        {"history",    "Riwayat Analisis",     "M4 6a9 9 0 1 1 -1 9 M4 1v6h6 M12 6v6l4 2"},
    };

    private final AppContext app;
    private final Map<String, Button> buttons = new LinkedHashMap<>();
    private PageController current;

    @FXML private VBox navigation;
    @FXML private StackPane content;
    @FXML private Label pageTitle;
    @FXML private Label status;
    @FXML private ProgressBar busy;

    public MainController(AppContext app) {
        this.app = app;
    }

    @FXML
    public void initialize() {
        app.navigate = this::navigate;

        for (String[] page : PAGES) {
            String id = page[0];
            SVGPath icon = new SVGPath();
            icon.setContent(page[2]);
            icon.getStyleClass().add("nav-icon");

            Button button = new Button(page[1], icon);
            button.getStyleClass().add("nav-button");
            button.setMaxWidth(Double.MAX_VALUE);
            button.setOnAction(event -> navigate(id));
            buttons.put(id, button);
            navigation.getChildren().add(button);
        }

        // Saat ada proses berjalan, tampilkan progress bar dan kunci halaman.
        status.textProperty().bind(app.status);
        busy.visibleProperty().bind(app.busy);
        busy.managedProperty().bind(app.busy);
        content.disableProperty().bind(app.busy);
        navigation.disableProperty().bind(app.busy);

        navigate("dashboard");
    }

    /** Memuat file /fxml/{page}.fxml dan menampilkannya. */
    public void navigate(String page) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/" + page + ".fxml"));
            // Setiap controller halaman menerima AppContext lewat constructor.
            loader.setControllerFactory(type -> {
                try {
                    return type.getConstructor(AppContext.class).newInstance(app);
                } catch (ReflectiveOperationException ex) {
                    throw new IllegalStateException(ex);
                }
            });
            Parent view = loader.load();

            if (current != null) {
                current.close();
            }
            current = loader.getController();
            content.getChildren().setAll(view);
            pageTitle.setText(buttons.get(page).getText());

            buttons.forEach((key, button) -> {
                button.getStyleClass().remove("selected");
                if (key.equals(page)) {
                    button.getStyleClass().add("selected");
                }
            });
        } catch (Exception ex) {
            Ui.error("Navigasi gagal", ex);
        }
    }

    public void close() {
        if (current != null) {
            current.close();
        }
    }
}
