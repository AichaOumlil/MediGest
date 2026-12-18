package medigest.patients;

/** Utilisateur actuellement connecté. */
public final class Session {
    private static Utilisateur utilisateur;
    private Session() {}
    public static Utilisateur get() { return utilisateur; }
    public static void set(Utilisateur u) { utilisateur = u; }
    public static void clear() { utilisateur = null; }
}
