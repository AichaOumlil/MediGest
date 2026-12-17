package medigest.controller;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;
import medigest.dao.MedecinDAO;
import medigest.dao.PatientDAO;
import medigest.dao.RendezVousDAO;
import medigest.model.Medecin;
import medigest.model.Patient;
import medigest.model.RendezVous;
import medigest.model.Statut;
import medigest.util.Ui;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/** Formulaire partagé : Nouveau rendez-vous / Modifier le rendez-vous. */
public class RdvFormController {

    @FXML private Label lblTitre, errGlobal, errPatient, errMedecin, errDate, errHeure;
    @FXML private ComboBox<Patient> cbPatient;
    @FXML private ComboBox<Medecin> cbMedecin;
    @FXML private DatePicker dpDate;
    @FXML private TextField tfHeure;
    @FXML private ComboBox<Statut> cbStatut;
    @FXML private TextArea taMotif;
    @FXML private VBox boxStatut;
    @FXML private Button btnAnnulerRdv;

    private static final DateTimeFormatter FR = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private RendezVous editing;   // null = création

    @FXML
    private void initialize() {
        try {
            cbPatient.setItems(FXCollections.observableArrayList(PatientDAO.findAll()));
            // les médecins "En congé" ne sont pas proposés
            cbMedecin.setItems(FXCollections.observableArrayList(
                    MedecinDAO.findAll().stream().filter(Medecin::isDisponible).toList()));
            if (!cbMedecin.getItems().isEmpty()) cbMedecin.getSelectionModel().selectFirst();
        } catch (RuntimeException e) {
            Ui.error("Connexion à MySQL impossible.\n" + e.getMessage());
        }

        cbStatut.setItems(FXCollections.observableArrayList(Statut.values()));
        cbStatut.setValue(Statut.EN_ATTENTE);

        dpDate.setPromptText("jj/mm/aaaa");
        dpDate.setConverter(new StringConverter<LocalDate>() {
            @Override public String toString(LocalDate d) { return d == null ? "" : FR.format(d); }
            @Override public LocalDate fromString(String s) {
                try { return s == null || s.isBlank() ? null : LocalDate.parse(s.trim(), FR); }
                catch (Exception e) { return null; }
            }
        });
        // désactive les jours où le médecin ne consulte pas
        dpDate.setDayCellFactory(p -> new DateCell() {
            @Override public void updateItem(LocalDate d, boolean empty) {
                super.updateItem(d, empty);
                Medecin m = cbMedecin.getValue();
                if (!empty && m != null && !m.getJours().contains(d.getDayOfWeek())) {
                    setDisable(true);
                    setStyle("-fx-opacity: 0.35;");
                }
            }
        });
    }

    // ---- appelé par MainController ----
    public void setRendezVous(RendezVous r) {
        this.editing = r;
        lblTitre.setText("Modifier le rendez-vous");
        Ui.setShown(boxStatut, true);
        Ui.setShown(btnAnnulerRdv, true);

        if (!cbMedecin.getItems().contains(r.getMedecin())) cbMedecin.getItems().add(r.getMedecin());
        cbPatient.setValue(r.getPatient());
        cbMedecin.setValue(r.getMedecin());
        dpDate.setValue(r.getDate());
        tfHeure.setText(r.getHeure().toString());
        cbStatut.setValue(r.getStatut());
        taMotif.setText(r.getMotif());
    }

    public void setDefaultDate(LocalDate d) { dpDate.setValue(d); }

    // ---- actions ----
    @FXML
    private void enregistrer() {
        clearErrors();
        boolean ok = true;

        Patient p = cbPatient.getValue();
        Medecin m = cbMedecin.getValue();
        LocalDate d = dpDate.getConverter().fromString(dpDate.getEditor().getText());
        String t = tfHeure.getText() == null ? "" : tfHeure.getText().trim();
        LocalTime h = null;

        if (p == null) { Ui.showError(errPatient, cbPatient, "Veuillez choisir un patient."); ok = false; }
        if (m == null) { Ui.showError(errMedecin, cbMedecin, "Veuillez choisir un médecin."); ok = false; }
        if (d == null) {
            Ui.showError(errDate, dpDate, "Date invalide (jj/mm/aaaa)."); ok = false;
        } else if (m != null && !m.getJours().contains(d.getDayOfWeek())) {
            Ui.showError(errDate, dpDate, m + " ne consulte pas ce jour."); ok = false;
        }
        if (!t.matches("([01]?\\d|2[0-3]):[0-5]\\d")) {
            Ui.showError(errHeure, tfHeure, "Heure invalide (hh:mm)."); ok = false;
        } else {
            h = LocalTime.parse(t.length() == 4 ? "0" + t : t);
        }
        if (!ok) return;

        Statut statut = editing == null ? Statut.EN_ATTENTE : cbStatut.getValue();
        try {
            int excludeId = editing == null ? -1 : editing.getId();
            if (statut != Statut.ANNULE && RendezVousDAO.creneauPris(m.getId(), d, h, excludeId)) {
                errGlobal.setText("Ce créneau est déjà pris pour " + m + ". Choisissez une autre heure.");
                Ui.setShown(errGlobal, true);
                Ui.showError(errHeure, tfHeure, "Créneau indisponible (" + h + ").");
                return;
            }
            RendezVous r = editing != null ? editing : new RendezVous();
            r.setPatient(p); r.setMedecin(m); r.setDate(d); r.setHeure(h);
            r.setStatut(statut);
            r.setMotif(taMotif.getText() == null ? "" : taMotif.getText().trim());
            if (editing == null) RendezVousDAO.insert(r); else RendezVousDAO.update(r);
        } catch (RuntimeException e) {
            Ui.error("Erreur lors de l'enregistrement :\n" + e.getMessage());
            return;
        }
        MainController.get().goBack();
    }

    @FXML
    private void annulerRendezVous() {
        if (editing == null) return;
        if (Ui.confirm("Annuler ce rendez-vous ? Son statut passera à « Annulé ».", "Oui, annuler")) {
            try {
                editing.setStatut(Statut.ANNULE);
                RendezVousDAO.update(editing);
            } catch (RuntimeException e) {
                Ui.error("Erreur : " + e.getMessage());
                return;
            }
            MainController.get().goBack();
        }
    }

    @FXML private void retour() { MainController.get().goBack(); }

    private void clearErrors() {
        Ui.setShown(errGlobal, false);
        Ui.clearError(errPatient, cbPatient);
        Ui.clearError(errMedecin, cbMedecin);
        Ui.clearError(errDate, dpDate);
        Ui.clearError(errHeure, tfHeure);
    }
}
