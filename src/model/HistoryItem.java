package model;

import java.util.List;

/** Satu baris riwayat. message bernilai null jika pengguna tidak mengizinkan isi pesan disimpan. */
public record HistoryItem(String id, String timestamp, int score, String level, List<String> categories, String message) {}
