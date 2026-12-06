package controller;

import model.HistoryItem;
import service.AppContext;
import java.util.List;
import javafx.fxml.FXML;
import javafx.scene.chart.PieChart;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;

/** Halaman Dashboard: ringkasan statistik dari riwayat tersimpan. */
public final class DashboardController implements PageController {

    private final AppContext app;

    @FXML private FlowPane statistics;
    @FXML private PieChart distribution;
    @FXML private VBox activity;

    public DashboardController(AppContext app) {
        this.app = app;
    }

    @FXML
    public void initialize() {
        List<HistoryItem> items = app.history.items();
        long none = 0, low = 0, medium = 0, high = 0;
        for (HistoryItem item : items) {
            switch (item.level()) {
                case "Tidak ada indikator" -> none++;
                case "Risiko rendah" -> low++;
                case "Risiko sedang" -> medium++;
                case "Risiko tinggi" -> high++;
                default -> { }
            }
        }
        long activeCategories = app.patterns.patterns().stream().filter(p -> p.active()).count();

        statistics.getChildren().addAll(
            stat("Pesan dianalisis", items.size()),
            stat("Risiko rendah", low),
            stat("Risiko sedang", medium),
            stat("Risiko tinggi", high),
            stat("Kategori aktif", activeCategories));

        if (items.isEmpty()) {
            distribution.setVisible(false);
            distribution.setManaged(false);
            activity.getChildren().add(Ui.card("Belum ada analisis",
                "Analisis pesan pertama untuk melihat statistik dan aktivitas. Statistik bersumber dari riwayat tersimpan."));
            return;
        }

        distribution.getData().addAll(
            new PieChart.Data("Tanpa indikator", none),
            new PieChart.Data("Rendah", low),
            new PieChart.Data("Sedang", medium),
            new PieChart.Data("Tinggi", high));

        // Empat aktivitas terakhir
        items.stream().limit(4).forEach(item -> activity.getChildren().add(Ui.card(
            item.level() + " · " + item.score() + "/100",
            item.timestamp() + "\n" + String.join(", ", item.categories()))));
    }

    /** Kartu statistik: label kecil di atas, angka besar di bawah. */
    private VBox stat(String label, long value) {
        VBox box = new VBox(4, Ui.label(label, "muted"), Ui.label(Long.toString(value), "stat-value"));
        box.getStyleClass().add("card");
        return box;
    }

    @FXML
    private void scan() {
        app.navigate.accept("scanner");
    }
}
