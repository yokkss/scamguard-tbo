package model;

import detector.MatchResult;
import detector.RiskEngine.Risk;
import detector.TextNormalizer.NormalizedText;
import java.util.List;

/** Hasil lengkap analisis satu pesan: teks, frasa yang ditemukan, dan skor risiko. */
public record AnalysisResult(NormalizedText input, List<MatchResult> matches, Risk risk) {}
