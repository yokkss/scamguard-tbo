package regex;

/**
 * Satu token hasil membaca Regex.
 *
 * @param type     jenis token (huruf biasa, kurung, atau operator)
 * @param value    karakter aslinya
 * @param position posisi karakter di Regex (mulai dari 0), dipakai untuk pesan error
 */
public record RegexToken(Type type, char value, int position) {

    public enum Type {
        LITERAL,   // huruf/karakter biasa, misalnya 'a'
        LEFT,      // (
        RIGHT,     // )
        OR,        // |
        STAR,      // *  nol kali atau lebih
        PLUS,      // +  satu kali atau lebih
        OPTIONAL,  // ?  nol atau satu kali
        CONCAT     // ·  penyambungan, disisipkan otomatis oleh parser
    }

    /** Operator unary (*, +, ?) hanya butuh satu operand di sebelah kirinya. */
    public boolean unary() {
        return type == Type.STAR || type == Type.PLUS || type == Type.OPTIONAL;
    }

    @Override
    public String toString() {
        if (type == Type.CONCAT) {
            return "·";
        }
        if (type == Type.LITERAL) {
            return "'" + value + "'";
        }
        return Character.toString(value);
    }
}
