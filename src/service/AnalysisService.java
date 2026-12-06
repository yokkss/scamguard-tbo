package service;

import detector.MatchResult;
import detector.PatternMatcher;
import detector.RiskEngine;
import detector.TextNormalizer;
import model.AnalysisResult;
import model.ScamPattern;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Menganalisis satu pesan dari awal sampai akhir:
 *   1. normalisasi teks
 *   2. cari frasa untuk setiap pola aktif (pakai DFA)
 *   3. hitung skor risiko
 */
public final class AnalysisService {

    private final PatternService patterns;

    public AnalysisService(PatternService patterns) {
        this.patterns = patterns;
    }

    public AnalysisResult analyze(String message, RiskEngine.Config config) {
        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException("Masukkan pesan terlebih dahulu.");
        }
        if (message.length() > PatternMatcher.MAX_MESSAGE_LENGTH) {
            throw new IllegalArgumentException("Pesan maksimal 10000 karakter.");
        }

        // 1. Normalisasi
        var input = new TextNormalizer().normalize(message);
        if (input.text().isEmpty()) {
            throw new IllegalArgumentException("Pesan hanya berisi whitespace.");
        }

        // 2. Cari frasa per pola aktif
        List<ScamPattern> snapshot = List.copyOf(patterns.patterns());
        List<MatchResult> matches = new ArrayList<>();
        var budget = new PatternMatcher.Budget();
        for (ScamPattern pattern : snapshot) {
            if (pattern.active()) {
                var dfa = patterns.compile(pattern.regex()).dfa();
                matches.addAll(new PatternMatcher().find(pattern, dfa, input, budget));
            }
        }
        matches.sort(Comparator.comparingInt(MatchResult::startIndex).thenComparing(MatchResult::patternId));

        // 3. Skor risiko
        var risk = new RiskEngine(config).calculate(snapshot, matches);
        return new AnalysisResult(input, List.copyOf(matches), risk);
    }
}
