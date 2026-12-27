package medigest.patients;

public enum Sexe {
    FEMININ("Féminin"), MASCULIN("Masculin");

    private final String libelle;
    Sexe(String libelle) { this.libelle = libelle; }
    public String getLibelle() { return libelle; }
    @Override public String toString() { return libelle; }

    /** Accepte "Féminin" / "FEMININ" / "feminin"... (la colonne `sexe` stocke le libellé). */
    public static Sexe fromDb(String v) {
        if (v == null || v.isBlank()) return null;
        String s = v.trim().toUpperCase().replace('É', 'E');
        return s.startsWith("F") ? FEMININ : MASCULIN;
    }
}
