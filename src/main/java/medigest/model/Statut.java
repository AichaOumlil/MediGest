package medigest.model;

/**
 * Les 4 statuts possibles d'un rendez-vous.
 * Chaque valeur a un libellé (ce que l'utilisateur voit à l'écran).
 * Dans la base MySQL, on stocke le NOM de la valeur (ex : "EN_ATTENTE"), pas le libellé.
 */
public enum Statut {
    CONFIRME("Confirmé"), EN_ATTENTE("En attente"), ANNULE("Annulé"), TERMINE("Terminé");

    private final String label;   // texte affiché à l'écran
    Statut(String label) { this.label = label; }

    /** Nom de la classe CSS associée (voir style.css) : s-confirme, s-en_attente, ... → couleur du badge. */
    public String css() { return "s-" + name().toLowerCase(); }

    /** toString() renvoie le libellé : c'est ce qui s'affiche dans les ComboBox et les badges. */
    @Override public String toString() { return label; }
}
