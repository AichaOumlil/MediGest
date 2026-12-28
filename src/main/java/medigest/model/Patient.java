package medigest.model;

import java.util.Objects;

public class Patient {
    private final int id;
    private final String nom, prenom;

    public Patient(int id, String nom, String prenom) {
        this.id = id; this.nom = nom; this.prenom = prenom;
    }
    public int getId() { return id; }
    public String getNom() { return nom; }
    public String getPrenom() { return prenom; }
    public String getNomComplet() { return prenom + " " + nom; }

    @Override public String toString() { return getNomComplet(); }
    @Override public boolean equals(Object o) { return o instanceof Patient p && p.id == id; }
    @Override public int hashCode() { return Objects.hash(id); }
}
