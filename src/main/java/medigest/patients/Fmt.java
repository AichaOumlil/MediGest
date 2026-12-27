package medigest.patients;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public final class Fmt {
    private static final DateTimeFormatter COURT = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.FRENCH);
    private static final DateTimeFormatter NUM = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private Fmt() {}

    /** 10 déc. 2026 */
    public static String date(LocalDate d) { return d == null ? "—" : COURT.format(d); }

    /** 14/03/1995 */
    public static String dateNumerique(LocalDate d) { return d == null ? "—" : NUM.format(d); }

    /** 0612345678 -> 06 12 34 56 78 */
    public static String telephone(String t) {
        if (t == null || t.isBlank()) return "—";
        String d = t.replaceAll("\\s", "");
        if (d.length() != 10) return t;
        return d.replaceAll("(\\d{2})(?=\\d)", "$1 ");
    }

    public static String texte(String s) { return s == null || s.isBlank() ? "—" : s; }
}
