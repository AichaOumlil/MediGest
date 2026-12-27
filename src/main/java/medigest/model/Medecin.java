package medigest.model;

/** Un médecin = une ligne de la table "medecin". */
public class Medecin {
    private final int id;
    private final String nom, prenom, specialite, telephone;

    public Medecin(int id, String nom, String prenom, String specialite, String telephone) {
        this.id = id; this.nom = nom; this.prenom = prenom;
        this.specialite = specialite; this.telephone = telephone;
    }
    public int getId() { return id; }
    public String getNom() { return nom; }
    public String getPrenom() { return prenom; }
    public String getSpecialite() { return specialite; }
    public String getTelephone() { return telephone; }
    public String getNomComplet() { return "Dr " + prenom + " " + nom; }

    @Override public String toString() { return getNomComplet() + " (" + specialite + ")"; }
    // deux objets avec le même id = le même médecin (nécessaire pour la ComboBox)
    @Override public boolean equals(Object o) { return o instanceof Medecin m && m.id == id; }
    @Override public int hashCode() { return id; }
}
