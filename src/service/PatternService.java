package service;

import automata.DFA;
import automata.NFA;
import automata.SubsetConstruction;
import automata.ThompsonConstruction;
import detector.TextNormalizer;
import model.ScamPattern;
import regex.RegexParser;
import storage.JsonStorage;
import java.io.IOException;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Mengelola daftar pola (patterns.json) dan mengompilasi regex menjadi automata.
 *
 * Alur kompilasi:  Regex → Parser → Postfix → Thompson (ε-NFA) → Subset Construction (DFA)
 */
public final class PatternService {

    public static final int MAX_PATTERNS = 32;
    private static final int MAX_CACHE = 64;

    private final JsonStorage storage;
    /** Hasil kompilasi disimpan supaya regex yang sama tidak dikompilasi berulang kali. */
    private final Map<String, CompiledPattern> cache = new LinkedHashMap<>();
    private List<ScamPattern> patterns;

    public PatternService(JsonStorage storage) throws IOException {
        this(storage, false);
    }

    /** @param defaultsOnly true = abaikan patterns.json dan pakai enam pola bawaan */
    public PatternService(JsonStorage storage, boolean defaultsOnly) throws IOException {
        this.storage = storage;
        if (defaultsOnly) {
            patterns = defaults();
        } else {
            ScamPattern[] fallback = defaults().toArray(ScamPattern[]::new);
            patterns = List.of(storage.read("patterns.json", ScamPattern[].class, fallback));
        }
        validateAll(patterns);
    }

    public List<ScamPattern> patterns() {
        return patterns;
    }

    /** Enam pola bawaan dari resources/data/default-patterns.json. */
    public List<ScamPattern> defaults() throws IOException {
        return List.of(storage.resource("default-patterns.json", ScamPattern[].class));
    }

    /** Regex → ε-NFA → DFA. */
    public synchronized CompiledPattern compile(String regex) {
        if (regex == null) {
            throw new IllegalArgumentException("Regex wajib diisi.");
        }
        String key = TextNormalizer.lowercase(regex);
        CompiledPattern cached = cache.get(key);
        if (cached != null) {
            return cached;
        }

        RegexParser.ParsedRegex parsed = new RegexParser().parse(key);
        NFA nfa = new ThompsonConstruction().build(parsed.postfix());
        DFA dfa = new SubsetConstruction().build(nfa);

        if (dfa.accepting().contains(dfa.start())) {
            throw new IllegalArgumentException("Pola menerima string kosong; tidak boleh digunakan untuk pemindaian.");
        }

        CompiledPattern compiled = new CompiledPattern(parsed, nfa, dfa);
        if (cache.size() >= MAX_CACHE) {
            cache.remove(cache.keySet().iterator().next());  // buang entri paling lama
        }
        cache.put(key, compiled);
        return compiled;
    }

    /** Memeriksa semua pola: ID unik, panjang teks, bobot 0–100, dan regex bisa dikompilasi. */
    public void validateAll(List<ScamPattern> values) {
        if (values.size() > MAX_PATTERNS) {
            throw new IllegalArgumentException("Maksimal 32 kategori.");
        }
        Set<String> ids = new HashSet<>();
        for (ScamPattern p : values) {
            boolean missingField = p == null
                || p.id() == null || p.id().isBlank()
                || p.name() == null || p.name().isBlank()
                || p.description() == null;
            boolean tooLong = !missingField
                && (p.id().length() > 40 || p.name().length() > 100 || p.description().length() > 1000);
            if (missingField || tooLong) {
                throw new IllegalArgumentException("ID/nama wajib diisi; batas ID 40, nama 100, deskripsi 1000 karakter.");
            }
            if (!ids.add(p.id())) {
                throw new IllegalArgumentException("ID kategori harus unik.");
            }
            if (p.weight() < 0 || p.weight() > 100) {
                throw new IllegalArgumentException("Bobot harus 0–100.");
            }
            compile(p.regex());
        }
    }

    /** Menyimpan daftar pola baru. Cache dikosongkan supaya automata lama tidak terpakai. */
    public synchronized void replace(List<ScamPattern> values) throws IOException {
        validateAll(values);
        storage.write("patterns.json", values);
        patterns = List.copyOf(values);
        cache.clear();
    }
}
