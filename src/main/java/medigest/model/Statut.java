package medigest.model;

public enum Statut {
    CONFIRME("Confirmé"), EN_ATTENTE("En attente"), ANNULE("Annulé"), TERMINE("Terminé");

    private final String label;
    Statut(String label) { this.label = label; }

    /** classe CSS : s-confirme, s-en_attente, ... */
    public String css() { return "s-" + name().toLowerCase(); }

    @Override public String toString() { return label; }
}
