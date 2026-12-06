package controller;

import detector.MatchResult;
import model.AnalysisResult;
import service.AppContext;
import java.util.Arrays;
import javafx.fxml.FXML;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.input.Clipboard;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;

/** Halaman Message Scanner: tempel pesan → analisis → lihat skor dan frasa yang ditandai. */
public final class ScannerController implements PageController {

    private static final String EXAMPLE = "Selamat! Anda memenangkan hadiah. Segera transfer biaya admin.";

    private final AppContext app;

    @FXML private TextArea message;
    @FXML private Label counter;
    @FXML private Label score;
    @FXML private Label riskLevel;
    @FXML private Label advice;
    @FXML private ProgressBar riskBar;
    @FXML private CheckBox saveMessage;
    @FXML private VBox results;
    @FXML private VBox indicators;
    @FXML private TextFlow highlighted;
    @FXML private TableView<MatchResult> matches;

    public ScannerController(AppContext app) {
        this.app = app;
    }

    @FXML
    public void initialize() {
        message.textProperty().addListener((obs, old, text) -> counter.setText(text.length() + " / 10000 karakter"));

        Ui.column(matches, "Kategori", 190, MatchResult::category);
        Ui.column(matches, "Frasa asli", 250, MatchResult::text);
        Ui.column(matches, "Awal (inklusif)", 120, MatchResult::startIndex);
        Ui.column(matches, "Akhir (eksklusif)", 120, MatchResult::endIndex);

        // Tampilkan lagi hasil terakhir jika kembali ke halaman ini.
        if (app.lastAnalysis != null) {
            message.setText(app.lastAnalysis.input().original());
            show(app.lastAnalysis);
        }
    }

    private record Outcome(AnalysisResult result, Exception storageError) {}

    @FXML
    private void analyze() {
        String text = message.getText();
        boolean consent = saveMessage.isSelected();

        Ui.work(app, "Menganalisis pesan", () -> {
            AnalysisResult result = app.analysis.analyze(text, app.config);
            Exception storageError = null;
            try {
                app.history.add(result, consent);
            } catch (Exception ex) {
                storageError = ex;  // analisis tetap ditampilkan walau riwayat gagal disimpan
            }
            return new Outcome(result, storageError);
        }, outcome -> {
            app.lastAnalysis = outcome.result();
            show(outcome.result());
            if (outcome.storageError() != null) {
                Ui.error("Analisis selesai, riwayat gagal disimpan", outcome.storageError());
            }
        });
    }

    private void show(AnalysisResult result) {
        results.setVisible(true);
        results.setManaged(true);

        // Skor
        int value = result.risk().score();
        score.setText(value + " / 100");
        riskLevel.setText(result.risk().level());
        riskBar.setProgress(value / 100.0);

        // Kategori yang ditemukan
        indicators.getChildren().clear();
        result.risk().contributions().forEach((name, weight) ->
            indicators.getChildren().add(Ui.label(name + "   +" + weight, "indicator")));
        if (result.matches().isEmpty()) {
            indicators.getChildren().add(Ui.label("Tidak ada pola terdaftar yang ditemukan.", "muted"));
        }

        matches.getItems().setAll(result.matches());
        showHighlight(result);

        advice.setText(value == 0
            ? "Tetap periksa identitas pengirim melalui kanal resmi. Tidak adanya indikator tidak menjamin pesan aman."
            : "Jangan bagikan OTP, PIN, atau kata sandi. Tunda pembayaran, hindari tautan pengirim, dan konfirmasi melalui aplikasi/nomor resmi yang Anda cari sendiri.");
    }

    /** Menandai frasa yang cocok langsung dari indeks hasil matcher. Rentang yang tumpang tindih digabung. */
    private void showHighlight(AnalysisResult result) {
        String original = result.input().original();
        boolean[] marked = new boolean[original.length()];
        for (MatchResult m : result.matches()) {
            Arrays.fill(marked, m.startIndex(), m.endIndex(), true);
        }

        highlighted.getChildren().clear();
        int start = 0;
        while (start < original.length()) {
            // Ambil potongan teks yang statusnya sama (semua ditandai / semua tidak).
            int end = start + 1;
            while (end < original.length() && marked[end] == marked[start]) {
                end++;
            }
            String piece = original.substring(start, end);
            if (marked[start]) {
                addHighlighted(piece);
            } else {
                Text text = new Text(piece);
                text.getStyleClass().add("message-text");
                highlighted.getChildren().add(text);
            }
            start = end;
        }
    }

    /**
     * Frasa terdeteksi diberi latar kuning seperti stabilo.
     * Dipecah per kata supaya baris tetap bisa pindah (wrap) di tengah frasa.
     */
    private void addHighlighted(String piece) {
        for (String part : piece.split("(?<=\\s)|(?=\\s)")) {
            if (part.equals(" ")) {
                highlighted.getChildren().add(Ui.label(" ", "highlight"));  // spasi ikut distabilo
            } else if (part.isBlank()) {
                Text gap = new Text(part);  // newline/tab tetap teks biasa
                gap.getStyleClass().add("highlight-text");
                highlighted.getChildren().add(gap);
            } else {
                highlighted.getChildren().add(Ui.label(part, "highlight"));
            }
        }
    }

    @FXML
    private void reset() {
        message.clear();
        app.lastAnalysis = null;
        results.setVisible(false);
        results.setManaged(false);
        saveMessage.setSelected(false);
    }

    @FXML
    private void paste() {
        if (Clipboard.getSystemClipboard().hasString()) {
            message.setText(Clipboard.getSystemClipboard().getString());
        } else {
            Ui.info("Clipboard kosong", "Tidak ada teks pada clipboard.");
        }
    }

    @FXML
    private void example() {
        message.setText(EXAMPLE);
    }

    /** Buka Visualizer untuk kategori yang dipilih (atau yang pertama). */
    @FXML
    private void visualize() {
        MatchResult chosen = matches.getSelectionModel().getSelectedItem();
        if (chosen == null && !matches.getItems().isEmpty()) {
            chosen = matches.getItems().getFirst();
        }
        app.selectedPatternId = chosen == null ? null : chosen.patternId();
        app.navigate.accept("automata");
    }
}
