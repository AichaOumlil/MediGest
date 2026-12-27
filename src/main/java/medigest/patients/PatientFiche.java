package medigest.patients;

import java.time.LocalDate;
import java.util.Objects;

/** PatientFiche complet. Utilisé par le module Patients ET par les rendez-vous (equals/hashCode sur l'id). */
public class PatientFiche {
    private int id;
    private String nom, prenom, telephone, email, cin, adresse;
    private LocalDate dateNaissance;
    private Sexe sexe;
    /** Calculé par la requête (non stocké) : dernier RDV non annulé déjà passé. */
    private LocalDate dernierRdv;

    public PatientFiche() {}

    /** Version légère pour le formulaire de rendez-vous. */
    public medigest.model.Patient toRdvPatient() { return new medigest.model.Patient(id, nom, prenom); }

    public String getNomComplet() { return ((prenom == null ? "" : prenom) + " " + (nom == null ? "" : nom)).trim(); }

    public String getInitiales() {
        String p = prenom == null || prenom.isEmpty() ? "" : prenom.substring(0, 1);
        String n = nom == null || nom.isEmpty() ? "" : nom.substring(0, 1);
        return (p + n).toUpperCase();
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }
    public String getPrenom() { return prenom; }
    public void setPrenom(String prenom) { this.prenom = prenom; }
    public String getTelephone() { return telephone; }
    public void setTelephone(String telephone) { this.telephone = telephone; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getCin() { return cin; }
    public void setCin(String cin) { this.cin = cin; }
    public String getAdresse() { return adresse; }
    public void setAdresse(String adresse) { this.adresse = adresse; }
    public LocalDate getDateNaissance() { return dateNaissance; }
    public void setDateNaissance(LocalDate d) { this.dateNaissance = d; }
    public Sexe getSexe() { return sexe; }
    public void setSexe(Sexe sexe) { this.sexe = sexe; }
    public LocalDate getDernierRdv() { return dernierRdv; }
    public void setDernierRdv(LocalDate d) { this.dernierRdv = d; }

    @Override public String toString() { return getNomComplet(); }
    @Override public boolean equals(Object o) { return o instanceof PatientFiche p && p.id == id; }
    @Override public int hashCode() { return Objects.hash(id); }
}
