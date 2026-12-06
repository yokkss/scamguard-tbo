package model;

/**
 * Satu aturan/kategori deteksi, misalnya A = "Penawaran hadiah".
 * Bobot ditambahkan ke skor jika regex-nya ditemukan di pesan.
 */
public record ScamPattern(String id, String name, String regex, String description, int weight, boolean active) {}
