package service;

import model.AnalysisResult;
import model.HistoryItem;
import storage.JsonStorage;
import java.io.IOException;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Menyimpan riwayat analisis ke history.json.
 * Isi pesan hanya disimpan jika pengguna mencentang izin.
 */
public final class HistoryService {

    private static final int MAX_ITEMS = 1000;

    private final JsonStorage storage;
    private List<HistoryItem> items;

    public HistoryService(JsonStorage storage) throws IOException {
        this(storage, false);
    }

    /** @param emptyOnly true = mulai dengan riwayat kosong (dipakai jika file rusak) */
    public HistoryService(JsonStorage storage, boolean emptyOnly) throws IOException {
        this.storage = storage;
        items = emptyOnly
            ? List.of()
            : List.of(storage.read("history.json", HistoryItem[].class, new HistoryItem[0]));

        boolean invalid = items.size() > MAX_ITEMS || items.stream().anyMatch(this::isInvalid);
        if (invalid) {
            throw new IOException("Data history.json tidak valid; perbaiki file lalu mulai ulang.");
        }
    }

    private boolean isInvalid(HistoryItem item) {
        return item == null
            || item.id() == null
            || item.timestamp() == null
            || item.level() == null
            || item.categories() == null
            || item.score() < 0
            || item.score() > 100;
    }

    public List<HistoryItem> items() {
        return items;
    }

    public void add(AnalysisResult result, boolean saveMessage) throws IOException {
        if (items.size() >= MAX_ITEMS) {
            throw new IOException("Riwayat penuh (1000). Ekspor/hapus riwayat untuk menyimpan analisis baru.");
        }
        HistoryItem item = new HistoryItem(
            UUID.randomUUID().toString(),
            OffsetDateTime.now().toString(),
            result.risk().score(),
            result.risk().level(),
            List.copyOf(result.risk().contributions().keySet()),
            saveMessage ? result.input().original() : null
        );
        List<HistoryItem> next = new ArrayList<>(items);
        next.addFirst(item);  // terbaru di atas
        replace(next);
    }

    public void replace(List<HistoryItem> next) throws IOException {
        storage.write("history.json", next);
        items = List.copyOf(next);
    }
}
