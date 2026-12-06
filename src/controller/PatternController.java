package controller;

import automata.DFASimulator;
import detector.PatternMatcher;
import detector.RiskEngine;
import detector.TextNormalizer;
import model.ScamPattern;
import service.AppContext;
import java.util.ArrayList;
import java.util.List;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.GridPane;

/** Halaman Pattern Library: tambah/edit/hapus pola, uji pola, dan atur threshold. */
public final class PatternController implements PageController {

    private final AppContext app;

    /** Satu baris tabel: pola beserta jumlah state NFA dan DFA-nya. */
    private record Row(ScamPattern pattern, int nfa, int dfa) {}

    @FXML private TableView<Row> patterns;
    @FXML private Label description;
    @FXML private Label configLabel;

    public PatternController(AppContext app) {
        this.app = app;
    }

    @FXML
    public void initialize() {
        Ui.column(patterns, "ID", 60, r -> r.pattern().id());
        Ui.column(patterns, "Kategori", 190, r -> r.pattern().name());
        Ui.column(patterns, "Regex", 330, r -> r.pattern().regex());
        Ui.column(patterns, "Bobot", 70, r -> r.pattern().weight());
        Ui.column(patterns, "NFA", 65, Row::nfa);
        Ui.column(patterns, "DFA", 65, Row::dfa);
        Ui.column(patterns, "Status", 90, r -> r.pattern().active() ? "Aktif" : "Nonaktif");

        patterns.getSelectionModel().selectedItemProperty().addListener((obs, old, row) ->
            description.setText(row == null ? "Pilih kategori untuk melihat deskripsi." : row.pattern().description()));
        refresh();
    }

    private void refresh() {
        configLabel.setText("Threshold sedang: " + app.config.mediumThreshold()
            + " · tinggi: " + app.config.highThreshold()
            + " · prediksi biner: " + app.config.binaryThreshold());

        Ui.work(app, "Memuat pola", () -> {
            List<Row> rows = new ArrayList<>();
            for (ScamPattern p : app.patterns.patterns()) {
                var compiled = app.patterns.compile(p.regex());
                rows.add(new Row(p, compiled.nfa().states().size(), compiled.dfa().states().size()));
            }
            return rows;
        }, rows -> patterns.getItems().setAll(rows));
    }

    private ScamPattern selected() {
        Row row = patterns.getSelectionModel().getSelectedItem();
        if (row == null) {
            Ui.info("Pilih pola", "Pilih baris kategori terlebih dahulu.");
            return null;
        }
        return row.pattern();
    }

    /** Menyimpan daftar pola baru, lalu memuat ulang tabel. */
    private void save(List<ScamPattern> next) {
        Ui.work(app, "Memperbarui aturan", () -> {
            app.patterns.replace(next);
            return true;
        }, done -> {
            app.rulesChanged();
            refresh();
        });
    }

    // ------------------------------------------------------------------
    // Tambah / Edit
    // ------------------------------------------------------------------

    @FXML
    private void add() {
        editDialog(null);
    }

    @FXML
    private void edit() {
        ScamPattern p = selected();
        if (p != null) {
            editDialog(p);
        }
    }

    /** @param existing pola yang diedit, atau null untuk pola baru */
    private void editDialog(ScamPattern existing) {
        boolean isNew = existing == null;
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle(isNew ? "Tambah pola" : "Edit pola");
        dialog.setHeaderText("Regex pemindai tidak boleh menerima string kosong.");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.APPLY, ButtonType.CANCEL);
        Ui.style(dialog);

        TextField id = new TextField(isNew ? "" : existing.id());
        TextField name = new TextField(isNew ? "" : existing.name());
        TextField regex = new TextField(isNew ? "" : existing.regex());
        TextArea detail = new TextArea(isNew ? "" : existing.description());
        Spinner<Integer> weight = new Spinner<>(0, 100, isNew ? 25 : existing.weight());
        CheckBox active = new CheckBox("Aktif");
        active.setSelected(isNew || existing.active());

        // ID dipakai oleh pengujian GUI untuk menemukan field.
        id.setId("patternId");
        name.setId("patternName");
        regex.setId("patternRegex");
        detail.setId("patternDescription");
        id.setAccessibleText("ID kategori");
        name.setAccessibleText("Nama kategori");
        regex.setAccessibleText("Regular Expression");
        detail.setAccessibleText("Deskripsi pola");

        id.setDisable(!isNew);  // ID tidak boleh diubah saat edit
        regex.setPrefWidth(470);
        regex.setTooltip(new Tooltip("Literal, |, *, +, ?, grouping, dan escape tanda baca. Spasi adalah literal."));
        detail.setPrefRowCount(3);
        detail.setWrapText(true);

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(12);
        grid.addRow(0, new Label("ID"), id);
        grid.addRow(1, new Label("Kategori"), name);
        grid.addRow(2, new Label("Regex"), regex);
        grid.addRow(3, new Label("Deskripsi"), detail);
        grid.addRow(4, new Label("Bobot"), weight);
        grid.add(active, 1, 5);
        dialog.getDialogPane().setContent(grid);

