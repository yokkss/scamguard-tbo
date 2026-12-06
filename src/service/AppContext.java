package service;

import detector.RiskEngine;
import model.AnalysisResult;
import storage.JsonStorage;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

/**
 * Wadah bersama untuk semua halaman: service, konfigurasi, dan state sesi.
 * Dibuat sekali saat aplikasi mulai, lalu diberikan ke setiap controller.
 */
public final class AppContext {

    // --- Service ---
    public final JsonStorage storage = new JsonStorage(dataDirectory());
    public final PatternService patterns;
    public final AnalysisService analysis;
    public final HistoryService history;

    // --- State sesi ---
    public RiskEngine.Config config;
    public AnalysisResult lastAnalysis;
    public String selectedPatternId;
    public final List<String> warnings = new ArrayList<>();

    // --- UI ---
    public final BooleanProperty busy = new SimpleBooleanProperty(false);
    public final StringProperty status = new SimpleStringProperty("Siap • Pemrosesan lokal, tanpa koneksi server");
    public Consumer<String> navigate;
    /** Satu thread latar belakang supaya proses berat tidak membuat UI macet. */
    public final ExecutorService executor = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "scamguard-worker");
        thread.setDaemon(true);
        return thread;
    });

    public AppContext() throws Exception {
        // Jika file JSON rusak: tampilkan peringatan, pakai data default, dan jangan timpa file itu.
        PatternService loadedPatterns;
        try {
            loadedPatterns = new PatternService(storage);
        } catch (Exception ex) {
            storage.protect("patterns.json");
            warnings.add(ex.getMessage());
            loadedPatterns = new PatternService(storage, true);
        }
        patterns = loadedPatterns;

        HistoryService loadedHistory;
        try {
            loadedHistory = new HistoryService(storage);
        } catch (Exception ex) {
            storage.protect("history.json");
            warnings.add(ex.getMessage());
            loadedHistory = new HistoryService(storage, true);
        }
        history = loadedHistory;

        try {
            config = storage.read("risk-config.json", RiskEngine.Config.class, RiskEngine.Config.defaults());
        } catch (Exception ex) {
            storage.protect("risk-config.json");
            warnings.add(ex.getMessage());
            config = RiskEngine.Config.defaults();
        }

        analysis = new AnalysisService(patterns);
    }

    /** Dipanggil setelah pola/threshold berubah: hasil analisis lama sudah tidak berlaku. */
    public void rulesChanged() {
        lastAnalysis = null;
    }

    private static Path dataDirectory() {
        String fallback = System.getProperty("user.home") + "/.scamguard";
        return Path.of(System.getProperty("scamguard.dataDir", fallback));
    }
}
