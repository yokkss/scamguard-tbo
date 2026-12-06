package controller;

import model.HistoryItem;
import service.AppContext;
import storage.CsvExporter;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;

/** Halaman Riwayat Analisis: daftar, filter, detail, hapus, dan ekspor riwayat. */
public final class HistoryController implements PageController {

    private static final String ALL = "Semua";

    private final AppContext app;

    @FXML private TableView<HistoryItem> history;
    @FXML private ComboBox<String> filter;
    @FXML private Label storagePath;

    public HistoryController(AppContext app) {
        this.app = app;
    }

    @FXML
    public void initialize() {
        Ui.column(history, "Waktu", 250, HistoryItem::timestamp);
        Ui.column(history, "Skor", 60, HistoryItem::score);
        Ui.column(history, "Risiko", 150, HistoryItem::level);
        Ui.column(history, "Kategori", 310, h -> String.join(", ", h.categories()));
        Ui.column(history, "Isi pesan", 330, h -> h.message() == null ? "Tidak disimpan (privasi)" : h.message());
        history.setPlaceholder(new Label("Belum ada riwayat pada filter ini."));

        filter.getItems().setAll(ALL, "Tidak ada indikator", "Risiko rendah", "Risiko sedang", "Risiko tinggi");
        filter.valueProperty().addListener((obs, old, value) -> refresh());
        filter.getSelectionModel().selectFirst();

        storagePath.setText("Penyimpanan: " + app.storage.directory()
            + " • maksimum 1000 riwayat. Ekspor memakai baris sesuai filter.");
    }

    private void refresh() {
        String selected = filter.getValue();
        history.getItems().setAll(app.history.items().stream()
            .filter(h -> selected.equals(ALL) || h.level().equals(selected))
            .toList());
    }

    private HistoryItem selected(String hint) {
        HistoryItem item = history.getSelectionModel().getSelectedItem();
        if (item == null) {
            Ui.info("Pilih riwayat", hint);
        }
        return item;
    }

    @FXML
    private void detail() {
        HistoryItem item = selected("Pilih satu baris untuk melihat detail.");
        if (item == null) {
            return;
        }
        String message = item.message() == null
            ? "Isi pesan tidak disimpan. Hasil tidak dapat direkonstruksi dari metadata saja."
            : item.message();
        Ui.info("Detail analisis", item.timestamp()
            + "\n" + item.level() + " • " + item.score() + "/100"
            + "\n" + String.join("\n", item.categories())
            + "\n\n" + message);
    }

    @FXML
    private void delete() {
        HistoryItem item = selected("Pilih baris yang ingin dihapus.");
        if (item != null && Ui.confirm("Hapus riwayat terpilih?")) {
            List<HistoryItem> next = new ArrayList<>(app.history.items());
            next.remove(item);
            save(next);
        }
    }

    @FXML
    private void clear() {
        if (Ui.confirm("Hapus seluruh riwayat lokal? Tindakan ini tidak dapat dibatalkan.")) {
            save(List.of());
        }
    }

    private void save(List<HistoryItem> next) {
        Ui.work(app, "Memperbarui riwayat", () -> {
            app.history.replace(next);
            return true;
        }, done -> refresh());
    }

    @FXML
    private void export() {
        File file = Ui.csvFile(history, "scamguard-history.csv");
        if (file == null) {
            return;
        }
        List<List<String>> rows = new ArrayList<>();
        rows.add(List.of("ID", "Waktu", "Score", "Risiko", "Kategori", "Pesan (jika diizinkan)"));
        for (HistoryItem item : history.getItems()) {
            rows.add(List.of(
                item.id(),
                item.timestamp(),
                "" + item.score(),
                item.level(),
                String.join("; ", item.categories()),
                Objects.toString(item.message(), "")));
        }
        Ui.work(app, "Mengekspor riwayat", () -> {
            CsvExporter.write(file.toPath(), rows);
            return true;
        }, done -> Ui.info("CSV tersimpan", file.getAbsolutePath()));
    }
}
