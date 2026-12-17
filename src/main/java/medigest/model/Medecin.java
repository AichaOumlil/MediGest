package medigest.model;

import java.time.DayOfWeek;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

public class Medecin {
    private final int id;
    private final String nom, prenom, specialite, statut;
    private final Set<DayOfWeek> jours;

    public Medecin(int id, String nom, String prenom, String specialite, String statut, String joursCsv) {
        this.id = id; this.nom = nom; this.prenom = prenom;
        this.specialite = specialite; this.statut = statut;
        this.jours = parseJours(joursCsv);
    }

    private static Set<DayOfWeek> parseJours(String csv) {
        Set<DayOfWeek> set = EnumSet.noneOf(DayOfWeek.class);
        if (csv != null) {
            for (String s : csv.split(",")) {
                s = s.trim();
                if (!s.isEmpty()) set.add(DayOfWeek.of(Integer.parseInt(s)));
            }
        }
        return set;
    }

    public int getId() { return id; }
    public String getNom() { return nom; }
    public String getPrenom() { return prenom; }
    public String getSpecialite() { return specialite; }
    public Set<DayOfWeek> getJours() { return jours; }
    public boolean isDisponible() { return "DISPONIBLE".equals(statut); }

    @Override public String toString() { return "Dr. " + nom; }
    @Override public boolean equals(Object o) { return o instanceof Medecin m && m.id == id; }
    @Override public int hashCode() { return Objects.hash(id); }
}
