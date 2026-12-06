package controller;

import service.AppContext;
import java.io.File;
import java.util.concurrent.Callable;
import java.util.function.Consumer;
import java.util.function.Function;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.concurrent.Task;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

/** Fungsi bantu kecil yang dipakai semua halaman (dialog, tabel, proses latar belakang). */
public final class Ui {

    private Ui() {}

    /**
     * Menjalankan action di thread latar belakang supaya UI tidak macet,
     * lalu memanggil done di thread UI setelah selesai.
     */
    public static <T> void work(AppContext app, String label, Callable<T> action, Consumer<T> done) {
        if (app.busy.get()) {
            return;
        }
        app.busy.set(true);
        app.status.set(label + "…");

        Task<T> task = new Task<>() {
            @Override
            protected T call() throws Exception {
                return action.call();
            }
        };
        task.setOnSucceeded(event -> {
            app.busy.set(false);
            app.status.set("Siap • " + label + " selesai");
            try {
                done.accept(task.getValue());
            } catch (Exception ex) {
                error(label, ex);
            }
        });
        task.setOnFailed(event -> {
            app.busy.set(false);
            app.status.set("Proses gagal • " + label);
            error(label, task.getException());
        });
        task.setOnCancelled(event -> {
            app.busy.set(false);
            app.status.set("Proses dibatalkan");
        });
        app.executor.submit(task);
    }

    // --- Dialog ---

    public static void error(String title, Throwable ex) {
        String message = ex.getMessage() == null ? ex.toString() : ex.getMessage();
        alert(Alert.AlertType.ERROR, title, message);
    }

    public static void info(String title, String message) {
        alert(Alert.AlertType.INFORMATION, title, message);
    }

    private static void alert(Alert.AlertType type, String title, String message) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(title);
        TextArea details = new TextArea(message);
        details.setEditable(false);
        details.setWrapText(true);
        details.setPrefSize(560, 180);
        alert.getDialogPane().setContent(details);
        style(alert);
        alert.showAndWait();
    }

    public static boolean confirm(String text) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, text, ButtonType.YES, ButtonType.NO);
        alert.setHeaderText("Konfirmasi perubahan");
        style(alert);
        return alert.showAndWait().orElse(ButtonType.NO) == ButtonType.YES;
    }

    public static void style(Dialog<?> dialog) {
        dialog.getDialogPane().getStylesheets().add(Ui.class.getResource("/css/main.css").toExternalForm());
    }

    // --- Komponen ---

    /** Menambah satu kolom ke tabel. value = cara mengambil isi kolom dari tiap baris. */
    public static <T> void column(TableView<T> table, String title, double width, Function<T, ?> value) {
        TableColumn<T, Object> column = new TableColumn<>(title);
        column.setCellValueFactory(row -> new ReadOnlyObjectWrapper<>(value.apply(row.getValue())));
        column.setPrefWidth(width);
        table.getColumns().add(column);
    }

    public static Label label(String text, String styleClass) {
        Label label = new Label(text);
        label.setWrapText(true);
        label.getStyleClass().add(styleClass);
        return label;
    }

    public static VBox card(String title, String text) {
        VBox box = new VBox(10, label(title, "card-title"), label(text, "muted"));
        box.getStyleClass().add("card");
        return box;
    }

    /** Dialog "Save as" untuk file CSV. Mengembalikan null jika dibatalkan. */
    public static File csvFile(Node node, String name) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Ekspor CSV");
        chooser.setInitialFileName(name);
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV (*.csv)", "*.csv"));
        return chooser.showSaveDialog(node.getScene().getWindow());
    }
}
