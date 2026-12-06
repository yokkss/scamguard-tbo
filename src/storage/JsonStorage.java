package storage;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashSet;
import java.util.Set;

/**
 * Membaca dan menulis file JSON di folder data (default: ~/.scamguard).
 * File yang rusak tidak akan ditimpa supaya isinya tidak hilang.
 */
public final class JsonStorage {

    private final Path directory;
    private final ObjectMapper mapper = new ObjectMapper();
    /** Nama file yang gagal dibaca; file ini tidak boleh ditimpa. */
    private final Set<String> damaged = new HashSet<>();

    public JsonStorage(Path directory) {
        this.directory = directory;
    }

    public Path directory() {
        return directory;
    }

    public void protect(String name) {
        damaged.add(name);
    }

    /** Membaca file; jika belum ada, kembalikan fallback. */
    public synchronized <T> T read(String name, Class<T> type, T fallback) throws IOException {
        Path file = directory.resolve(name);
        if (!Files.exists(file)) {
            return fallback;
        }
        try {
            T value = mapper.readValue(file.toFile(), type);
            if (value == null) {
                throw new IOException("JSON null tidak valid.");
            }
            return value;
        } catch (IOException | RuntimeException ex) {
            damaged.add(name);
            throw new IOException("Gagal membaca " + file + ". File dipertahankan; perbaiki/pindahkan lalu mulai ulang.", ex);
        }
    }

    /** Menulis ke file sementara dulu, lalu dipindah, supaya file lama tidak rusak jika gagal di tengah jalan. */
    public synchronized void write(String name, Object value) throws IOException {
        if (damaged.contains(name)) {
            throw new IOException("File " + name + " rusak; tidak ditimpa. Perbaiki/pindahkan lalu mulai ulang.");
        }
        Files.createDirectories(directory);
        Path temp = Files.createTempFile(directory, name, ".tmp");
        try {
            mapper.writerWithDefaultPrettyPrinter().writeValue(temp.toFile(), value);
            moveReplacing(temp, directory.resolve(name));
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    /** Membaca file bawaan dari resources/data. */
    public <T> T resource(String name, Class<T> type) throws IOException {
        try (var stream = JsonStorage.class.getResourceAsStream("/data/" + name)) {
            if (stream == null) {
                throw new IOException("Resource hilang: " + name);
            }
            return mapper.readValue(stream, type);
        }
    }

    static void moveReplacing(Path from, Path to) throws IOException {
        try {
            Files.move(from, to, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException ex) {
            Files.move(from, to, StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