        // Selama menyimpan, tombol dikunci dan dialog tidak bisa ditutup.
        Button apply = (Button) dialog.getDialogPane().lookupButton(ButtonType.APPLY);
        apply.disableProperty().bind(app.busy);
        dialog.getDialogPane().lookupButton(ButtonType.CANCEL).disableProperty().bind(app.busy);
        dialog.setOnCloseRequest(event -> {
            if (app.busy.get()) {
                event.consume();
            }
        });

        // Dialog baru ditutup setelah pola berhasil divalidasi dan disimpan.
        apply.addEventFilter(ActionEvent.ACTION, event -> {
            event.consume();
            ScamPattern value = new ScamPattern(id.getText().strip(), name.getText().strip(), regex.getText(),
                detail.getText().strip(), weight.getValue(), active.isSelected());
            List<ScamPattern> next = new ArrayList<>(app.patterns.patterns());
            if (!isNew) {
                next.remove(existing);
            }
            next.add(value);

            Ui.work(app, "Menyimpan pola", () -> {
                app.patterns.replace(next);
                return true;
            }, done -> {
                app.rulesChanged();
                dialog.close();
                refresh();
            });
        });
        dialog.showAndWait();
    }

    // ------------------------------------------------------------------
    // Hapus / Aktif-nonaktif / Reset
    // ------------------------------------------------------------------

    @FXML
    private void delete() {
        ScamPattern p = selected();
        if (p != null && Ui.confirm("Hapus kategori " + p.name() + "?")) {
            List<ScamPattern> next = new ArrayList<>(app.patterns.patterns());
            next.remove(p);
            save(next);
        }
    }

    @FXML
    private void toggle() {
        ScamPattern p = selected();
        if (p == null) {
            return;
        }
        List<ScamPattern> next = new ArrayList<>(app.patterns.patterns());
        ScamPattern toggled = new ScamPattern(p.id(), p.name(), p.regex(), p.description(), p.weight(), !p.active());
        next.set(next.indexOf(p), toggled);
        save(next);
    }

    @FXML
    private void defaults() {
        if (!Ui.confirm("Kembalikan enam pola bawaan? Pola kustom akan diganti.")) {
            return;
        }
        try {
            save(app.patterns.defaults());
        } catch (Exception ex) {
            Ui.error("Reset pola", ex);
        }
    }

    // ------------------------------------------------------------------
    // Preview / Uji pola / Threshold
    // ------------------------------------------------------------------

    @FXML
    private void preview() {
        ScamPattern p = selected();
        if (p != null) {
            app.selectedPatternId = p.id();
            app.navigate.accept("automata");
        }
    }

    @FXML
    private void test() {
        ScamPattern p = selected();
        if (p == null) {
            return;
        }
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Uji pola");
        dialog.setHeaderText(p.name());
        dialog.setContentText("Input uji:");
        Ui.style(dialog);

        dialog.showAndWait().ifPresent(input -> Ui.work(app, "Menguji pola", () -> {
            var compiled = app.patterns.compile(p.regex());
            var normalized = new TextNormalizer().normalize(input);
            var found = new PatternMatcher().find(p, compiled.dfa(), normalized, new PatternMatcher.Budget());
            boolean wholeAccepted = new DFASimulator(compiled.dfa()).accepts(normalized.text());
            return "Penerimaan seluruh input: " + wholeAccepted
                + "\nKecocokan substring berbatas kata: " + found.size()
                + "\n" + String.join("\n", found.stream().map(Object::toString).toList());
        }, result -> Ui.info("Hasil uji pola", result)));
    }

    @FXML
    private void configure() {
        Dialog<RiskEngine.Config> dialog = new Dialog<>();
        dialog.setTitle("Threshold risiko");
        dialog.setHeaderText("Nilai 1–100; threshold tinggi harus lebih besar dari sedang.");
        Ui.style(dialog);

        Spinner<Integer> medium = new Spinner<>(1, 99, app.config.mediumThreshold());
        Spinner<Integer> high = new Spinner<>(2, 100, app.config.highThreshold());
        Spinner<Integer> binary = new Spinner<>(1, 100, app.config.binaryThreshold());

        GridPane grid = new GridPane();
        grid.setVgap(12);
        grid.setHgap(12);
        grid.addRow(0, new Label("Sedang"), medium);
        grid.addRow(1, new Label("Tinggi"), high);
        grid.addRow(2, new Label("Prediksi biner"), binary);
        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        dialog.getDialogPane().lookupButton(ButtonType.OK).addEventFilter(ActionEvent.ACTION, event -> {
            if (medium.getValue() >= high.getValue()) {
                event.consume();
                Ui.info("Threshold tidak valid", "Threshold tinggi harus lebih besar dari sedang.");
            }
        });
        dialog.setResultConverter(button -> button == ButtonType.OK
            ? new RiskEngine.Config(medium.getValue(), high.getValue(), binary.getValue())
            : null);

        dialog.showAndWait().ifPresent(config -> Ui.work(app, "Menyimpan threshold", () -> {
            app.storage.write("risk-config.json", config);
            return config;
        }, value -> {
            app.config = value;
            app.rulesChanged();
            refresh();
        }));
    }
}
