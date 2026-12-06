package detector;

import model.ScamPattern;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * LANGKAH 7: Menghitung skor risiko.
 *
 *   skor = min(100, jumlah bobot setiap KATEGORI yang ditemukan)
 *
 * Kategori yang muncul berkali-kali tetap dihitung sekali.
 * Tingkat risiko: 0 = tidak ada indikator, di bawah "sedang" = rendah,
 * di bawah "tinggi" = sedang, sisanya = tinggi.
 */
public final class RiskEngine {

    /** Batas-batas skor. Default: sedang 35, tinggi 70, mencurigakan jika skor ≥ 35. */
    public record Config(int mediumThreshold, int highThreshold, int binaryThreshold) {
        public Config {
            boolean valid = mediumThreshold >= 1
                && highThreshold > mediumThreshold
                && highThreshold <= 100
                && binaryThreshold >= 1
                && binaryThreshold <= 100;
            if (!valid) {
                throw new IllegalArgumentException("Threshold harus 1 ≤ sedang < tinggi ≤ 100; biner 1–100.");
            }
        }

        public static Config defaults() {
            return new Config(35, 70, 35);
        }
    }

    /**
     * @param score         skor 0–100
     * @param level         teks tingkat risiko
     * @param suspicious    true jika skor ≥ binaryThreshold
     * @param contributions kategori yang ditemukan beserta bobotnya
     */
    public record Risk(int score, String level, boolean suspicious, Map<String, Integer> contributions) {}

    private final Config config;

    public RiskEngine(Config config) {
        this.config = config;
    }

    public Risk calculate(List<ScamPattern> patterns, List<MatchResult> matches) {
        Set<String> foundIds = new LinkedHashSet<>();
        for (MatchResult match : matches) {
            foundIds.add(match.patternId());
        }

        Map<String, Integer> contributions = new LinkedHashMap<>();
        int sum = 0;
        for (ScamPattern pattern : patterns) {
            if (pattern.active() && foundIds.contains(pattern.id())) {
                sum += pattern.weight();
                contributions.put(pattern.name() + " (" + pattern.id() + ")", pattern.weight());
            }
        }

        int score = Math.min(100, sum);
        boolean suspicious = score >= config.binaryThreshold();
        return new Risk(score, levelOf(score), suspicious, Collections.unmodifiableMap(contributions));
    }

    private String levelOf(int score) {
        if (score == 0) {
            return "Tidak ada indikator";
        }
        if (score < config.mediumThreshold()) {
            return "Risiko rendah";
        }
        if (score < config.highThreshold()) {
            return "Risiko sedang";
        }
        return "Risiko tinggi";
    }
}
