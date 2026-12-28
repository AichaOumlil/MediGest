package medigest.patients;

import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import medigest.controller.MainController;
import medigest.model.RendezVous;


import medigest.util.Ui;

import java.time.format.DateTimeFormatter;
import java.util.List;

/** Fiche d'un patient : informations + historique des rendez-vous. */
public class PatientDetailController {

    private static final DateTimeFormatter HEURE = DateTimeFormatter.ofPattern("HH:mm");

    @FXML private StackPane racine;
    @FXML private Label initialesLabel, nomLabel;
    @FXML private Label naissanceLabel, sexeLabel, cinLabel, telephoneLabel, emailLabel, adresseLabel;
    @FXML private VBox historiqueBox;

    private final DeleteDialog dialogue = new DeleteDialog();
    private PatientFiche patient;

    @FXML
    private void initialize() {
        racine.getChildren().add(dialogue);
    }

    public void setPatient(int idPatient) {
        try {
            patient = PatientRepository.findById(idPatient);
            if (patient == null) { PatientsNav.showList(); return; }
            initialesLabel.setText(patient.getInitiales());
            nomLabel.setText(patient.getNomComplet());
            naissanceLabel.setText(Fmt.dateNumerique(patient.getDateNaissance()));
            sexeLabel.setText(patient.getSexe() == null ? "—" : patient.getSexe().getLibelle());
            cinLabel.setText(Fmt.texte(patient.getCin()));
            telephoneLabel.setText(Fmt.telephone(patient.getTelephone()));
            emailLabel.setText(Fmt.texte(patient.getEmail()));
            adresseLabel.setText(Fmt.texte(patient.getAdresse()));
            chargerHistorique();
        } catch (RuntimeException e) {
            Ui.error("Impossible de charger le patient.\n" + e.getMessage());
        }
    }

    private void chargerHistorique() {
        historiqueBox.getChildren().clear();
        List<RendezVous> liste = PatientRepository.historique(patient.getId());
        if (liste.isEmpty()) {
            Label vide = new Label("Aucun rendez-vous pour ce patient.");
            vide.getStyleClass().add("subtitle");
            historiqueBox.getChildren().add(vide);
            return;
        }
        for (RendezVous r : liste) {
            Label date = new Label(Fmt.date(r.getDate()) + " · " + HEURE.format(r.getHeure()));
            date.getStyleClass().add("history-date");
            date.setPrefWidth(300);
            Label medecin = new Label(r.nomMedecin());
            medecin.setPrefWidth(200);
            HBox ligne = new HBox(date, medecin, Ui.badge(r.getStatut()));
            ligne.setAlignment(Pos.CENTER_LEFT);
            ligne.getStyleClass().addAll("appt-row", "history-row");
            // clic sur une ligne = ouvrir le rendez-vous (comme dans la liste et le calendrier)
            ligne.setOnMouseClicked(e -> MainController.get().ouvrirPopup(r, null, null, this::chargerHistorique));
            historiqueBox.getChildren().add(ligne);
        }
    }

    @FXML private void onPrendreRdv() { PatientsNav.openRdv(patient); }
    @FXML private void onModifier()   { PatientsNav.showForm(patient); }
    @FXML private void onRetour()     { PatientsNav.showList(); }

    @FXML
    private void onSupprimer() {
        try {
            boolean bloque = PatientRepository.hasRendezVous(patient.getId());
            dialogue.show(patient, bloque, () -> {
                try {
                    PatientRepository.delete(patient.getId());
                    PatientsNav.showList();
                } catch (RuntimeException e) {
                    Ui.error("Suppression impossible : " + e.getMessage());
                }
            });
        } catch (RuntimeException e) {
            Ui.error("Vérification impossible : " + e.getMessage());
        }
    }
}
