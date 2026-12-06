package controller;

/** Semua controller halaman. close() dipanggil saat pindah halaman. */
public interface PageController {

    default void close() {}
}
