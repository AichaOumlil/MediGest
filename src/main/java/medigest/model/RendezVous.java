package medigest.model;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Modèle (classe de données) : un rendez-vous.
 * Cet objet correspond à UNE ligne de la table "rendez_vous" dans MySQL.
 * Il ne contient aucune logique : seulement des champs + getters/setters.
 */
public class RendezVous {
    private int id;                                   // identifiant (clé primaire en base)
    private Patient patient;                          // le patient concerné (objet complet, pas juste l'id)
    private LocalDate date;                           // jour du rendez-vous
    private LocalTime heure;                          // heure du rendez-vous
    private Statut statut = Statut.EN_ATTENTE;        // par défaut, un nouveau RDV est "En attente"
    private String motif;                             // raison de la consultation (texte libre)

    private Medecin medecin;
    public Medecin getMedecin() { return medecin; }
    public void setMedecin(Medecin medecin) { this.medecin = medecin; }
    public String nomMedecin() { return medecin == null ? "—" : medecin.getNomComplet(); }

    // ---- getters / setters : servent à lire et à modifier les champs ci-dessus ----
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public Patient getPatient() { return patient; }
    public void setPatient(Patient patient) { this.patient = patient; }
    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }
    public LocalTime getHeure() { return heure; }
    public void setHeure(LocalTime heure) { this.heure = heure; }
    public Statut getStatut() { return statut; }
    public void setStatut(Statut statut) { this.statut = statut; }
    public String getMotif() { return motif; }
    public void setMotif(String motif) { this.motif = motif; }

    /** Petit texte court affiché dans les "chips" du calendrier. ex : "09:00 Sara E." */
    public String shortLabel() {
        return heure + " " + patient.getPrenom() + " " + patient.getNom().charAt(0) + ".";
    }
}
