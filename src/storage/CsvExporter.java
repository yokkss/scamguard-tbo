package storage;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;

/** Menyimpan tabel ke file CSV (bisa dibuka di Excel). */
public final class CsvExporter {

    private CsvExporter() {}

    public static void write(Path path, List<List<String>> rows) throws IOException {
        StringBuilder csv = new StringBuilder("﻿");  // BOM supaya Excel membaca UTF-8
        for (List<String> row : rows) {
            for (int i = 0; i < row.size(); i++) {
                if (i > 0) {
                    csv.append(',');
                }
                String value = protectFormula(Objects.toString(row.get(i), ""));
                csv.append('"').append(value.replace("\"", "\"\"")).append('"');
            }
            csv.append("\r\n");
        }

        Path target = path.toAbsolutePath();
        Path temporary = Files.createTempFile(target.getParent(), "scamguard-export-", ".tmp");
        try {
            Files.writeString(temporary, csv, StandardCharsets.UTF_8);
            JsonStorage.moveReplacing(temporary, target);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    /** Nilai yang diawali = + - @ diberi apostrof supaya tidak dijalankan sebagai rumus spreadsheet. */
    private static String protectFormula(String value) {
        int first = 0;
        while (first < value.length() && Character.isWhitespace(value.charAt(first))) {
            first++;
        }
        if (first < value.length()) {
            char c = value.charAt(first);
            if (c == '=' || c == '+' || c == '-' || c == '@') {
                return "'" + value;
            }
        }
        return value;
    }
}
